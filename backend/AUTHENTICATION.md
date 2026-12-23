# Authentication handoff

This is the implementation and verification handoff for UC-TK-01–03 / BR02.
Business authority remains `docs/src/specification.md`, the account use cases, and TS27.
The approved D1–D8 design supplies the technical choices described here.

**Acceptance status: locally database-verified; not production approval.**
The original DB-free checkpoint below has been superseded by full PostgreSQL integration,
API-review, PMD and formatting gates. `AccountLoginIT`, `AccountServiceIT`,
`AccountLifecycleIT` and `BusinessApiAuthorizationIT` cover durable account behavior and
competing manager updates; `BackendCompletionIT` exercises actual bearer-authenticated
catering workflows. See [LOCAL_ACCEPTANCE.md](LOCAL_ACCEPTANCE.md) for the current evidence
boundary. This does not establish every operator, cleanup or deployment race.

## Endpoint matrix

All paths below start with `/api/v1`. The same controller declarations are used by `api`
and `api-review`; valid review requests return 501 rather than performing authentication.
Malformed requests can fail HTTP validation before a controller operation runs.

Ngoại lệ đã duyệt cho học tập: chỉ `api` có `GET /demo/roles` và `POST /demo/session/{role}` công khai.
Mapping `app.demo.accounts.<ROLE>=<UUID>` chọn tài khoản hiện có; đăng nhập demo không cần mật khẩu,
nhưng khóa account và kiểm tra `ACTIVE`/role trước khi phát hành token thông thường.
Thiếu mapping trả `404 DEMO_ROLE_NOT_CONFIGURED`; tài khoản không khả dụng trả
`409 DEMO_ACCOUNT_UNAVAILABLE`. Không tự tạo manager hoặc cấp role.
Demo dùng chung ngân sách IP `LOGIN` với đăng nhập thường, trước khi khóa account hoặc phát hành token.
Swagger trong `api` có toolbar tự gắn bearer; role/ownership/family vẫn kiểm tra như request thật.
Tính năng không phân biệt local/triển khai: khách truy cập có toàn bộ quyền của tài khoản demo,
kể cả ghi database. Token toolbar chỉ ở bộ nhớ; đăng xuất/chuyển role thu hồi family cũ,
không tự refresh. Các test mới DB-free/toolbar không thay thế bằng chứng PostgreSQL của luồng này.

| Method / path                 | Permission                                   | Successful API result                                                    |
| ----------------------------- | -------------------------------------------- | ------------------------------------------------------------------------ |
| POST `/auth/registrations`    | Anonymous; authenticated callers receive 409 | 201 `LoginTokens`; CUSTOMER only, existing matching profile retained     |
| POST `/auth/session`          | Public                                       | 200 `LoginTokens` after password/status verification                     |
| GET `/auth/session`           | Authenticated account with an assigned role  | 200 current `AccountView`; no token issuance                             |
| PUT `/auth/password`          | Authenticated account                        | 204; exact current password required, revoke every family, sign in again |
| POST `/auth/refresh`          | Public, refresh credential in JSON           | 200 rotated `LoginTokens`; same fixed family expiry                      |
| DELETE `/auth/session`        | Public, refresh credential in JSON           | 204; unknown credential is a no-op, known family revoked                 |
| GET `/accounts`               | BRANCH_MANAGER                               | 200 bounded account page                                                 |
| POST `/accounts`              | BRANCH_MANAGER                               | 201 internal account; never grants CUSTOMER                              |
| GET `/accounts/{id}`          | BRANCH_MANAGER                               | 200 `AccountView`                                                        |
| PUT `/accounts/{id}`          | BRANCH_MANAGER                               | 200; preserve CUSTOMER, reject linked-Customer phone changes             |
| PUT `/accounts/{id}/lock`     | BRANCH_MANAGER                               | 200; unlock clears failures but does not restore revoked tokens          |
| PUT `/accounts/{id}/password` | BRANCH_MANAGER                               | 204; reset failures and revoke families, preserve ACTIVE/LOCKED status   |
| GET `/customers`              | CONSULTANT or inherited BRANCH_MANAGER       | 200 bounded customer-profile page; does not create accounts              |

Permissions are role unions. A manager inherits internal permissions, not the CUSTOMER role.
Optional Staff linkage is unique and independent of employment position or phone equality.
Account writes recheck the actor's ACTIVE manager permission after the administration locks.
Manual removal/locking of the last ACTIVE manager is rejected; TS27 lockout is not exempt.

## Credentials and clients

- Canonical Vietnamese phone numbers are local `0...` form; supported `+84` / `0084` input is normalized.
- New passwords require at least 8 Unicode code points and at most 72 UTF-8 bytes. Never trim,
  normalize, silently truncate, or require an invented composition rule. Shorter legacy passwords
  still work at login. Stored hashes are prefixed bcrypt, not plaintext or `{noop}`.
- Access JWT lifetime is 15 minutes. Opaque refresh families last 30 days from login, not from
  each refresh. Only refresh hashes are stored. Access requests recheck family/status/roles in SQL.
- Both credentials travel in JSON; access is sent only through `Authorization: Bearer`.
  No authentication cookies, HTTP-session fallback, query-string access tokens or OTP/email recovery.
- Omit `Authorization` for refresh/logout; an invalid supplied bearer credential is rejected by
  the security chain. Serialize refresh across tabs/devices sharing a family. Replaying a consumed
  refresh credential revokes the entire family; blindly retrying after a lost response can log out
  a newly issued pair. Logout affects subsequent requests, not work already in flight.
- Never place credentials in logs, URLs, screenshots, or browser localStorage. HTTPS, browser
  persistence and XSS defenses require deployment/client review. In-memory tokens disappear on reload.
- Public registration links a Customer only by canonical phone and normalized, case-insensitive,
  accent-sensitive name. Preserve the stored profile/history. This does **not** prove phone ownership:
  someone who knows the phone and name may impersonate its owner. Accepting D1 is not permission
  to expose this risk publicly without another owner review.

## Named failures

Expected messages are safe Vietnamese; callers should inspect stable `code`, not match text.

| HTTP      | Codes / boundary                                                                                                                                         |
| --------- | -------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 400       | `INVALID_PHONE`, `PASSWORD_POLICY_VIOLATION`, `CURRENT_PASSWORD_MISMATCH`, `INTERNAL_ROLE_REQUIRED`; normal request-shape errors                         |
| 401       | `INVALID_CREDENTIALS`, `INVALID_REFRESH_TOKEN`; security entry point uses `UNAUTHENTICATED`                                                              |
| 403       | `ACCOUNT_ADMINISTRATION_FORBIDDEN`; role gate uses `FORBIDDEN`                                                                                           |
| 404       | `ACCOUNT_NOT_FOUND`, `ACCOUNT_STAFF_NOT_FOUND`                                                                                                           |
| 409       | `ACCOUNT_PHONE_CONFLICT`, `CUSTOMER_PROFILE_CONFLICT`, `ALREADY_AUTHENTICATED`, `CUSTOMER_LINKED_PHONE`, `ACCOUNT_STAFF_CONFLICT`, `LAST_BRANCH_MANAGER` |
| 413 / 415 | `REQUEST_TOO_LARGE` / `UNSUPPORTED_AUTH_ENCODING` for bounded credential JSON                                                                            |
| 429       | `AUTH_RATE_LIMITED`, with remaining-window `Retry-After` and no-store                                                                                    |
| 500       | `INTERNAL_ERROR` with correlation `errorId`; unknown database failures are not credential failures                                                       |

`BOOTSTRAP_ADMIN_DENIED` is an operator-service refusal, not a public HTTP endpoint.
Missing account, bad password, locked account and roleless login use the same generic credential
failure. Wrong current-password checks do not increment TS27; failed login attempts do.
Only recognized named persistence constraints become expected conflicts; exit a failed transaction.

## Configuration and operation

`api` requires separate, independently generated base64 secrets of at least 32 bytes:
`JWT_SECRET` and `AUTH_RATE_LIMIT_SECRET`. Neither has a usable fallback. All instances sharing
counter rows must share limiter policy/secret and have synchronized clocks. Changing a limiter
secret creates different keys and therefore effectively starts fresh allowances.

Default fixed 60-second budgets are login 30/IP plus 10/canonical-phone, registration 5/IP,
refresh 60/IP, and logout 60/IP. They are technical defaults, not TS27. Login's phone budget
is independent of IP and shared across IPs; operations have separate keys. IP quota is consumed
before reading at most 16 KiB of UTF-8 credential JSON; exhausted IPs cannot allocate phone buckets.
The filter is before bearer/credential work and is registered only in the security chain.
The connection peer is used; forwarded headers must not be accepted without a reviewed trusted
proxy boundary. A shared office/proxy address can exhaust a shared allowance.

Under `api`, cleanup starts after one hour, then waits an hour after each completed run. It
attempts at most ten 500-family batches and ten 500-counter batches. Families are removed only
at expiry, including revoked families; children are deleted before parents in a batch transaction.
Keeping already-revoked families until expiry is a chosen retention policy, not necessary to
reject missing families. Consumed credentials in still-usable families remain replay evidence.
Counter retention is at least 24 hours after window end, not a requirement of fixed-window counting.
Limits apply to families/counters, not total child-token rows or wall-clock runtime.
Locked candidate batches can defer later expired rows until another run. Audit events are never
purged by this job; their retention policy remains an explicit release decision.

Operator-only `bootstrap-admin` cannot run with `api` / `api-review` or open an HTTP server.
See [README.md](README.md#operator-only-manager-provisioning-and-recovery) for the exact environment
configuration and owner-only password-file procedure. Provision only before any manager assignment;
recover only an existing manager-role account when no ACTIVE managers remain. Recovery cannot
restore a deleted manager role or deleted account; investigate and authorize manual repair instead.

## Migrations and rollout

| Version | Purpose                                            |
| ------- | -------------------------------------------------- |
| V2      | Failed login counter                               |
| V3      | Refresh families / hashed credentials              |
| V5      | Fixed role seed and credential-free security audit |
| V7      | Singleton administration guard                     |
| V8      | Sticky manager-assignment history                  |
| V9      | Shared rate counters                               |
| V10     | Expired-family selection index                     |

V1 is the domain baseline; V4 ingredient pricing and V6 equipment operations belong to other features.
Do not rewrite applied migrations. No default account/password is seeded.

Before any rollout:

1. Review existing canonical-phone collisions, unknown statuses or hash formats, CUSTOMER roles
   missing links, Customer/account phone mismatches and conflicting Staff links. Stop for an approved
   backfill decision; do not merge identities, transfer history or rewrite passwords automatically.
2. Review manager history before relying on V8. Existing roles and administrative audit events
   conservatively mark history; pre-audit deletions cannot be reconstructed with certainty.
3. Back up data and **drain every old API instance and in-flight transaction** before migration and
   starting new code. Do not mix old family-first locks/separate login issuance with new account-first
   locks and password administration. This is not a mixed-version rolling deployment.
4. Execute and verify migrations against a separate test database first. The local completion suite
   uses the isolated Compose test database; this is not approval to migrate a deployment database.
5. Before rollback, drain again, review old-code/schema compatibility and revoke families using an
   approved maintenance procedure. Do not reintroduce old issuance/password behavior against active
   families, automatically downgrade schema, reset sticky history, or disable failures to boot.

## Original checkpoint evidence (historical)

The table below records the initial DB-free checkpoint, not today's unexecuted work list.
The local PostgreSQL gates now execute the account lifecycle and migration scenarios.
Keep the named test's actual scope distinct from untested deployment/process races.

| Claim                               | Database-free evidence                                                               | Still needs PostgreSQL                                   |
| ----------------------------------- | ------------------------------------------------------------------------------------ | -------------------------------------------------------- |
| Contract / safe account projection  | `AccountContractParityTest`, `ApiReviewContractIT`                                   | None for mapping parity                                  |
| Identity and password policy        | `AccountIdentityPolicyTest`, `CurrentAccountFlowTest`, real hash/HTTP password tests | Legacy data preflight                                    |
| Atomic registration / history links | `AccountRegistrationTest`, transaction-advice tests                                  | Constraint races and durable rollback                    |
| Token lifecycle / account locking   | `TokenLifecycleServiceTest`, transaction-advice tests                                | Actual competing transactions and lock waits             |
| Manager rules / Staff uniqueness    | Administration/service/query/HTTP tests                                              | Concurrent manager / Staff writes                        |
| Operator isolation                  | Bootstrap service/runner/non-web context tests                                       | Actual eligibility races, V8 execution, durable recovery |
| Rate limits                         | Fixed-clock/filter/MVC/proxy tests                                                   | Atomic upsert across processes and migration execution   |
| Cleanup                             | Boundary/order/batch/query-metadata/proxy tests                                      | Query execution, cleanup/refresh races, durable deletion |
| Combined lifecycle                  | `AccountLifecycleIT` prepared without an outer test transaction                      | Entire scenario remains unexecuted                       |

The new lifecycle test registers against an existing Customer, changes password, rejects old
credentials, observes manager role changes, locks/unlocks, resets and signs in again while checking
Customer/Staff links and audit events. It uses real HTTP/JWT/services/PostgreSQL when run, not
mocked persistence. Compilation is not proof that this scenario passes.

A second lifecycle scenario checks TS27 automatic lockout followed by manager unlocking: old
credentials must remain rejected. The final review found and corrected a missing revocation on
automatic lockout. A database-free Spring transaction-proxy regression verifies that counter,
LOCKED status and family revocation share the failed-login commit decision; actual database
durability still needs the integration scenario.

Run these scenarios only on a disposable test database. They remove their own account/profile/audit
fixtures, but deliberately do not reset global manager-assignment history and can leave rate-counter
rows for normal cleanup. The history-preservation checks cover Customer identity, address and notes,
not historical Order/Contract fixtures.

Local lint and database gates are now green at the checkpoints linked above. Do not infer
production readiness from them: actual SePay Test mode proof remains pending, and trusted-proxy
behavior, HTTPS, browser token storage, audit retention, operator recovery races and the no-OTP
impersonation risk remain separately owned deployment conditions.
