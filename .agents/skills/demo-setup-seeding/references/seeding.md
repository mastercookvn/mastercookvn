# Demo data seeding (`seed-catalog`)

Authoritative runbook: `docs/src/backend/catalog-seeding.md` (commands, statuses,
conflict rules, release evidence status). This reference is the operational path;
the runbook wins on any disagreement.

## What the datasets are

The non-web `seed-catalog` profile carries four independently marked datasets:

| Dataset         | Adds                                                                                                                                                                                         | Marker behavior             |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------- |
| `catalog-v1`    | 5 categories, 222 ingredients, 195 dishes, 1,507 recipe lines                                                                                                                                | own transaction+marker      |
| `operations-v1` | 4 equipment types, 11 unlinked staff, 3 services                                                                                                                                             | same transaction as catalog |
| `food-cost-v1`  | fixed demo for 2026-12-29: 3 closed periods (09–11/2026), settings row + target acceptance, Dec-2026 open price proposal, 2 on-behalf orders, purchases, count lines for all 222 ingredients | same transaction as catalog |
| `showcase-v1`   | 6 menu sets, 5 equipment types, 13 staff, 5 services, 4 PENDING on-behalf orders (meals 2027-01-17 → 2026-03-07)                                                                             | own later transaction       |

Sample prices, phones (`0918…`, `0900…`), names and recipes are explicitly
non-commercial and unverified. `food-cost.json` uses
`countConvention=OMITTED_CATALOG_INGREDIENTS_ZERO`: omitted ingredients are
deliberately zero-counted; validation rejects omissions for ingredients with
activity.

**Fixed dates matter.** Food cost is hardcoded for 2026-12-29; showcase orders must
be applied before 2027-01-17 (PENDING orders whose meals passed can no longer be
handled).

## Dataset selection and dependencies

By default all four datasets run. Set `APP_SEED_CATALOG_DATASETS` to a comma-separated
subset of `catalog,operations,foodCost,showcase` (case-insensitive; blank, unknown or
duplicate entries fail closed). Unselected datasets print `SKIPPED` and their markers,
data, checksums and versions are not checked or changed. Selected markers must still
match version and checksum; selected missing datasets still run collision checks.

Dependencies: `foodCost` requires `catalog` present or selected in the same run;
`showcase` requires `catalog` and `operations` present or selected. A missing dependency
fails with `MISSING_DEPENDENCY` before anything is written. Use
`APP_SEED_CATALOG_DATASETS=showcase` to add showcase to an existing demo DB whose older
catalog marker has a different checksum, after preflight confirms catalog and
operations data are active.

## Build and clean environment

```sh
export JAVA_HOME="$(mise where java@27)"; export PATH="$JAVA_HOME/bin:$PATH"
./mvnw -B -ntp -pl backend -am package
export BACKEND_JAR="$PWD/backend/target/backend-0.0.1-SNAPSHOT.jar"
```

Run the jar with **no command-line arguments** from a clean child environment:
remove inherited `SPRING_APPLICATION_JSON`, profile/include/group, apply,
datasource, config-location/import and logging overrides. Configure only through
reviewed environment variables. Only literal `true`/`false` (case-insensitive) is
accepted for `APP_SEED_CATALOG_APPLY`. `APP_SEED_CATALOG_DATASETS` is validated before
database access.

## Step 1 — Dry-run (always safe, no DB)

```sh
scripts/seed-dry-run.sh            # or: SPRING_PROFILES_ACTIVE=seed-catalog \
                                   #      APP_SEED_CATALOG_APPLY=false java -jar "$BACKEND_JAR"
```

Success prints per-dataset counts, `VALIDATED` and exits 0. Dry-run validates all
packaged datasets regardless of `APP_SEED_CATALOG_DATASETS`. It checks no credentials,
migrations, schema drift, accounts, markers or collisions. `VALIDATION_FAILED` or
nonzero exit means stop.

## Step 2 — Apply (mutating, gated)

Apply runs the **full normal Flyway migration chain** (not just seed migrations),
Hibernate schema validation, then selected seed transactions: it locks core catalog,
operational, customer/order, purchase/inventory, settings and proposal tables, writes
settings/acceptance and changes current ingredient prices. A 60s transaction timeout
and 10s local lock timeout apply; account/catalog writers may block.

Before apply, all of these must hold:

1. **Owner-approved demo target**: an isolated disposable demo DB, an approved restored
   copy, or the deployed homelab demo DB (`jdbc:postgresql://postgres:5432/mastercookvn`)
   with explicit owner approval. Reusing homelab `postgres-credentials` via
   `secretKeyRef` is allowed after approval; never print credentials or use a real
   production target. Locally, `backend/compose.yaml` dedicated test DB is
   `jdbc:postgresql://localhost:5433/mastercookvn_test`. Verify authentication before DDL.
2. **Read-only preflight** of the exact target: database/user identity, migration
   history (`flyway_schema_history`), selected dataset markers, the six accounts below
   when any selected dataset is missing, and absence of conflicts for selected datasets
   (pre-existing inventory periods, purchases or meals in demo months, December
   proposal, settings/acceptances, customer/order/menu-set/staff/phone/catalog
   collisions).
3. **Owner approval and a quiet window.** Stop on any conflict; never adopt rows,
   delete markers, reset the DB, or bypass a safety check to make a retry succeed.
   For an existing target with older markers, select only the missing datasets.

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar "$BACKEND_JAR"
```

Example for adding only showcase to the approved homelab demo DB:

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  APP_SEED_CATALOG_DATASETS=showcase \
  SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/mastercookvn \
  java -jar "$BACKEND_JAR"
```

Credentials in homelab Jobs come from `postgres-credentials` or a dedicated Secret
via `secretKeyRef`; never place real passwords in commands or logs.

For homelab targets, `scripts/seed-homelab.sh --datasets showcase [--noop]` wraps
this: it reads the approved backend digest from `deploy/kustomization.yaml`,
renders a uniquely named Job with `secretKeyRef`, waits for Complete/Failed and
prints the status lines (`--noop` expects `ALREADY_APPLIED`/`SKIPPED` only).
It does not replace the approval/preflight gates above.

## Step 3 — Read the result

| Terminal status                                | Exit | Meaning                                              |
| ---------------------------------------------- | ---- | ---------------------------------------------------- |
| `VALIDATED`                                    | 0    | dry-run, no DB writes                                |
| `<dataset>=APPLIED`                            | 0    | dataset and marker committed                         |
| `<dataset>=ALREADY_APPLIED`                    | 0    | selected marker matched, no writes                   |
| `<dataset>=SKIPPED`                            | 0    | dataset not selected; marker/data/checksum untouched |
| anything else / nonzero / `MISSING_DEPENDENCY` | ≠0   | stop and investigate                                 |

All four statuses print independently. Selected missing catalog + operations +
food-cost commit in one transaction with their markers; showcase commits separately.
Unselected datasets are never checked or touched. Migrations are **not** rolled back
by a later seed failure.

## Reruns, conflicts, recovery

- Identical selected rerun → `ALREADY_APPLIED`, no writes, manager edits preserved.
- Unselected datasets → `SKIPPED`, even if their markers have older versions/checksums.
- Same version with a different selected checksum, or a selected new version, fails
  explicitly. To add missing datasets to an existing target, use dataset selection
  after preflight; never edit markers or reset data to hide checksum drift.
- Existing records that look like seed data without the marker are conflicts.
- A failed combined transaction rolls back its inserts and all three markers
  together; migrations and already-applied data are never auto-repaired.
- Record handoff evidence: image/JAR digest, source commit, dataset hashes, selected
  dataset list, redacted target, command, exit code and terminal statuses.

## Account preflight (when at least one selected marker is missing)

These six accounts must exist with exactly these UUIDs, phones, `ACTIVE` status
and roles (account IDs, not profile IDs; the seed never creates or modifies them):

| UUID                                   | Phone        | Role             |
| -------------------------------------- | ------------ | ---------------- |
| `5c80cb3a-9ff6-4382-b55e-86970b68d1b5` | `0909909909` | `BRANCH_MANAGER` |
| `4a923c71-b658-4e8d-9f20-167a8c3d502e` | `0900000001` | `CUSTOMER`       |
| `8c1e3a56-27d4-4b90-a681-5ef932dc074b` | `0900000002` | `CONSULTANT`     |
| `f62b190d-83a7-4c51-956e-0d742ab83916` | `0900000003` | `ACCOUNTANT`     |
| `ab5078e2-419c-46d3-8f65-72c190eab834` | `0900000004` | `STOREKEEPER`    |
| `76ec493a-d125-48b0-a397-e85f612c904d` | `0900000005` | `HR_MANAGER`     |

Preflight errors are deliberately generic; investigate without logging credentials
or password hashes. If all selected markers already match, the no-op skips account
checks; if only `showcase` is selected and already applied, it returns
`ALREADY_APPLIED` without account checks.

## Release-status caveat

Historical evidence covers a catalog-only apply on PostgreSQL 18; the expanded
suite has not been verified in repo evidence. Check the runbook's current warnings and
the [verification evidence](../../../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md)
before any apply; do not guess checksums or treat marker mismatch as repairable.
