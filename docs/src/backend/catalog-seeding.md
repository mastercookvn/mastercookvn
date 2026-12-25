---
order: 47
---

# Demo catalog operator runbook

This is an explicitly invoked demo/test operation, never automatic on normal startup. The approved
design implements BR03/BR04 and UC-DM-01/03 without changing pricing policy. Read the release evidence report
`docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md` before
delivery. Historical evidence reports a catalog-only apply and no-op rerun on PostgreSQL 18; it
does not establish that older packaged checksums match every existing database marker — do not
rewrite markers to make them match.

## Target approval

The `seed-catalog` profile may target an **owner-approved demo database**: an isolated disposable
database, an approved restored copy, or the deployed homelab demo database (`mastercookvn`) with
the owner's explicit approval. Reusing the deployed API datasource and `postgres-credentials`
Secret on the homelab is allowed in that case; inject credentials through Secret references or
environment variables, never command-line arguments or logs. Never apply to production or to a
database with unclear provenance. Run the relevant PostgreSQL integration tests when changing
seeding code or data, and perform the read-only target preflight below before every apply.

## Datasets

Four packaged datasets exist under `src/main/resources/catalog-seed/`; each applies idempotently
against a version/checksum marker. Dataset selection uses `APP_SEED_CATALOG_DATASETS`
(comma-separated, case-insensitive; blank entries, unknown names and duplicates fail closed; omit
for all four). An unselected dataset prints `SKIPPED` — its marker, data, checksum and version are
not checked or changed. Dependencies are checked before writes: `foodCost` requires `catalog`,
`showcase` requires `catalog` and `operations`, present in the database or selected in the same
apply. A missing dependency fails with `MISSING_DEPENDENCY` before any selected dataset is written.

**`catalog-v1`** — 200 source rows: 5 categories, 222 ingredients, 195 dishes, 1,507 recipe lines.
Quantities and selling prices are samples for a standard 10-person table; ingredient prices,
recipe correctness, nutrition, allergens and market prices are **not expert-verified** — do not
use this as a commercial quote.

```text
checksum: cd5a761d38eb8ce889a5234dacebfd2aa007c7bc787ada2f25b751fbd7576c8b
(earlier release: 9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796)
```

Markers created by the earlier release remain valid as history; the seed never edits them. If an
existing target has earlier markers with a different checksum, leave those datasets unselected and
add only the missing dataset(s) after preflight (e.g. `APP_SEED_CATALOG_DATASETS=showcase`). Do
not assume either checksum is installed; inspect markers read-only first. The manifest records
original source and curated-file hashes; provenance records every source-row mapping, merges,
corrections, recipe assumptions and price decisions. The original root `dish.csv` is unchanged and
is not runtime input; the command only reads packaged JSON, never arbitrary CSV or operator data
directories. Do not format, regenerate or hand-edit released JSON to bypass a checksum failure.

**`operations-v1`** — four equipment types across `PERSON`/`SETUP_TABLE`/`MEAL`/`MANUAL`, eleven
unlinked active staff profiles (phones `0918000001`–`0918000011`, fictional), and three active
catering services with illustrative prices (dọn dẹp 800,000 VND/lần, trang trí cổng 1,500,000
VND/gói, karaoke 1,200,000 VND/gói). Initial equipment stock has owned equal to ready. No
accounts, roles, settings, menu sets or workflow records are created.

**`food-cost-v1`** — a fixed demo dated **2026-12-29** (hardcoded, not clock-derived): September
2026 closed with no served revenue (actual food cost `null`); October 2026 closed at 35% with an
existing target acceptance; November 2026 closed at 9% without acceptance (`Thịt gà` `chicken`:
10 kg opening at 600,000 VND, 30 kg purchased for 2,100,000 VND, 8 kg closing at 540,000 VND —
2,160,000 VND consumption against 24,000,000 VND served dish revenue); December 2026 open price
proposal anchored 2026-12-01 from three 10-day purchase windows weighted 1.5/1.5/2 with whole-VND
results. It creates the underlying source records rather than only summary rows: one customer,
two on-behalf orders from the existing `CONSULTANT` account
(`8c1e3a56-27d4-4b90-a681-5ef932dc074b`), two completed meals with snapshots, four purchase
receipts with 13 lines, three closed periods with count lines for every catalog ingredient, one
settings row with refund tiers and acceptance provenance, and the December batch/lines. It creates
no account links, contracts, payments, equipment issues, menu sets or account changes. The three
base datasets (`catalog`, `operations`, `foodCost`) and their markers commit in one transaction.

`foodCost` declares `countConvention: OMITTED_CATALOG_INGREDIENTS_ZERO`: each period explicitly
lists every ingredient with opening or purchase activity (including explicit zeros); catalog
ingredients without activity are deliberately omitted and materialized as zero count rows for all
222 ingredients on apply. Validation rejects an omitted count for any ingredient with opening or
purchase activity, so omission cannot silently zero stock.

**`showcase-v1`** — builds on catalog + operations, applying after them in a second transaction:
six menu sets, five equipment types, thirteen unlinked staff profiles (`0918000012`–`0918000024`),
five services, four customers (`0900000101`–`0900000104`) and four `PENDING` on-behalf orders with
five `PLANNED` meals from 2027-01-17 to 2027-03-07. No survey, contract, payment, assignment or
equipment issue. Order dates are fixed: apply before 2027-01-17, because `PENDING` orders whose
meals have passed can no longer be handled.

External dish images are stored HTTP(S) URLs, not uploaded attachments. The backend does not
fetch, proxy, inspect MIME types or test image availability; broken hotlinks do not block seeding,
and neither backend tests nor this runbook establish frontend display. Signed/supporting documents
retain their attachment/object-storage contract.

### Account preflight

Before applying any selected missing dataset, these existing accounts must each have the specified
UUID, phone, `ACTIVE` status and role:

| Account UUID                           | Phone        | Required role    |
| -------------------------------------- | ------------ | ---------------- |
| `5c80cb3a-9ff6-4382-b55e-86970b68d1b5` | `0909909909` | `BRANCH_MANAGER` |
| `4a923c71-b658-4e8d-9f20-167a8c3d502e` | `0900000001` | `CUSTOMER`       |
| `8c1e3a56-27d4-4b90-a681-5ef932dc074b` | `0900000002` | `CONSULTANT`     |
| `f62b190d-83a7-4c51-956e-0d742ab83916` | `0900000003` | `ACCOUNTANT`     |
| `ab5078e2-419c-46d3-8f65-72c190eab834` | `0900000004` | `STOREKEEPER`    |
| `76ec493a-d125-48b0-a397-e85f612c904d` | `0900000005` | `HR_MANAGER`     |

These are account IDs, not staff or customer profile IDs. The seed never creates, links, unlocks
or changes accounts, passwords or roles. If all selected datasets already have matching markers,
the no-op skips account preflight. A preflight error is general and does not identify the failing
account; investigate without logging credentials or password hashes. If only `showcase` is
selected and already applied, it returns `ALREADY_APPLIED` without account checks.

## Build and prerequisites

Use the installed mise Java 27 and root Maven wrapper; no installation or service startup is part
of these commands:

```sh
export JAVA_HOME="$(mise where java@27)"
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw -B -ntp -pl backend -am package
export BACKEND_JAR="$PWD/backend/target/backend-0.0.1-SNAPSHOT.jar"
```

`package` builds the executable JAR but does **not** execute the PMD/Spotless checks bound to
`verify`; a successful package is not release approval. Any code, resource, dependency, build or
configuration change invalidates affected old evidence — rebuild, hash and repeat the relevant
proof for the delivery artifact.

Use an operator-owned directory and a clean child environment: remove inherited Java option
variables, `SPRING_APPLICATION_JSON`, profile/include/group settings, datasource, config-location/
import and logging overrides. Do not pass command-line arguments — even non-option arguments and
mode flags are rejected. Configure only through reviewed environment variables. No JWT, storage or
upload credentials are needed. Never combine `seed-catalog` with `api`, `api-review` or
`bootstrap-admin`, or force web mode. Only literal boolean `true`/`false` (case-insensitive) is
accepted for the apply setting; empty, misspelled or unresolved values fail closed.

## Default: data-only validation

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=false \
  java -jar "$BACKEND_JAR"
```

Omitting the apply setting also defaults to false; explicit false is recommended so an inherited
apply setting cannot silently select writes. This mode starts no HTTP server, connects to no
database, runs no migrations, and does not initialize JWT, object storage or Quartz. It exits
naturally. Selection is validated, but dry-run always validates all packaged datasets — it does
not filter validation by `APP_SEED_CATALOG_DATASETS`.

Expected successful output includes the demo disclaimer and:

```text
mode=dry-run version=catalog-v1 checksum=cd5a761d38eb8ce889a5234dacebfd2aa007c7bc787ada2f25b751fbd7576c8b categories=5 dishes=195 ingredients=222 recipeLines=1507
operationsVersion=operations-v1 checksum=<raw operations.json SHA-256> equipment=4 staff=11 services=3
foodCostVersion=food-cost-v1 checksum=af6de316aed9f0b77432bf0508749bb0bf63d96711a7a3a1a07b6b8b63f4fd60 purchases=4 periods=3 meals=2 proposalLines=4
showcaseVersion=showcase-v1 checksum=9a8c7f1e137151aeafa1b66472e068509e3aedca18752b33a6834632f125df64 menuSets=6 equipment=5 staff=13 services=5 orders=4 meals=5
VALIDATED
Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.
```

Exit status 0 establishes packaged-data validation **only** — it does not check credentials,
migrations, schema drift, accounts, markers, collisions or apply readiness. Invalid data reports
`VALIDATION_FAILED` with safe issues and a nonzero exit. Profile, configuration and startup
failures also exit nonzero; do not interpret an earlier summary or the absence of verbose
framework logs as success.

## Explicit apply: owner-approved demo target

Apply is a mutating operation, unsuitable for production, real business data or an unapproved
shared database. It runs the Flyway schema migrations before the seed transaction, locks core
catalog, operational, customer/order, purchase/inventory, settings and proposal tables, inserts
demo records, writes a business-settings row and target-food-cost acceptance, and changes current
ingredient prices through accepted/adjusted proposal lines (`chicken` → 71 VND/g,
`white-rice` → 25 VND/g). There is no accepted backup for the homelab demo; if data matters, agree
on a backup and restore procedure before running.

Before apply, all of these must hold:

1. **Owner approval and a quiet window.** Confirm the exact database, role, datasource URL and
   credentials mechanism; on Kubernetes, inject credentials with `secretKeyRef` and never display
   Secret contents.
2. **Read-only preflight** of the exact target: database/user identity, migration history
   (`flyway_schema_history`), markers for the selected datasets, the six accounts when any
   selected dataset is missing, and absence of conflicts for selected datasets (existing inventory
   periods, purchases, meals, settings/acceptances, December proposal, customer/order/menu-set/
   staff/phone/catalog availability collisions).
3. **Stop on any conflict.** Never adopt existing rows, overwrite manager data, delete or rewrite
   markers, reset the database or bypass a safety check to make a retry succeed. For a target with
   earlier dataset markers, select only the missing dataset(s).

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar "$BACKEND_JAR"
```

To apply only missing datasets (e.g. showcase on a homelab demo DB whose older catalog marker is
intentionally left untouched):

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  APP_SEED_CATALOG_DATASETS=showcase \
  SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mastercookvn \
  java -jar "$BACKEND_JAR"
```

Credentials still come from the selected operator/Kubernetes Secret references; never put a real
password in the command. Verify credentials before DDL instead of retrying with guessed values or
changing services without operator approval; the dedicated-test setup is on
[development](./development#integration-tests).

Apply uses the normal datasource and the **full normal Flyway migration chain** (V11 external
image exclusivity, V12 seed guard/run marker, V13–V33 the inventory, attachment, booking,
contract, payment, staffing, review and payment-gateway schema). Review all pending migrations and
existing data first (including V4's refusal of fractional whole-VND values). Hibernate validates
the complete mapped schema before the runner; disabling validation/migrations, baselining,
alternate migration locations/credentials and schema-generation overrides are rejected. Migration
changes are not rolled back by a later catalog transaction failure.

Schedule a quiet window: the combined base transaction has a 60-second timeout and 10-second local
lock timeout. It serializes on the seed guard and locks the tables named above per selected
dataset. The command prints the data summary followed by a redacted target, e.g.
`target=localhost:5433/mastercookvn_test` (no credentials/query parameters); unsupported target
forms print `[đã ẩn]` — this is not a substitute for target approval.

| Terminal status                                              | Exit    | Meaning                                                   |
| ------------------------------------------------------------ | ------- | --------------------------------------------------------- |
| `VALIDATED`                                                  | 0       | Data-only dry-run; no DB preflight or writes.             |
| `<dataset>=APPLIED`                                          | 0       | The named selected dataset and marker committed.          |
| `<dataset>=ALREADY_APPLIED`                                  | 0       | Selected matching marker; no writes to that dataset.      |
| `<dataset>=SKIPPED`                                          | 0       | Dataset was not selected; no marker/data check or writes. |
| Validation/configuration/startup/conflict/dependency failure | Nonzero | Stop and investigate; no success claim.                   |

All four statuses print independently. Selected missing catalog, operations and food-cost datasets
share one transaction with their markers (skipped if none of the three is selected); showcase
follows in a second transaction. If showcase conflicts after the base datasets committed, that
committed work stays committed, the command exits nonzero, and its terminal status is not a
success claim. The food-cost seed refuses to replace existing settings or acceptances and refuses
conflicts with periods, purchases, meals or the December proposal; it does not adopt or overwrite
manager data.

## Reruns, conflicts and recovery

- Matching selected family/version/checksum returns `ALREADY_APPLIED` without recreating or
  overwriting rows. Manager edits are preserved; rerun is not a repair operation.
- Same version with a different checksum, or a selected new version, fails explicitly. A
  mismatched marker for an unselected dataset does not block applying another missing dataset.
  Do not edit markers to hide historical checksum drift.
- Existing stable IDs, names or seed-looking records without the matching selected marker are
  conflicts; data-only validation cannot predict them. For the food-cost demo, any pre-existing
  inventory period, purchases, meals, December proposal, settings or acceptance, a matching
  customer/order identity, or catalog ingredients whose active set or relevant prices changed are
  also conflicts. For the showcase, an existing menu set/equipment/staff/service/customer/account/
  order with the same name, phone or code conflicts, as does a menu-set dish no longer available
  or whose category is inactive.
- Stop, retain safe output/exit code and artifact/dataset hashes, and review the target,
  provenance and existing catalog with the owner. Do not adopt existing records as seed-owned,
  delete markers, clear catalog tables, overwrite manager edits or reset the DB to make a retry
  succeed. Resolve authentication, lock timeout, schema validation or dependency failures through
  the owner before any approved retry — they are not permission to bypass safety pins.
- A failed combined seed transaction rolls back its inserts and all three base markers together.
  Migration history and already-applied data are never auto-repaired. Arbitrary removal of
  successfully seeded data later is unsupported, particularly once other business records
  reference it; obtain a separately reviewed change instead.

For handoff, record the JAR/image digest, source commit, manifest/dataset hashes, selected dataset
list, reviewed configuration, redacted target, command, exit code and terminal statuses for every
run. Keep unit, real-process, packaged-JAR and PostgreSQL evidence separate. Do not claim that
hotlinks, recipes or prices were verified by these checks.
