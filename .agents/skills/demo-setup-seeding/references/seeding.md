# Demo data seeding (`seed-catalog`)

Authoritative runbook: `backend/docs/catalog-seeding.md` (commands, statuses,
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
accepted for `APP_SEED_CATALOG_APPLY`.

## Step 1 — Dry-run (always safe, no DB)

```sh
scripts/seed-dry-run.sh            # or: SPRING_PROFILES_ACTIVE=seed-catalog \
                                   #      APP_SEED_CATALOG_APPLY=false java -jar "$BACKEND_JAR"
```

Success prints per-dataset counts, `VALIDATED` and exits 0. This validates
packaged data only: no credentials, migrations, schema drift, accounts, markers or
collisions are checked. `VALIDATION_FAILED` or nonzero exit means stop.

## Step 2 — Apply (mutating, gated)

Apply runs the **full normal Flyway migration chain** (not just seed migrations),
Hibernate schema validation, then the seed transaction: it locks core catalog,
operational, customer/order, purchase/inventory, settings and proposal tables,
writes a settings row and target-food-cost acceptance, and changes current
ingredient prices (accepted/adjusted December proposal lines). A 60s transaction
timeout and 10s local lock timeout apply; account/catalog writers may block.

Before apply, all of these must hold:

1. **Approved isolated target**: a disposable demo DB or an approved restored copy.
   Locally that is the dedicated test DB from `backend/compose.yaml`
   (`jdbc:postgresql://localhost:5433/mastercookvn_test`). Credentials through
   environment only; verify authentication works before DDL.
2. **Read-only preflight** of the exact target: database/user identity, migration
   history (`flyway_schema_history`), the four markers, the six accounts below, and
   absence of conflicts (any pre-existing inventory period, purchases or meals in
   the demo months, a December proposal, existing settings/acceptances, customer/
   order/menu-set/staff/phone identity collisions, changed catalog availability).
3. **Owner approval and a quiet window.** Stop on any conflict; never adopt rows,
   delete markers, reset the DB, or bypass a safety check to make a retry succeed.

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar "$BACKEND_JAR"
```

## Step 3 — Read the result

| Terminal status             | Exit | Meaning                      |
| --------------------------- | ---- | ---------------------------- |
| `VALIDATED`                 | 0    | dry-run, no DB writes        |
| `<dataset>=APPLIED`         | 0    | dataset and marker committed |
| `<dataset>=ALREADY_APPLIED` | 0    | marker matched, no writes    |
| anything else / nonzero     | ≠0   | stop and investigate         |

All four statuses print independently. Catalog + operations + food-cost commit in
one transaction with their markers; showcase commits separately after. A showcase
conflict leaves the first three committed and exits nonzero with no `showcase=`
line. Migrations are **not** rolled back by a later seed failure.

## Reruns, conflicts, recovery

- Identical rerun → `ALREADY_APPLIED`, no writes, manager edits preserved.
- Same version with a different checksum, or a new version, fails explicitly.
- Existing records that look like seed data without the marker are conflicts.
- A failed combined transaction rolls back its inserts and all three markers
  together; still, migrations and already-applied data are never auto-repaired.
- Record handoff evidence: JAR SHA-256, dataset hashes, redacted target, command,
  exit code and terminal statuses.

## Account preflight (when at least one marker is missing)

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
or password hashes. If all markers already match, the no-op skips account checks.

## Release-status caveat

Historical evidence covers a catalog-only apply on PostgreSQL 18; the expanded
suite and the current homelab marker state have not been verified. Check the
runbook's current warnings and the
[verification evidence](../../../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md)
before any apply; do not guess checksums or treat marker mismatch as repairable.
