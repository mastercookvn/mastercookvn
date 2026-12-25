# Demo catalog operator runbook

## Scope and release status

This is an explicitly invoked demo/test operation, never automatic on normal startup.
The approved design implements BR03/BR04 and UC-DM-01/03 without changing pricing policy.
Read the [release evidence](../../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md)
before delivery. Historical evidence reports a catalog-only apply and no-op rerun on
PostgreSQL 18. It does not establish that older packaged checksums match every existing
database marker; do not rewrite markers to make them match.

The `seed-catalog` profile may target an **owner-approved demo database**: an isolated
disposable database, an approved restored copy, or the deployed homelab demo database
(`mastercookvn`) with the owner's explicit approval. Reusing the deployed API datasource
and `postgres-credentials` Secret on the homelab is allowed in that case; inject credentials
through Secret references or environment variables, never command-line arguments or logs.
Never apply to production or to a database with unclear provenance. Run the relevant
PostgreSQL integration tests when changing seeding code or data, and perform the read-only
target preflight below before every apply.

The fixed `catalog-v1` dataset accounts for 200 source rows and contains 5 categories,
222 ingredients, 195 dishes and 1,507 recipe lines. Quantities and selling prices are
samples for a standard 10-person table. Ingredient prices, recipe correctness, nutrition,
allergens and market prices are **not expert-verified**. Do not use this as a commercial quote.

Dataset checksum:

```text
cd5a761d38eb8ce889a5234dacebfd2aa007c7bc787ada2f25b751fbd7576c8b
```

An earlier runbook recorded `9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796`.
Markers created by that release remain valid as history; the seed never edits them. If an
existing target has earlier markers with a different checksum, leave those datasets selected
out (`APP_SEED_CATALOG_DATASETS`) and add only the missing dataset(s) after preflight. For
example, `APP_SEED_CATALOG_DATASETS=showcase` adds showcase without rechecking or changing
the earlier catalog marker. Do not assume either checksum is installed; inspect markers
read-only first.

The released files are `src/main/resources/catalog-seed/v1/{manifest,catalog,provenance}.json`.
The manifest records original source and curated-file hashes. Provenance records every
source-row mapping, merges, corrections, recipe assumptions and price decisions. The
original root `dish.csv` is unchanged and is not runtime input. Do not format,
regenerate or hand-edit released JSON to bypass a checksum failure.
The command only reads packaged JSON, never arbitrary CSV or a directory of operator data.

The independent `operations-v1` resource adds four equipment types across `PERSON`,
`SETUP_TABLE`, `MEAL` and `MANUAL`, eleven unlinked active staff profiles (cooks,
servers, drivers and counters), and three active catering services. Initial equipment
stock has owned equal to ready, with none in use or damaged. Staff names and phones
`0918000001`–`0918000011` are fictional examples, not contact details. Service prices
are illustrative: dọn dẹp 800,000 VND/lần, trang trí cổng 1,500,000 VND/gói,
and karaoke 1,200,000 VND/gói. Equipment quantities and compensation prices are also
non-commercial. No accounts, roles, settings, menu sets or workflow records are created.
Manager bootstrap and account provisioning are separate operations.

The independent `food-cost-v1` resource adds a fixed demo for **2026-12-29**; dates
are hardcoded, not derived from the current clock. September 2026 is closed with no
served meal revenue, so its actual food cost is undefined (`null`). October 2026 is
closed at 35% actual food cost and has an existing target-food-cost acceptance for
that closed period; the acceptance updates the target immediately and records its
source period, closing key, actor and time. November 2026 is closed at 9% actual food
cost without an acceptance: `Thịt gà` (`chicken`, the NL01 example expressed in the
catalog's gram unit) has 10 kg opening at 600,000 VND, 30 kg purchased for 2,100,000
VND and 8 kg closing at 540,000 VND, leaving 2,160,000 VND consumption against
24,000,000 VND served-meal dish revenue. December 2026 is an open price proposal
anchored at 2026-12-01 using the three 10-day purchase windows weighted 1.5, 1.5 and
2 with whole-VND results; ingredients without November purchases are excluded. Four
lines show lower, higher and unchanged proposed prices, with accepted, adjusted,
skipped and pending decisions; the pending line keeps the batch open.

The food-cost seed creates the underlying source records rather than only summary
rows: one customer, two on-behalf orders created by the existing `CONSULTANT`
account (`8c1e3a56-27d4-4b90-a681-5ef932dc074b`) for that separate customer
profile, two completed meals with dish and price snapshots, four purchase receipts
with 13 lines, three closed periods materialized with count lines for every catalog
ingredient, one settings row with refund tiers and the acceptance provenance, and
the December proposal batch and lines. It creates no account links, contracts,
payments, equipment issues, menu sets or account changes. These three datasets and
their markers commit in one transaction.

`food-cost.json` declares `countConvention`: `OMITTED_CATALOG_INGREDIENTS_ZERO`.
Each period explicitly lists every ingredient with opening or purchase activity,
including explicit zero counts; catalog ingredients with no such activity are
deliberately omitted and materialized as zero count rows for all 222 ingredients
when applied. Validation rejects an omitted count for any ingredient with opening
or purchase activity, so omission cannot silently zero stock.

The independent `showcase-v1` resource builds on the catalog and operations datasets and
applies after them in its own transaction. It adds six menu sets, five equipment types,
thirteen unlinked staff profiles (`0918000012`–`0918000024`), five services, four customers
(`0900000101`–`0900000104`) and four `PENDING` on-behalf orders with five `PLANNED` meals from
2027-01-17 to 2027-03-07. It creates no survey, contract, payment, assignment or equipment
issue. Order dates are fixed: apply it before 2027-01-17, because `PENDING` orders whose meals
have passed can no longer be handled.

### Dataset selection and dependencies

By default the command processes all four datasets: `catalog`, `operations`, `foodCost` and
`showcase`. Set `APP_SEED_CATALOG_DATASETS` to a comma-separated subset (case-insensitive;
blank entries, unknown names and duplicates fail closed). An unselected dataset prints
`SKIPPED`; its marker, data, checksum and version are not checked or changed. A selected
existing marker must still match the packaged version and checksum, and a selected missing
dataset still runs collision checks and writes.

Dependencies are checked before writes:

- `foodCost` requires `catalog` to be present in the database or selected in the same apply.
- `showcase` requires `catalog` and `operations` to be present or selected in the same apply.

A missing dependency fails with `MISSING_DEPENDENCY` before any selected dataset is
written; nothing is committed. Use selection to add `showcase` to an existing deployed
demo database whose earlier catalog marker has a different checksum, after confirming the
existing catalog and operations data are valid and active.

Before any selected missing dataset is applied, these existing accounts must each have the
specified UUID, phone, `ACTIVE` status and role:

| Account UUID                           | Phone        | Required role    |
| -------------------------------------- | ------------ | ---------------- |
| `5c80cb3a-9ff6-4382-b55e-86970b68d1b5` | `0909909909` | `BRANCH_MANAGER` |
| `4a923c71-b658-4e8d-9f20-167a8c3d502e` | `0900000001` | `CUSTOMER`       |
| `8c1e3a56-27d4-4b90-a681-5ef932dc074b` | `0900000002` | `CONSULTANT`     |
| `f62b190d-83a7-4c51-956e-0d742ab83916` | `0900000003` | `ACCOUNTANT`     |
| `ab5078e2-419c-46d3-8f65-72c190eab834` | `0900000004` | `STOREKEEPER`    |
| `76ec493a-d125-48b0-a397-e85f612c904d` | `0900000005` | `HR_MANAGER`     |

These are account IDs, not staff or customer profile IDs. The seed never creates,
links, unlocks or changes accounts, passwords or roles. If all selected datasets already
have matching markers, the no-op skips account preflight. A preflight error is general and
does not identify the failing account; investigate without logging credentials or password
hashes. If only `showcase` is selected and already applied, it returns `ALREADY_APPLIED`
without account checks.

External dish images are stored HTTP(S) URLs, not uploaded attachments. The backend
does not fetch, proxy, inspect MIME types or test image availability. Broken hotlinks
do not block seeding; neither backend tests nor this runbook establish frontend display.
Signed/supporting documents retain their attachment/object-storage contract.

## Build and prerequisites

Use the existing installed mise Java 27 and root Maven wrapper. No installation or
service startup is part of these commands:

```sh
export JAVA_HOME="$(mise where java@27)"
export PATH="$JAVA_HOME/bin:$PATH"
./mvnw -B -ntp -pl backend -am package
export BACKEND_JAR="$PWD/backend/target/backend-0.0.1-SNAPSHOT.jar"
```

The artifact name is confirmed by `backend/pom.xml` (`backend`, inherited version
`0.0.1-SNAPSHOT`) and actual build output. `package` builds the executable JAR but does
**not** execute the PMD/Spotless checks bound to `verify`; a successful package
is not release approval. Run the required gates listed in the evidence report.
Any code, resource, dependency, build or configuration change invalidates affected
old evidence; rebuild, hash and repeat the relevant proof for the delivery artifact.

Use an operator-owned directory and a clean child environment. Remove inherited Java
option variables, `SPRING_APPLICATION_JSON`, profile/include/group settings, apply,
datasource, config-location/import and logging overrides. Do not pass command-line
arguments: even non-option arguments and mode flags are rejected. Configure only
through reviewed environment variables. No JWT, storage or upload credentials are needed.
Never combine `seed-catalog` with `api`, `api-review` or `bootstrap-admin`, or force web mode.
Only literal boolean `true` or `false` (case-insensitive, without padding) is accepted
for the apply setting; empty, misspelled or unresolved values fail closed.
`APP_SEED_CATALOG_DATASETS` is validated before database initialization; omit it to
process all four datasets.

## Default: data-only validation

From a clean operator environment:

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=false \
  java -jar "$BACKEND_JAR"
```

Omitting the apply setting also defaults to false. Explicit false is recommended
so an inherited apply setting cannot silently select writes.
This mode starts no HTTP server, connects to no database, runs no migrations and
does not initialize JWT, object storage or Quartz. It exits naturally.
Selection is validated but dry-run always validates all packaged datasets; it does not
filter validation by `APP_SEED_CATALOG_DATASETS`.

Expected successful output includes the demo disclaimer and:

```text
mode=dry-run version=catalog-v1 checksum=cd5a761d38eb8ce889a5234dacebfd2aa007c7bc787ada2f25b751fbd7576c8b categories=5 dishes=195 ingredients=222 recipeLines=1507
operationsVersion=operations-v1 checksum=<raw operations.json SHA-256> equipment=4 staff=11 services=3
foodCostVersion=food-cost-v1 checksum=af6de316aed9f0b77432bf0508749bb0bf63d96711a7a3a1a07b6b8b63f4fd60 purchases=4 periods=3 meals=2 proposalLines=4
showcaseVersion=showcase-v1 checksum=9a8c7f1e137151aeafa1b66472e068509e3aedca18752b33a6834632f125df64 menuSets=6 equipment=5 staff=13 services=5 orders=4 meals=5
VALIDATED
Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.
```

Exit status is 0. This establishes packaged-data validation **only**: it does not
check credentials, migrations, schema drift, accounts, markers, collisions or apply readiness.
Invalid data reports `VALIDATION_FAILED` with safe issues and a nonzero exit.
Profile, configuration and startup failures also exit nonzero; do not interpret an
earlier summary or the absence of verbose framework logs as success.

## Explicit apply: owner-approved demo target

**Warning:** apply is a mutating operation and is not suitable for production,
real business data or an unapproved shared operational database. It runs the Flyway
schema migrations before the seed transaction, locks core catalog, operational,
customer/order, purchase/inventory, settings and proposal tables, inserts demo records,
writes a business-settings row and target-food-cost acceptance, and changes current
ingredient prices through accepted/adjusted proposal lines (`chicken` to 71 VND/g and
`white-rice` to 25 VND/g). Use only an owner-approved demo database or restored demo copy.
There is no accepted backup for the homelab demo; if data matters, agree on a backup and
restore procedure before running. Reusing the deployed API datasource and
`postgres-credentials` on the homelab is allowed only after explicit owner approval and
read-only confirmation of the exact target.

Before apply, all of these must hold:

1. **Owner approval and a quiet window.** Confirm the exact database, role, datasource
   URL and credentials mechanism; if using Kubernetes, inject credentials with
   `secretKeyRef` and never display Secret contents.
2. **Read-only preflight** of the exact target: database/user identity, migration
   history (`flyway_schema_history`), markers for the selected datasets, the six accounts
   when any selected dataset is missing, and absence of conflicts for selected datasets
   (existing inventory periods, purchases, meals, settings/acceptances, December proposal,
   customer/order/menu-set/staff/phone/catalog availability collisions).
3. **Stop on any conflict.** Never adopt existing rows, overwrite manager data, delete
   or rewrite markers, reset the database or bypass a safety check to make a retry succeed.
   For a target with earlier dataset markers, select only the missing dataset(s).

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar "$BACKEND_JAR"
```

To apply only missing datasets (for example showcase on a homelab demo DB whose older
catalog marker is intentionally left untouched):

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  APP_SEED_CATALOG_DATASETS=showcase \
  SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mastercookvn \
  java -jar "$BACKEND_JAR"
```

Credentials in that example still come from the selected operator/Kubernetes Secret
references; never put a real password in the command. The previous disposable local
acceptance target, `localhost:5433/mastercookvn_test`, failed authentication before DDL.
Verify credentials before DDL instead of retrying with guessed values or changing services
without operator approval; the dedicated-test setup is in the
[backend README](../README.md#dedicated-test-database-with-compose).

Apply uses the normal datasource and the **full normal Flyway migration chain**,
not just seed migrations: V11 adds external-image exclusivity; V12 adds the seed guard
and run marker; V13–V33 add the inventory, attachment, booking, contract, payment,
staffing, review and payment-gateway schema. Review all pending migrations and existing
data first (including V4's refusal of fractional whole-VND values). Hibernate validates
the complete mapped schema before the runner. Disabling validation/migrations,
baselining, alternate migration locations/credentials and schema-generation overrides
are rejected. Migration changes are not rolled back by a later catalog transaction failure.

Schedule a quiet window: the combined selected base transaction has a 60-second timeout
and 10-second local lock timeout. It serializes on the seed guard, locks accounts and role
tables when selected missing datasets need preflight, catalog tables when catalog is
applied, operational tables when operations is applied, and food-cost source, period,
settings and proposal tables when food cost is applied. PostgreSQL locking, rollback and
concurrency behavior should be exercised on an approved test target when changing these
paths. The command prints the data summary followed by a redacted target, for example
`target=localhost:5433/mastercookvn_test` (no credentials/query parameters).
Unsupported target forms print `[đã ẩn]`; this is not a substitute for target approval.

| Terminal status                                                                                                    | Exit    | Meaning                                                   |
| ------------------------------------------------------------------------------------------------------------------ | ------- | --------------------------------------------------------- |
| `VALIDATED`                                                                                                        | 0       | Data-only dry-run; no DB preflight or writes.             |
| `catalog=APPLIED` / `operations=APPLIED` / `foodCost=APPLIED` / `showcase=APPLIED`                                 | 0       | The named selected dataset and marker committed.          |
| `catalog=ALREADY_APPLIED` / `operations=ALREADY_APPLIED` / `foodCost=ALREADY_APPLIED` / `showcase=ALREADY_APPLIED` | 0       | Selected matching marker; no writes to that dataset.      |
| `catalog=SKIPPED` / `operations=SKIPPED` / `foodCost=SKIPPED` / `showcase=SKIPPED`                                 | 0       | Dataset was not selected; no marker/data check or writes. |
| Validation/configuration/startup/conflict/dependency failure                                                       | Nonzero | Stop and investigate; no success claim.                   |

Apply prints all four statuses independently. Selected missing catalog, operations and
food-cost datasets share one transaction with their markers; if none of those three is
selected, that transaction is skipped. A missing dependency — including a selected showcase
whose catalog or operations base is neither present nor selected — is rejected before that
transaction writes anything. The showcase follows in a second transaction; if it conflicts
there after the base datasets have committed, that committed work stays committed, the
command exits nonzero and its terminal error/status is not a success claim. The food-cost
seed refuses to replace existing settings or acceptances, and refuses conflicts with
periods, purchases, meals or the December proposal; it does not adopt or overwrite manager
data. Migrations run before the seed transaction and are not rolled back with it.

## Reruns, conflicts and recovery

- Matching selected family/version/checksum returns `ALREADY_APPLIED` without recreating or
  overwriting rows. Manager edits are preserved; rerun is not a repair operation.
  Unselected datasets return `SKIPPED` and are left untouched.
- Same version with a different checksum, or a selected new version, fails explicitly.
  A mismatched marker for an unselected dataset does not block applying another missing
  dataset; select only what should be applied. Do not edit markers to hide historical
  checksum drift.
- Existing stable IDs, names or seed-looking records without the matching selected marker
  are conflicts. Data-only validation cannot predict these. For the food-cost demo,
  any pre-existing inventory period (earlier, demo or later month), existing purchases,
  meals or a December proposal, existing settings or target-food-cost acceptances, a
  matching customer/order identity, or catalog ingredients whose active set or relevant
  prices changed are also conflicts. Stop, retain safe output/exit code and
  artifact/dataset hashes, and review the target, provenance and existing catalog with the
  owner. Do not adopt existing records as seed-owned, delete markers, clear catalog
  tables, overwrite manager edits or reset the DB to make a retry succeed.
- For the showcase, an existing menu set, equipment, staff, service, customer, account or
  order with the same name, phone or code is a conflict, and so is a menu-set dish that is
  no longer available or whose category is no longer active. Showcase also requires
  catalog and operations markers/data; missing dependencies fail before any writes.
- A failed combined seed transaction rolls back its inserts and all three markers
  together. Migration history and already-applied data are never auto-repaired.
  Arbitrary removal of successfully seeded data later is unsupported, particularly
  once other business records reference it. Obtain a separately reviewed change instead.
- Authentication, lock timeout, schema validation or dependency failures are not permission
  to bypass safety pins. Resolve the cause through the owner before any approved retry.

For handoff, record the JAR/image digest, source commit, manifest/dataset hashes, selected
dataset list, reviewed configuration, redacted target, command, exit code and terminal
statuses for every run. Keep unit, real-process, packaged-JAR and PostgreSQL evidence
separate. Do not claim that hotlinks, recipes or prices were verified by these checks.
