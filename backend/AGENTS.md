# Backend development

Read the root `AGENTS.md`, `backend/README.md`, and [ARCHITECTURE.md](ARCHITECTURE.md) as well as these instructions.

## Specification and scope

- Start with `docs/src/specification.md`, then the relevant use cases and workflows under `docs/src/business/` and the class model under `docs/src/models/`. Cite the BR/UC identifiers that govern a change.
- Use an agreed API contract when one exists. The frontend's mocks, local storage and pricing tests are examples, not the backend specification. Resolve contradictions with the specification before implementation; phone/password authentication does not imply OTP.
- Keep account/authentication routes and DTOs shared across `api` and `api-review`: `AuthenticationController` uses `AuthenticationOperations`, and `AccountController` uses `AccountOperations`. Select implementations by profile; do not duplicate controllers or branch on profiles inside endpoints. Preserve explicit operationIds and the 201 `LoginTokens` registration contract.
- `api-review` remains a permissive, localhost-only, DB-free Swagger contract surface. The separate localhost-only `api` profile enables phone/password login, JWT bearer access, rotating refresh tokens in JSON, logout revocation, current-account lookup and executable `ApiAccess` authorization. Never combine the profiles. Provisioning/password administration, ownership and business workflows remain unimplemented; do not deploy this as a completed API.
- Write Swagger summaries, descriptions and schema documentation in English, describing the API behavior without UC/BR/TS identifiers. Keep specification traceability in internal metadata; Vietnamese user data and application messages remain Vietnamese.
- Keep documentation aligned with implemented behavior. Observe `docs/AGENTS.md` when changing docs, and never commit generated SVG diagrams.
- Implement one complete use case at a time. The class diagram describes the domain; it is not a request to generate every entity, repository or CRUD endpoint.

## Open contract decisions

These are unresolved review questions, not additional business rules. Confirm them with the owner and align the specification/use cases before implementing an interpretation.

- **No-deposit cancellation timing:** BR10 says cancellation before deposit is free and immediate, while UC-HD-06 describes request, refund preview and requester confirmation. Clarify whether "immediate" means a single command or immediate processing after confirmation. Do not add staff approval: the documented confirmer is the customer or consultant.
- **Cancellation request lifetime:** The API saves `requestedAt` before confirmation and uses it for the refund tier. The docs do not define how long an unconfirmed request remains valid or how changes to payments, meal value or service status affect its calculation. Confirm expiry/recalculation behavior; do not let an old unconfirmed preview silently guarantee a refund tier indefinitely.
- **Pending-order withdrawal:** The state diagram allows `PENDING → CANCELLED`, including before a contract exists. The order-level cancellation contract now documents whole-order withdrawal without a contract or deposit. Partial withdrawal and its resulting order/meal states still need agreement; do not invent a separate withdrawal status or duplicate endpoint.
- **Target food cost timing:** BR06 and UC-DM-07 suggest adopting a closed month's actual food cost for the next month, but the current settings contract applies changes immediately. Confirm whether acceptance updates the current global target or schedules a future value, and how a reopened source period affects an unapplied suggestion. A suggestion is not automatic acceptance; undefined actual food cost must not become a zero target.
- **Cancelled equipment drafts:** UC-KHO-06 allows cancelling a draft, and the model permits at most one equipment issue per meal. The cancellation contract retains the record without stock movement. Confirm how a replacement draft is handled if the meal still needs equipment; do not silently create a second issue or reopen a terminal state.

## Java and Spring

- Use the Java version in the root POM and mise configuration, the Maven wrapper, and the Spring Boot BOM. Check actual dependency versions before using APIs.
- Use Context7 for current Spring Boot, Spring Security, JPA and Flyway documentation. Resolve the library first and prefer version-matched documentation. Confirm imports against the resolved jars when documentation targets another version; Boot 4 has modularized starters and test packages.
- Keep code under `mastercookvn.mastercookvn`. Group new code by business feature, introducing controller/service/repository/DTO boundaries where needed rather than empty architectural layers.
- Prefer constructor injection. Keep controllers responsible for HTTP mapping and request validation; put business rules and transaction boundaries in services/domain code.
- `ARCHITECTURE.md` maps the scaffold and its limits. Feature services currently fail explicitly; inject repositories and add transactions when implementing a real operation, not to manufacture unused wiring. `EntityRepository` deliberately exposes no delete operations.
- Separate methods with two blank lines for readability; `eclipse-formatter.xml` preserves this spacing.
- Separate fields with one blank line, keeping each field's annotations together; `eclipse-formatter.xml` enforces this spacing.
- Use request/response DTOs (records when appropriate), not JPA entities, at the HTTP boundary. Use Jakarta Bean Validation for request shape and explicit business checks for state transitions.
- Use a consistent Spring `ProblemDetail` error contract when introducing endpoints. Translate expected domain errors at the boundary, preserve useful diagnostics, and never swallow exceptions or expose internal stack traces to clients.
- `ApplicationException` messages are public; keep them safe and Vietnamese. Translate only recognized persistence conflicts; unknown integrity failures remain server errors. MVC advice does not handle filter-chain or background failures; `SecurityProblemHandler` handles security filter failures separately.
- When implementing use cases, introduce explicit, feature-owned exception types such as `OrderNotFoundException` or `InsufficientEquipmentException` for expected business failures. Do not represent all failures with generic exceptions or ad hoc message strings. Keep stable error codes and HTTP translation centralized; adapt the generic `ApplicationException` scaffold to support typed failures when needed, without adding HTTP annotations to domain/service exceptions.
- Enforce role unions and record ownership on the server. Do not trust client-submitted roles, prices, payment status or resource availability.
- Use the application `CurrentAccount` boundary for self-service actor IDs. Its security adapter accepts only authenticated `AccountPrincipal`; never substitute client body/query/header IDs. Current-account lookup reloads ACTIVE status and assigned roles in a read-only transaction and returns only `AccountView`, without minting tokens.
- Declare `ApiAccess` on every application controller operation (an empty role list explicitly means public). Keep controller methods public/proxyable; missing metadata denies access outside review. Use `ApiRoles` for manager inheritance, not duplicated lists. This gate does not implement `owner=true` or field restrictions: enforce those in the service before returning/changing records. `CurrentAccountJwtConverter` revalidates the token family, account status and database roles on every bearer request; never replace that with client/JWT role claims.
- Authentication is explicitly header/JSON-only: access JWT in `Authorization: Bearer`, refresh credential in JSON, no authentication cookies or servlet-session fallback. CSRF is disabled only under this transport contract; reassess it before introducing any automatically attached browser credentials. CORS is noncredentialed and limited to configured origins. Do not expose alternate unprotected controllers or static resources under `/api/v1/**`.
- `AccountLoginService` verifies UC-TK-02 credentials; `TokenLifecycleService` issues, rotates and revokes token families. Keep servlet handling out of services. Sign-in holds one transaction across credential verification and issuance, with `noRollbackFor=InvalidCredentialsException` preserving failed counters. Lock accounts before families, never the reverse; refresh/logout first project the account ID, then lock account/family and reread credential relationships. `revokeAll` requires a caller transaction holding the account write lock and locks families in ascending UUID order. Store refresh hashes only and retain consumed hashes until family expiry. Replay revocation must commit despite `InvalidRefreshTokenException`; do not wrap refresh/logout in an outer default-rollback transaction. Do not log tokens or provide a default JWT signing secret.
- Failed-login updates must commit even when `InvalidCredentialsException` is returned; serialize attempts with the account row lock. TS27 defaults to five attempts and requires manager unlocking, not a timer. Unlocking must reset the counter. Passwords use prefixed bcrypt hashes, never plaintext or `{noop}`; enforce the 72-byte UTF-8 limit in future password-writing operations too. Future password change/reset must revoke existing token families.
- Reuse `AccountIdentityPolicy` for canonical phones and new-password validation (at least 8 Unicode code points, at most 72 UTF-8 bytes, no trimming/normalization). Login keeps accepting shorter legacy passwords and translates `InvalidPhoneException` into generic `InvalidCredentialsException`; do not apply the new-password minimum during sign-in.
- Keep atomic changes within a transaction. For capacity reservations, payments and monthly closing, explicitly design database constraints, locking and idempotency; application-side prechecks alone do not prevent concurrent conflicts.
- Avoid Lombok `@Data` on JPA entities; do not generate equality, string output or traversal across lazy relationships accidentally.

## Domain and persistence

- Follow the specification for UUID identifiers, statuses, historical snapshots and multi-meal contracts. Use enums/constants for stable domain values.
- Use `BigDecimal` for exact money, unit prices, quantities and ratios, with explicit scale/rounding at the specified business boundary. Do not use binary floating point or round intermediate calculations arbitrarily. VND amounts and the nearest-500 meal-total rule are defined in the specification.
- Model instants/time-zone-aware timestamps explicitly. Use `Asia/Ho_Chi_Minh` when deriving business dates/months, `YearMonth` for monthly periods, and an injectable `Clock` for time-dependent rules.
- Add versioned Flyway SQL under `src/main/resources/db/migration/` when schema changes are needed. Do not rewrite applied migrations. Keep Hibernate in validation mode for integration tests and use migrations as schema authority.
- Put uniqueness, referential integrity and essential invariants in PostgreSQL as well as validating requests. Keep migrations compatible with existing records and document any required backfill.

## Verification

- Add focused JUnit tests for actual domain behavior, especially rounding, deadline boundaries, transitions and idempotency. Prefer test-first for nontrivial rules; avoid tests that merely repeat accessors or framework behavior.
- Name DB-free unit and MVC/security slice tests `*Test` or `*Tests`. Use the existing test starters, `@WebMvcTest`/MockMvc for HTTP boundaries and Spring Security test support for allowed/denied/ownership cases as endpoints are added.
- Name PostgreSQL/full-context tests `*IT`. For persistence tests activate `integration-test` and use the separate test database documented in the README; the DB-free contract context uses `api-review`. Use real PostgreSQL for migrations, constraints and locking; do not substitute H2 for these guarantees.
- When a use case needs concurrency guarantees, test competing transactions and retries against PostgreSQL. Keep test data isolated and repeatable; avoid relying on other tests' ordering or manual seed state.
- Run `just backend-format` and `just backend-check` for backend changes, plus `./mvnw -B -ntp -pl backend -am -Pintegration-test verify` for persistence changes. Do not report integration tests as covered by the DB-free check. Report commands run, results, and concrete blockers.
- For contract changes, also run `./mvnw -B -ntp -pl backend -am -Papi-review verify`; this checks the generated OpenAPI without PostgreSQL. For persistence tests use `-Pintegration-test verify` as documented in the README.
- Use the repository Prettier/lint/typecheck checks for affected JS/TS/configuration files before committing. Maven compilation is the Java type check; Spotless is the Java formatting gate.
- `just backend-lint` runs the focused production-source PMD rules in `pmd-ruleset.xml`; `just backend-check` and CI enforce them at `verify`. Keep checks strict: no blanket suppressions, legacy baseline or threshold increases to hide findings. PMD does not enforce builder use at call sites or inspect generated constructors; review those explicitly.

## Object Construction & Builder Pattern (Java / Spring)

- **Use Builders (`@Builder` / fluent builders)** when constructing DTOs, domain models, configs, or test fixtures with **4 or more fields**, **multiple optional parameters**, or **complex setup** where positional constructors hurt readability.
- **Use `@Builder(toBuilder = true)` (or explicit `withX` copy methods)** when creating modified copies of immutable objects/records instead of mutating state or manually copying fields.
- **Prefer standard constructors or static factory methods** (e.g., `UserDto.from(entity)`) for simple classes/records with **3 or fewer required fields** or straightforward 1-to-1 mappings.
- **Do not use `@Builder` on JPA `@Entity` classes** unless paired with proper no-args/all-args constructors and carefully managed defaults/relationships; prefer controlled factory methods or constructors to protect entity invariants.
- **Keep builder chains flat and readable:** Format each chained setter on its own line, and avoid embedding complex `if/else` branching inside builder chains—extract conditional logic into helper variables or methods beforehand.
