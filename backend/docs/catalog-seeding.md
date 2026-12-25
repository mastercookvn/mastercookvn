# Demo catalog operator runbook

## Scope and release status

This is an explicitly invoked demo/test operation, never automatic on normal startup.
The approved design implements BR03/BR04 and UC-DM-01/03 without changing pricing policy.
Read the [release evidence](../../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md)
before delivery: the remaining PostgreSQL acceptance checks are not green.
Historical evidence reports a catalog-only apply and no-op rerun on PostgreSQL 18.
It does not establish that the current packaged checksum matches the homelab marker.
The expanded command's PostgreSQL integration suite has not run; do not roll it out
until that suite and the target-specific checks below are complete and approved.

The fixed `catalog-v1` dataset accounts for 200 source rows and contains 5 categories,
222 ingredients, 195 dishes and 1,507 recipe lines. Quantities and selling prices are
samples for a standard 10-person table. Ingredient prices, recipe correctness, nutrition,
allergens and market prices are **not expert-verified**. Do not use this as a commercial quote.

Dataset checksum:

```text
cd5a761d38eb8ce889a5234dacebfd2aa007c7bc787ada2f25b751fbd7576c8b
```

An earlier runbook recorded `9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796`.
The actual homelab marker has not been inspected; investigate the discrepancy rather
than assuming either value is installed or changing a marker.

The released files are `src/main/resources/catalog-seed/v1/{manifest,catalog,provenance}.json`.
The manifest records original source and curated-file hashes. Provenance records every
source-row mapping, merges, corrections, recipe assumptions and price decisions.
The original root `dish.csv` is unchanged and is not runtime input. Do not format,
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

Before any missing dataset is applied, these existing accounts must each have the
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
links, unlocks or changes accounts, passwords or roles. If all markers already match,
the no-op skips account preflight. A preflight error is general and does not identify
the failing account; investigate securely without logging credentials or password hashes.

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
`0.0.1-SNAPSHOT`) and actual build output. `package` builds the executable JAR but
does **not** execute the PMD/Spotless checks bound to `verify`; a successful package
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

## Explicit apply: separately approved isolated target only

**Warning:** apply is a mutating operation and is not suitable for live/production
or shared operational data. It runs the Flyway schema migrations before the seed
transaction, locks core catalog, operational, customer/order, purchase/inventory,
settings and proposal tables, inserts demo records, writes a business-settings row
and target-food-cost acceptance, and changes current ingredient prices through
accepted/adjusted proposal lines (`chicken` to 71 VND/g and `white-rice` to 25 VND/g).
Use only an isolated disposable demo database or a restored copy covered by an
approved backup; do not use a database with live traffic or real business records.
Before apply, perform explicit read-only preflight of the exact target/database/user,
all migration history, markers, the six accounts/roles, and the absence of any
pre-existing inventory period (earlier, demo or later month), business settings or
acceptance, purchases or meals in the seeded months, a December proposal, customer
or order collisions, and relevant catalog changes. Obtain explicit owner approval
and schedule a quiet window. Stop on any conflict; never adopt existing rows,
overwrite manager data, delete markers, reset the database or bypass safety checks.

The previous disposable acceptance target, `localhost:5433/mastercookvn_test`, failed
authentication before DDL. Do not retry, try other credentials, fall back to port
5432, reset a database or change services without operator approval. Existing dedicated-test setup is documented in the
[backend README](../README.md#dedicated-test-database-with-compose); no alternate
provisioning procedure is introduced here.

After separate approval, verify the exact database/user and provenance before DDL.
Supply real secrets through the existing secure environment mechanism, never logs.
The following credentials are **local disposable-test examples only**:

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar "$BACKEND_JAR"
```

Apply uses the normal datasource and the **full normal Flyway migration chain**,
not just seed migrations: V11 adds external-image exclusivity; V12 adds the seed guard
and run marker. Review all pending migrations and existing data first (including V4's
refusal of fractional whole-VND values). Hibernate validates the complete mapped schema
before the runner. Disabling validation/migrations, baselining, alternate migration
locations/credentials and schema-generation overrides are rejected.
Migration changes are not rolled back by a later catalog transaction failure.

Schedule a quiet window: the combined READ_COMMITTED transaction has a 60-second
timeout and 10-second local lock timeout. It serializes on the seed guard, then locks
accounts and role tables for preflight, catalog tables when needed, operational
tables when needed, and food-cost source, period, settings and proposal tables when
needed. Account and catalog writers may block or time out; incompatible
lock ordering can cause a deadlock and rollback. PostgreSQL locking, rollback and
concurrency behavior still require acceptance on an approved disposable test target.
The command prints the data summary followed by a redacted target, for example
`target=localhost:5433/mastercookvn_test` (no credentials/query parameters).
Unsupported target forms print `[đã ẩn]`; this is not a substitute for target approval.

| Terminal status                                                                                                    | Exit    | Meaning                                       |
| ------------------------------------------------------------------------------------------------------------------ | ------- | --------------------------------------------- |
| `VALIDATED`                                                                                                        | 0       | Data-only dry-run; no DB preflight or writes. |
| `catalog=APPLIED` / `operations=APPLIED` / `foodCost=APPLIED` / `showcase=APPLIED`                                 | 0       | The named dataset and marker committed.       |
| `catalog=ALREADY_APPLIED` / `operations=ALREADY_APPLIED` / `foodCost=ALREADY_APPLIED` / `showcase=ALREADY_APPLIED` | 0       | Matching marker; no writes to that dataset.   |
| Validation/configuration/startup/conflict failure                                                                  | Nonzero | Stop and investigate; no success claim.       |

Apply prints all four statuses independently; for example, an existing matching
catalog can report `catalog=ALREADY_APPLIED operations=APPLIED foodCost=APPLIED`.
Catalog, operations and food-cost datasets that still lack markers share one transaction
with their markers. The showcase follows in a second transaction: if it conflicts, the first
three stay committed, the command exits nonzero and no `showcase=` line is printed. Earlier
catalog-only or catalog-plus-operations observations do not prove the expanded
operation or its rollback behavior. The food-cost seed also refuses to replace
existing settings or acceptances, and refuses conflicts with periods, purchases,
meals or the December proposal; it does not adopt or overwrite manager data.

## Reruns, conflicts and recovery

- Matching family/version/checksum returns `ALREADY_APPLIED` without recreating or
  overwriting rows. Manager edits are preserved; rerun is not a repair operation.
- Same version with a different checksum fails. A new version also fails explicitly:
  this command is not an upgrade mechanism.
- Existing stable IDs, names or seed-looking records without the matching marker
  are conflicts. Data-only validation cannot predict these. For the food-cost demo,
  any pre-existing inventory period (earlier, demo or later month), existing
  purchases, meals or a December proposal, existing settings or target-food-cost
  acceptances, a matching customer/order identity, or catalog ingredients whose
  active set or relevant prices changed are also conflicts. Stop, retain safe output/exit code and artifact/dataset hashes, and review the
  approved target, provenance and existing catalog with the owner. Do not adopt
  existing records as seed-owned, delete markers, clear catalog tables, overwrite
  manager edits or reset the DB to make a retry succeed.
- For the showcase, an existing menu set, equipment, staff, service, customer, account or
  order with the same name, phone or code is a conflict, and so is a menu-set dish that is
  no longer available or whose category is no longer active.
- A failed combined seed transaction rolls back its inserts and all three markers
  together. This guarantee still requires live PostgreSQL acceptance; preceding migrations are separate.
  Arbitrary removal of successfully seeded data later is unsupported, particularly
  once other business records reference it. Obtain a separately reviewed change instead.
- Authentication, lock timeout or schema validation failures are not permission
  to bypass safety pins. Resolve the cause through the owner before any approved retry.

For handoff, record the JAR SHA-256, manifest/source hashes, reviewed configuration,
redacted target, command, exit code and terminal status. Keep unit, real-process,
packaged-JAR and PostgreSQL evidence separate. Do not claim that hotlinks, recipes or
prices were verified by these checks.
