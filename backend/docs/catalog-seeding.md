# Demo catalog operator runbook

## Scope and release status

This is an explicitly invoked demo/test operation, never automatic on normal startup.
The approved design implements BR03/BR04 and UC-DM-01/03 without changing pricing policy.
Read the [release evidence](../../docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md)
before delivery: strict PMD and live PostgreSQL acceptance are not green.
No application database has been seeded. Apply anywhere requires separate target approval.

The fixed `catalog-v1` dataset accounts for 200 source rows and contains 5 categories,
222 ingredients, 195 dishes and 1,507 recipe lines. Quantities and selling prices are
samples for a standard 10-person table. Ingredient prices, recipe correctness, nutrition,
allergens and market prices are **not expert-verified**. Do not use this as a commercial quote.

Dataset checksum:

```text
9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796
```

The released files are `src/main/resources/catalog-seed/v1/{manifest,catalog,provenance}.json`.
The manifest records original source and curated-file hashes. Provenance records every
source-row mapping, merges, corrections, recipe assumptions and price decisions.
The original root `dish.csv` is unchanged and is not runtime input. Do not format,
regenerate or hand-edit released JSON to bypass a checksum failure.
The command only reads packaged JSON, never arbitrary CSV or a directory of operator data.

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
mode=dry-run version=catalog-v1 checksum=9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796 categories=5 dishes=195 ingredients=222 recipeLines=1507
VALIDATED
Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.
```

Exit status is 0. This establishes packaged-data validation **only**: it does not
check credentials, migrations, schema drift, existing-name collisions or apply readiness.
Invalid data reports `VALIDATION_FAILED` with safe issues and a nonzero exit.
Profile, configuration and startup failures also exit nonzero; do not interpret an
earlier summary or the absence of verbose framework logs as success.

## Explicit apply: separately approved disposable target only

**Do not execute this example under the current blocked acceptance state.** The sole
approved target is `localhost:5433/mastercookvn_test`; its approved identity failed
authentication before DDL. Do not retry, try other credentials, fall back to port
5432, reset a database or change services. The owner must resolve the blocker and
reauthorize verification first. Existing dedicated-test setup is documented in the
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

Schedule a quiet window: the independent READ_COMMITTED catalog transaction has a
60-second timeout and 10-second local lock timeout. It serializes on the seed guard,
then locks categories, ingredients, dishes and recipe lines in order on first apply.
These table locks block competing catalog writes; do not run beside active catalog editors.
The command prints the data summary followed by a redacted target, for example
`target=localhost:5433/mastercookvn_test` (no credentials/query parameters).
Unsupported target forms print `[đã ẩn]`; this is not a substitute for target approval.

| Terminal status                                   | Exit    | Meaning                                                       |
| ------------------------------------------------- | ------- | ------------------------------------------------------------- |
| `VALIDATED`                                       | 0       | Data-only dry-run; no DB preflight or writes.                 |
| `APPLIED`                                         | 0       | Catalog and version/checksum marker committed together.       |
| `ALREADY_APPLIED`                                 | 0       | Matching marker; no catalog writes, even after manager edits. |
| Validation/configuration/startup/conflict failure | Nonzero | Stop and investigate; no success claim.                       |

`APPLIED` and `ALREADY_APPLIED` are implemented behavior, **not observed live PostgreSQL
results in this release evidence**. After authorization, acceptance must verify committed
rows, relationships, rollback and unchanged snapshots, not just console text.

## Reruns, conflicts and recovery

- Matching family/version/checksum returns `ALREADY_APPLIED` without recreating or
  overwriting rows. Manager edits are preserved; rerun is not a repair operation.
- Same version with a different checksum fails. A new version also fails explicitly:
  this command is not an upgrade mechanism.
- Existing stable IDs, names or seed-looking records without the matching marker
  are conflicts. Data-only validation cannot predict these.
- Stop, retain safe output/exit code and artifact/dataset hashes, and review the
  approved target, provenance and existing catalog with the owner. Do not adopt
  existing records as seed-owned, delete markers, clear catalog tables, overwrite
  manager edits or reset the DB to make a retry succeed.
- A failed catalog transaction rolls back its inserts and marker together. This
  guarantee still requires live PostgreSQL acceptance; preceding migrations are separate.
  Arbitrary removal of successfully seeded data later is unsupported, particularly
  once other business records reference it. Obtain a separately reviewed change instead.
- Authentication, lock timeout or schema validation failures are not permission
  to bypass safety pins. Resolve the cause through the owner before any approved retry.

For handoff, record the JAR SHA-256, manifest/source hashes, reviewed configuration,
redacted target, command, exit code and terminal status. Keep unit, real-process,
packaged-JAR and PostgreSQL evidence separate. Never report that the application DB
was seeded or that hotlinks/recipes/prices were verified by these checks.
