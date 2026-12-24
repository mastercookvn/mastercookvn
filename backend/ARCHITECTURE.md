# Backend architecture

The consolidated [authentication handoff](AUTHENTICATION.md) lists implemented endpoints/errors,
rollout preflight, evidence boundaries and remaining release blockers. Local PostgreSQL and
strict lint evidence is recorded in [LOCAL_ACCEPTANCE.md](LOCAL_ACCEPTANCE.md);
database-free review mode alone is not acceptance or deployment approval.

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

Feature controllers use constructor-injected services with explicit, typed methods, not generic CRUD
dispatchers. Phone/password login is implemented by `AccountLoginService` behind `AuthenticationController`
and `DefaultAuthenticationOperations`;
`TokenLifecycleService` implements token issuance, refresh rotation and logout.
Dashboard and aggregate reporting use scoped read models; their review-profile counterparts
retain explicit **501** behavior. Authentication and account administration share controllers
and DTOs across profiles: `AuthenticationOperations` and `AccountOperations` select the real `api`
implementations or explicit 501 review implementations. Controllers do not branch on the active profile.

`BookingController` uses `BookingOperations`. `BookingService.estimate` owns the read-only transaction;
`BookingEstimates` loads one internal effective settings snapshot, `PricingCatalog` resolves serving
catalog selections, and `MealPricing` validates and calculates exact amounts with one final rounding.
`HolidaySurchargePolicy` uses Time4J's Vietnamese calendar, not the Chinese calendar or observed leave dates.
No estimate collaborator has a booking/reservation write dependency. Manager-only settings endpoints
remain protected; the internal snapshot method is not an endpoint. `ReviewBookingOperations` stays DB-free/501.

`SettingsHistory` owns effective versions and shared guarded writes. `FoodCostAcceptances` locks
and refreshes the closed inventory source, clones all current settings and appends only the accepted
target change. `FoodCostAcceptanceRecords` stores source closing identity, actor/key replay and
immutable attribution; reads derive whether the source is now outdated without reverting settings.
V31 adds this provenance and database-generated revision ordering for equal effective timestamps,
used consistently by pricing, authentication policy and equipment compensation readers.
The controller uses shared `SettingsOperations`/explicit DB-free review operations; both acceptance
and provenance routes remain manager-only. No calendar scheduler is introduced.

Order submission owns one facade transaction across the actor/key fingerprint claim, canonical
customer linking and all meal/selection/price writes. `BookingSubmission`, `BookingRequests`,
`BookingCustomers` and `BookingOrderWriter` separate those responsibilities without independent
transactions or account-role mutations. PostgreSQL unique keys serialize replay and customer creation;
the original completed replay bypasses catalog revalidation. No contract or resource hold is created.

`BookingQueries` enforces service-level role/owner scope. `BookingQueryPages` applies bound SQL
predicates before aggregation, count and pagination, with allowlisted stable ordering and Vietnam
date bounds. Detail projections use stored price/name snapshots; operational readers do not receive
financial, contact or note fields. Submission warnings have persisted meal IDs. Exact intermediate
price columns prevent premature rounding while the payable total remains an integer.

`MealPreparation` validates consultant-only survey and resource-plan commands; `MealPreparationRecords`
locks order then meal and rejects accepted/terminal states before changing anything. Survey answers
are replaced under that lock, with unique positions per survey. `SurveyViews` batches persisted
survey projections for financial readers. Working repricing reuses `MealPricing` with submitted
dish/service amounts, never cumulative previous surcharges. The facade transaction owns all writes.
Manual equipment demand lives separately from reservations; saving a plan moves no stock and creates
no holds, assignments or contract. Migration V17 adds the survey agreement fields, answer uniqueness
and FK-constrained manual demand. Shared review operations remain explicit 501.

`BookingPreparation` acquires the shared capacity protocol before survey/resource-plan order locks.
`ResourceAvailability` composes guarded expiry, canonical order/contract/meal locking and server-side
evaluation; `ResourceCapacityRecords` writes equipment and unnamed staff holds in the caller transaction.
`EquipmentCapacity` evaluates simultaneous demand against usable owned stock without double-depleting
issued quantities. `StaffCapacity` and `StaffCapacitySchedule` account for named and unnamed demand,
Vietnam-day working hours and rest. They evaluate prospective placement, not persisted assignments.
Large identical staffing demands use bounded infeasibility witnesses while retaining the full shortage.

Migration V18 supplies the singleton capacity guard and staff-capacity hold table. Existing equipment
and staff-capacity writers acquire the same guard before their row locks; account security locks and
external network calls are excluded. `ResourceHoldExpiry` releases overdue unissued temporary holds and
expires awaiting contracts during order/meal reads and capacity/preparation commands. These reads therefore
own write-capable transactions. Actual damage/loss retains existing commitments and reports shortages;
it is not refused merely to preserve an obsolete reservation-capacity invariant.

Acceptance HTTP and the contract-issuance compatibility route delegate to `ContractIssuance.acceptAndIssue`.
One transaction acquires the capacity protocol, locks the order/contract/meals, checks a durable actor/key
request fingerprint and captures the complete immutable content before reserving every resource.
`ContractDrafts` and `ContractSnapshotMeals` validate pending state, surveys, serving selections and
survey-agreed surcharges; `ContractContent` serializes the snapshot envelope and deterministic version.
`ContractIssuanceRecords` owns complete contract insertion, price/compensation snapshots and request linkage.
The issued document includes effective policy/customer identity as well as the public projection;
generated document identifiers and deadlines do not affect its content version. Preview writes nothing.
`BookingDecision` handles rejection and delegates acceptance without an independently committed phase.
V19 adds durable issuance replay and attribution. `ContractOperations`/`ReviewContractOperations` retain
shared controllers and explicit DB-free 501 review behavior.

`ContractWorkflowRecords` applies the capacity guard, expiry and canonical order/contract/meal locks.
`ContractConfirmations` enforces version, customer ownership and signed-attachment purpose before
`ContractConfirmationStore` records evidence. `ContractQueries`/`ContractQueryPages` scope lists before
counting or pagination; `ContractBalances` combines immutable issued content with live status and ledger.

`PaymentOperations` selects real `PaymentService` or DB-free `ReviewPaymentOperations`.
`PaymentReceipts` groups recorded manual receipts and refunds without expanding the public service's
constructor or changing its transaction boundaries. `Refunds`/`RefundContext` enforce accountant access,
completed refund evidence, timestamps and guarded contract locks. `RefundRecords` validates each allocation
against `RefundBalances` before appending a successful refund and linking durable V26 replay.
`RefundDue` counts and paginates only positive recomputed balances. Independent lateral money/compensation
aggregates prevent joined child rows from multiplying financial amounts. Cancellation retained obligations
replace service value; late receipts remain ledger facts. Settlement reconciliation uses the same guarded transaction.
`ManualPayments` coordinates validation, authorized contract locking, durable receipt replay and activation.
`PaymentAllocationPolicy` checks exact sums, same-contract meals, deposit bounds and per-meal obligations;
whole-dong proportional thresholds use largest remainders with UUID ties. `ManualPaymentRecords` writes
the successful receipt and allocations atomically; `PaymentQueries` scopes transaction reads to the contract.
V20/V21 enforce cross-contract and deferred total constraints, including both sides of moved allocations.
`ContractActivation` runs inside the caller's guarded transaction: confirmation and sufficient per-meal
deposits must both exist before expiry. It promotes holds and confirms meals once. Late money is retained
in the ledger with refund obligations, never restored capacity. No external provider call occurs in this flow.

`OnlinePayments` stores request identity, owner, fixed reference and proposed allocations in V22.
V33 adds immutable integration-channel identity and separate gateway event UUID/string uniqueness.
`SePayGatewayCheckout` prepares ordered server-signed forms for the fixed sandbox checkout host.
`SePayGatewayController` accepts native gateway IPNs at `/api/v1/payments/sepay/sandbox/ipn`;
`SePayGatewayVerifier` authenticates the separate `X-Secret-Key` and validates paid VND facts.
`SePayGatewayRecorder` reloads the request after the contract lock, validates channel/amount,
checks immutable replay evidence, and shares the existing receipt/allocation and funding policies.
Browser returns only query status. Sandbox mode explicitly requires demo-only configuration and
disables legacy webhook funding; existing legacy requests are not converted. See
[SEPAY_SANDBOX.md](SEPAY_SANDBOX.md) for setup and acceptance limitations.

Outside sandbox gateway mode, the legacy adapter remains available:
`SePayPaymentProvider` creates the documented QR URL locally and authenticates native webhooks with
the configured API key; it does not call a remote creation API. `PaymentNotifications` verifies before
entering `VerifiedPaymentRecorder`'s guarded transaction. `OnlinePaymentLedger` checks amount and
event replay, records actual money/allocations, retains terminal or excess funds as refund obligations,
and invokes the existing activation policy. No customer-provided success state is accepted.
Provider event and bank-reference uniqueness back the replay checks. Status reads reload after
the contract lock so a concurrent committed success cannot be projected as pending.
The adapter's deterministic tests do not establish actual SePay Test mode interoperability;
C7 remains incomplete until that separately authorized provider setup is exercised.

`AddendumProposals` captures immutable before/after content and durable actor/key replay;
`AddendumDrafts`/`AddendumPricing` enforce original-table reduction limits, change deadlines,
consultant-agreed replacement prices and the issued policy. Increasing tables checks proposed capacity
without changing the working meal or its existing holds. `AddendumQueries` scopes the contract before
counting/pagination; `AddendumCommands` checks ownership, content version and signed-document purpose.
V23/V24 retain reason, funding floor, application/cancellation attribution and blocking diagnostics.

`ContractFunding` coordinates contract activation and `AddendumApplication` in the same guarded receipt
transaction. An addendum applies once only after consent, incremental funding, eligibility, unchanged
working content and capacity are checked again. `AddendumChanges` updates the working meal and live
contract obligations, while `AddendumCapacity` replaces only unissued target-meal holds. Neither rewrites
the original document. Numeric snapshot comparisons ignore decimal scale differences after database reload.
If actual money arrives after capacity/eligibility was lost, the receipt remains recorded and the addendum
exposes `applicationIssue`; the system does not erase received funds to pretend application succeeded.
`MealObligations` and `OnlineAddendumAllocation` share current and pending addendum funding bounds with
manual receipts and verified SePay events. Cancelling an unapplied addendum preserves original holds.

`ContractDocuments` groups issuance and confirmation behind the contract facade without changing their
transaction boundaries. `CancellationContext` applies role-specific write ownership and the capacity
locking protocol; an accounting read role never widens a customer's cancellation permission.
`CancellationCalculation` captures current meal/ledger dependencies and delegates exact arithmetic to
the pure `CancellationPolicy`. `CancellationRequestRepository`/`CancellationRecords` retain V25 immutable
previews, actor/key replay and confirmation attribution. Paid confirmation rejects expired or changed
previews and preserves the saved request-time tier within the 15-minute window.

`CancellationEffects` applies one cancellation snapshot per meal, releases only unissued equipment holds,
cancels staff holds/assignments and open addenda, and preserves physical issues and cleaning windows.
No-show is consultant-only and uses the same policy with separately agreed charges. Settlement
reconciliation follows receipts/refunds in the same transaction; no payment record is deleted or manufactured here.

`ContractLifecycle` groups cancellation and settlement operations without growing the contract facade's
dependency list. `SettlementContext` enforces accountant closure and owner-scoped reads before calculation.
`SettlementBalances` aggregates each financial/count source independently; cancelled obligations replace
service value, and expired unserved contracts have zero service obligation.
`SettlementReconciliation` flushes managed writes, refreshes persisted amounts and appends close/reopen
events through `SettlementRecords`. It is invoked explicitly from receipt/refund, cancellation and
`EquipmentCountCompletion` orchestration inside the existing guarded transaction, not an entity callback.
Only balanced, counted cancelled meals auto-close; served meals need accountant closure.
`ContractTerminalState` keeps all-cancelled contracts `CANCELLED`, completes served contracts only after
all meals/settlements are terminal/closed, and reopens a completed contract's financial lifecycle when needed.
V29 stores immutable transition evidence and actor/key closure replay.

`DashboardReporting` checks the role-block union before querying `DashboardSources`; count and
item pages share the same source. `DashboardPermissions` encodes only the documented blocks.
`RevenueReporting` unions independently aggregated service, money, count-compensation and cancellation
streams, then computes full-filter totals and paged Vietnam-date groups. `PeriodReporting` keeps
unclosed food-cost values undefined and counts distinct booking orders; `EquipmentReporting`
joins independent per-type movements to current stock. `ReportAccess` provides typed range errors
and existing role inheritance. `ReportQueries` composes these read models without modifying ledgers.

`ReportingController` uses `ReportingOperations` with an explicit DB-free
`ReviewReportingOperations`. Reviews and all six dashboard/aggregate report operations are implemented.
`MealReviews` coordinates validation and durable replay; `ReviewContext` applies write/read
role distinctions, ownership and guarded completed-state reads. `ReviewRecords` records the
order's customer and actual caller and links V32 actor/key fingerprints atomically.
`ReviewQueries` applies service-date/rating/event filters before count and page selection.
One-review uniqueness is still enforced by the original database constraint. No public feed,
editing or deletion is introduced.

`StaffingController` uses `StaffingOperations`: the real service implements staff profile and assignment
creation, updates, detail and filtered lists; `ReviewStaffingOperations` remains DB-free and returns 501.
Profile writes enforce HR permissions (including manager inheritance), canonical unique staff phones
and transactional row locking on updates. A profile does not create or modify an account, Customer,
role or token family. Deactivation retains existing assignments and uses the capacity guard;
new capacity uses active profiles only.

`AssignmentService` separates `StaffAssignments` commands and `AssignmentQueries` reads.
`AssignmentContext` enforces HR access and the shared capacity protocol before order/meal/staff locks;
`AssignmentValidation` and pure `StaffShiftPolicy` enforce active position, arrival, overlap,
Vietnam-day duration and rest on both sides of the proposed shift. `StaffCommitments` reuses the
capacity solver after a staged write to preserve unnamed commitments; conflicts roll back the caller's
transaction. `AssignmentRecords` owns durable create replay and V27 edit/cancellation/event audit.
Cancellation retains the assignment row. Filtered lists count before paging, and suggested headcounts
do not become hard minimums.

`StaffingWorkflows` combines the assignment facade and `MealProgressCommands` without changing
profile APIs. Progress acquires the capacity guard before canonical order/contract/meal locks;
`MealProgressRecords` validates the active contract and exact next state, then writes managed meal
status, actor/time, immutable event and durable replay result in one transaction. Physical issuance,
not the existence of a draft, determines whether finishing requires counting.

`EquipmentIssueDrafts` owns editable draft revisions and cancellation. It retains the existing
one-issue-per-meal identity, while `EquipmentDraftAudit` records full ordered snapshots in V28.
`EquipmentIssueService` keeps physical issuance/replay separate from draft history. Counts still
use the existing atomic stock/compensation workflow; confirming a count does not release cleaning early.

Exception: `CatalogService` implements UC-DM-01–04 (categories, dishes, menu sets, ingredients, recipes and
services) with repositories, transactions and typed catalog errors. `CatalogController` uses
`CatalogOperations`; the DB-free `api-review` profile selects `ReviewCatalogOperations`, which returns 501
without accessing repositories, while other profiles select `CatalogService`.
Also implemented: `AccountService` (UC-TK-03) and operator-only `BootstrapAdminService`. Administrative writes acquire
the singleton administration guard, then all manager accounts plus actor/target in canonical UUID order.
Only after every account lock is held are managed accounts refreshed and actor permissions/counts reread.
Token-family revocation follows account locking. V7 adds the guard row; its database execution remains deferred.

Manager creation requires internal roles; updates preserve CUSTOMER and its existing profile, accepting
an empty internal-role set only when CUSTOMER remains. Linked-Customer phone changes are rejected.
Optional Staff links lock the profile and reject another account's ownership; they neither create Staff
nor infer roles or require matching phones. Account/customer queries retain bounded pagination,
allowlisted sorting with an id tie-breaker, and role filtering without a multi-role join expansion.
TS27 does not acquire the administration guard: all manager accounts must therefore be locked and
refreshed before a last-active-manager decision. Unit tests simulate refreshed status/permission changes
and verify orchestration; they do not establish real database blocking, concurrent demotions, SQL
duplicate elimination, or durable rollback. Existing lock/reset/bootstrap paths participate in the
shared protocol. Manager reset clears failed attempts without automatically unlocking the account.

`bootstrap-admin` is a separate non-web command profile. Its early environment processor rejects API/review
profile combinations and web-mode overrides before beans initialize. Password encoding, the clock,
administration guard, and auditing are available without JWT infrastructure. Unrelated business beans
remain lazy; the command context closes after its runner finishes.
Provisioning requires no historical manager assignment and no existing manager-role account, including
locked accounts. Recovery requires zero ACTIVE managers and a target already assigned BRANCH_MANAGER;
it activates that account, changes its password, clears failures, revokes all families, and records a
null-actor operator audit. Both operations use normal transactions and the shared lock protocol.
V8 adds a sticky assignment-history flag with a role-assignment trigger and conservative audit/current-role
backfill. Missing legacy history needs operator review; migration/trigger execution remains unverified.
The old API-startup bootstrap and plaintext password variables are removed.
Passwords come only from bounded owner-only regular UTF-8 files, with final-component symlinks rejected
and exact contents preserved. The containing directory must be operator-owned and private: path checks
are not an atomic ownership guarantee against an attacker able to replace directory entries.
Database-free tests establish eligibility, input redaction, file checks, profile rejection, and non-web
wiring, not actual PostgreSQL concurrency or durable recovery rollback.
Also implemented: `EquipmentService` (UC-DM-05, UC-KHO-05 to UC-KHO-08) behind `EquipmentOperations`; the
`api-review` profile uses `ReviewEquipmentOperations`, which keeps returning 501. Stock changes lock
`equipment_types` rows in ascending id order (meal row first for drafts, then the issue row). Idempotency is
per aggregate, not a shared key store: purchases, damage handlings and counts persist their `Idempotency-Key`
(unique columns, V6) and replay returns the stored record; issue confirmation and draft cancellation replay by
state. Stock for a confirmed count and the cleaning window follow BR13/TS19: returned reservations stay active
(`issued=false`) until their window ends.
Also implemented: `InventoryService` (UC-KHO-01 to UC-KHO-04) behind `InventoryOperations`; `api-review` uses
`ReviewInventoryOperations` (501). It delegates to `IngredientPurchaseService`, `InventoryPeriodService`
(opening stock, counting, read views), `InventoryClosingService` (close, return to count, reopen) and
`PriceProposalService`; `InventoryLedger` builds a month's stock picture (opening from the previous closed month,
purchases summed live, stored count lines). Every purchase change, count, closure and reopening locks
`inventory_periods` rows, creating a draft row first with `insert ... on conflict do nothing`; months are always
locked from earlier to later. A purchase change in a month awaiting closure returns that period to draft, and only
the latest closed period can be reopened. Purchases, closures and price decisions persist their
`Idempotency-Key` (unique columns, V13); reopening stores it on `inventory_period_events`, which also records count
returns with reason and actor. Price proposal batches are unique per month: the `api` profile schedules creation
at 00:05 on the 1st (Vietnam time) and `POST /price-proposal-batches/current` shares the same operation.
Dish revenue for closing sums `meal_prices.dish_amount` of meals starting in the month that have been served
(awaiting count, awaiting settlement or completed); closing is refused while a meal of the month is unfinished.
Closing and reopening acquire the shared source/capacity guard before ascending inventory-period locks.
This serializes the revenue read against meal progress and pricing changes; period locks separately
serialize receipt edits/counts. `InventoryClosingEvidence` captures the closed period and ordered ingredient
valuation lines before reopening clears working totals. V30 stores that immutable JSON on the reopen event,
alongside its original reason, actor, time and replay key. Cash receipt dates do not determine served revenue.
Suggested prices use `PricingSettings`, which reads the target food cost and TS26 rounding unit from the
`business_settings` row in effect at each calculation, so saved settings apply to the next request. Until a row is
in effect (or a value is missing), it falls back to `app.business-defaults.target-food-cost` and
`app.business-defaults.money-rounding-unit`.
Dish images use either a stored external HTTP(S) URL or an attachment, never both. `DishImages` validates
external sources without network access. Catalog responses retain the explicit source and resolve `imageUrl`
directly for external images, independently of storage configuration. Attachment URLs are still generated by
`AttachmentUrls` from `app.storage.public-base-url` (env `STORAGE_PUBLIC_BASE_URL`) and the stored key;
without a configured address or key the attachment URL is null.
`AttachmentService` registers a durable V15 upload intent before calling `ObjectStorage`, then creates
completed attachment metadata in a separate short transaction. The network call holds no database
transaction. Actor/request-key uniqueness, purpose, digest and validated metadata protect replay;
failed object writes or finalization retain the stable key for reconciliation by retry.
`S3ObjectStorage` uses the approved AWS SDK S3 module with a configured local endpoint and path-style
access. `ReviewAttachmentOperations` remains DB-free and returns 501. Metadata access checks the uploader
or manager; referencing workflows must additionally authorize their own record and validate purpose.
Migration V4 narrows ingredient, purchase and proposal prices to whole VND without rounding existing values: if
any fractional value exists it stops, because purchase and proposal lines feed closed inventory periods. Such data
needs an approved conversion (reopening and reclosing affected periods) before it can run.
Catalog writes that replace child rows or depend on another row's status lock in a fixed order: dish
categories, then dishes, then menu sets (`findByIdForUpdate` / `...ForShare` repository methods). Recipe and
menu-set replacements therefore run one at a time per dish or set, and stopping a dish or category switches off
the menu sets that contain it in the same transaction.

Controllers and advice are enabled by either `api-review` or `api`. Both bind to localhost by default.
`api-review` remains a DB-free, permissive contract surface. `api` uses the normal datasource and enables
role authorization, phone/password login and JWT bearer access with rotating refresh tokens, plus the
implemented business workflows above. Local booking-to-settlement integration tests cover served and
cancelled equipment workflows; actual SePay Test mode acceptance remains pending.
Both tokens are returned in JSON, not authentication cookies.
Combining these two profiles fails startup. Without either profile, the feature controllers are absent.

`api` cũng phục vụ Swagger với metadata bearer/role dùng chung; chỉ `api-review` gắn trạng thái
contract-only và các phản hồi 501 dự kiến. `DemoSwaggerIndexTransformer` thêm toolbar vào Swagger UI
có sẵn. `DemoLoginController` chỉ tồn tại ở `api`, dùng `DemoLoginProperties` ánh xạ role → UUID
tài khoản hiện có. `DemoLoginService` giữ transaction và khóa account trước khi kiểm tra trạng thái,
role thực tế rồi gọi `TokenLifecycleService.issue`; không cấp thêm role hoặc tự tạo tài khoản.
Đây là đường đăng nhập demo công khai đã được chấp thuận cho học tập, có cùng hành vi khi triển khai.
Toolbar giữ token trong bộ nhớ, dùng bearer thật và thu hồi family trước khi chuyển vai trò.

Repository injection into services is deliberately deferred until an operation actually uses it:
unused dependencies or fake review repositories would conceal the absence of persistence behavior.
Feature facades delegate to focused collaborators. Catalog separates dish/category, menu membership,
recipes and additional services; equipment separates types, purchases, issues, counts and stock effects;
inventory separates purchase records/lines/changes, count entry/read views, period audit and price proposal
generation/decisions. The existing facade transaction boundaries and lock orders remain authoritative.
Account administration similarly separates directory queries, authorization locking, role changes and
security mutations; credential persistence retains account-before-family locking.

`MealResourcePlan`, `CancellationAmounts` and the three settings policy components retain the original
columns through explicit embedded mappings and flat compatibility accessors. No schema migration is
needed for those groupings. Controller query records preserve the flat HTTP contract and validation;
the payment adapter combines `TransactionQuery` with the contract path ID into `PaymentFilter`.

`ApiExceptionHandler` maps application/security failures and delegates framework failures to
`FrameworkExceptionResponses`. The latter retains framework status/headers and validation violations,
while sanitizing server errors and logging their request-scoped exception under an error ID.
The repository-to-entity wiring uses Spring Data JPA; separate PostgreSQL integration tests verify it
when the test database is available. This is a scaffold, not a completed end-to-end use case.

## Catalog seed boundary

The [operator runbook](docs/catalog-seeding.md) documents `catalog.seed`, a separate
non-web `seed-catalog` command, not an HTTP import or API-startup hook.
`CatalogSeedLoader` validates immutable packaged JSON and provenance; there is no runtime
CSV reader or dependency on the root `dish.csv`. Dry-run initializes no datasource,
Hibernate, Flyway or Quartz. It does not preflight catalog conflicts.
The early environment guard rejects command arguments and incompatible profiles;
apply requires an explicit boolean environment setting and pins migrations and effective
Hibernate schema validation. The main process closes the operator context and returns
nonzero on failure without exposing framework configuration causes.

Apply alone resolves `CatalogSeedApplier` and uses the normal datasource and complete
Flyway chain (including V11 image-source exclusivity and V12 seed guard/run metadata).
Its independent READ_COMMITTED transaction acquires the dedicated guard before the
marker check; first application locks catalog tables, rejects ID/name collisions,
and inserts the catalog and marker atomically. Same version/checksum is a no-write
return, preserving manager edits; a changed checksum or version is a conflict, not
an overwrite or upgrade. Migration commits are outside this catalog transaction.
Real PostgreSQL migration, locking, rollback, concurrency and schema-drift acceptance
remain unverified; see the [evidence report](../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md).

The external-image exception is limited to dish images, not signed or supporting
documents. The backend stores/returns HTTP(S) URLs but never downloads, proxies, checks
MIME types or verifies hotlink reachability. Existing attachment/object-storage behavior
is retained. Demo recipes, prices and frontend rendering are not certified by seed tests.

## Package responsibilities

All packages are below `mastercookvn.mastercookvn`. Keep a feature's controller, DTOs, service,
repositories and entities together. Split a feature internally only when implemented behavior warrants it.

| Package / service                   | Responsibility and source contract                                                                                                 | Prepared persistence entry points                                         |
| ----------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------- |
| `accounts` / `AccountService`       | Phone/password access, token lifecycle, customer linkage and internal accounts; UC-TK-01–03, BR02                                  | Account, Customer, RefreshSession, RefreshToken                           |
| `catalog` / `CatalogService`        | Categories, dishes, menu sets, ingredients, recipes and additional services; UC-DM-01–05, BR03–06                                  | DishCategory, Dish, MenuSet, Ingredient, Service                          |
| `settings` / `SettingsService`      | Effective public booking policy and manager settings; UC-DM-07, TS01–29                                                            | BusinessSettings                                                          |
| `booking` / `BookingService`        | Estimates, online/on-behalf orders, individual meal surveys, resource plans and whole-order acceptance; UC-DT-01–06, BR01–04, BR07 | Order, Meal                                                               |
| `contracts` / `ContractService`     | Contract issue/confirmation, meal addenda, cancellation and settlement orchestration; UC-HD-01–02, UC-HD-05–08, BR07–11            | Contract, Addendum                                                        |
| `payments` / `PaymentService`       | Online payment requests, verified notifications, manual receipts, refunds and allocations; UC-HD-03–04, BR08, BR10–11              | PaymentTransaction                                                        |
| `staffing` / `StaffingService`      | Staff, meal assignments and service progress; UC-NS-01–02, UC-VH-01, BR12                                                          | Staff, StaffAssignment                                                    |
| `inventory` / `InventoryService`    | Ingredient receipts, monthly counts/closing/reopening, price proposals and decisions; UC-KHO-01–04, BR05–06                        | IngredientPurchase, InventoryPeriod, PriceProposalBatch                   |
| `equipment` / `EquipmentService`    | Equipment catalog/stock, purchases, drafts, issue/counting and damage handling; UC-KHO-05–08, BR13                                 | EquipmentType, EquipmentPurchase, EquipmentIssue, EquipmentDamageHandling |
| `reporting` / `ReportingService`    | Read-only dashboards/reports and eligible meal reviews; UC-BC-01–03, UC-CS-01, BR14                                                | Review; permission-scoped aggregate projections                           |
| `attachments` / `AttachmentService` | Durable upload intents, purpose/actor validation, completed metadata and local S3-compatible storage                               | Attachment, internal upload intents                                       |
| `application`                       | Transport-neutral expected failures and explicit unimplemented-operation failures                                                  | None                                                                      |
| `api`                               | HTTP error translation, shared contract types, review OpenAPI/access metadata and CORS                                             | None                                                                      |
| `security`                          | Executable role policy, JWT signing/validation, live-account conversion and safe filter errors                                     | None                                                                      |
| `persistence`                       | Existing base entity, persisted enums/converters, selective repository base                                                        | None                                                                      |

Feature DTOs are application input/output contracts reused by MVC. They still carry validation and
OpenAPI annotations; this is intentionally not a framework-free domain core. Services must not depend
on controllers, `MultipartFile`, servlet requests, or HTTP status codes. Attachment uploads cross the
boundary as metadata plus an `InputStreamSource`. The service consumes it synchronously within the
request lifetime into a bounded 10 MiB buffer for digest/signature checks and repeatable SDK writes.

`EntityRepository` exposes only `findById` and `save`. It does not expose bulk deletion, unbounded
listing or bypass operations. Saving an entity does **not** enforce eligibility or workflow invariants.
Child rows such as recipe lines, payment allocations and equipment count lines do not receive generic
public CRUD repositories. Add focused child persistence/query methods with the owning use case;
existing mappings do not automatically cascade saves.

API enums and persistence enums remain separate. Map them explicitly when implementing a use case;
do not rely on ordinal conversion or serialize an entity directly.

## Domain services and cross-feature boundaries

The domain model names six domain responsibilities. Focused application collaborators implement
them under the feature-owned transactions described above; the diagram names are not additional
unimplemented generic services:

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

The S3-compatible adapter has real local round-trip evidence. The SePay bank-transfer adapter
authenticates its native callback with the configured API key before recording funds; deterministic
HTTP/concurrency tests are not actual SePay Test mode acceptance, which remains pending.
Never replace either adapter with a successful dummy. Before exposing this localhost application,
review operational readiness, provider acceptance and deployment-specific security.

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
  Basic/form login and Spring's default logout endpoint are disabled. Only a verified bearer JWT and
  successful live account/token-family checks establish authentication for a protected request.
- Anonymous protected requests return 401; authenticated but unauthorized requests return 403.
  Method authorization runs before the service call, but MVC argument binding/validation can fail first.
  Filters and MVC both use safe `application/problem+json` errors without exception details.
- `owner=true` remains a reminder, **not an ownership implementation**. Services must scope customer
  reads/writes to their linked profile and verify nested records. Internal role holders still need
  field/query-level restrictions (for example equipment compensation prices and dashboard blocks).
- Each bearer request checks the family against PostgreSQL, requires an `ACTIVE` account and reloads
  its assigned roles. Tokens do not contain authoritative role claims. Changes committed before a later
  request are therefore reflected without waiting for access-token expiry. This does not retroactively
  cancel an already executing request. Direct/background service calls are not protected by the controller
  gate. Record/field checks remain necessary.

### Phone/password login

`POST /api/v1/auth/session` implements the sign-in part of UC-TK-02, BR02 and TS27 in `api` only.
Both profiles map the route through `AuthenticationController`: `api` selects
`DefaultAuthenticationOperations`, while `api-review` selects `ReviewAuthenticationOperations` and
returns 501 without touching the DB. `AccountController` handles only account administration and
Customer queries through `AccountOperations` (`AccountService` or `ReviewAccountOperations`).
The thirteen account/authentication operations have explicit stable OpenAPI operationIds.
Registration returns 201 `LoginTokens` in `api`, implementing automatic sign-in in UC-TK-01.
Self-service password changes and the existing manager account operations are implemented in `api`.

`DefaultAuthenticationOperations.register` rejects authenticated callers and opens one normal
transaction across `AccountRegistrationService.register` and token issuance. The registration service
and `AccountSecurityAudit` require that existing transaction. Validation, Customer linkage, ACTIVE account
creation, CUSTOMER-only assignment, audit persistence, and token creation participate together.
Unexpected failures request rollback rather than leaving an intentionally partial registration.
Actual durable rollback and competing-writer behavior still require later database verification.

Customer lookup uses the canonical phone and a write lock. An absent profile is inserted with
`ON CONFLICT (phone) DO NOTHING`, followed by a locked reread. Matching trims/collapses Unicode
whitespace and ignores case without removing accents; a mismatch returns `CUSTOMER_PROFILE_CONFLICT`
without revealing or changing existing data. A matching profile retains its ID, exact stored name,
notes, address, and history; the stored name becomes the account display name.
Only named `accounts_phone_key` and `accounts_customer_id_key` failures become
`ACCOUNT_PHONE_CONFLICT`; unknown integrity errors remain safe 500 responses.
No failed transaction is continued after a constraint exception.

`AccountRoleAssignments.assignCustomer` is a focused stateless helper using the server-selected
CUSTOMER enum value. `AccountRoleChanges` handles internal-role replacement while preserving
the server-owned CUSTOMER relationship, manager invariants, audit and token revocation.
Migration V5 seeds six fixed roles without overwriting existing codes and adds `account_security_events`.
`AccountSecurityAudit` persists only actor/subject IDs, occurrence time, and the action code;
neither profiles nor credentials enter the audit. No default account/password is provisioned.
Automatic linking without OTP does not establish phone ownership; D1 name matching cannot prevent
impersonation by someone who knows the name. That approved specification risk remains explicit.

`GET /api/v1/auth/session` returns the current account in `api`. The application `CurrentAccount`
boundary obtains its ID through `SecurityCurrentAccount`, which accepts only an authenticated
`AccountPrincipal`, never a client-supplied body/query/header ID or an arbitrary username principal.
`DefaultAuthenticationOperations.current` delegates to `AccountLoginService.current`, which reloads the account and assigned roles in a read-only
transaction, rejects missing/non-ACTIVE/roleless accounts with a safe 401, and maps through `AccountViews`.
The response contains no password hash, failed-attempt counter or tokens, uses `Cache-Control: no-store`,
and does not create a token family or servlet session. The same route remains 501 in `api-review`.

- The phone lookup strips surrounding whitespace, spaces, parentheses and hyphens, and maps `+84` or
  `0084` to the local leading zero. It accepts 10–11 digit local numbers beginning with zero; account
  provisioning must store the same canonical format. This is syntax normalization, not phone verification.
  `AccountIdentityPolicy.normalizePhone` owns this stateless rule; login translates its typed
  `InvalidPhoneException` into the generic credential failure instead of exposing input-specific details.
- The implementation encodes the documented active/locked concepts as `ACTIVE` and `LOCKED` strings.
  Only `ACTIVE` may log in; unknown legacy statuses fail closed. No existing status strings are rewritten.
- Password hashes must use the `{bcrypt}` prefix. The encoder writes bcrypt cost 12 and accepts only bcrypt,
  not plaintext or `{noop}`. Missing/unsupported hash formats are configuration failures, not fallback
  plaintext checks. Bcrypt's 72-byte input limit is checked on UTF-8 bytes without truncation; all future
  password-writing operations must enforce it too. There are no seeded users or default credentials.
  `AccountIdentityPolicy.validateNewPassword` supplies the approved new-password policy: at least eight
  Unicode code points and at most 72 UTF-8 bytes, without trimming, Unicode normalization, or composition
  requirements. Violations use `PasswordPolicyViolationException`. Future password writers must call
  this policy when implemented; login deliberately does not apply its minimum to existing passwords.
- Unknown accounts, inactive/locked accounts and incorrect credentials receive the same typed
  `InvalidCredentialsException` (`401`, `INVALID_CREDENTIALS`). Unknown/locked accounts perform a dummy
  password check; this mitigates obvious timing differences, not a guarantee of constant-time requests.
  Correct credentials without any assigned roles also fail closed.
- Failed attempts are stored in `accounts.failed_login_attempts` by migration V2. Each login locks its
  account row for the transaction, serializing competing attempts. Expected credential failures do not
  roll back the counter update; unexpected failures still roll back. The current effective settings row
  supplies TS27, with the documented default of five when settings are not provisioned yet. The threshold
  failure sets `LOCKED`. There is no timer: the documented recovery is manager unlocking, which must reset
  the counter when that operation is implemented. Successful login resets consecutive failures.
- `DefaultAuthenticationOperations.signIn` holds one transaction across credential verification and
  token issuance, retaining the account write lock until completion. Expected credential failures
  commit failed counters; unexpected issuance failures roll back the whole sign-in transaction.
  Issuance rechecks the locked account and creates a token family. The response contains
  `accessToken`, `tokenType=Bearer`, `expiresIn` (seconds), `refreshToken`
  and the account projection. The security principal contains only the account ID; passwords/hashes are
  never returned or stored as authentication credentials.

Authentication abuse budgets are implemented; business-record ownership enforcement remains incomplete. Existing manager
administration/bootstrap code is separate from the self-service password-change implementation.
Keep deployment restricted until the remaining security controls and operational policies are reviewed.

### Self-service password changes

`PUT /api/v1/auth/password` resolves the account through `CurrentAccount`, never a client-supplied ID.
`AccountPasswordService.change` locks that account before its families and rechecks ACTIVE status and
nonempty roles. It verifies the exact current password, rejecting inputs above 72 UTF-8 bytes rather
than truncating them; existing short passwords remain eligible for verification.
The new password must satisfy `AccountIdentityPolicy` without trimming or normalization.

One service transaction writes the new hash, resets failed attempts, revokes every login family
including the current one, and records `CHANGE_PASSWORD` with account IDs/time/action only.
Success returns 204 without replacement tokens; the user must sign in again.
`400 CURRENT_PASSWORD_MISMATCH` changes neither the hash, failed counter nor families and does not
count as a TS27 login failure. The review implementation remains 501.

Unit/MVC tests cover exact password handling, trusted identity, both devices' old access rejection,
old refresh rejection, and fresh login. Spring-proxy tests establish transaction participation and
rollback advice, not real-database rollback durability or concurrent locking guarantees.

### JWT access and rotating refresh tokens

This transport is an explicit implementation choice, not a new business rule in the specification.
Access lifetime is 15 minutes; refresh families have a fixed 30-day lifetime from login. Refreshing
does not extend that deadline. These are technical authentication policies, not new TS business settings.

- JWTs use HS256 with a provisioned base64 signing secret of at least 32 cryptographically random bytes.
  `JWT_SECRET` is mandatory for `api`, with no development/default signing key. Issuer/audience are
  configured as `mastercookvn` / `mastercookvn-api`. Validation checks the signature, algorithm, issuer,
  audience, expiry and not-before timestamps without a grace period; keep server clocks synchronized.
  Claims contain account ID (`sub`), family ID (`sid`), unique token ID and timestamps, not phone,
  passwords or roles. Never commit or log the secret. Changing it invalidates existing access tokens;
  operational key rotation and multi-key rollout are not implemented.
- Refresh tokens are opaque, cryptographically random 256-bit credentials, not JWTs. Migration V3 adds
  `refresh_sessions` (one login family) and `refresh_tokens` (SHA-256 hashes only). Raw refresh values
  appear only in request/response JSON. Consumed hashes are retained to recognize replay.
- `POST /api/v1/auth/refresh` accepts `{"refreshToken":"..."}` without an access token. It first projects
  the account ID without loading entities, locks the account, then resolves and locks the family.
  It rereads the submitted token and verifies its family/account relationships after locking, consumes
  the token and returns a replacement pair atomically. Reuse of any
  consumed token revokes the whole family and returns `401 INVALID_REFRESH_TOKEN`; that revocation
  commits despite the expected failure. Revoked/expired families and inactive/roleless accounts cannot
  refresh. Storage failures roll back rather than returning fake success.
  Omit the `Authorization` header on refresh/logout: a supplied invalid or expired bearer token is
  rejected by the filter before even a public operation can run.
- `DELETE /api/v1/auth/session` accepts the same JSON shape without requiring an access token.
  It follows the same account-before-family lock order and rereads credential relationships before
  revoking that family; an unknown or disappeared credential is an idempotent 204.
  Refresh/logout facades add no outer transaction that could undo expected replay revocation.
  Because each bearer request checks
  family state, logout/replay also invalidate otherwise unexpired access tokens on later requests.
  This is intentionally not a database-free JWT design.
- `TokenLifecycleService.revokeAll` is an application primitive used by password/admin operations,
  not a new HTTP endpoint. It requires an existing transaction whose caller already holds the account
  write lock, then locks that account's families in ascending UUID order and revokes them.
- Clients must serialize refresh calls (single flight), discard each old refresh value and replace
  both credentials on success. A lost response followed by retrying the consumed value revokes the
  family, requiring login again; no retry grace window is invented. Keep tokens out of URLs, logs and
  browser `localStorage`. In-memory browser storage avoids persistent bearer-token storage but means
  losing login on reload; persistent client storage needs a separately reviewed design. JSON transport
  does not protect credentials from XSS. Use HTTPS outside isolated local development.
- The API neither creates nor restores authentication from servlet sessions/cookies. Access credentials
  are accepted only in `Authorization: Bearer <accessToken>`, not query/form parameters. CORS is
  noncredentialed and limited to configured origins; browser clients should omit cookies.
  `GET /api/v1/auth/csrf` and cookie-session login have been removed. CSRF is disabled only because this
  API accepts no automatically attached browser authentication credentials; reassess it if cookies,
  Basic authentication or any other ambient credential mechanism is introduced.
- Authentication cleanup runs under `api` only, one hour after startup and hourly after the previous
  run completes. `AuthenticationCleanupJob` invokes transactional `ExpiredAuthenticationCleanup`
  batches: at most ten batches of 500 families and ten batches of 500 counter rows per run.
  Only `expiresAt <= now` families qualify, including revoked ones; unexpired families retain consumed
  hashes. Children are deleted before parents in the same batch transaction. Failures stop that run,
  are logged with aggregate counts, and leave retry to the next scheduled run.
- V10 indexes expiry candidate selection. At most 500 candidates are chosen before locking families
  in UUID order with SKIP LOCKED; cleanup never acquires accounts after those locks. A competing
  worker may skip the whole candidate batch and stop even when later expired rows exist. This is
  an intentional bounded-work/lock-order tradeoff, not a guarantee of parallel throughput.
- Counter deletion retains windows for at least 24 hours after their configured end. Audit events
  are never purged. Cleanup tests cover boundary filtering, call ordering, SQL/schedule metadata,
  bounded job orchestration and instrumented transaction-advice decisions, not executed SQL,
  real multi-worker/refresh races, or durable database rollback.

### Authentication abuse budgets

`AuthenticationRateLimitFilter` is constructed only inside the API security chain, before bearer
validation, rather than registered a second time as a servlet filter. It protects the four public
credential operations, including decoded URL aliases. IP quota is consumed before reading at most
16 KiB of body, then valid canonical login phones consume their separate quota. Buffered bytes are
replayed unchanged to MVC. Explicitly non-UTF-8 credential JSON returns 415; malformed JSON still
consumes IP quota and reaches ordinary MVC validation.

`AuthRateLimitService` uses fixed 60-second windows: login 30/IP and 10/phone, registration 5/IP,
refresh 60/IP, logout 60/IP. These are configurable technical defaults, not TS27 account lockout.
V9 stores a unique keyed-HMAC bucket/window and a capped request count using a database upsert.
`AUTH_RATE_LIMIT_SECRET` is independently required; no raw phone/IP is stored in counter rows.
The connection peer is used instead of forwarded headers; proxy address rewriting needs an explicit
trusted-deployment review.

Quota operations use independent transactions with expected rate-limit exceptions committing their
counts. An exhausted IP cannot allocate a phone bucket. Safe 429 responses include remaining-window
`Retry-After` and no-store; store failures fail closed with safe 500/errorId. Unit/filter tests and
instrumented Spring transaction proxies establish orchestration and advice decisions only, not live
PostgreSQL atomicity, blocking, migration execution, or durable commits. Scheduled cleanup is described above.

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
  header-based mutations without CSRF, noncredentialed CORS and filter-chain problem responses.
- `ApiSecurityContextTest`: real application context (database autoconfiguration excluded for this test),
  controller proxies/metadata and denial of unclassified endpoints.
- `SecurityProfileTest`: incompatible `api` and `api-review` profiles fail startup.
- `AccountLoginServiceTest` / `LoginPasswordTest`: phone normalization, role loading, configured/default
  lock thresholds, reset behavior, generic credential failures and real password-hash verification.
- `AccountRegistrationTest` / `AccountSecurityAuditTest`: profile preservation, Unicode whitespace and
  accent-sensitive matching, fixed CUSTOMER assignment, named constraint translation, safe errors,
  and identity/time/action-only audit content.
- `RegistrationPersistenceContractTest`: conflict-safe Customer insert/locking metadata and V5 seed/audit
  script content. It does not execute the SQL or establish schema/runtime compatibility.
- `JwtTokenTest`: real signing/validation, claims/lifetime, issuer/audience/required timestamps and rejection
  of expired, tampered or incorrectly signed tokens.
- `TokenLifecycleServiceTest`: hash-only persistence, rotation, replay/expiry/lockout, fresh roles,
  account-before-family repository call ordering, post-lock credential binding, and all-family revocation.
- `AuthenticationTransactionTest`: actual Spring transaction proxies with an instrumented, database-free
  transaction manager establish one sign-in transaction, commit decisions for failed credentials/replay,
  rollback decisions for unexpected failures, mandatory caller transactions for `revokeAll`, and one
  registration transaction shared with token issuance, including signing/audit failure decisions.
- `TokenRepositoryContractTest`: required write-lock annotations, scoped account projections and ordered
  family queries. These checks do not execute queries or establish PostgreSQL lock/isolation behavior.
  The user deferred live-database execution for Task 4; Compose is available for later integration checks.
- `LoginFlowTest`: JSON token responses without cookies/sessions, real bearer validation, fresh-role/status
  conversion, registration 201 tokens/409 conflicts, refresh/logout HTTP shapes and redacted
  authentication-infrastructure failures. Registration, credential and token lifecycle services are mocked
  in this slice; separate unit/proxy tests cover their application behavior.
- `AccountLoginIT` (`-Pintegration-test`): real PostgreSQL query loading, committed failed-attempt updates,
  reset on success, competing failed logins, real token login/logout, committed replay revocation and
  competing refreshes. This requires the test DB; DB-free checks do not establish its transaction/concurrency
  guarantees.
- `ApiReviewContractIT` (`-Papi-review`): real review context and generated OpenAPI without a database.
- `RepositoryWiringIT` (`-Pintegration-test`): all prepared repositories load through real JPA;
  save/reload uses the existing PostgreSQL mappings. `DomainPersistenceIT` retains schema coverage.

These checks cover controller-level role authorization and the login milestone, not the full account lifecycle,
ownership/field-level authorization, business-rule correctness, payment authenticity, idempotency,
or capacity/concurrency safety. Those behaviors are intentionally absent.
