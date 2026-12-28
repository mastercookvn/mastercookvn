---
order: 42
---

# Implemented workflows

Implemented application behavior per feature, with the transaction/locking/idempotency guarantees.
The `api` profile implements all of this; `api-review` returns 501 for every application operation.
Layering and cross-feature rules are on [Architecture](./architecture). Unimplemented operations
fail explicitly; inject repositories and add transactions for real behavior, not unused wiring.

All money is exact `BigDecimal` (VND scale 0, decimal prices/quantities scale 6, ratios scale 8) and
business rounding is applied only at the documented boundary (whole-dong meal totals, nearest 500).
Business dates/months derive in `Asia/Ho_Chi_Minh`; monthly periods use `YearMonth`.

## Estimates (UC-DT-01)

`POST /api/v1/estimates` is public. It reads one effective settings snapshot for all meals, resolves
current serving dishes/menu sets and active services, and rounds only each final meal total. It
never writes orders, meals, contracts or reservations; delivery remains pending until survey. Fewer
self-selected dishes than recommended gives a warning, not a rejection. The same calculator prices
persisted surveys and the immutable content issued at acceptance.

Time4J `time4j-base:5.9.4` (LGPL-2.1-or-later) converts Vietnam lunar dates. D9 uses the Vietnam
start date, only normal lunar months, and the highest matching rate on food only. Rate changes
affect new estimates, not issued snapshots. Evidence: `MealPricingTest`,
`HolidaySurchargePolicyTest`, `BookingEstimateIT`.

## Order submission and scoped reads (UC-DT-02, part of UC-DT-06)

Online submission uses the authenticated account's customer profile; on-behalf submission requires
a consultant (or manager) and links the canonical phone without creating an account or replacing an
existing profile. A different existing name requires its matching `confirmedCustomerId`.

One transaction claims the actor/request key, checks the fingerprint, validates and prices every
meal, and saves one PENDING order with PLANNED meals and selection/price snapshots. It creates no
contract, staff assignment or equipment hold. Replays return the stored order without consulting
today's menu availability; changing the original request under the same key returns 409.
Short-menu warnings are recorded at submission, not recomputed from later catalog/settings changes.

Order list predicates constrain customers before pagination/counting. Foreign order/meal details
return 404. Operational meal readers receive the resource/schedule projection without prices,
dish/service lines, contact details or notes. Date filters use inclusive Vietnam calendar days;
sorting has an allowlist plus an ID tie-breaker. Draft price components retain exact decimal
arithmetic; only the final meal total is whole dong. Evidence: `BookingServiceIT`,
`BookingOwnershipIT`, `BookingConcurrencyIT`.

## Surveys and resource plans (UC-DT-03)

Consultants (including manager inheritance) may update only PLANNED meals belonging to PENDING
orders. Both commands lock the order before its meal and reread their states. Survey answers,
actor/time, agreed surcharge and working price change atomically; duplicate answer positions are
rejected. Each survey belongs to one meal. Delivery is distance-based, with no reference-radius
rejection. Repricing preserves the submitted dish/service amounts and applies one current policy
snapshot to delivery, holiday/agreed surcharges, tax and the final rounding. Repeating a survey
replaces its agreement rather than adding the previous surcharge again; issued documents are not
modified.

Equipment windows are entered manually and must cover service through its end plus the configured
cleaning buffer; they do not infer return routes or travel time. Staff demand and manual equipment
quantities are persisted, not reserved. Manual lines require distinct, active MANUAL equipment
types. Operational readers still receive no survey answers or financial/contact fields.
Evidence: `SurveyServiceIT`.

## Resource capacity and hold expiry (preparation for UC-DT-04)

Consultants can check all meals of an order together. Equipment demand uses the configured
basis/rate and reserve percentage (null reserve uses the policy default; zero remains zero).
Overlapping meals and existing valid holds consume capacity, including issued equipment without
double-subtracting the same physical stock. A minimum-stock warning is not itself a shortage.
Accepted orders use their stored equipment commitments, not subsequently edited catalog rates.

Staff checks include unnamed held demand, existing named assignments, inactive profiles, daily
hours split at Vietnam midnight and minimum rest between shifts. A named assignment covering its
meal's planned window is counted once. Suggestions remain advisory; checks do not assign people.

One database guard serializes reservation checks/writes, expiry and stock/staff capacity changes,
before order/contract/meal locks. The internal `ResourceAvailability.reserve` rechecks under that
guard and writes all temporary equipment/staff holds in the caller's transaction. It requires a
matching awaiting contract and deadline; the atomic issuance command creates that contract before
reserving.

Order/meal reads and capacity/preparation commands expire overdue temporary holds without relying
on a scheduler. Expired awaiting contracts/orders transition atomically; financial records remain
intact. Actual damage/loss is always recorded: existing commitments are retained and any resulting
shortage is exposed. New reservations that would exceed usable capacity are rejected. No
provider/storage calls or account-write locks occur inside the capacity protocol.
Evidence: `ResourceAvailabilityIT`, `ResourceCapacityConcurrencyIT`.

## Atomic acceptance and contract issuance (UC-DT-05, UC-HD-01)

`POST /orders/{orderId}/acceptance` requires `IssueContractInput` and returns `OrderView`; the
compatibility `POST /orders/{orderId}/contract` uses the same command and actor/key replay scope,
returning `ContractView`. Neither route commits acceptance without the contract and every hold.
Both remain consultant-only, with manager inheritance.

Preview validates the pending order, all surveys, serving catalog selections and agreed surcharges
without creating a contract or holds. Explicit surcharges must match the survey agreement; omission
retains that agreement. Issuance rechecks capacity under the shared guard and saves all meals'
snapshots, full effective policy, customer identity, terms and compensation prices in one
transaction. Content versions exclude generated IDs and deadlines. Signing/deposit use the same
24-hour hold; the separate seven-day quotation validity never extends it. Required deposit rounds
upward to whole dong.

Rejection records its actor/time/reason and cancels every meal without issuing a contract. Snapshot
envelopes are immutable; replay returns the original document despite catalog or policy edits.
Evidence: `ContractIssuanceIT`, `ContractIssuanceConcurrencyIT`.

## Confirmations, manual receipts and activation (UC-HD-02, UC-HD-04)

Customer confirmation checks the issued content version and authenticated customer.
Consultant-recorded paper confirmation requires a completed `SIGNED_CONTRACT` attachment. A
confirmation never extends the deposit deadline. Contract details and paginated lists apply
customer ownership before counts; transaction queries use the contract's ownership and inclusive
Vietnam dates.

Accountants record successful cash/bank-transfer receipts with an actor-scoped idempotency key and
globally unique reference. Allocations must sum exactly to the receipt and belong to the same
contract. The server classifies required-deposit and prepayment portions and checks issued deposit
bounds and meal obligations. Required deposit is distributed proportionally in whole dong, with
largest remainders and UUID ties, so the meal thresholds sum exactly to the issued contract
threshold.

Confirmation and receipt recording both invoke guarded activation in their transaction. Only
current confirmation plus sufficient total **and per-meal** deposits before the deadline activates
the contract, confirms meals and promotes holds. Either order of arrival works; concurrent requests
cannot double collect or activate twice. Issued content stays immutable while returned status and
balances are current. Expired receipts remain recorded and create refund obligations without
restoring holds; expiry also classifies earlier receipts as refund due.

Deferred database constraints validate successful transaction totals at commit, including both
sides of moved allocations. Evidence: `ContractActivationIT`, `ManualPaymentIT`,
`ContractFinancialQueriesIT`, `ContractActivationConcurrencyIT`.

## Online payments (UC-HD-03)

Two adapters exist:

- **SePay Payment Gateway Sandbox** (teaching deployments, demo-only configuration): signed
  checkout behind the **Thanh toán** button with a separate IPN endpoint at
  `/api/v1/payments/sepay/sandbox/ipn` authenticated by `X-Secret-Key`. See
  [SePay sandbox](./sepay-sandbox) for configuration, migration/isolation rules and teacher
  acceptance. Gateway requests use `SEPAY_SANDBOX` channel identity (V33); sandbox IPNs cannot fund
  legacy requests.
- **Legacy SePay bank-transfer QR** (only when gateway mode is disabled): a locally composed
  `vietqr.app` QR URL, no outbound provider request inside a transaction, and webhook recording at
  `POST /api/v1/payment-notifications` with `Authorization: Apikey <configured-key>`. Provider
  event IDs and bank references are unique; concurrent delivery cannot duplicate money. Unknown
  references or mismatched amounts are rejected, not treated as successful payments; real unmatched
  funds reconcile through the accountant's evidenced manual-payment workflow. Set
  `SEPAY_ACCOUNT_NUMBER`, `SEPAY_BANK` (a `vietqr.app` bank identifier) and
  `SEPAY_WEBHOOK_API_KEY`; missing configuration fails closed.

Both adapters store request identity, owner, fixed reference and proposed allocations; refunds use
the current retained obligation and successful allocations; expired-contract funds and amounts
exceeding remaining obligations create refund obligations without reviving capacity. Addendum QR
requests use the validated same-contract meal and outstanding supplemental deposit. Actual Test
mode acceptance remains a separate external step; deterministic tests are not provider acceptance.

## Refund ledger and current refund due (UC-HD-07)

Accountants record completed cash/bank refunds with a completed `REFUND_EVIDENCE` attachment. The
server rejects future timestamps, duplicate references, duplicate/foreign meal allocations,
incorrect allocation totals and amounts above the current per-meal refund due. The capacity guard
and canonical contract/meal locks serialize refund checks with receipts, cancellations and other
refunds; repeating a request returns its original ledger record. No original receipt is edited.

Refund due is recomputed from successful payments minus successful refunds and the applicable
obligation. Cancelled meals use their retained cancellation amount plus agreed additional charges;
confirmed equipment compensation is included; expired contracts have no service obligation. Only
positive amounts are counted and paginated, using independently aggregated money and compensation
to avoid multiplying allocation rows. Late money for cancelled meals or terminal contracts remains
recorded and increases the amount still to reconcile; it never revives a meal or hold.
Evidence: `RefundServiceIT`, `RefundConcurrencyIT`.

## Cancellation and no-show (UC-HD-06)

Cancellation runs under the capacity guard and order/contract/meal locking protocol. Pending orders
without a contract support whole-order withdrawal only. If all selected meals have no remaining
paid funds, the request cancels them immediately without staff approval. Otherwise it returns an
immutable 15-minute preview: confirmation checks expiry, ownership, current ledger/obligation/
service dependencies and the original request timestamp. Changed dependencies require a new
preview; confirmed requests replay without applying twice.

The pure policy computes each meal independently using exact 30-day/15-day instants, remaining net
paid allocations and the current meal value under the issued minimum-deposit policy. Excess
prepayment is fully refundable; no-show retains the mandatory-deposit basis and records agreed
additional charges separately rather than billing food again. Only a consultant can record no-show,
from the meal start onward.

Cancellation releases unissued equipment and unnamed staffing holds, cancels named assignments and
open addenda, but preserves issued equipment, physical stock and cleaning windows. Count/return
remains possible for a cancelled meal. Actual refunds remain a separate recorded workflow;
cancellation snapshots do not fabricate refund transactions. Evidence: `CancellationPolicyTest`,
`CancellationServiceIT`, `CancellationConcurrencyIT`.

## Meal addenda (UC-HD-05)

Consultants can preview/create table or dish replacements for an active contract's confirmed meal.
Dish changes require at least five days; table changes require three. Reductions are cumulative
against the original signed table count. An increase above three tables requires an additional half
of the positive value increase. Existing dish prices and the original document remain immutable;
replacement prices are explicitly agreed by the consultant.

One open addendum per meal. Creation/replay uses an actor/key fingerprint. Consent binds the
content version; paper evidence must be a completed `SIGNED_ADDENDUM` attachment. Supplemental
funding is incremental from the net amount already received when the proposal was created; both
manual receipts and online allocations support it. Confirmation and funding may arrive in either
order. The guarded transaction rechecks eligibility, content and capacity before changing the
working meal, its unissued equipment holds and live obligations exactly once.

Receipts recorded when capacity/eligibility was later lost remain in the ledger; such an addendum
exposes `applicationIssue` and stays unapplied for consultant resolution. Cancelling an unapplied
addendum never releases the original contract's holds or removes payment/confirmation history.
Evidence: `AddendumServiceIT`, `AddendumConcurrencyIT`.

## Attachments

Uploads are limited to 10 MiB and checked against JPEG/PNG/WebP signatures for dish images or
JPEG/PNG/PDF for documents. Managers upload images, consultants upload signed documents and
accountants upload payment/refund evidence (manager inheritance). Metadata is readable by its
uploader or a manager; referencing workflows must independently authorize the record and validate
the attachment purpose.

A short transaction registers the durable upload intent (actor/request key, purpose, SHA-256
digest, validated metadata, stable object key). Network upload occurs without a database
transaction; a second transaction creates completed metadata. Retries with identical content reuse
the object key; changed content/purpose/metadata under the same key conflicts. Failed uploads leave
the intent pending — retry the original request to reconcile. There is no automatic expiry of
pending intents.

Start the local object storage (not the application database) with the root compose:

```sh
docker compose up -d --wait rustfs
docker compose up -d rustfs_bucket
```

The S3 API binds `127.0.0.1:19000` by default (`STORAGE_PORT` changes it); environment variables
and the intentional public-bucket risk are documented on [development](./development).
`ObjectStorageSmokeIT` (with `STORAGE_SMOKE=true`) is the real round-trip check.
Evidence: `AttachmentServiceIT`.

## Staffing (UC-NS-01, UC-NS-02)

**Profiles.** HR managers (with manager inheritance) manage independent staff profiles: canonical
unique phones, filtered pagination, deactivation that preserves assignment history, linked accounts,
Customers and refresh families. A profile does not create or modify an account, Customer, role or
token family; optional account links cannot belong to another account.

**Assignments.** Commands acquire the capacity guard before the order/contract/meal and canonical
staff locks. Only active profiles in the selected position can receive a new assignment for a
CONFIRMED meal. Arrival is at least TS18 hours before service; working durations are split at
Vietnam midnight for TS20, and TS21 rest is checked against both preceding and following shifts.
Named assignments cannot consume capacity already promised as unnamed staff holds to another meal —
the post-write check uses the same staff-capacity solver under the guard. Removal marks CANCELLED
instead of deleting history. Suggested headcounts are not enforced as minimums.
Evidence: `StaffProfileIT`, `StaffAssignmentIT`, `StaffAssignmentConcurrencyIT`.

**Service progress (UC-VH-01).** Consultants/storekeepers advance an active-contract meal from
`CONFIRMED` to `PREPARING`, then `SERVING`. Finishing enters `AWAITING_COUNT` only when equipment
was physically issued; otherwise `AWAITING_SETTLEMENT`. Skipping or reversing steps is rejected.
Actor/time and an immutable transition event are recorded atomically; actor/key replay returns the
original result. Evidence: `MealProgressIT`.

## Equipment (UC-DM-05, UC-KHO-05–08)

Purchases, damage handling and counts are idempotent per aggregate via persisted `Idempotency-Key`
columns (V6); issue confirmation and draft cancellation replay by state. Stock changes lock
`equipment_types` rows in ascending id order. Stock for a confirmed count and the cleaning window
follow BR13/TS19: returned reservations stay active (`issued=false`) until their window ends.

`GET /api/v1/meals/{mealId}/equipment-issue-plan` reads held quantities by equipment type ID for
storekeepers without creating a draft, including manual quantities and an empty map for a meal
without reservations. Drafts own editable revisions and cancellation under one issue identity per
meal; a cancelled draft can be revised without creating a second physical issue, and every
draft/cancellation/issue snapshot is retained with ordered revision, actor and time (V28). Counting
retains the cleaning window, preserves a cancelled meal's status and uses signed compensation
prices retained per issue line, including zero, not mutable catalog prices; a missing snapshot
price is reported and blocks confirmation.
Evidence: `EquipmentServiceIT`, `EquipmentWorkflowIT`, `EquipmentCountConcurrencyIT`,
`EquipmentConcurrencyIT`.

## Ingredient inventory (UC-KHO-01–04)

`InventoryService` delegates to purchase records/changes, period counting, closing/reopening and
price proposals; `InventoryLedger` builds a month's stock picture. Every purchase change, count,
closure and reopening locks `inventory_periods` rows (draft row first with
`insert ... on conflict do nothing`); months are always locked earlier-to-later. A purchase change
in a month awaiting closure returns that period to draft, and only the latest closed period can be
reopened. Purchases, closures and price decisions persist their `Idempotency-Key` (V13); reopening
stores it on `inventory_period_events`.

Price proposal batches are unique per month: scheduled at 00:05 on the 1st (Vietnam time) under
`api`, with `POST /price-proposal-batches/current` sharing the same operation. Suggested prices use
the target food cost and TS26 rounding unit in effect at each calculation, falling back to
`app.business-defaults.*` until settings exist.

Monthly closing reads served dish revenue by the meal's Vietnam start month, not payment date;
cancelled service value, cash, services, tax and compensation do not contribute. Closing is refused
while a meal of the month is unfinished; zero revenue leaves the food-cost ratio undefined. Closing
and reopening acquire the shared source guard before ascending period locks. V30 preserves the
prior closing totals and ingredient valuations in `inventory_period_events.closing_snapshot` before
clearing working values. Accepting a positive actual food-cost target requires an explicit manager
command — closure itself never changes settings. Evidence: `InventoryServiceIT`,
`InventoryWorkflowIT`, `InventoryConcurrencyIT`.

## Effective business settings (UC-DM-07)

`GET /api/v1/booking-policy` exposes only customer-facing parameters. Read-only
`GET /api/v1/operational-policy` exposes effective staffing and equipment-count parameters
(TS18, TS20–TS25) to HR managers, storekeepers and manager inheritance, omitting food-cost and
security settings. Manager-only `GET`/`PUT
/api/v1/business-settings` read and append effective settings versions; existing rows and issued
contract snapshots are not rewritten. Invalid ranges or incomplete, duplicate, decreasing refund
tiers are rejected before persistence; tiers must cover day zero. Before the first saved version,
documented defaults apply; the initial tax ratio comes from `BUSINESS_DEFAULT_TAX_RATE` (local
fallback `0`), holiday/Tet ratios default to `0.10`/`0.20` with V14 backfill. `referenceRadiusKm`
is display-only.

Managers can explicitly accept a closed period's positive actual food cost with
`POST /api/v1/business-settings/food-cost-acceptances/{month}` and `Idempotency-Key`. It appends a
settings version effective immediately, copying every other current value unchanged. Reopening/
reclosing that source marks the provenance outdated; it does not undo an applied target. There is
no future-month scheduler. V31 records provenance and a database-generated settings revision;
already issued documents retain their original snapshot. Manual updates and acceptance take the
same source guard before period/settings writes. Evidence: `SettingsServiceIT`,
`TargetFoodCostAcceptanceIT`, `TargetFoodCostConcurrencyIT`.

## Reviews (UC-CS-01)

One review may be recorded for each `COMPLETED` meal, by its owning customer or an authorized
consultant; `enteredById` records the actual caller. Ratings must be 1–5. There is no edit, delete,
anonymous review feed or marketing-publication endpoint. `POST /api/v1/meals/{mealId}/review`
requires an `Idempotency-Key`; the same actor/key/payload replays the original review, changed
content conflicts, and the unique meal constraint remains the database backstop. State and
ownership checks run under the shared guard and canonical order/meal locks. Detail reads are
owner/consultant/accountant scoped; the accountant-only list filters by Vietnam service date,
rating and event type before counting and pagination. Evidence: `ReviewServiceIT`,
`ReviewConcurrencyIT`.

## Dashboards and reports (UC-BC-01–03)

Dashboard counts and item pages use the same filtered SQL sources. Roles receive only their
documented blocks; multiple roles form a distinct union, the branch manager receives all 14 blocks,
and unauthorized blocks are rejected before their queries run. Expired holds are cleaned under the
existing capacity protocol. Deposit alerts include an underfunded individual meal even when the
contract's aggregate deposit has been paid.

Financial reports distinguish served meal revenue from cash receipts/refunds. Meal components use
the Vietnam service date; money uses transaction dates, compensation uses confirmed count dates,
and cancellation retention stays separate. Independent aggregates prevent child joins from
multiplying allocations. DAY/MONTH grouping, exact event-type filters, allowlisted sorting and
full-filter totals apply before bounded pagination.

Food-cost reports expose recorded CLOSED-period values; unfinished periods remain undefined, not
zero. Equipment reports show current physical balances plus separately aggregated purchases,
confirmed damage/loss and restore/dispose actions — not historical stock snapshots. Booking
statistics count orders distinctly and leave cancellation rates/average ratings undefined when
their denominator is zero. Reports remain internal; there is no public feed or PDF/Excel export.
Evidence: `ReportingServiceIT`, `ReportingAuthorizationIT`.

## Demo-role login (`api` only)

An approved public learning-only exception: `GET /api/v1/demo/roles` lists mappings and
`POST /api/v1/demo/session/{role}` issues normal tokens after locking the record, checking `ACTIVE`
status and the actual role. Roles map to existing account UUIDs via `app.demo.accounts.<ROLE>`;
missing mapping returns `404 DEMO_ROLE_NOT_CONFIGURED`, unavailable account returns
`409 DEMO_ACCOUNT_UNAVAILABLE`. Never auto-create managers or grant roles. Visitors receive the
account's full real permissions, locally and when deployed. Swagger toolbar tokens stay in page
memory; sign-out/role-switch revokes the family through the ordinary logout API. Keep this
deliberate passwordless exception separate from ordinary phone/password authentication and absent
from `api-review`.
