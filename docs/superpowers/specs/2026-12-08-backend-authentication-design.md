# Backend Authentication Design

**Status:** APPROVED — the user approved this design and D1–D8. Tasks 1–12 have reached
the database-free implementation/handoff checkpoint. Full acceptance remains blocked by PMD
findings and the live-database evidence deferred by the user. This is not production approval.

**Scope:** Backend only. The user chose to complete the existing structure, not extract an identity
service or rewrite the authentication module. This document proposes technical decisions; it does not
replace the business specification.

## Authority and traceability

| Authoritative source                                           | Requirements to preserve                                                                                         | Design section                              |
| -------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------- | ------------------------------------------- |
| `docs/src/specification.md`, Actors and Permissions, BR02      | Phone/password authentication; role unions; manager-controlled permissions; profile linking by phone             | Registration, Authorization, Administration |
| `docs/src/business/accounts-and-catalog/use-case.md`, UC-TK-01 | Create/link profiles without duplication; sign in immediately after registration                                 | Registration                                |
| Same document, UC-TK-02                                        | Sign in/sign out/change password; verify the current password; handle forgotten passwords outside the system     | Password lifecycle                          |
| Same document, UC-TK-03                                        | Create/update accounts; multiple roles; lock/unlock; reset passwords; protect the last manager                   | Administration                              |
| `docs/src/business/system-parameters.md`, TS27                 | Default of 5 consecutive failed attempts; manager-assisted unlocking                                             | Login regression, Administration            |
| `docs/src/models/domain-model.md`, Accounts and Customers      | CUSTOMER requires exactly one Customer; Staff is independent and optionally linked; AccountRole pairs are unique | Identity constraints                        |
| `backend/AGENTS.md`, `backend/ARCHITECTURE.md`                 | Feature-based layers, typed errors, JWT/JSON, live database roles, transactions/locking                          | All sections                                |

If an authoritative source changes before implementation, review this design again; do not use the
plan to override that source. Proposals not defined by the specification appear in Approval Decisions.

## Goals and exclusions

Complete UC-TK-01–03 from HTTP through PostgreSQL while preserving existing login/refresh/logout
behavior. Include concurrency tests, safe errors, traceable administration, and one shared contract
for `api`/`api-review`.

Exclude frontend work, browser token storage, OTP, email, social login, MFA, self-service password
recovery, role-approval workflows, mandatory first-login password changes, and automatic timed unlocking.
Do not implement catering workflows or order/contract ownership; only establish a current-actor
boundary those use cases can use later. Do not add Role-management CRUD: the six roles are fixed.
`GET /customers` reads profiles for consultants within the account/profile boundary; it does not create
on-behalf bookings.

## Current state and approaches

Implemented behavior includes password verification, TS27, 15-minute JWT access tokens, fixed 30-day
refresh families, rotation/replay revocation, single-family logout, and database status/role reloading
on every bearer request. Other AccountService operations still return 501.
LoginController and ReviewLoginController duplicate three routes. Registration currently returns
AccountView, so it does not yet satisfy the automatic sign-in requirement in UC-TK-01.
Database tests were previously blocked because PostgreSQL was unavailable; transaction/concurrency
guarantees must not be treated as established.

**Approach 1 — selected:** Keep the `accounts`, `security`, and `api` packages; add services by
responsibility. Share controllers and DTOs, with profile-specific implementations. Deliver tested use
cases incrementally.

**Approach 2 — rejected:** Extract an authentication module before completing account administration.
This could provide stronger boundaries but requires a larger refactor that the current monolith does
not need.

## Approval Decisions

The user approved the following proposals as D1–D8. Where they affect business behavior, update the
relevant UC/BR before or alongside their corresponding implementation tasks. Approval does not authorize
additional implementation or deployment without the user's next instruction.

| ID  | Unresolved area                                                          | Proposal for approval                                                                                                                                                                                                                                                                                                                                                                                    |
| --- | ------------------------------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| D1  | Registration name differs from the Customer name for the same phone      | Compare after trimming and collapsing whitespace, case-insensitively, without removing accents. If different, return 409 `CUSTOMER_PROFILE_CONFLICT`; do not reveal the existing profile or change its name/details. Resolve data corrections through staff outside the system. If matching, preserve the profile and use its name as displayName.                                                       |
| D2  | No minimum password length is specified                                  | New passwords require at least 8 Unicode code points and at most 72 UTF-8 bytes. Do not trim/normalize passwords or add uppercase/special-character requirements. Login continues accepting existing passwords shorter than 8 characters.                                                                                                                                                                |
| D3  | UC-TK-03 only explicitly prohibits self-removal of the last manager role | Extend protection: administrative actions must not remove the last ACTIVE manager through locking or role removal, including actions targeting someone else. TS27 still locks any account that reaches the failure threshold; managers are not exempt. Recover loss of all managers through a separate operator tool, not a public endpoint.                                                             |
| D4  | Changing the phone of an account linked to a Customer                    | Do not yet allow changing to a different canonical number through PUT account: return 409 `CUSTOMER_PHONE_CHANGE_REQUIRES_REVIEW`. Do not automatically move/merge history or profiles. Accounts without a Customer link may change to an unused phone number.                                                                                                                                           |
| D5  | Password-change response                                                 | Keep 204; revoke ALL families, including the current one. The client must sign in again; do not issue replacement tokens automatically. Manager password resets and account locking also revoke all families. Unlocking does not restore old families.                                                                                                                                                   |
| D6  | Manager bootstrap/recovery                                               | Provide an opt-in, non-web tool: create the first manager only when no manager role has ever been assigned; recovery targets an existing manager-role account only when no ACTIVE manager remains. The operator sets a new password, resets the counter, revokes families, and produces an audit event. No default password or password command-line argument.                                           |
| D7  | Abuse protection and deployment                                          | Use shared PostgreSQL rate buckets; do not add Redis or another dependency. Fixed 60-second windows: login 30/IP + 10/phone; registration 5/IP; refresh 60/IP; logout 60/IP. These are configurable technical policies, not new TS parameters. Do not use forwarded headers without configured trusted proxies.                                                                                          |
| D8  | Security auditing and retention                                          | Record successful registration, password change, account create/update/lock/unlock/reset, and bootstrap/recovery events; never store passwords/tokens/hashes/phones. Delete expired token families in hourly batches, only after expiresAt; clean up expired rate buckets after 24 hours. Do not automatically delete audit events yet; define an operational retention policy before public deployment. |

**Risk already present in the specification:** Linking profiles automatically by phone without OTP
does not prove that the registrant owns that number. D1 does not prevent impersonation by someone who
also knows the name. This plan preserves the agreed scope without silently adding verification; the
product owner must accept the risk or amend BR02/UC-TK-01 before public deployment.

## Architecture and file boundaries

Keep the root Java package `mastercookvn.mastercookvn`.

| File within the package                                                        | Responsibility after implementation                                                         |
| ------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------- |
| `accounts/AuthenticationController.java`                                       | Declare registration/sign-in/current/password/refresh/logout routes once                    |
| `accounts/AuthenticationOperations.java`                                       | Interface for six operations, without servlet/security framework types                      |
| `accounts/DefaultAuthenticationOperations.java`                                | `api` implementation; orchestrate services and sign-in/registration transactions            |
| `accounts/ReviewAuthenticationOperations.java`                                 | `api-review` implementation; always fail with 501, without database/JWT-secret dependencies |
| `accounts/AccountController.java`                                              | Administration and Customer-query routes using AccountOperations                            |
| `accounts/AccountOperations.java`                                              | Seven existing administration/query operations                                              |
| `accounts/AccountService.java`                                                 | `api` implementation replacing administration stubs                                         |
| `accounts/ReviewAccountOperations.java`                                        | `api-review` stub implementing the same interface                                           |
| `accounts/AccountRegistrationService.java`                                     | Create/link Customer, create account and CUSTOMER assignment                                |
| `accounts/AccountPasswordService.java`                                         | Change/reset passwords; lock accounts before writes and token revocation                    |
| `accounts/AccountIdentityPolicy.java`                                          | Normalize phones and validate new passwords without duplicating login algorithms            |
| `accounts/AccountRoleAssignments.java`                                         | Manage role join-table assignments, preserve CUSTOMER; no generic Role CRUD                 |
| `accounts/AccountAdministrationGuard.java`                                     | Lock a singleton row before administration/bootstrap; protect the last manager              |
| `accounts/CurrentAccount.java`                                                 | `UUID requireAccountId()`; the server supplies the current actor                            |
| `security/SecurityCurrentAccount.java`                                         | Read AccountPrincipal; never take the actor ID from body/query                              |
| `accounts/AccountSecurityAudit.java`                                           | Record safe events within successful mutation transactions                                  |
| `accounts/BootstrapAdminService.java`, `BootstrapAdminRunner.java`             | Strictly controlled non-web provisioning/recovery                                           |
| `accounts/AuthRateLimitService.java`, `api/AuthenticationRateLimitFilter.java` | Shared database budgets enforced before password hashing/token work                         |
| `accounts/ExpiredAuthenticationCleanup.java`                                   | Batch cleanup of expired families/old buckets without removing still-valid replay evidence  |

Keep AccountLoginService, TokenLifecycleService, JwtAccessTokens, JwtConfiguration,
CurrentAccountJwtConverter, ApiRoles, and both error boundaries; change only what integration requires.
Remove LoginController, ReviewLoginController, and authentication stubs from AccountService after
migrating their routes. Do not introduce service interfaces without a need for profile substitution;
AuthenticationOperations and AccountOperations have that specific purpose.

### Application interfaces

AuthenticationOperations:
`LoginTokens register(RegisterCustomer)`, `LoginTokens signIn(SignIn)`,
`AccountView current()`, `void changePassword(ChangePassword)`,
`LoginTokens refresh(RefreshCredentials)`, `void signOut(RefreshCredentials)`.

AccountOperations preserves the existing AccountService administration signatures:
`PageResponse<AccountView> accounts(String q, Role role, Boolean locked, PageQuery page)`,
`AccountView createAccount(CreateInternalAccount request)`, `AccountView account(UUID accountId)`,
`AccountView updateAccount(UUID accountId, UpdateAccount request)`,
`AccountView lock(UUID accountId, AccountLock request)`,
`void reset(UUID accountId, ResetPassword request)`,
`PageResponse<CustomerView> customers(String q, String phone, PageQuery page)`.
Role in these interfaces means `ApiTypes.Role`, not the `accounts.Role` entity.

## HTTP contracts

All routes are under `/api/v1`. Shared controllers preserve identical paths, methods, DTOs, validation,
access metadata, and operationIds across profiles; security/runtime behavior intentionally differs.

| Method/path                          | Request               | Success                                                | Authorization                                       |
| ------------------------------------ | --------------------- | ------------------------------------------------------ | --------------------------------------------------- |
| POST `/auth/registrations`           | RegisterCustomer      | **201 LoginTokens**, replacing the current AccountView | Public; must not already be signed in, per UC-TK-01 |
| POST `/auth/session`                 | SignIn                | 200 LoginTokens                                        | Public                                              |
| GET `/auth/session`                  | —                     | 200 AccountView                                        | Any valid role; current account only                |
| PUT `/auth/password`                 | ChangePassword        | 204                                                    | Any valid role; current account only                |
| POST `/auth/refresh`                 | RefreshCredentials    | 200 LoginTokens                                        | Public; authenticated by the refresh credential     |
| DELETE `/auth/session`               | RefreshCredentials    | 204                                                    | Public; unknown tokens are a no-op                  |
| GET `/accounts`                      | q, role, locked, page | PageResponse<AccountView>                              | BRANCH_MANAGER                                      |
| POST `/accounts`                     | CreateInternalAccount | 201 AccountView                                        | BRANCH_MANAGER                                      |
| GET `/accounts/{accountId}`          | —                     | AccountView                                            | BRANCH_MANAGER                                      |
| PUT `/accounts/{accountId}`          | UpdateAccount         | AccountView                                            | BRANCH_MANAGER                                      |
| PUT `/accounts/{accountId}/lock`     | AccountLock           | AccountView                                            | BRANCH_MANAGER                                      |
| PUT `/accounts/{accountId}/password` | ResetPassword         | 204                                                    | BRANCH_MANAGER                                      |
| GET `/customers`                     | q, phone, page        | PageResponse<CustomerView>                             | CONSULTANT, with manager inheritance                |

Changing the registration response is an explicit contract change, not a hidden refactoring detail.
Do not add self-service role/phone/profile-editing endpoints, a logout-all UI, or session/device listing.
PUT password writes only after the current password is verified; an incorrect current password does
not increment the TS27 login counter.
Never echo body credentials; responses containing account/password/token data always use
`Cache-Control: no-store`.
Registration while authenticated returns 409 `ALREADY_AUTHENTICATED`; review mode still validates
request shape only and returns 501.

## Registration and profile integrity

In one transaction: normalize/validate → check unique account phone → find Customer by canonical
phone → lock the existing Customer or insert one if absent → apply D1 → create ACTIVE account and
CUSTOMER assignment → create token family/pair → record audit → commit before returning 201.
JWT-signing/token-persistence failures must roll back the new account/customer/assignment together;
never leave a partially registered account.

Phone normalization exactly preserves the current implementation: remove whitespace, parentheses,
and hyphens; convert `+84`/`0084` to `0`; accept `0[0-9]{9,10}`. This is technical canonicalization,
not phone verification.
Do not silently convert an internal account sharing the phone into a customer through public
registration: return 409. Do not accept role/customerId/accountId in the registration payload.
Do not change an existing Customer, notes, address, orders/contracts, or historical links during
registration.

Unique constraints prevent account/customer phone races. On a conflicting Customer insert, use a
conflict-safe insert and then read/lock again. Do not catch a constraint exception and continue a broken
transaction. Translate only recognized named constraints; other integrity failures remain 500.
Future Customer writers must preserve the same invariant.

## Administration and identity constraints

- Assign at least one internal role when creating an internal account; administration endpoints must
  not accept CUSTOMER.
- Updates replace the internal-role set, automatically preserving CUSTOMER when linked. An empty
  internal set is valid only if CUSTOMER remains. Change UpdateAccount from `@NotEmpty` to a non-null
  set; null elements remain invalid.
- CUSTOMER always requires a Customer link. Account administration cannot remove that link/role.
- Duplicate phone: 409, not a second account; the manager uses the existing account to add internal roles.
- Staff is optional: when supplied, it must exist and not be linked to another account. Do not infer
  account roles from Staff positions, require matching Staff/account phones, or create Staff automatically.
- D3 counts ACTIVE managers and serializes all administration writers through the guard row, including
  bootstrap/recovery. After acquiring the guard, collect ALL manager-role accounts plus actor/target,
  lock accounts in ascending UUID order, then reread statuses and count. Locking only the target is
  insufficient: TS27 can lock another manager without acquiring the guard.
  If TS27 committed before all locks were acquired, the administrative decision must see that status.
  If TS27 is waiting, administration finishes first; TS27 may subsequently lock the last manager as
  required by the business rule. Reread the actor's permissions after acquiring the guard to reject
  waiting requests whose actor has lost authorization.
- Unlock sets ACTIVE and counter=0. Lock revokes tokens; unlocking does not revive revoked tokens.
- Password reset does not automatically unlock. Manager-assisted recovery uses a separate unlock
  operation, except for operator recovery under D6.
- Role edits apply on the next request through live database lookup; do not put authoritative roles in JWTs.
- Query pagination defaults to 0/20, maximum 100. Use only existing allowlisted sort fields with id as
  a tie-breaker. q must not produce raw SQL; role filters must not duplicate multi-role accounts.

## Transactions, locking and revocation

Do not use `owner=true` to automatically authorize account IDs. CurrentAccount reads only the principal
authenticated by the backend. Self-service operations obtain the actor ID there; administrative writes
check the actor's manager permissions in the service.

Shared lock order: administration guard when needed → account rows in ascending UUID order →
Customer/Staff being changed → refresh-family rows in ascending UUID order.
No flow may lock a family and then its account.
Refresh/logout first resolves accountId through an unlocked projection, then locks account followed by
family, rereads token/family, and validates their relationship. Do not trust a stale projection after
waiting for a lock. Password change/reset/lock and issue/refresh/logout follow this same protocol.
Refresh/logout facades must not open an outer transaction whose default rollback overrides typed
replay-failure handling.

The sign-in facade holds its transaction's account lock across credential verification and token
issuance. `noRollbackFor=InvalidCredentialsException` preserves failed-counter commits; unexpected
failures still roll back. Registration uses a normal transaction so token-issuance failures roll back
the entire operation. Avoid self-invocation that bypasses transaction boundaries.

Password change/reset locks the account, writes the new hash, resets failed attempts, and revokes all
existing families in the same transaction. Issuance holds the same account lock, preventing a new
family from escaping revocation. Test login/password-change races: old credential verification must
not issue tokens after the password change. Requests that passed security checks before commit are
not retroactively canceled; requests beginning after commit must be rejected.

## Persistence and operational safety

Use forward-only migrations; do not modify existing migrations. V4 already contains whole-VND changes;
V5 provisions the six fixed Roles and the security-event table, not users/passwords.
Audit schema: id, occurred_at, actor_id nullable for operators, subject_id, action; no credential/PII JSON.
V6 already belongs to equipment. V7 adds the administration guard; V8 retains manager-assignment history.
V9 is tentative for rate buckets/expiry indexing;
recheck numbering before those tasks.

Deployment preflight detects noncanonical legacy phones, post-normalization collisions,
account/customer phone mismatches, CUSTOMER without a link, unknown statuses, and unsupported password
prefixes. Do not automatically merge accounts/customers, transfer historical ownership, or rewrite
hashes. Stop rollout on conflicts and obtain a specific backfill decision.
Do not modify application data as part of testing.

Use a maintenance-window rollout: stop/drain ALL old-version instances, wait for old transactions to
finish, then perform migration/preflight and start the new version using one lock protocol.
Mixed-version rolling deployment is not supported by this plan. Do not reintroduce old instances
after enabling password administration: their family-first locks and separate credential/issuance
transactions are incompatible with the new guarantees.
Operational rollback also requires draining, checking schema/credential compatibility, and revoking
all families before serving requests again. Do not automatically downgrade migrations or reuse tokens
after rollback.

The `bootstrap-admin` profile is non-web, cannot be combined with `api`/`api-review`, and does not require
a JWT secret. Obtain passwords from an operator-provided secret file, never argv/repository/logs;
remove the secret configuration after the command. The tool supports only initial provisioning or
conditional D6 recovery, not a general bypass of normal account administration.

D7: use the peer address for the IP key by default. Derive the phone dimension through the same
normalization and keyed HMAC; never store raw phones/IPs. Use a separate secret, not the JWT key or a
fallback. Bucket increments commit independently before the authentication transaction; invalid
credentials and expected 429 responses do not roll back quota. Evaluate IP first: if exhausted, stop
without creating a new phone bucket; otherwise increment the phone bucket. Unknown phones are also
limited but do not create TS27 state.
Return 429 `AUTH_RATE_LIMITED` with Retry-After for the remaining window. Database failures return a
safe 500, not a bypass. Apply a small authentication-body limit rather than reading unbounded payloads
before validation.
Cleanup deletes only families with expiresAt ≤ now and their token children in the same transaction.
Do not remove early-revoked families before expiresAt, preserving replay evidence. Process batches of
500 families in stable id order; multiple instances must not delete active families.
Do not add email/OTP jobs.

## Expected errors

Preserve ProblemDetail, stable codes, safe public Vietnamese messages, and explicit feature-owned
exception types:
AccountNotFoundException (404), AccountPhoneConflictException (409),
CustomerProfileConflictException (409), CustomerPhoneChangeRequiresReviewException (409),
InvalidAccountRoleAssignmentException (400), LastActiveManagerException (409),
StaffNotFoundException (404), StaffAlreadyLinkedException (409),
CurrentPasswordMismatchException (400), PasswordPolicyViolationException (400),
AlreadyAuthenticatedException (409), AuthenticationRateLimitedException (429, filter boundary).
Keep InvalidCredentialsException / InvalidRefreshTokenException for generic 401 failures.
Do not add application-exception kinds merely to distinguish logs; add a tested 429 mapping if using
common advice. Conflict responses must not expose customer profiles/phones or password hashes;
unexpected database failures include errorId without leaking SQL.

## Evidence and acceptance

1. Contract tests compare authentication/account surfaces between profiles: path, verb, operationId,
   schema, validation, and access metadata; review remains database-free/501 and profile isolation holds.
2. Unit tests establish normalization, policy, role preservation, typed failures, and secret redaction.
3. MVC/JWT tests establish public/401/403 behavior, current identity, no-store, and cookieless token transport.
4. PostgreSQL integration tests are mandatory evidence for migrations, uniqueness, registration rollback,
   failed-counter commits, concurrent last-manager edits including TS27 interleaving,
   revocation/issuance races, and limiter atomicity.
5. Operator integration tests establish bootstrap/recovery conditions; clock-controlled tests cover
   cleanup/window boundaries.
6. Obtain results for `just backend-format`, `just backend-check`, `-Papi-review verify`,
   `-Pintegration-test verify`, documentation Prettier checks, and `git diff --check` before claiming completion.

**Tasks 4–7 verification amendment:** The user explicitly requested database-free alternatives rather than
running Docker/PostgreSQL now. Repository-order checks, transaction-proxy tests, and query/lock metadata
checks support implementation review; they do not establish actual database locking, isolation, or
committed persistence. Registration tests likewise establish application decisions, profile preservation,
and Spring rollback advice, not executed migrations, uniqueness races, or durable row rollback.
Keep Compose for later integration checks rather than blocking these tasks on startup.
The PostgreSQL evidence requirements above remain necessary before claiming database concurrency guarantees.
Completing authentication does not make the entire business API production-ready: each business use
case still needs ownership enforcement.

## Approval gate

- [x] The user approves the scope and approaches.
- [x] D1–D8 are approved or amended; the no-OTP/phone-linking risk is acknowledged.
- [ ] Approved business clarifications are reflected in authoritative documentation before their tasks.
- [x] The design and implementation plan have been reviewed and approved.
- [ ] Only then may production coding begin; do not commit documents or code without being asked.
