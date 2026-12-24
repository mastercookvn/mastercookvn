# Local backend acceptance

Scope: the approved **local** catering backend plan, not production rollout.
Work was performed inline on `main`, without delegated reviews, worktrees, database resets
or changes to tracked Metals files. Review was by the implementing author, not an independent reviewer.

## Status and evidence boundary

- A1–A5, B1–B3, C1–C6, D1–D6 and E1–E4 are committed and verified.
- E5's five real-bearer HTTP journeys and all final parent gates passed on 2026-12-21.
- C7's SePay adapter is committed and locally tested. An actual SePay Test mode callback was
  verified on 2026-12-22: a 100,000 VND payment succeeded, activated its contract and confirmed
  both meals and equipment holds. Exactly one provider event/receipt and 100,000 VND of
  allocations were observed. A well-formed callback with an invalid key returned 401.
  **Provider retry deduplication and late-payment acceptance remain pending; C7 is not fully closed.**
  The owner authorized a temporary callback-only Tailscale Funnel; other API paths returned 404.
  No deployment credentials are included in this repository.
- Final E5 evidence: 451 unit tests, 308 integration tests including the real storage smoke,
  14 API-review tests, PMD zero and 632 Java files clean. Full integration took 7m42,
  API review 2m18 and backend-check 1m12. No failures, errors or skipped tests.
- Intentional `Review*Operations` implementations return 501 in DB-free `api-review`.
  Application workflows must not select those implementations in `api`.

The final fixture authenticates a safely seeded manager and registers its own customer through
the public API. Catalog, equipment purchasing, staff, submission, survey, planning, acceptance,
consent, money, service, recovery, cancellation, refunds, reviews and inventory operations use HTTP.
No SQL changes business status to skip a transition. Controlled time advances only for expiry.
Read-only SQL assertions inspect stock, holds and audit rows.

The five `BackendCompletionIT` scenarios are:

1. `multiMealServedJourneyReconcilesAllLedgers`: two served meals, assignments, physical issue/count,
   receipts, closure, review and exact served/cash reporting totals.
2. `addendumAndPartialCancellationJourneyReconciles`: immutable consent, working-value increase,
   one cancelled retained obligation and completion of the remaining served meal.
3. `expiredContractLateFundsRequireRefundNotCapacity`: expiry, actual manual receipt, real uploaded
   refund evidence and refund, with no resurrection of capacity.
4. `cancelledAfterIssueStillCountsAndSettles`: cancellation preserves issued stock and cannot
   auto-close until physical recovery completes; the meal remains CANCELLED.
5. `twoMonthCloseReopenAndReportsRemainConsistent`: exact weighted ingredient values, two sequential
   closings, latest-first reopening, invalidated report metrics and retained closing evidence.

These are rollback-isolated HTTP integration tests. Flushing and clearing between successful
requests reproduces commit visibility without claiming independent transactions. Feature-specific
concurrency tests separately exercise committed competing requests.

## Repeatable environment and commands

Run from the repository root. Java and Maven run on the host. Use a **dedicated test database**,
not the application database. This session's existing test service binds loopback port 15433:

```sh
TEST_DATABASE_PORT=15433 docker compose -f backend/compose.yaml up -d --wait postgres
```

Root Compose's `rustfs` and `rustfs_bucket` services provide the local public assets bucket:

```sh
docker compose up -d --wait rustfs
docker compose up -d rustfs_bucket
```

Do not start unrelated Compose services or remove their volumes. The test port is configurable;
the documented default 5433 may belong to another project. Set these environment variables locally:

| Purpose                       | Variables                                                                                                   |
| ----------------------------- | ----------------------------------------------------------------------------------------------------------- |
| Dedicated test database       | `TEST_DATABASE_URL`, `TEST_DATABASE_USERNAME`, `TEST_DATABASE_PASSWORD`                                     |
| Normal application datasource | `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`                         |
| Normal API authentication     | `JWT_SECRET`, `AUTH_RATE_LIMIT_SECRET`: independent base64 secrets of at least 32 bytes                     |
| S3-compatible writes          | `STORAGE_ENDPOINT`, `STORAGE_BUCKET`, `STORAGE_ACCESS_KEY`, `STORAGE_SECRET_KEY`, optional `STORAGE_REGION` |
| Anonymous attachment reads    | `STORAGE_PUBLIC_BASE_URL`                                                                                   |
| Required real storage smoke   | `STORAGE_SMOKE=true`                                                                                        |
| Actual SePay acceptance       | `SEPAY_ACCOUNT_NUMBER`, `SEPAY_BANK`, `SEPAY_WEBHOOK_API_KEY`                                               |
| Explicit initial tax policy   | `BUSINESS_DEFAULT_TAX_RATE`                                                                                 |

For this isolated database the URL is `jdbc:postgresql://localhost:15433/mastercookvn_test`.
The storage write endpoint is `http://localhost:19000` and public base is
`http://localhost:19000/assets`. Keep secrets in operator-controlled environment configuration,
not committed files or command arguments. The default local tax value is not a statutory-rate claim.

Run sequentially, never concurrent Maven processes sharing `backend/target`:

```sh
just backend::format
./mvnw -B -ntp -pl backend -am -Pintegration-test -Dit.test=BackendCompletionIT verify
STORAGE_SMOKE=true ./mvnw -B -ntp -pl backend -am -Pintegration-test verify
./mvnw -B -ntp -pl backend -am -Papi-review verify
just backend::check
```

Every command must exit zero with its selected tests actually executed; test success before
a PMD/format failure is not a passing gate. An unconfigured skipped storage smoke is not acceptance.
The complete suite migrates a fresh schema and validates the existing test schema; applied
migrations must not be rewritten. Do not use a database reset to hide a failure.

For ordinary local API startup, configure the normal datasource and both authentication secrets,
then use the `api` profile described in [README.md](README.md). Provision the first manager only
through its documented non-web `bootstrap-admin` command and private password file. There is no
default manager. Never combine `api`, `api-review` or operator profiles.

### Fixture cleanup and public storage risk

The HTTP fixture rolls back its business transaction. Its separately committed manager seed and
upload intent are cleaned only by their exact owned IDs. Completed refund evidence is a real
S3-compatible object; cleanup deletes that exact object and its upload/attachment records before
the manager. No bucket is emptied and no shared account, rate history or global manager guard is reset.
Feature concurrency fixtures similarly remove only their owned records. If interrupted, inspect
their recorded IDs before any manual cleanup; do not issue broad deletes.

The specification intentionally uses a public bucket, including signed documents and proofs.
Knowing an object URL permits anonymous reads. This is a documented privacy risk, not an assertion
that public evidence storage is appropriate for deployment.

## All 38 use cases

Each row identifies decisive automated evidence, not an assertion that tests prove every possible
execution. UC-DM-06 is retired and must not be recreated.

| Use case  | Local evidence                                                                                                                  | Acceptance                                     |
| --------- | ------------------------------------------------------------------------------------------------------------------------------- | ---------------------------------------------- |
| UC-TK-01  | `AccountLifecycleIT`, `BackendCompletionIT`                                                                                     | Local                                          |
| UC-TK-02  | `AccountLoginIT`, `AccountLifecycleIT`                                                                                          | Local                                          |
| UC-TK-03  | `AccountServiceIT`, `BusinessApiAuthorizationIT`                                                                                | Local                                          |
| UC-DM-01  | `CatalogServiceIT`, `CatalogConcurrencyIT`                                                                                      | Local                                          |
| UC-DM-02  | `CatalogServiceIT`, `CatalogConcurrencyIT`                                                                                      | Local                                          |
| UC-DM-03  | `CatalogServiceIT`, `RecipePricingTest`                                                                                         | Local                                          |
| UC-DM-04  | `CatalogServiceIT`                                                                                                              | Local                                          |
| UC-DM-05  | `EquipmentServiceIT`                                                                                                            | Local                                          |
| UC-DM-07  | `SettingsServiceIT`, `TargetFoodCostAcceptanceIT`, `TargetFoodCostConcurrencyIT`                                                | Local                                          |
| UC-DT-01  | `MealPricingTest`, `HolidaySurchargePolicyTest`, `BookingEstimateIT`                                                            | Local                                          |
| UC-DT-02  | `BookingServiceIT`, `BookingConcurrencyIT`, `BackendCompletionIT`                                                               | Local                                          |
| UC-DT-03  | `SurveyServiceIT`, `BackendCompletionIT`                                                                                        | Local                                          |
| UC-DT-04  | `ResourceAvailabilityIT`, `ResourceCapacityConcurrencyIT`                                                                       | Local                                          |
| UC-DT-05  | `ContractIssuanceIT`, `ContractIssuanceConcurrencyIT`, `BackendCompletionIT`                                                    | Local                                          |
| UC-DT-06  | `BookingOwnershipIT`, `ContractFinancialQueriesIT`                                                                              | Local                                          |
| UC-HD-01  | `ContractIssuanceIT`, `BackendCompletionIT`                                                                                     | Local                                          |
| UC-HD-02  | `ContractActivationIT`, `ContractActivationConcurrencyIT`                                                                       | Local                                          |
| UC-HD-03  | `OnlinePaymentIT`, `OnlinePaymentConcurrencyIT`, `SePayWebhookHttpIT`; actual Test mode delivery/activation verified 2026-12-22 | **Provider retry/late-payment checks pending** |
| UC-HD-04  | `ManualPaymentIT`, `ContractActivationConcurrencyIT`, `BackendCompletionIT`                                                     | Local                                          |
| UC-HD-05  | `AddendumServiceIT`, `AddendumConcurrencyIT`, `BackendCompletionIT`                                                             | Local                                          |
| UC-HD-06  | `CancellationServiceIT`, `CancellationConcurrencyIT`, `BackendCompletionIT`                                                     | Local                                          |
| UC-HD-07  | `RefundServiceIT`, `RefundConcurrencyIT`, `BackendCompletionIT`                                                                 | Local                                          |
| UC-HD-08  | `SettlementServiceIT`, `SettlementWorkflowIT`, `SettlementConcurrencyIT`                                                        | Local                                          |
| UC-NS-01  | `StaffProfileIT`, `BackendCompletionIT`                                                                                         | Local                                          |
| UC-NS-02  | `StaffAssignmentIT`, `StaffAssignmentConcurrencyIT`, `BackendCompletionIT`                                                      | Local                                          |
| UC-VH-01  | `MealProgressIT`, `BackendCompletionIT`                                                                                         | Local                                          |
| UC-KHO-01 | `InventoryServiceIT`, `InventoryConcurrencyIT`, `BackendCompletionIT`                                                           | Local                                          |
| UC-KHO-02 | `InventoryWorkflowIT`, `BackendCompletionIT`                                                                                    | Local                                          |
| UC-KHO-03 | `InventoryWorkflowIT`, `InventoryConcurrencyIT`, `BackendCompletionIT`                                                          | Local                                          |
| UC-KHO-04 | `InventoryServiceIT`, `InventoryConcurrencyIT`, `WeightedPurchasePriceTest`                                                     | Local                                          |
| UC-KHO-05 | `EquipmentServiceIT`, `BackendCompletionIT`                                                                                     | Local                                          |
| UC-KHO-06 | `EquipmentWorkflowIT`, `EquipmentConcurrencyIT`, `BackendCompletionIT`                                                          | Local                                          |
| UC-KHO-07 | `EquipmentCountConcurrencyIT`, `EquipmentWorkflowIT`, `BackendCompletionIT`                                                     | Local                                          |
| UC-KHO-08 | `EquipmentServiceIT`                                                                                                            | Local                                          |
| UC-CS-01  | `ReviewServiceIT`, `ReviewConcurrencyIT`, `BackendCompletionIT`                                                                 | Local                                          |
| UC-BC-01  | `ReportingAuthorizationIT`                                                                                                      | Local                                          |
| UC-BC-02  | `ReportingServiceIT`                                                                                                            | Local                                          |
| UC-BC-03  | `ReportingServiceIT`                                                                                                            | Local                                          |

## Owner decisions and remaining work

The [master plan](../docs/superpowers/plans/2026-12-17-backend-completion.md) is the decision register:
immediate unpaid cancellation; 15-minute immutable paid previews with state-version revalidation;
whole-order-only pre-contract withdrawal; immediate explicit food-cost acceptance with outdated
provenance rather than rollback; one audited equipment-issue identity; SePay bank-transfer QR;
atomic acceptance/issuance through both compatible routes; cancelled terminal contracts remain
CANCELLED; fixed holiday/Tet dates and snapshotted rates. These are approved scope, not new defaults.

Actual delivery evidence (2026-12-22, dedicated test database): payment request
`21d16e16-c29b-434e-a0e6-68eccbb05fdd` produced transaction
`601daf1b-7a86-482e-b471-bf0fbeb71dec` for contract
`15fdcbdf-e24b-4966-a99d-c0a0db1b8721`. Authenticated API reads showed SUCCEEDED/ACTIVE;
scoped database reads showed one provider event, one successful receipt, exact 100,000 VND
receipt/allocation totals, two CONFIRMED meals and two CONFIRMED equipment reservations.
The test operator and fixtures are recorded privately outside the repository for scoped cleanup;
no account credentials, bank account number, webhook secret or bearer token is committed.

Remaining external acceptance: resend the same successful provider event to establish retry
deduplication, and deliver a separate late payment to establish refund/no-hold-revival behavior.
Record provider/ledger evidence before closing C7. Deterministic repository tests do not replace
those provider checks. The temporary forwarding proxy/backend are session processes, not an
installed service; start them explicitly when needed and disable forwarding after testing.
Do not open additional tunnels or public services without explicit authorization.

Before any deployment, separately review HTTPS/trusted proxies, token persistence and XSS,
no-OTP phone/name impersonation, public attachments, retention/backup/restore, operator recovery
and secret rotation. There is no production-readiness claim or automatic push/merge authorization.
