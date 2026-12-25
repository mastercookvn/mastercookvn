---
order: 41
---

# Architecture

## Decision and current state

Use a **feature-based layered monolith**, not strict Clean Architecture. This fits the existing
Spring MVC contracts and JPA models without duplicating every entity into a second domain model,
creating an interface for each service, or adding empty adapter packages.

```text
HTTP request
  -> security filter chain: CORS, JWT validation + live account/family checks, safe errors
  -> controller authorization: ApiAccess role policy (except api-review)
  -> feature controller: HTTP binding and request-shape validation
  -> feature service: implemented catering workflows and scoped read models

Persistence boundary:
feature service -> feature repository -> existing JPA entities -> PostgreSQL

Exceptions -> ApiExceptionHandler -> RFC 9457 ProblemDetail
```

- Feature controllers use constructor-injected services with explicit, typed methods, not generic
  CRUD dispatchers.
- Shared controllers/DTOs across `api` and `api-review`: `AuthenticationOperations`,
  `AccountOperations`, `CatalogOperations`, `BookingOperations`, `ContractOperations`,
  `PaymentOperations`, `ReportingOperations`, `StaffingOperations`, `EquipmentOperations`,
  `InventoryOperations`, `SettingsOperations`, `AttachmentOperations`. The `api` profile selects
  real implementations; `api-review` selects explicit 501 review implementations. Controllers never
  branch on the active profile.
- Repository injection into services is deliberately deferred until an operation actually uses it:
  unused dependencies or fake review repositories would conceal the absence of persistence behavior.
- Feature facades delegate to focused collaborators, split by responsibility (commands/queries,
  validation, records, queries-with-predicates). Existing facade transaction boundaries and lock
  orders remain authoritative. Controllers must never call repositories or another controller;
  services may collaborate across features for a documented workflow, but avoid mutually dependent
  pairs — put the coordinating transaction in one application operation and share focused domain
  collaborators. No HTTP calls between features of this monolith.
- Per-feature behavior and guarantees are documented on [Implemented workflows](./workflows).

## Package responsibilities

All packages are below `mastercookvn.mastercookvn`. Keep a feature's controller, DTOs, service,
repositories and entities together. Split a feature internally only when implemented behavior warrants it.

| Package / service                   | Responsibility and source contract                                                                                    | Persistence entry points                                                  |
| ----------------------------------- | --------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| `accounts` / `AccountService`       | Phone/password access, token lifecycle, customer linkage and internal accounts; UC-TK-01–03, BR02                     | Account, Customer, RefreshSession, RefreshToken                           |
| `catalog` / `CatalogService`        | Categories, dishes, menu sets, ingredients, recipes and additional services; UC-DM-01–05, BR03–06                     | DishCategory, Dish, MenuSet, Ingredient, Service                          |
| `settings` / `SettingsService`      | Effective public booking policy and manager settings; UC-DM-07, TS01–29                                               | BusinessSettings                                                          |
| `booking` / `BookingService`        | Estimates, online/on-behalf orders, surveys, resource plans and whole-order acceptance; UC-DT-01–06, BR01–04, BR07    | Order, Meal                                                               |
| `contracts` / `ContractService`     | Contract issue/confirmation, addenda, cancellation and settlement orchestration; UC-HD-01–02, UC-HD-05–08, BR07–11    | Contract, Addendum                                                        |
| `payments` / `PaymentService`       | Online payment requests, verified notifications, manual receipts, refunds and allocations; UC-HD-03–04, BR08, BR10–11 | PaymentTransaction                                                        |
| `staffing` / `StaffingService`      | Staff, meal assignments and service progress; UC-NS-01–02, UC-VH-01, BR12                                             | Staff, StaffAssignment                                                    |
| `inventory` / `InventoryService`    | Ingredient receipts, monthly counts/closing/reopening, price proposals; UC-KHO-01–04, BR05–06                         | IngredientPurchase, InventoryPeriod, PriceProposalBatch                   |
| `equipment` / `EquipmentService`    | Equipment catalog/stock, purchases, drafts, issue/counting and damage handling; UC-KHO-05–08, BR13                    | EquipmentType, EquipmentPurchase, EquipmentIssue, EquipmentDamageHandling |
| `reporting` / `ReportingService`    | Read-only dashboards/reports and eligible meal reviews; UC-BC-01–03, UC-CS-01, BR14                                   | Review; permission-scoped aggregate projections                           |
| `attachments` / `AttachmentService` | Durable upload intents, purpose/actor validation, completed metadata and local S3-compatible storage                  | Attachment, internal upload intents                                       |
| `application`                       | Transport-neutral expected failures and explicit unimplemented-operation failures                                     | None                                                                      |
| `api`                               | HTTP error translation, shared contract types, review OpenAPI/access metadata and CORS                                | None                                                                      |
| `security`                          | Executable role policy, JWT signing/validation, live-account conversion and safe filter errors                        | None                                                                      |
| `persistence`                       | Existing base entity, persisted enums/converters, selective repository base                                           | None                                                                      |

Feature DTOs are application input/output contracts reused by MVC; they still carry validation and
OpenAPI annotations — this is intentionally not a framework-free domain core. Services must not
depend on controllers, `MultipartFile`, servlet requests, or HTTP status codes. Attachment uploads
cross the boundary as metadata plus an `InputStreamSource`, consumed synchronously into a bounded
10 MiB buffer. API enums and persistence enums remain separate; map them explicitly, never serialize
an entity directly.

`EntityRepository` exposes only `findById` and `save` — no bulk deletion, unbounded listing or
bypass operations. Saving an entity does **not** enforce eligibility or workflow invariants. Child
rows (recipe lines, payment allocations, equipment count lines) get no generic CRUD repositories;
add focused child persistence/query methods with the owning use case. Existing mappings do not
automatically cascade saves.

## Domain services and cross-feature boundaries

The domain model names six domain responsibilities. Focused application collaborators implement
them under the feature-owned transactions; the diagram names are not additional unimplemented
generic services:

| Domain service in `docs/src/models/domain-model.md` | Application integration points                                                                          |
| --------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `PricingService`                                    | Booking estimates, issued contract snapshots and addendum differences                                   |
| `ResourceAvailabilityService`                       | Booking checks/acceptance, contract activation/expiry, amendments, cancellation, staffing and equipment |
| `PaymentService`                                    | Payment recording/allocation and coordination with contract activation and settlement                   |
| `MonthlyInventoryClosingService`                    | Inventory period closing/reopening and actual food-cost reporting                                       |
| `MonthlyPriceProposalService`                       | Inventory batch creation, decisions and eventual month-boundary scheduling                              |
| `ReportingService`                                  | Role-scoped dashboard/report queries and historical projections                                         |

Extract collaborators when their inputs and transaction requirements are implemented, rather than
guessing domain command types now.

## Authorization boundary

Specification authority: Actors and Permissions, BR02, UC-TK-01–03, and the actors in each use case.

- `ApiAccess` is the single controller role declaration, enforced by a Spring Security method
  interceptor on application controllers under `api`. Missing metadata denies access; an explicit
  empty role list means public access. The HTTP filter chain admits `/api/v1/**` to this boundary
  and denies other paths; do not serve static resources under the API prefix or add unprotected
  alternative entry points.
- Permissions are the union of assigned roles. `BRANCH_MANAGER` inherits every internal role, but
  not `CUSTOMER`; a customer-only command still requires that assigned role. Runtime authorization
  and review OpenAPI use the same `ApiRoles` expansion.
- Only the server's authenticated Spring Security context supplies `ROLE_<enum name>` authorities.
  Request bodies, query parameters, role headers and frontend route guards cannot grant permissions.
  Basic/form login and Spring's default logout endpoint are disabled.
- Anonymous protected requests return 401; authenticated but unauthorized return 403. Filters and
  MVC both use safe `application/problem+json` errors without exception details.
- `owner=true` remains a reminder, **not an ownership implementation**. Services must scope customer
  reads/writes to their linked profile and verify nested records. Internal role holders still need
  field/query-level restrictions (e.g. equipment compensation prices, dashboard blocks).
- Each bearer request checks the token family against PostgreSQL, requires an `ACTIVE` account and
  reloads its assigned roles. Tokens do not contain authoritative role claims; committed changes are
  reflected without waiting for access-token expiry. Direct/background service calls are not
  protected by the controller gate — record/field checks remain necessary.

## Errors

- Define explicit exception types in the owning feature (`OrderNotFoundException`,
  `InsufficientEquipmentException`, …) for expected business failures. Give each failure a stable
  error code and translate it centrally at the HTTP boundary. Do not pre-generate exceptions for
  unimplemented workflows.
- `ApplicationException` carries a failure kind, machine-readable code and **safe public Vietnamese
  message** (no SQL, secrets, provider responses or internal identifiers). Kinds map to 400, 401,
  403, 404 and 409; unimplemented operations map to 501 `NOT_IMPLEMENTED`, including void commands.
- `ApiExceptionHandler` maps application/security failures and delegates framework failures to
  `FrameworkExceptionResponses`, which retains framework status/headers and validation violations
  (with the `errors` array) while sanitizing server errors behind an `errorId`.
- The fallback preserves an exception class's `@ResponseStatus` without exposing its reason; new
  application failures use `ApplicationException`, not HTTP annotations in services/domain code.
- Spring-translated optimistic locking failures map to a safe 409; do not automatically retry
  non-idempotent operations (payments, capacity changes).
- Unknown integrity violations are **not** automatically user conflicts — they can indicate defects;
  only specifically recognized constraints become expected conflicts. Unknown failures stay 500.
- Unexpected and framework 5xx failures are logged with a generated `errorId`; clients receive only
  a generic message, code and that reference. Never catch-and-ignore failures or return empty success.
- HTTP statuses are not domain concepts; non-HTTP callers handle/propagate failures at their own
  boundary.

## Completing a use case later

1. Read the specification, the specific business use case/workflow, domain invariants and
   parameters. The source of truth is `docs/src/`, not the frontend mocks.
2. Resolve relevant open decisions in `backend/AGENTS.md` before choosing behavior.
3. Replace one service stub with the complete operation. Inject only repositories/collaborators it
   needs; design explicit entity-to-DTO mapping, role/ownership checks and safe business errors.
4. Put atomic state changes in a service transaction. Design query loading, lock ordering, database
   constraints and idempotency before implementing competing reservations, payments or monthly
   closing. A repository `save` plus an application precheck does not establish these guarantees.
5. Keep snapshots immutable, use exact money and documented rounding, and inject `Clock` for
   deadlines derived in `Asia/Ho_Chi_Minh`. Use `YearMonth` for monthly domain operations.
6. Implement storage/provider adapters and expiry/month-boundary jobs only with their actual use
   cases. Do not add per-meal ingredient deduction, payroll, OTP, or standalone equipment rental.
7. Add focused behavior tests, PostgreSQL concurrency/constraint tests where needed, and
   API/security tests before moving an endpoint out of the review surface.

Key workflow references:

- `docs/src/business/booking/service-capacity.md`
- `docs/src/business/contracts-and-payments/confirmation-and-payment.md`
- `docs/src/business/contracts-and-payments/meal-amendments.md`
- `docs/src/business/contracts-and-payments/cancellation-and-refunds.md`
- `docs/src/business/ingredients-and-equipment/inventory-food-cost-and-pricing.md`
- `docs/src/business/ingredients-and-equipment/equipment-returns-and-settlement.md`

## Verification boundaries

Test naming: DB-free unit/MVC slice tests `*Test`/`*Tests`; PostgreSQL/full-context tests `*IT`
(`-Pintegration-test`); the DB-free contract context uses `-Papi-review`. Representative gates:

- `LayerWiringTest`: controller delegation and explicit failure of unimplemented service operations.
- `ApiContractShapeTest` / `ApiErrorBoundaryTest`: validation, failure translation, framework
  statuses and diagnostic redaction. `ApiReviewProfileTest` / `CorsConfigurationTest`: review
  isolation and CORS. `ApiRolesTest` / `ApiAuthorizationTest`: role unions/inheritance and
  filter-chain problem responses. `SecurityProfileTest`: incompatible profiles fail startup.
- Authentication: `AccountLoginServiceTest`/`LoginPasswordTest` (normalization, thresholds, hashing),
  `AccountRegistrationTest`/`AccountSecurityAuditTest` (profile preservation, audit content),
  `JwtTokenTest` (claims/lifetime/signature), `TokenLifecycleServiceTest` (hash-only persistence,
  rotation, replay), `AuthenticationTransactionTest` (transaction advice decisions),
  `TokenRepositoryContractTest` (lock/scoping annotations), `LoginFlowTest` (JSON shapes without
  cookies), `AccountLoginIT` (real PostgreSQL counters/rotation/replay/concurrency).
- Persistence: `RepositoryWiringIT` (all repositories through real JPA), `DomainPersistenceIT`
  (schema/migration coverage), feature-specific `*ServiceIT`/`*ConcurrencyIT` suites per workflow.
- `ApiReviewContractIT` (`-Papi-review`): generated OpenAPI without a database.

These checks cover controller-level role authorization and per-feature acceptance, not untested
deployment/process races. See [local acceptance](./local-acceptance) for the current evidence map.
