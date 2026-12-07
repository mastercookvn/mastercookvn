# Backend architecture scaffold

## Decision and current state

Use a **feature-based layered monolith**, not strict Clean Architecture. This fits the existing
Spring MVC contracts and JPA models without duplicating every entity into a second domain model,
creating an interface for each service, or adding empty adapter packages.

```text
HTTP request
  -> security filter chain: CORS, CSRF, safe authentication/access errors
  -> controller authorization: ApiAccess role policy (except api-review)
  -> feature controller: HTTP binding and request-shape validation
  -> feature service: typed application entry point (catalog implemented; others throw NotImplementedException)

Prepared persistence boundary, not yet called by the stubs:
feature service -> feature repository -> existing JPA entities -> PostgreSQL

Exceptions -> ApiExceptionHandler -> RFC 9457 ProblemDetail
```

The eleven controllers use constructor-injected services and delegate every operation.
The services are Spring beans with explicit, typed methods, not generic CRUD dispatchers.
No method returns fabricated data or silently succeeds. There are no workflow transactions,
database reads/writes, file uploads, payment calls, scheduled jobs, authentication, or authorization
in these methods yet. A valid request still returns **501**.

Exception: `CatalogService` implements UC-DM-01–04 (categories, dishes, menu sets, ingredients, recipes and
services) with repositories, transactions and typed catalog errors. It receives its collaborators lazily so the
DB-free `api-review` context still starts; calling a catalog endpoint there fails instead of returning 501.
Suggested prices use `PricingSettings`, which temporarily reads `app.business-defaults.target-food-cost` and
`app.business-defaults.money-rounding-unit` (TS26) until `business_settings` has a seeded row.
Image URLs stay null until attachment storage is implemented.
Catalog writes that replace child rows or depend on another row's status lock in a fixed order: dish
categories, then dishes, then menu sets (`findByIdForUpdate` / `...ForShare` repository methods). Recipe and
menu-set replacements therefore run one at a time per dish or set, and stopping a dish or category switches off
the menu sets that contain it in the same transaction.

Controllers and advice are enabled by either `api-review` or `api`. Both bind to localhost by default.
`api-review` remains a DB-free, permissive contract surface. `api` uses the normal datasource and enables
role authorization and session-oriented CSRF protection; it does not implement login or workflows.
Combining these two profiles fails startup. Without either profile, the feature controllers are absent.

Repository injection into services is deliberately deferred until an operation actually uses it:
unused dependencies or fake review repositories would conceal the absence of persistence behavior.
The repository-to-entity wiring uses Spring Data JPA; separate PostgreSQL integration tests verify it
when the test database is available. This is a scaffold, not a completed end-to-end use case.

## Package responsibilities

All packages are below `mastercookvn.mastercookvn`. Keep a feature's controller, DTOs, service,
repositories and entities together. Split a feature internally only when implemented behavior warrants it.

| Package / service                   | Responsibility and source contract                                                                                                 | Prepared persistence entry points                                         |
| ----------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| `accounts` / `AccountService`       | Phone/password account access, customer linkage and internal accounts; UC-TK-01–03, BR02                                           | Account, Customer                                                         |
| `catalog` / `CatalogService`        | Categories, dishes, menu sets, ingredients, recipes and additional services; UC-DM-01–05, BR03–06                                  | DishCategory, Dish, MenuSet, Ingredient, Service                          |
| `settings` / `SettingsService`      | Public booking-policy projection and manager settings; UC-DM-07, TS01–27                                                           | BusinessSettings                                                          |
| `booking` / `BookingService`        | Estimates, online/on-behalf orders, individual meal surveys, resource plans and whole-order acceptance; UC-DT-01–06, BR01–04, BR07 | Order, Meal                                                               |
| `contracts` / `ContractService`     | Contract issue/confirmation, meal addenda, cancellation and settlement orchestration; UC-HD-01–02, UC-HD-05–08, BR07–11            | Contract, Addendum                                                        |
| `payments` / `PaymentService`       | Online payment requests, verified notifications, manual receipts, refunds and allocations; UC-HD-03–04, BR08, BR10–11              | PaymentTransaction                                                        |
| `staffing` / `StaffingService`      | Staff, meal assignments and service progress; UC-NS-01–02, UC-VH-01, BR12                                                          | Staff, StaffAssignment                                                    |
| `inventory` / `InventoryService`    | Ingredient receipts, monthly counts/closing/reopening, price proposals and decisions; UC-KHO-01–04, BR05–06                        | IngredientPurchase, InventoryPeriod, PriceProposalBatch                   |
| `equipment` / `EquipmentService`    | Equipment catalog/stock, purchases, drafts, issue/counting and damage handling; UC-KHO-05–08, BR13                                 | EquipmentType, EquipmentPurchase, EquipmentIssue, EquipmentDamageHandling |
| `reporting` / `ReportingService`    | Read-only dashboards/reports and eligible meal reviews; UC-BC-01–03, UC-CS-01, BR14                                                | Review; reporting projections to be designed with queries                 |
| `attachments` / `AttachmentService` | Attachment metadata and future object-storage upload boundary                                                                      | Attachment                                                                |
| `application`                       | Transport-neutral expected failures and explicit unimplemented-operation failures                                                  | None                                                                      |
| `api`                               | HTTP error translation, shared contract types, review OpenAPI/access metadata and CORS                                             | None                                                                      |
| `security`                          | Executable controller role policy, filter-chain errors, CSRF token endpoint and secured-profile configuration                      | None                                                                      |
| `persistence`                       | Existing base entity, persisted enums/converters, selective repository base                                                        | None                                                                      |

Feature DTOs are application input/output contracts reused by MVC. They still carry validation and
OpenAPI annotations; this is intentionally not a framework-free domain core. Services must not depend
on controllers, `MultipartFile`, servlet requests, or HTTP status codes. Attachment uploads cross the
boundary as metadata plus an `InputStreamSource`; the stub does not open that stream. A real upload
must consume it synchronously within the request lifetime or explicitly copy it to durable storage.

`EntityRepository` exposes only `findById` and `save`. It does not expose bulk deletion, unbounded
listing or bypass operations. Saving an entity does **not** enforce eligibility or workflow invariants.
Child rows such as recipe lines, payment allocations and equipment count lines do not receive generic
public CRUD repositories. Add focused child persistence/query methods with the owning use case;
existing mappings do not automatically cascade saves.

API enums and persistence enums remain separate. Map them explicitly when implementing a use case;
do not rely on ordinal conversion or serialize an entity directly.

## Domain services and cross-feature boundaries

The domain model names six domain services. Their behavior is not implemented by the scaffold.
Use these responsibilities when extracting real logic from the application entry points:

| Domain service in `docs/src/models/domain-model.md` | Application integration points                                                                          |
| --------------------------------------------------- | ------------------------------------------------------------------------------------------------------- |
| `PricingService`                                    | Booking estimates, issued contract snapshots and addendum differences                                   |
| `ResourceAvailabilityService`                       | Booking checks/acceptance, contract activation/expiry, amendments, cancellation, staffing and equipment |
| `PaymentService`                                    | Payment recording/allocation and coordination with contract activation and settlement                   |
| `MonthlyInventoryClosingService`                    | Inventory period closing/reopening and actual food-cost reporting                                       |
| `MonthlyPriceProposalService`                       | Inventory batch creation, decisions and eventual month-boundary scheduling                              |
| `ReportingService`                                  | Role-scoped dashboard/report queries and historical projections                                         |

Extract collaborators when their inputs and transaction requirements are implemented, rather than
guessing domain command types now. Controllers must never call repositories or another controller.
Services may collaborate across features for a documented workflow, but avoid mutually dependent
service pairs: put the coordinating transaction in one application operation and share focused
domain collaborators. Do not use HTTP calls between features of this monolith.

External adapters are also deferred: verified payment-provider callbacks, object storage, current-actor
lookup and scheduled tasks need real contracts/configuration, not successful dummy implementations.
The current payment-notification contract remains a draft. Its signature verification is not implemented.
Before exposing implemented business behavior, complete authentication, current-account state/role
revalidation and record/field-level authorization; the role gate alone is not sufficient.

## Authorization boundary

Specification authority: Actors and Permissions, BR02, UC-TK-01–03, and the actors in each use case.

- `ApiAccess` is the single controller role declaration. In `api`, a Spring Security method interceptor
  enforces it on application `@Controller`/`@RestController` beans. Missing metadata denies access;
  an explicit empty role list means public access. Keep controller methods public and proxyable.
  The HTTP filter chain admits `/api/v1/**` to this method-security boundary and denies other paths.
  Do not serve static resources under the API prefix or add unprotected alternative HTTP entry points.
- Permissions are the union of assigned roles. `BRANCH_MANAGER` inherits every internal role,
  but not `CUSTOMER`; a customer-only command still requires that assigned role. Runtime authorization
  and review OpenAPI use the same `ApiRoles` expansion.
- Only the server's authenticated Spring Security context supplies `ROLE_<enum name>` authorities.
  Request bodies, query parameters, role headers and frontend route guards cannot grant permissions.
  Basic/form login and Spring's default logout endpoint are disabled; the account endpoints remain stubs.
- Anonymous protected requests return 401; authenticated but unauthorized requests return 403.
  Method authorization runs before the service call, but MVC argument binding/validation can fail first.
  Filters and MVC both use safe `application/problem+json` errors without exception details.
- `owner=true` remains a reminder, **not an ownership implementation**. Services must scope customer
  reads/writes to their linked profile and verify nested records. Internal role holders still need
  field/query-level restrictions (for example equipment compensation prices and dashboard blocks).
- This change does not create authenticated sessions, load account roles from PostgreSQL, revoke stale
  roles, enforce locked accounts, implement password lockout, or protect direct/background service calls.
  Implement those with UC-TK-01–03, including subsequent-request role/lock revalidation. Do not accept
  client-created identities or simply trust a long-lived snapshot of authorities.

### CSRF and browser sessions

The `api` profile uses Spring's session-backed CSRF tokens and default BREACH protection.
`GET /api/v1/auth/csrf` is public and returns `token`, `headerName` and `parameterName`.
Fetch it with cookies enabled, then send the returned token in the returned header for unsafe requests,
including sign-in/registration/sign-out. Missing or invalid tokens return a safe 403.
Fetch a fresh token after successful login/logout when those operations are implemented.

`api` permits credentialed CORS only for configured `app.cors.allowed-origins`; `api-review` remains
noncredentialed. Cross-origin browser clients must use `credentials: "include"`. CORS is not authorization.
Session cookies default to HttpOnly, Secure and SameSite=Lax. Use HTTPS; an explicit Secure-cookie
override is only appropriate for local HTTP development. These settings do not configure TLS.
No callback is exempted from CSRF yet; define the provider's authenticated notification contract
before adding a narrowly scoped exception. Do not disable CSRF globally to make callbacks work.

## Errors

- When implementing a use case, define explicit exception types in the owning feature, such as
  `OrderNotFoundException` or `InsufficientEquipmentException`. Do not throw generic exceptions
  with different message strings to distinguish expected business failures. Give each failure a stable
  error code and translate it centrally at the HTTP boundary. The current generic `ApplicationException`
  is scaffold infrastructure; adapt it to support named exceptions as real use cases are implemented.
  Do not pre-generate exceptions for workflows that have not been implemented.
- `ApplicationException` carries a failure kind, machine-readable code and **safe public Vietnamese
  message**. Do not put SQL, secrets, provider responses or internal identifiers in its public message.
  Its kinds map to 400, 401, 403, 404 and 409 at the HTTP boundary.
- Unimplemented operations map to 501 with `code=NOT_IMPLEMENTED`, including void commands.
- MVC request binding/validation keeps framework status codes and headers (for example 400, 405,
  413 and 415). Body field-validation failures include the existing `errors` array.
- The fallback preserves an exception class's `@ResponseStatus`, including inherited annotations,
  without exposing its reason or exception message. Annotated server failures retain their status
  and receive the same safe diagnostics as other 5xx failures. New application failures should still
  use `ApplicationException`, not HTTP annotations in services/domain code.
- Authentication/access exceptions raised inside MVC map to safe 401/403 responses. The non-review
  security filter chain independently writes the same safe status/code contract for its own failures.
- Spring-translated optimistic locking failures map to a safe 409. Do not automatically retry
  payments, capacity changes or other non-idempotent operations.
- Unknown integrity violations are **not** all treated as user conflicts: they can indicate defects.
  A future service may translate a specifically recognized database constraint to an expected conflict;
  unknown failures remain generic 500 responses.
- Unexpected and framework 5xx failures are logged with a generated `errorId`; clients receive only a
  generic message, code and that reference. Do not catch-and-ignore failures or return empty success.
- HTTP statuses are not domain concepts. Non-HTTP callers of services must handle/propagate failures
  at their own boundary, with their own retry/diagnostic policy.

## Completing a use case later

1. Read the specification, the specific business use case/workflow, domain invariants and parameters.
   The source of truth is `docs/`, not this implementation guide or frontend mocks.
2. Resolve relevant open decisions in `backend/AGENTS.md` before choosing behavior.
3. Replace one service stub with the complete operation. Inject only repositories/collaborators it needs;
   design explicit entity-to-DTO mapping, role/ownership checks and safe business errors.
4. Put atomic state changes in a service transaction. Design query loading, lock ordering, database
   constraints and idempotency before implementing competing reservations, payments or monthly closing.
   A repository `save` plus an application precheck does not establish these guarantees.
5. Keep snapshots immutable, use exact money and documented rounding, and inject `Clock` for deadlines
   derived in `Asia/Ho_Chi_Minh`. Use `YearMonth` for monthly domain operations.
6. Implement storage/provider adapters and expiry/month-boundary jobs only with their actual use cases.
   Do not add per-meal ingredient deduction, payroll, OTP, or standalone equipment rental.
7. Add focused behavior tests, PostgreSQL concurrency/constraint tests where needed, and API/security
   tests before moving an endpoint out of the review surface.

Key workflow references:

- `docs/src/business/booking/service-capacity.md`
- `docs/src/business/contracts-and-payments/confirmation-and-payment.md`
- `docs/src/business/contracts-and-payments/meal-amendments.md`
- `docs/src/business/contracts-and-payments/cancellation-and-refunds.md`
- `docs/src/business/ingredients-and-equipment/inventory-food-cost-and-pricing.md`
- `docs/src/business/ingredients-and-equipment/equipment-returns-and-settlement.md`

## Verification boundaries

- `LayerWiringTest`: every controller delegates its arguments and returns its feature service's result
  unchanged; every operation of a service not listed in `IMPLEMENTED_SERVICES` fails explicitly.
- `CatalogServiceTest` / `RecipePricingTest` / `PageQueriesTest`: catalog business rules, TS26 rounding and
  paging/sorting; `CatalogServiceIT` (`-Pintegration-test`) runs the catalog queries against PostgreSQL.
- `ApiContractShapeTest` / `ApiErrorBoundaryTest`: validation, planned-failure translation, framework
  statuses and diagnostic redaction at the HTTP boundary.
- `ApiReviewProfileTest` / `CorsConfigurationTest`: review isolation and existing CORS behavior.
- `ApiRolesTest` / `ApiAuthorizationTest`: role unions/inheritance, allowed/denied/anonymous requests,
  CSRF round trips, credentialed CORS and filter-chain problem responses.
- `ApiSecurityContextTest`: real application context (database autoconfiguration excluded for this test),
  controller proxies/metadata and denial of unclassified endpoints.
- `SecurityProfileTest`: incompatible `api` and `api-review` profiles fail startup.
- `ApiReviewContractIT` (`-Papi-review`): real review context and generated OpenAPI without a database.
- `RepositoryWiringIT` (`-Pintegration-test`): all prepared repositories load through real JPA;
  save/reload uses the existing PostgreSQL mappings. `DomainPersistenceIT` retains schema coverage.

These checks establish controller-level role authorization, not authenticated account lifecycle,
ownership/field-level authorization, business-rule correctness, payment authenticity, idempotency,
or capacity/concurrency safety. Those behaviors are intentionally absent.
