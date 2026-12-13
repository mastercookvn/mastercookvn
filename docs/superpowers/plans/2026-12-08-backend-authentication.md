# Backend Authentication Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Complete backend UC-TK-01–03 within the existing structure without changing the selected JWT/JSON transport.

**Architecture:** Feature-based layered monolith with shared controllers and contracts across `api`/`api-review`.
Real services execute transactions; review services return 501. Preserve existing security filters/method
gates, live-account checks, token-family storage, and safe error boundaries.

**Tech Stack:** Java 27, Spring Boot 4.1.2 as declared in the POM, Spring Security, Spring Data JPA,
PostgreSQL, Flyway, Maven wrapper; use existing dependencies.

**Spec:** `docs/superpowers/specs/2026-12-08-backend-authentication-design.md` (approved; Tasks 1–12 at the qualified database-free checkpoint, not full acceptance).

## Global Constraints

- **EXECUTION LIMITED TO TASK 12:** The user authorized the final handoff with database-free alternatives, keeping Compose for later. Do not start Docker, run migrations, bootstrap accounts, commit, or deploy without further permission.
- Backend only; no OTP/email/MFA/social login, forced-first-login reset, or automatic timed unlocking.
- BR02, UC-TK-01–03, TS27, and the domain model take precedence over this design/plan.
- D1–D8 and the no-OTP linking risk require approval before their tasks; do not silently substitute rejected decisions.
- New passwords follow D2: at least 8 Unicode code points, at most 72 UTF-8 bytes; never trim passwords.
- TS27 defaults to 5; currently effective settings override the default; unlocking resets the counter.
- Access JWT lifetime is 15 minutes; refresh families have a fixed 30-day lifetime; JSON/header transport, no cookie/session fallback.
- Preserve role unions and manager inheritance of internal roles, not implicit CUSTOMER; reload roles/status from the database on every bearer request.
- No HTTP/servlet types in application operations; never obtain the actor from body/query parameters.
- Forward-only migrations; do not modify V1–V3 or automatically backfill conflicting data.
- Typed feature errors, safe Vietnamese public messages, English identifiers/Swagger; never log credentials/hashes/PII.
- Follow builder/format/PMD rules in backend/AGENTS.md; do not raise thresholds or suppress checks to bypass them.
- Each task has appropriate red → green → integration evidence; mock tests do not establish database behavior.
- Commit only with user permission; use conventional commit scope `backend` or `docs`.

## Review Focus

1. Registration with a phone matching a Customer with history: preserve ownership/history and reveal no profile on conflict — Task 5.
2. Multibyte passwords at the 72-byte boundary: no truncation/normalization; legacy short passwords still work for login — Task 2.
3. Login/refresh waiting on password change or locking: no newly issued family may escape revocation — Tasks 4, 6, 8.
4. Two managers concurrently removing roles/locking each other: never bypass the manual last-active-manager guard — Tasks 7, 8.
5. IP spoofing, quota rollback, and exact cleanup expiry boundaries: no budget bypass or removal of still-valid replay evidence — Tasks 10, 11.

---

## Approval and execution gates

- [x] The user approves the design and D1–D8; record answers in the design, not only in chat.
- [ ] Update UC/BR for approved clarifications; do not turn technical token TTLs/rate windows into business TS parameters.
- [x] Native execution is authorized through Task 12; full acceptance still requires lint and deferred database evidence.
- [x] Check git status and preserve existing changes. Work directly in the main checkout, without new worktrees, as explicitly requested by the user.
- [ ] Run database evidence against a separate PostgreSQL test database, never the application database. Tasks 4–7 live-database execution is explicitly deferred; database-free implementation review may proceed.

## File structure and dependency map

All Java files are under `backend/src/main/java/mastercookvn/mastercookvn/`; tasks provide full paths.

| Responsibility                   | Main files                                                                                                                                                               | Depends on                |
| -------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ------------------------- |
| Shared route/operation contracts | accounts/AuthenticationController, AuthenticationOperations, DefaultAuthenticationOperations, ReviewAuthenticationOperations, AccountOperations, ReviewAccountOperations | Existing login/JWT        |
| Identity policy                  | accounts/AccountIdentityPolicy, expected exception types                                                                                                                 | D1/D2                     |
| Trusted current actor            | accounts/CurrentAccount, security/SecurityCurrentAccount                                                                                                                 | Existing AccountPrincipal |
| Token concurrency                | accounts/TokenLifecycleService, account/family repositories                                                                                                              | Actor/policy not required |
| Registration                     | accounts/AccountRegistrationService, AccountRoleAssignments, AccountSecurityAudit, V5                                                                                    | Tasks 1–4                 |
| Password change                  | accounts/AccountPasswordService                                                                                                                                          | Tasks 2–5                 |
| Administration                   | accounts/AccountService, AccountAdministrationGuard, V6                                                                                                                  | Tasks 2–6                 |
| Provision/recovery               | accounts/BootstrapAdminService, BootstrapAdminRunner                                                                                                                     | Administration guard      |
| Abuse protection                 | accounts/AuthRateLimitService, api/AuthenticationRateLimitFilter, V7                                                                                                     | D7, shared routes         |
| Cleanup                          | accounts/ExpiredAuthenticationCleanup                                                                                                                                    | Token/limiter stores      |

Do not create all exception classes in advance; add each when its first task needs it.
V5 contains roles/audit because V4 already exists. V6/V7 are tentative future migration numbers;
recheck numbering if main changes.

### Task 1: One shared authentication/account contract

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthenticationController.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthenticationOperations.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/DefaultAuthenticationOperations.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/ReviewAuthenticationOperations.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountOperations.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/ReviewAccountOperations.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountController.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountService.java`
- Delete after migration: `backend/src/main/java/mastercookvn/mastercookvn/accounts/LoginController.java`
- Delete after migration: `backend/src/main/java/mastercookvn/mastercookvn/accounts/ReviewLoginController.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/api/AccountContractParityTest.java`
- Update tests: `backend/src/test/java/mastercookvn/mastercookvn/api/LayerWiringTest.java`
- Update tests: `backend/src/test/java/mastercookvn/mastercookvn/api/ApiContractShapeTest.java`
- Update tests: `backend/src/test/java/mastercookvn/mastercookvn/security/LoginFlowTest.java`
- Update tests: `backend/src/test/java/mastercookvn/mastercookvn/security/ApiSecurityContextTest.java`
- Update integration contract: `backend/src/test/java/mastercookvn/mastercookvn/api/ApiReviewContractIT.java`

**Interfaces:**

- Produces AuthenticationOperations: `LoginTokens register(RegisterCustomer)`, `LoginTokens signIn(SignIn)`,
  `AccountView current()`, `void changePassword(ChangePassword)`, `LoginTokens refresh(RefreshCredentials)`,
  `void signOut(RefreshCredentials)`.
- Produces AccountOperations: the seven administration/query methods in the design, preserving current return types.
- The real facade uses existing AccountLoginService/TokenLifecycleService; unimplemented operations still return 501.
- Remove authentication methods from AccountService; real implementations use `@Profile("api")`, review implementations only `api-review`.

- [x] **Step 1 — Red:** Add parity tests for the same controller classes in both MVC contexts, the exact 13 route/verb pairs from the design, parameter/return DTOs, and ApiAccess metadata. Registration returns LoginTokens with status 201; every valid review operation returns 501. Pin operationIds: `registerCustomer`, `signIn`, `currentAccount`, `changePassword`, `refreshAccess`, `signOut`, `listAccounts`, `createInternalAccount`, `getAccount`, `updateAccount`, `setAccountLock`, `resetAccountPassword`, `listCustomers`.
- [x] **Step 2 — Verify red:** Run focused AccountContractParityTest; expect FAIL for missing shared controller/interfaces or registration still returning AccountView.
- [x] **Step 3 — Implement:** Move the six authentication routes to the shared controller; controllers must not inspect profiles. Use facade adapters and remove duplicate routes/old authentication stubs. Explicitly update the registration response in Swagger for both profiles; update existing fixture constructors.
- [x] **Step 4 — Green:** Run focused parity, LoginFlowTest, and ApiSecurityContextTest; `-Papi-review verify` must preserve database-free review without a JWT secret and reject combined profiles. Tests must not require every service to remain a stub after use cases are implemented.
- [x] **Step 5 — Checkpoint:** Review the diff; if commits are authorized: `refactor(backend): share authentication contracts across profiles`.

**Task 1 review checkpoint:** 161 unit/MVC tests and 11 review integration tests pass.
Independent review found no Critical/Important issues. Full verification still fails on the exact
27 pre-existing PMD findings; the user authorized proceeding with that baseline blocker reported
separately, without weakening rules. A complete independently pinned DTO/status matrix is deferred
minor test hardening; shared controller declarations establish cross-profile parity.
No commit was authorized. The user reviewed Task 1 and subsequently authorized Task 2.

### Task 2: Shared phone/password policy

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountIdentityPolicy.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/InvalidPhoneException.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/PasswordPolicyViolationException.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountLoginService.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountIdentityPolicyTest.java`
- Update: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountLoginServiceTest.java`

**Interfaces:** `String normalizePhone(String raw)`, `void validateNewPassword(String raw)` in AccountIdentityPolicy;
login translates InvalidPhoneException into generic InvalidCredentialsException without applying the new
minimum length to existing login passwords.

- [x] **Step 1 — Red:** Pin `normalizePhone("+84 (901) 234-567") == "0901234567"`, 0084/local variants, and malformed/null/empty inputs. Passwords with 7 code points fail, 8 pass; 72 ASCII bytes pass, 73 fail; `"ế".repeat(24)` passes at 72 bytes, 25 fails. Whitespace in passwords is not trimmed; hashing/matching uses the exact input.
- [x] **Step 2 — Verify red:** AccountIdentityPolicyTest fails because the policy is missing.
- [x] **Step 3 — Implement:** Extract the exact existing normalization algorithm; validate new passwords according to D2 with explicit errors; preserve login dummy checks and TS27 semantics.
- [x] **Step 4 — Green:** Run policy/login/password-encoder tests; a legacy 4-character password still authenticates with its matching hash; malformed phones do not reveal account existence.
- [x] **Step 5 — Checkpoint:** `feat(backend): centralize account identity validation` if commits are authorized.

**Task 2 review checkpoint:** 169 unit/MVC tests and 11 review integration tests pass.
Independent review found no blocking issues. Full verification still fails on the 27 existing PMD
findings; no rules were weakened or suppressed. Production-configured password-encoder regressions
also reside in `security/LoginPasswordTest.java`. Minor deferred documentation polish: the added
business-policy explanation is English rather than the Vietnamese prose requested by `docs/AGENTS.md`.
No commit was authorized. Task 3 has not started and requires user authorization.

### Task 3: Current account from trusted principal

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/CurrentAccount.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/security/SecurityCurrentAccount.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/DefaultAuthenticationOperations.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/security/CurrentAccountTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/CurrentAccountFlowTest.java`

**Interfaces:** CurrentAccount exposes `Optional<UUID> accountId()` and `UUID requireAccountId()`.
AuthenticationOperations.current() returns the current database AccountView without issuing tokens.

- [x] **Step 1 — Red:** Anonymous GET auth/session returns 401; token A with forged account B in body/query/header still returns A; response roles/status reflect current database values; AccountView contains no hash/failed counter/token.
- [x] **Step 2 — Verify red:** Focused CurrentAccountFlowTest fails with 501 or a missing resolver.
- [x] **Step 3 — Implement:** SecurityCurrentAccount accepts only an authenticated AccountPrincipal; incorrect/missing principals fail closed. The facade reads AccountRepository/AccountViews in a read-only transaction, requiring ACTIVE status and nonempty roles.
- [x] **Step 4 — Green:** Assert `assertThat(result.id()).isEqualTo(accountA)` on AccountView; actual HTTP JSON `$.id` equals A with response `Cache-Control: no-store`.
- [x] **Step 5 — Checkpoint:** `feat(backend): expose the current authenticated account` if commits are authorized.

**Task 3 review checkpoint:** 175 unit/MVC tests and 11 review integration tests pass.
Independent review found no blocking issues; the 27 existing PMD findings still block full verification,
with no new findings or suppressed checks. Repository behavior is mocked in the endpoint tests; they
do not establish real PostgreSQL behavior. Minor deferred test hardening: independently observe the
read-only transaction at repository calls, beyond the production annotation.
No commit was authorized. The user subsequently authorized Task 4.

### Task 4: One lock protocol for token issue, refresh and revocation

**Files:**

- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/RefreshSessionRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/RefreshTokenRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/TokenLifecycleService.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/DefaultAuthenticationOperations.java`
- Update: `backend/src/test/java/mastercookvn/mastercookvn/accounts/TokenLifecycleServiceTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationTransactionTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/TokenRepositoryContractTest.java`
- Add runtime support for later: `backend/compose.yaml`
- Deferred live-database evidence: competing PostgreSQL transactions in `TokenRevocationConcurrencyIT.java`

**Interfaces:**

- Add `Optional<Account> findForUpdate(UUID id)` for account-row locking.
- Add `void revokeAll(UUID accountId)` to TokenLifecycleService; the caller must hold the account lock within a transaction.
- Add projection `Optional<UUID> findAccountId(String hash)` to RefreshTokenRepository; add locked
  `List<RefreshSession> findAllForRevocation(UUID accountId)` to RefreshSessionRepository in ascending id order.
- Preserve public signatures `issue(UUID)`, `refresh(RefreshCredentials)`, and `revoke(RefreshCredentials)`.

- [x] **Step 1 — Red:** Per the user's verification amendment, add database-free tests for account-before-family repository calls, rereading credential bindings, revoking every family, and actual Spring transaction advice across sign-in/refresh.
- [x] **Step 2 — Verify red:** Observe missing lock calls, stale-binding acceptance, separate sign-in transactions, and missing mandatory transaction enforcement fail before implementation. Database connectivity is not used as red evidence.
- [x] **Step 3 — Implement:** Apply account → family lock order and reread token relationships after locking; rename private `rotate` to `issueTokenPair`. Make the sign-in facade transactional across verification and issuance, preserving `noRollbackFor=InvalidCredentialsException`; refresh/logout facades must not introduce an outer transaction that rolls back replay revocation.
- [x] **Step 4 — Green:** Per the user's amendment, run repository-order/binding tests, actual Spring transaction-advice tests with an instrumented transaction manager, repository metadata tests, and login/refresh/replay regressions. Infrastructure failures remain safe 500 errors, not token-invalid 401 responses. Real PostgreSQL concurrency and durable transaction effects remain deferred.
- [x] **Step 5 — Checkpoint:** `fix(backend): serialize token issuance with account revocation` if commits are authorized.

**Task 4 review checkpoint:** 193 unit/MVC tests and 11 review integration tests pass.
Independent review found no blocking issues. Full verification remains blocked by the same 27 existing
PMD findings, without rule changes or suppressions. Database-free evidence establishes repository-call
order, relationship checks, and transaction-advice decisions, not actual PostgreSQL blocking,
deadlock freedom, or durable commits/rollbacks. Compose remains available for later use.
Minor deferred test hardening: verify successful `revokeAll` participation in an existing caller
transaction without beginning another transaction. No commit was authorized; stop before Task 5.

### Task 5: Atomic customer registration and automatic sign-in

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountRegistrationService.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountRoleAssignments.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountSecurityAudit.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountPhoneConflictException.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/CustomerProfileConflictException.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AlreadyAuthenticatedException.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountRepository.java`, `CustomerRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/DefaultAuthenticationOperations.java`
- Create: `backend/src/main/resources/db/migration/V5__account_roles_and_security_events.sql`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountSecurityEvent.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountLoginService.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountRegistrationTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountSecurityAuditTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/RegistrationPersistenceContractTest.java`
- Extend: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationTransactionTest.java`
- Extend: `backend/src/test/java/mastercookvn/mastercookvn/security/LoginFlowTest.java`
- Deferred live-database acceptance: `AccountRegistrationIT` uniqueness, migration and durable-rollback scenarios.

**Interfaces:**

- `UUID AccountRegistrationService.register(RegisterCustomer request)`.
- `static void AccountRoleAssignments.assignCustomer(Account account, AccountRepository accounts)`;
  unused `codes`/internal-role replacement helpers are deferred until their administration tasks.
- `void AccountSecurityAudit.record(UUID actorId, UUID subjectId, Action action)`; actorId is null only for defined operator/system paths.
- The facade's registration transaction returns `tokens.issue(registration.register(request))`; reject already-authenticated callers through CurrentAccount.

- [x] **Step 1 — Red:** Unit/MVC: duplicate account phone returns 409, D1 mismatch reveals no existing name/id, public payloads cannot assign manager. Spring-proxy tests pin shared registration/issuance transaction participation and signing/audit rollback decisions; profile identity/history and exact CUSTOMER roles remain intact. Real database races/durable rollback are deferred by the user.
- [x] **Step 2 — Verify red:** Registration tests failed for missing use-case classes, HTTP registration still returning 501, and missing facade transaction participation—not database connectivity.
- [x] **Step 3 — Implement:** V5 seeds all 6 fixed role codes if missing without overwriting existing roles and creates the security-event table. Translate only known account/customer phone/link constraints into typed errors. Use a conflict-safe Customer insert followed by read/lock; do not continue a failed transaction after a constraint exception.
- [x] **Step 4 — Implement:** Add registration service, role assignments, audit, and atomic facade issuance. CUSTOMER requires a Customer link; preserve existing Customers. Anonymous success returns 201 LoginTokens/no-store; already authenticated returns 409.
- [x] **Step 5 — Green:** Assert the returned account retains the existing Customer ID and exactly CUSTOMER roles; preserve exact password input to the encoder. Unit/MVC/proxy/metadata tests cover safe errors, conflict-safe insert declarations, audit content, and transaction decisions. They do not establish actual row counts, concurrent uniqueness, migration compatibility, or persisted orphan prevention.
- [x] **Step 6 — Checkpoint:** `feat(backend): register customers with atomic profile linkage` if commits are authorized.

**Task 5 review checkpoint:** 209 unit/MVC tests and 11 review integration tests pass.
Full verification remains blocked by the 27 existing PMD findings, without suppression or weaker rules.
Independent review found no blocking issues. Its Unicode-whitespace finding was treated as D1 correctness:
a regression failed before the fix and passed afterward. Returned Customer ID/CUSTOMER-role assertions
and documentation were also completed. Existing current-account checks moved unchanged into
`AccountLoginService.current` to keep the facade at four focused dependencies.
Real migration execution, uniqueness races, durable rollback and orphan-row prevention remain unverified
under the user's database-free amendment. No commits, Docker startup or Task 6 work were authorized.

### Task 6: Password change revokes every login family

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountPasswordService.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/CurrentPasswordMismatchException.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/DefaultAuthenticationOperations.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountPasswordTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountPasswordFlowTest.java`
- Extend: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationTransactionTest.java`
- Deferred live-database evidence: AccountPasswordIT and TokenRevocationConcurrencyIT under the user's database-free amendment.

**Interfaces:** `void AccountPasswordService.change(UUID actorId, ChangePassword input)`;
Password changes do not automatically mint tokens. The planned unused reset helper is not added:
manager reset is already implemented separately in the current checkout and is outside Task 6.

- [x] **Step 1 — Red:** Wrong current password → 400 CURRENT_PASSWORD_MISMATCH without changing hash/counter/families; correct password → new hash, counter=0, every family revoked, old access/refresh returns 401. Verify old/new Unicode limits; no password appears in audit/log/response.
- [x] **Step 2 — Verify red:** Focused password tests fail because the operation returns 501 or lacks revocation.
- [x] **Step 3 — Implement:** Lock the account, recheck ACTIVE status/actor identity, verify the current password, validate/write the new hash, revokeAll, and audit within one transaction. The facade takes its actor from CurrentAccount, not the DTO.
- [x] **Step 4 — Green:** HTTP 204; both simulated devices' old access tokens and the old refresh credential fail, while fresh login requires the exact new password. Incorrect current passwords do not increment TS27. Spring-proxy tests verify one transaction and rollback advice. Real-database paused login/refresh races, blocking, and durable rollback remain deferred rather than inferred from mocks.
- [x] **Step 5 — Checkpoint:** `feat(backend): change passwords and revoke account tokens` if commits are authorized.

**Task 6 review checkpoint:** 243 unit/MVC tests and 11 review integration tests pass.
Independent review found no blocking issues within the database-free scope. Full verification fails
on 35 PMD findings: the fresh baseline has 34, and the fifth explicit facade constructor dependency
adds one ExcessiveParameterList finding. This minor finding remains deferred; no rule was weakened
or suppressed. Existing manager administration/reset/bootstrap code was preserved rather than adding
an unused reset helper. No commits or Task 7 work were performed.

### Task 7: Manager account creation, updates and account/profile queries

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountAdministrationGuard.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountService.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountDtos.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountRepository.java`, `CustomerRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/staffing/StaffRepository.java`
- Create: `backend/src/main/resources/db/migration/V7__account_administration_guard.sql` (V6 already belongs to equipment)
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/BranchManagerBootstrap.java` to share the guard protocol.
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountAdministrationDeniedException.java`.
- Reuse existing typed account/role/last-manager/Customer-phone/Staff errors rather than duplicate them.
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountAdministrationTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountAdministrationGuardTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountAdministrationContractTest.java`
- Update: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountServiceTest.java`, `BranchManagerBootstrapTest.java`
- Deferred: `AccountAdministrationIT.java` against PostgreSQL; no live database is required for this checkpoint.
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountQueryTest.java`

**Interfaces:** Implement AccountOperations.accounts/createAccount/account/updateAccount/customers.
`void AccountAdministrationGuard.lock()` locks the singleton row;
`void lockManagerAccountsAndTargets(Set<UUID> accountIds)` locks the union of all manager account IDs
and actor/target in ascending UUID order;
`void requireManager(UUID actorId)` rechecks database roles/status after acquiring all account locks.
Reuse existing `deleteInternalRoles` and `assignInternal` operations without removing CUSTOMER.
PageQuery defaults are 0/20, maximum 100.

- [x] **Step 1 — Red:** Non-managers receive 403. Create ACTIVE accounts with hashed passwords, internal roles, and optional unique Staff links; duplicate canonical phones return 409; no public role assignment. Updating Customer-linked accounts preserves CUSTOMER/Customer ID; an empty internal set is valid only if CUSTOMER remains; reject CUSTOMER input. Last-active-manager removal returns 409 under D3; linked-Customer phone changes return 409 under D4.
- [x] **Step 2 — Verify red:** Observe failures for missing actor reauthorization and rejection of roleless non-Customer updates in the existing implementation. Query tests pin q/role/locked, allowlisted displayName/phone sorting, id tie-breaker, page 0/20/100, and invalid-sort 400.
- [x] **Step 3 — Implement:** V7 guard row; lock guard → all manager accounts + actor/target in canonical UUID order → refresh all locked accounts → relevant profile locks. Only after all account locks are held, reread actor roles/status and count ACTIVE managers; never reuse stale entities/projections. Apply assignments/audit in the existing transaction. TS27 does not require the guard but uses the same account-row lock. Do not change Customer phones or automatically create Staff.
- [x] **Step 4 — Implement:** Bounded DTO queries, no unbounded fetches or duplicate multi-role accounts; `/customers` exact canonical-phone filter, q on name/phone, name/phone sorting, and manager inheritance; never expose account passwords/counters.
- [x] **Step 5 — Green:** Database-free tests verify guard/account-lock/refresh ordering, simulated actor permission loss and TS27 status changes, CUSTOMER preservation, Staff conflicts, and bounded query/DTO aggregation. These do not prove actual SQL duplicate elimination, blocking, committed concurrent demotions, or database counts/ties; those remain deferred PostgreSQL evidence.
- [x] **Step 6 — Checkpoint:** `feat(backend): manage internal accounts and role assignments` if commits are authorized.

**Task 7 review checkpoint:** 255 unit/MVC tests and 11 review tests pass. Independent review found
no blocking issues. Full verification reports 36 PMD findings: 35 baseline findings and one new
AccountService complexity finding; no rules were weakened. Deferred minor: explicitly pin guard
participation/order in the existing lock/reset/bootstrap regression tests, whose guard collaborators
are mocked. Current production participation was reviewed. V7 migration execution, real SQL counts,
duplicate elimination, blocking, and committed concurrency remain unverified. No commit was authorized;
The user subsequently authorized Task 8.

### Task 8: Manager lock, unlock and password reset

**Files:**

- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountService.java`
- Update: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountServiceTest.java`
- Deferred live-database acceptance: `AccountAdministrationIT` and `TokenRevocationConcurrencyIT`.

**Interfaces:** Implement `AccountView lock(UUID, AccountLock)` and `void reset(UUID, ResetPassword)`
from AccountOperations. Reuse the existing manager reset implementation rather than adding an unused
Task 6 helper. Reset clears failed attempts without unlocking; manager authorization remains required.

**Task 8 verification amendment:** Use `AccountServiceTest` for reset counters/status, denied-manager
protection and ordered guard/account/revocation/audit calls. Existing lock/unlock, last-manager,
TS27, token lifecycle and transaction-advice tests remain regression coverage. Live PostgreSQL
concurrency and durable rollback remain deferred; database-free tests do not establish those guarantees.

- [x] **Step 1 — Red:** Add reset-counter assertions for ACTIVE and LOCKED accounts; preserve existing lock/unlock, last-manager protection, revocation, and audit coverage.
- [x] **Step 2 — Verify red:** Focused AccountServiceTest fails twice because reset leaves failed attempts at 4 or 5 instead of 0.
- [x] **Step 3 — Implement:** Clear the reset target's failed-attempt counter without changing its status. Reuse existing transaction, guard, actor recheck, revocation, and audit behavior. No timer or password notifications.
- [x] **Step 4 — Green:** Verify reset status/counter, denied-manager rejection before mutations, and ordered guard/account/revocation/audit calls. Existing token and transaction-advice regressions pass; actual database deadlock avoidance and durable rollback remain deferred.
- [x] **Step 5 — Checkpoint:** Review the diff without committing; commits still require permission.

**Task 8 review checkpoint:** 257 unit/MVC tests and 11 review integration tests pass.
Full verification remains blocked by the same 36 existing PMD findings; rules were not weakened.
Independent review found no blocking issues. Minor deferred test hardening: explicitly pin unlock's
full guard/account/save/audit order, complementing its existing state and audit assertions.
Live-database concurrency and durability remain unverified. Task 9 has not started; no commit was authorized.

### Task 9: Controlled first-manager provisioning and operator recovery

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/BootstrapAdminService.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/BootstrapAdminRunner.java`
- Create: `backend/src/main/resources/application-bootstrap-admin.properties`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/BootstrapAdminEnvironment.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/BootstrapPasswordFile.java`
- Create: `backend/src/main/resources/META-INF/spring.factories`
- Create: `backend/src/main/resources/db/migration/V8__remember_manager_assignment.sql`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/security/LoginConfiguration.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/security/ApiSecurityConfiguration.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/BootstrapAdminServiceTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/BootstrapAdminRunnerTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/BootstrapAdminEnvironmentTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/BootstrapAdminContextTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/BootstrapAdminPersistenceContractTest.java`
- Remove obsolete API-startup bootstrap classes/tests and password property mappings; retain unrelated admin integration fixtures.
- Update: `backend/README.md`

**Interfaces:** Nested immutable inputs `ProvisionManager(displayName, phone, password)` and
`RecoverManager(accountId, password)`; `UUID BootstrapAdminService.provision(ProvisionManager)`,
`void recover(RecoverManager)`; use the administration guard and identity/password helpers.

- [x] **Step 1 — Red:** No manager → provision one ACTIVE BRANCH_MANAGER. Existing-phone conflicts never trigger automatic takeover; an existing manager prevents a second provision. Recovery is allowed only when the ACTIVE manager count is 0 and the target already has the manager role; it cannot grant manager to an arbitrary existing account.
- [x] **Step 2 — Verify red:** Service/runner tests fail on missing behavior; the non-web context initially fails because its password encoder is unavailable.
- [x] **Step 3 — Implement:** Non-web opt-in profile; reject combination with api/api-review before mutations. Read the password from an explicit operator secret file, never argv/default credentials. Make PasswordEncoder/Clock available without requiring a JWT secret; inactive web-security beans must not initialize HttpSecurity in non-web mode.
- [x] **Step 4 — Green:** Database-free tests cover provisioning/history eligibility, recovery counters/password/family/audit calls, redacted inputs, secret-file checks, and non-web/no-JWT wiring. Real concurrent provisioning, trigger execution, and durable rollback remain deferred; mocks do not establish these guarantees.
- [x] **Step 5 — Document/checkpoint:** README covers operator prerequisites, secret-file permissions/deletion, preflight data auditing, and recovery conditions; `feat(backend): provision and recover the initial manager safely` if commits are authorized.

**Task 9 review checkpoint:** 267 unit/context tests and 11 review integration tests pass.
Independent review found no blocking issues. Required verification fails on 39 PMD findings:
36 existing findings plus three new findings for the operator service's six-argument constructor,
its provisioning complexity, and secret-file validation complexity. No rule was weakened or suppressed.
Additional rejection-case tests are deferred minor hardening. Secret files require an operator-owned,
private parent directory; file checks do not defend against an attacker replacing directory entries.
V8 and actual PostgreSQL concurrency/durability remain unverified. No operator command was run against
application data. The user subsequently authorized its separate commit, `a10dc11`, and continuation
with Task 10 only.

### Task 10: Shared abuse budgets before expensive authentication work

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthRateLimitService.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthRateBuckets.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthRateLimitPolicy.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthRateLimitConfiguration.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthenticationRateLimitedException.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/api/AuthenticationRateLimitFilter.java`
- Create: `backend/src/main/resources/db/migration/V9__authentication_rate_buckets.sql` (recheck numbering before execution)
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/security/ApiSecurityConfiguration.java`
- Modify: `backend/src/main/resources/application-api.properties`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthRateLimitTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthRateLimitTransactionTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/security/AuthenticationRateLimitFlowTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/security/LoginFlowTest.java`
- Deferred: live PostgreSQL `AuthRateLimitIT`; database atomicity and durability remain unverified.

**Interfaces:** `void AuthRateLimitService.consume(Operation operation, String peerAddress, String canonicalPhone)`;
Operation is a fixed LOGIN/REGISTER/REFRESH/LOGOUT enum. Phone is nullable when shape/normalization is
invalid or the operation does not use it. The filter first calls `consume` with no phone, before
reading the body, then `consumeLoginPhone(String canonicalPhone)` in a separate transaction.
Typed failures expose remaining-window seconds, never raw keys; the filter writes safe 429 + Retry-After.

- [x] **Step 1 — Red:** With a fixed Clock, login IP request 31 and phone request 11 return 429; registration request 6 and refresh/logout request 61 return 429; quota resets at the 60-second boundary. Tests observed missing enforcement and secret redaction. Shared mocked storage tests exercise service-instance coordination, not database concurrency.
- [x] **Step 2 — Verify red:** Limiter unit/filter tests failed before enforcement; full MVC regression tests exposed encoded-path and conflicting-charset bypasses before their fixes.
- [x] **Step 3 — Implement:** V9 unique keyed-HMAC bucket/window and capped database upsert in independent transactions, IP before phone. Expected 429 counts commit and later authentication failures do not roll back quota. Require independent `AUTH_RATE_LIMIT_SECRET`. Actual PostgreSQL atomicity is deferred; instrumented Spring proxies verify transaction participation and commit/rollback advice.
- [x] **Step 4 — Implement:** Protect the real profile's four credential operations and decoded aliases before bearer work; cap/replay 16 KiB bodies, require compatible UTF-8 JSON, consume IP quota for malformed/oversized input, skip invalid phone allocation, ignore forwarded headers, and return safe no-store 429/413/415/500 responses independently of MVC advice.
- [x] **Step 5 — Green:** Full checks ran: 282 unit/context tests and 11 review integration tests pass. Tests verify no credential work after 429, peer address use, bounded replay, encoded-route/charset defenses, HMAC key inputs and no phone allocation after IP exhaustion. These do not inspect actual database rows or establish concurrent database behavior.
- [x] **Step 6 — Checkpoint:** Stop for review without committing Task 10.

**Task 10 review checkpoint:** Independent review found encoded-route and incompatible-charset
bypasses; both were reproduced and fixed with RED-to-GREEN MVC tests. Full verification remains
blocked by 42 PMD findings: 39 existing and three new findings (filter cognitive/cyclomatic
complexity and the security-chain method's five parameters). No rules or failures were hidden.
These readability findings remain deferred. Database concurrency/durability and V9 execution
remain unverified, as requested. Task 11 has not started.

### Task 11: Expired credential cleanup without losing replay detection

**Files:**

- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/ExpiredAuthenticationCleanup.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupJob.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupConfiguration.java`
- Create: `backend/src/main/resources/db/migration/V10__index_expired_refresh_families.sql`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/RefreshSessionRepository.java`, `RefreshTokenRepository.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AuthRateBuckets.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupJobTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupContractTest.java`
- Test: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AuthenticationCleanupTransactionTest.java`
- Deferred: PostgreSQL `AuthenticationCleanupIT` and actual cleanup/refresh races, per the user's database-free verification amendment.
- Update: `backend/ARCHITECTURE.md`

**Interfaces:** `int ExpiredAuthenticationCleanup.deleteExpiredBatch(OffsetDateTime now, int batchSize)` and
`int deleteExpiredRateBuckets(OffsetDateTime olderThan)`; an hourly real-profile trigger processes batches
of 500 with ten batches maximum per category per run. Rate cutoffs retain 24 hours after the
configured window end. A batch skipped because its candidates are locked can defer later rows
until another scheduled run; stable UUID family locking takes precedence over parallel throughput.

- [x] **Step 1 — Red:** Boundary-filtering, children-before-parent, invalid batch size and bounded-job tests were written before implementation. Unexpired revoked families must remain untouched.
- [x] **Step 2 — Verify red:** Tests observed three assertion failures and three unimplemented-operation errors before the cleanup implementation.
- [x] **Step 3 — Implement:** Bounded expiry-indexed candidates, UUID-ordered family locks, children-before-parent batch transactions, API-only hourly scheduling, counts/error logs and no audit deletion.
- [x] **Step 4 — Green:** 292 unit/context and 11 review integration tests pass. Metadata/call-order tests and an instrumented Spring transaction manager establish declarations, orchestration and rollback advice, not actual database rollback, SQL execution or concurrent-worker behavior.
- [x] **Step 5 — Checkpoint:** Stop for review without committing Task 11.

**Task 11 review checkpoint:** Independent review approves the database-free scope with no
Critical/Important findings. The minor concurrent-worker throughput tradeoff is documented:
locked candidates can defer later rows to another run. Required verification still fails on
42 existing PMD findings; no cleanup-source findings or suppressions were introduced.
Actual PostgreSQL cleanup/refresh races, migration execution and durable rollback remain deferred.
The user subsequently authorized Task 12.

### Task 12: Documentation alignment and final acceptance

**Files:**

- Modify: `backend/AGENTS.md`, `backend/ARCHITECTURE.md`, `backend/README.md`
- Create: `backend/AUTHENTICATION.md`
- Existing approved use-case clarifications: `docs/src/business/accounts-and-catalog/use-case.md`
- Modify only approved clarification: `docs/src/specification.md`, `docs/src/models/domain-model.md`
- Reviewed unchanged: `backend/src/test/java/mastercookvn/mastercookvn/persistence/RepositoryWiringIT.java` (no new repository beans)
- Update: `backend/src/test/java/mastercookvn/mastercookvn/api/ApiReviewContractIT.java`
- New acceptance: `backend/src/test/java/mastercookvn/mastercookvn/accounts/AccountLifecycleIT.java`
- Fix approved lockout invariant: `backend/src/main/java/mastercookvn/mastercookvn/accounts/AccountLoginService.java`
- Regression: `AuthenticationTransactionTest`, `AccountLoginServiceTest`, `LoginPasswordTest`

**Interfaces:** Add no routes or business rules in the final task; document exactly the approved and
tested behavior.

- [x] **Step 1 — Prepare acceptance tests:** Added the full lifecycle scenario and automatic-lock/unlock regression in `AccountLifecycleIT`; both compile but remain unexecuted under the user's database-free amendment. Customer identity/address/notes and Staff links are asserted, not historical Order/Contract fixtures. Review schema and worker-isolation tests run without a database.
- [x] **Step 2 — Update docs:** Added the endpoint/error/configuration/migration/preflight/rollout/rollback/evidence handoff in `backend/AUTHENTICATION.md` and aligned approved BR02/domain clarifications. No mixed-version rollout, automatic schema downgrade, or production-readiness claim.
- [ ] **Step 3 — Run required gates:** `just backend-format`, `just backend-check`, `./mvnw -B -ntp -pl backend -am -Papi-review verify`, `./mvnw -B -ntp -pl backend -am -Pintegration-test verify`; all must PASS. Database failures are blockers, not skips.

  **Current result:** Formatting passes; 293 unit/context tests and 12 review tests pass.
  Required backend-check and api-review verify fail on 43 PMD findings (42 prior plus the explicit
  fifth login-service dependency). No lint configuration was weakened. The user deferred live
  PostgreSQL, so integration acceptance was not run and this gate remains unmet.

- [x] **Step 4 — Docs/diff:** Prettier and `git diff --check` pass; no generated SVG changes or production default credentials were introduced. Fixed signing keys remain explicit test-only fixtures.
- [x] **Step 5 — Record qualified evidence:** Handoff separates observed database-free behavior from deferred SQL/race/durability acceptance. No commit or deployment is authorized.

**Final review:** The reviewer found that automatic TS27 locking failed to revoke existing families,
allowing credentials to revive after unlocking. A transaction-proxy regression observed RED, then
GREEN after adding revocation inside the existing failed-login transaction. The new live-database
scenario pins the same invariant but is not claimed to pass.

**Qualified checkpoint only:** Implementation and handoff are ready for user review; full acceptance
is blocked by the unmet gate above. The fifth constructor parameter is an additional disclosed PMD
finding, not an accepted lint pass. Disposable integration databases can retain rate-counter rows and
sticky manager history; do not reset shared history merely to clean test fixtures.

## Runnable test commands

Focused unit/MVC tests (replace TestName with the task's class):

```sh
./mvnw -B -ntp -pl backend -am -Dtest=TestName -Dsurefire.failIfNoSpecifiedTests=false test
```

Focused PostgreSQL integration tests (replace IntegrationTestName with the task's class):

```sh
./mvnw -B -ntp -pl backend -am -Pintegration-test -Dit.test=IntegrationTestName verify
```

Integration commands must use only `mastercookvn_test` or a separate test instance configured through
TEST_DATABASE_*; never run against the application database.
Format source changes before verification. Before using new APIs, consult Context7 for the correct
dependency version and inspect the relevant jars.

## Evidence ownership and budget

| Claim                                 | Owner task/test                                          | Minimum decisive evidence                                                               |
| ------------------------------------- | -------------------------------------------------------- | --------------------------------------------------------------------------------------- |
| Contract does not drift               | Task 1 / AccountContractParityTest + ApiReviewContractIT | Shared declarations + both profile mapping/metadata snapshots + generated review schema |
| Phone/password policy                 | Task 2 / AccountIdentityPolicyTest                       | Boundary and legacy-login tests                                                         |
| Client cannot forge the current actor | Task 3 / CurrentAccountFlowTest                          | Verified bearer identity vs forged IDs                                                  |
| Token/account race safety             | Tasks 4, 6, 8 / TokenRevocationConcurrencyIT             | Competing committed transactions on PostgreSQL                                          |
| Atomic registration/linking           | Task 5 / AccountRegistrationIT                           | Existing-profile history, rollback, and unique-phone races                              |
| Role/admin invariants                 | Tasks 7, 8 / AccountAdministrationIT                     | Manager race + actor-permission recheck + live JWT roles                                |
| Operator-only recovery                | Task 9 / BootstrapAdminIT                                | No HTTP port, eligibility/race tests                                                    |
| Shared/durable abuse budget           | Task 10 / AuthRateLimitIT + flow test                    | Concurrent database budgets + filter prevents expensive service calls                   |
| Safe cleanup                          | Task 11 / AuthenticationCleanupIT                        | Clock boundary + concurrent refresh                                                     |
| Lifecycle acceptance                  | Task 12 / AccountLifecycleIT                             | One committed real database/JWT scenario, not duplicated unit assertions                |

Do not rerun cryptographic tests for every query-only edit; run them when token/security code changes or
at required final gates. Do not repeat the entire suite for every red step; use focused tests, with full
gates at contract/persistence-changing checkpoints and final acceptance.
Do not commit/merge/deploy with unmet gates. After user approval, select the execution method before coding.

## Planning self-review

- [x] Coverage: UC-TK-01 → Task 5; UC-TK-02 → Tasks 1–6; UC-TK-03 → Tasks 7–9; safeguards → Tasks 10–12.
- [x] Each Review Focus entry has an owning task/test.
- [x] Real/review profiles share route declarations rather than relying on manual synchronization.
- [x] `owner=true` is not treated as record authorization or implicit expansion of business-ownership scope.
- [x] Database evidence is separate from mocked/database-free checks; unavailable databases cannot establish concurrency guarantees.
- [x] Builder review: added maintenance-window rollout, prohibited mixed-version lock protocols, required locking all counted manager accounts before the last-manager decision, and added TS27 interleaving tests.
- [x] D1–D8 and the design/plan are approved; Tasks 1–12 reached the qualified database-free checkpoint. Full acceptance, commits and deployment require the outstanding evidence and further user authorization.
