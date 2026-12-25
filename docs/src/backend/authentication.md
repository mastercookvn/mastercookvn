---
order: 43
---

# Authentication

Implementation and verification handoff for UC-TK-01–03 / BR02. Business authority remains
`docs/src/specification.md`, the account use cases and TS27. **Locally database-verified; not
production approval** — see [local acceptance](./local-acceptance) for the evidence boundary. This
does not establish every operator, cleanup or deployment race.

## Endpoint matrix

All paths start with `/api/v1`. The same controller declarations serve `api` and `api-review`;
valid review requests return 501 rather than performing authentication. Malformed requests can fail
HTTP validation before a controller operation runs.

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
Optional Staff linkage is unique and independent of employment position or phone equality. Account
writes recheck the actor's ACTIVE manager permission after the administration locks. Manual
removal/locking of the last ACTIVE manager is rejected; TS27 lockout is not exempt.

Ngoại lệ đã duyệt cho học tập: chỉ `api` có `GET /demo/roles` và `POST /demo/session/{role}` công khai.
Mapping `app.demo.accounts.<ROLE>=<UUID>` chọn tài khoản hiện có; đăng nhập demo không cần mật khẩu,
nhưng khóa account và kiểm tra `ACTIVE`/role trước khi phát hành token thông thường. Thiếu mapping trả
`404 DEMO_ROLE_NOT_CONFIGURED`; tài khoản không khả dụng trả `409 DEMO_ACCOUNT_UNAVAILABLE`. Không tự
tạo manager hoặc cấp role. Demo dùng chung ngân sách IP `LOGIN` với đăng nhập thường. Token toolbar
chỉ ở bộ nhớ; đăng xuất/chuyển role thu hồi family cũ, không tự refresh.

## Credentials and clients

- Canonical Vietnamese phone numbers are local `0...` form; supported `+84` / `0084` input is
  normalized. Normalization is syntax only, not phone verification.
- New passwords require at least 8 Unicode code points and at most 72 UTF-8 bytes. Never trim,
  normalize, silently truncate, or require an invented composition rule. Shorter legacy passwords
  still work at login. Stored hashes are prefixed bcrypt (`{bcrypt}`), never plaintext or `{noop}`.
- Access JWT lifetime is 15 minutes. Opaque refresh families last 30 days from login, not from each
  refresh. Only refresh hashes are stored; access requests recheck family/status/roles in SQL.
- Both credentials travel in JSON; access is sent only through `Authorization: Bearer`. No
  authentication cookies, HTTP-session fallback, query-string access tokens or OTP/email recovery.
  CSRF is disabled only under this transport contract; reassess before introducing any
  automatically attached browser credential. CORS is noncredentialed and limited to configured origins.
- Omit `Authorization` for refresh/logout; an invalid supplied bearer credential is rejected by the
  security chain. Serialize refresh across tabs/devices sharing a family. Replaying a consumed
  refresh credential revokes the entire family; blindly retrying after a lost response can log out
  a newly issued pair. Logout affects subsequent requests, not work already in flight.
- Never place credentials in logs, URLs, screenshots, or browser localStorage. HTTPS, browser
  persistence and XSS defenses require deployment/client review. In-memory tokens disappear on reload.
- Public registration links a Customer only by canonical phone and normalized, case-insensitive,
  accent-sensitive name; the stored profile/history is preserved. This does **not** prove phone
  ownership: someone who knows the phone and name may impersonate its owner. That accepted
  specification risk (D1) must be re-reviewed before public exposure.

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

`BOOTSTRAP_ADMIN_DENIED` is an operator-service refusal, not a public HTTP endpoint. Missing
account, bad password, locked account and roleless login use the same generic credential failure.
Wrong current-password checks do not increment TS27; failed login attempts do. Only recognized
named persistence constraints become expected conflicts; exit a failed transaction.

## Registration and password change behavior

Registration (`POST /auth/registrations`) rejects authenticated callers, creates or links a
Customer by canonical phone and matching name, assigns only CUSTOMER server-side, and returns
access/refresh tokens without a separate login. Registration and token issuance share one normal
rollback transaction; Customer insertion is conflict-safe (`ON CONFLICT (phone) DO NOTHING`)
followed by a locked reread. Existing names, notes, addresses and history are never overwritten.
Only named `accounts_phone_key`/`accounts_customer_id_key` failures become expected conflicts.
Migration V5 seeds the six fixed roles and adds identity/time/action-only registration auditing;
it creates no accounts or default passwords. V2 adds persistent failed-attempt tracking.

Self-service password change (`PUT /auth/password`) resolves the account through `CurrentAccount`,
locks it before its families, verifies the exact current password, enforces the shared
new-password policy, resets failed attempts and revokes all families in one transaction. Success
returns 204 without replacement tokens; `400 CURRENT_PASSWORD_MISMATCH` changes neither hash,
counter nor families and does not count as a TS27 failure.

## Token lifecycle

- JWTs use HS256 with a provisioned base64 `JWT_SECRET` of at least 32 cryptographically random
  bytes — mandatory for `api`, no development/default key. Issuer/audience are
  `mastercookvn`/`mastercookvn-api`; validation checks signature, algorithm, issuer, audience,
  expiry and not-before without a grace period. Claims contain account ID (`sub`), family ID
  (`sid`), unique token ID and timestamps — never phone, passwords or roles. Changing the secret
  invalidates existing access tokens; operational key rotation is not implemented.
- Refresh tokens are opaque, cryptographically random 256-bit credentials, not JWTs. V3 adds
  `refresh_sessions` (one login family) and `refresh_tokens` (SHA-256 hashes only). Consumed hashes
  are retained to recognize replay.
- Refresh first projects the account ID without loading entities, locks the account, then resolves
  and locks the family, rereads credential relationships after locking, consumes the token and
  returns a replacement pair atomically. Reuse of any consumed token revokes the whole family
  (`401 INVALID_REFRESH_TOKEN`); that revocation commits despite the expected failure. Never wrap
  refresh/logout in an outer default-rollback transaction.
- `TokenLifecycleService.revokeAll` is an application primitive (not an endpoint) requiring a
  caller transaction that already holds the account write lock; it locks families in ascending
  UUID order. Refresh/logout, role changes, locking, password resets and TS27 threshold locking all
  revoke families in the same transaction, always locking accounts before families.
- Manager password reset resets the failed-attempt counter and revokes all families without
  changing ACTIVE/LOCKED status; unlocking resets the counter but never restores revoked tokens.
- Because each bearer request checks family state, logout/replay also invalidate otherwise
  unexpired access tokens on later requests. This is intentionally not a database-free JWT design.

## Rate limits and cleanup

`AuthenticationRateLimitFilter` runs inside the API security chain, before bearer validation and
credential work, protecting the four public credential operations including decoded URL aliases.
IP quota is consumed before reading at most 16 KiB of body; valid canonical login phones then
consume their separate quota; an exhausted IP cannot allocate a phone bucket. Buffered bytes are
replayed unchanged to MVC; non-UTF-8 credential JSON returns 415. The connection peer is used, not
forwarded headers — proxy address rewriting needs an explicit trusted-deployment review.

`AuthRateLimitService` uses fixed 60-second windows: login 30/IP plus 10/phone, registration 5/IP,
refresh 60/IP, logout 60/IP. These are technical defaults, not TS27. V9 stores a unique
keyed-HMAC bucket/window (never a raw phone/IP) using a database upsert; `AUTH_RATE_LIMIT_SECRET`
is independently required. Quota operations use independent transactions whose expected
rate-limit exceptions commit their counts. Safe 429 responses include `Retry-After` and no-store;
store failures fail closed with safe 500/`errorId`.

Under `api`, cleanup starts one hour after startup and repeats hourly after each completed run
(`ExpiredAuthenticationCleanup`): at most ten 500-family batches and ten 500-counter batches per
run. Only `expiresAt <= now` families are deleted, children before parents in one batch
transaction; revoked-but-unexpired families retain consumed hashes as replay evidence. Counter
windows are retained at least 24 hours after their configured end. Audit events are never purged.
At most 500 candidates are chosen before locking families in UUID order with SKIP LOCKED — cleanup
never acquires accounts after those locks, and a competing worker may skip the whole candidate
batch. V10 indexes expiry candidate selection. This scheduler is absent from review/operator profiles.

## Manager provisioning and recovery

Operator-only, under the non-web `bootstrap-admin` profile; never combined with `api`/`api-review`,
no HTTP port. Provision only before any manager role has ever been assigned; recovery requires zero
ACTIVE managers and an existing manager-role target. Passwords come only from an owner-only private
password file — no arguments, plaintext configuration, defaults or secret-bearing logs. The exact
environment configuration and password-file rules are on
[development](./development#operator-only-manager-provisioning-and-recovery).
Recovery cannot restore a deleted manager role or deleted account; investigate and authorize manual
repair instead. V8 records a sticky assignment-history marker with a role-assignment trigger and
conservative audit/current-role backfill; unknown legacy history requires operator review — the
migration cannot reconstruct missing history.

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

V1 is the domain baseline; V4 ingredient pricing and V6 equipment operations belong to other
features. Do not rewrite applied migrations. No default account/password is seeded.

Before any rollout:

1. Review existing canonical-phone collisions, unknown statuses or hash formats, CUSTOMER roles
   missing links, Customer/account phone mismatches and conflicting Staff links. Stop for an
   approved backfill decision; do not merge identities, transfer history or rewrite passwords
   automatically.
2. Review manager history before relying on V8. Existing roles and administrative audit events
   conservatively mark history; pre-audit deletions cannot be reconstructed with certainty.
3. Back up data and **drain every old API instance and in-flight transaction** before migration and
   starting new code. Do not mix old family-first locks/separate login issuance with new
   account-first locks and password administration. This is not a mixed-version rolling deployment.
4. Execute and verify migrations against a separate test database first.
5. Before rollback, drain again, review old-code/schema compatibility and revoke families using an
   approved maintenance procedure. Do not reintroduce old issuance/password behavior against active
   families, automatically downgrade schema, reset sticky history, or disable failures to boot.
