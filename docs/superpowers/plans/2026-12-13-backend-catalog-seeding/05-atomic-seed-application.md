# Atomic Seed Application Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Apply exactly one sample catalog atomically, without overwriting manager-maintained data.

**Architecture:** A transactional service uses explicit JDBC inserts for stable UUIDs,
a guard row serializes applications, and a marker commits with the data. Do not change JPA ID generation.

**Tech Stack:** Java 27, Spring transaction management, JdbcTemplate, PostgreSQL, Flyway.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Depends on Tasks 1 and 4; accepts only `ValidatedCatalogSeed`.
- Do not upsert/adopt/update/delete existing catalog records or seed anything outside the catalog.
- Same version/checksum → no-op; different checksum/version → fail, without automatic upgrade.
- Use a dedicated test database; rollback/concurrency require actual committed-state evidence.
- Migrations create guard/marker schema and must never insert a demo catalog by default.

## Review Focus

- Manager edits price/name after apply: rerun must not restore seed values.
- Same version with different content: reject even if counts match.
- Recipe insert fails partway through: no new category/ingredient/dish/marker remains.
- Two concurrent applications: exactly one APPLIED and one ALREADY_APPLIED.
- ID/name collision without a marker: fail; do not label others' records as seed-owned.

## Why and files

`BaseEntity` has a generated UUID and no ID setter. Changing it for seeding would affect
the entire domain. A seed-only JDBC writer preserves deterministic IDs without changing
CRUD. The marker separates “already seeded” from catalog state after manager edits.

Create under `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/`:
`CatalogSeedApplier.java`, `CatalogSeedStore.java`, `CatalogSeedResult.java`,
`CatalogSeedConflictException.java`.

- Create: `backend/src/main/resources/db/migration/V12__catalog_seed_guard_and_runs.sql`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogSeedApplierIT.java`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogSeedConcurrencyIT.java`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogSeedSchemaIT.java`

Recheck V12 is free at execution, including Task 1 renumbering. No JPA seed entity
needed for two technical tables.

## Interfaces and schema

- Consumes: Task 4 `ValidatedCatalogSeed`, `CatalogSeedIds.id(...)`.
- Produces: `CatalogSeedApplier.apply(ValidatedCatalogSeed dataset): CatalogSeedResult`,
  externally called public transactional method, not self-invocation.
- `CatalogSeedResult` has `status` enum `APPLIED` / `ALREADY_APPLIED`,
  `version`, `checksum`, `counts`; builder for construction.
- `CatalogSeedStore` constructor accepts `JdbcTemplate`; methods:
  `lockGuard(): void`, `findRun(String family): Optional<Run>`,
  `lockCatalog(): void`, `assertNoCollisions(ValidatedCatalogSeed): void`,
  `insertCatalog(ValidatedCatalogSeed): void`, `insertRun(ValidatedCatalogSeed): void`.
  `Run` contains version/checksum/counts. Store uses same datasource/transaction as applier.
- `CatalogSeedConflictException` unchecked with safe reason code
  `CHECKSUM_CONFLICT`, `UPGRADE_UNSUPPORTED` or `EXISTING_CATALOG_CONFLICT`.
- Guard table `catalog_seed_guard`: `id integer primary key check (id = 1)`;
  migration inserts only technical singleton `(1)`.
- Marker table `catalog_seed_runs`: `family text primary key`, `version text not null`,
  `checksum text not null` (64 lowercase hex), `applied_at timestamptz not null`,
  category/ingredient/dish/recipe-line counts as nonnegative integer columns.

## Transaction algorithm

1. Begin transaction, lock guard row `SELECT id FROM catalog_seed_guard WHERE id = 1 FOR UPDATE`.
   Missing guard is infrastructure failure, not permission to proceed unlocked.
2. Read marker **after** guard. Same family/version/checksum returns ALREADY_APPLIED
   before checking mutable catalog. Different version/checksum throws conflict.
3. Lock `dish_categories`, `ingredients`, `dishes`, `recipe_lines` in that order with
   `SHARE ROW EXCLUSIVE` for collision-check/write window. This also prevents a
   concurrent manager insert from passing between name check and insert.
4. Check every deterministic target ID and canonical name in its table.
   Use Task 4's NFC/whitespace/Locale.ROOT equality, accent-preserving.
   Existing ID or name is conflict, even with matching fields; no adoption.
5. Insert categories → ingredients → dishes → recipe lines with explicit IDs and
   `version=0`; dishes have null `image_id` and curated `external_image_url`.
   Bind values, no SQL string interpolation of data. Preserve frozen prices.
6. Insert marker, commit; return APPLIED only after successful commit.

Use bounded transaction timeout 60 seconds and database-local lock timeout
10 seconds; lock timeout/deadlock propagates as failure with rollback.
Operator should run in a quiet window; automatic retry/online bulk import is not scope.
Do not silently catch constraint/connection failures. Log safe diagnostic context,
not full connection strings or dataset originals.

## Implementation steps

- [ ] **1. Write schema/transaction tests first.** `CatalogSeedSchemaIT` migrates a
      disposable V11 schema through new migration, asserts exactly one guard and zero runs,
      then checks constraints and fresh-schema migration. No demo catalog rows created.
      `CatalogSeedApplierIT.appliesValidatedDatasetAndRelationships()` asserts manifest counts,
      all IDs match formula, FK relationships/quantities/prices/URLs exact, no extra accounts,
      menu sets, tokens, orders, stock or purchase rows. Compare before/after baselines,
      not assumptions that unrelated tables are empty.

- [ ] **2. Write safety cases.** On test-owned schemas:
      `sameReleaseIsNoOpAndPreservesManagerChanges()` mutates stored price/name after commit,
      reruns and compares all changed values and row counts.
      `sameVersionDifferentChecksumFails()` and `newVersionFailsWithoutUpgrade()`
      use internally validated alternate fixture manifests (do not bypass constructor).
      Validator supports only v1 input, so test upgrade conflict by planting an existing
      different-version marker then applying valid v1; marker must remain unchanged.
      `preexistingIdOrCanonicalNameFailsWithoutAdoption()` covers category, ingredient,
      dish, casing/spacing/NFC and orphan deterministic rows without marker.
      `failedRecipeInsertRollsBackEntireApplication()` uses a test-schema-only trigger
      raising on a late recipe insert; inspect committed state from another transaction.
      Existing sentinel rows remain unchanged and marker absent. No production failure hook.

- [ ] **3. Write concurrency tests.** Two separate connections/transactions with
      latches start same release apply; use bounded futures, not sleep. Assert statuses
      `{APPLIED, ALREADY_APPLIED}`, one marker, exact counts and zero duplicate recipe keys.
      Another test holds a conflicting manager insert transaction, confirms seed waits
      then detects committed name collision. Timeout case must fail within configured bound,
      release locks and leave no partial data. Do not wrap whole IT in `@Transactional`.

- [ ] **4. Establish RED on real PostgreSQL.**
      `./mvnw -B -ntp -pl backend -am -Pintegration-test -Dit.test=CatalogSeedSchemaIT,CatalogSeedApplierIT,CatalogSeedConcurrencyIT -Dfailsafe.failIfNoSpecifiedTests=false verify`.
      Missing writer/schema should fail; database unavailable is a blocker, not RED.

- [ ] **5. Implement migration, store and transactional service.** Keep classes
      profile-scoped to seed mode, with applier/store conditional on `app.seed.catalog.apply=true`
      so dry-run cannot instantiate JDBC dependencies. Task 6 supplies profile/config wiring.
      Register equivalent beans explicitly in focused IT configuration so this task is
      independently testable before the command exists. Verify JDBC participates in
      actual transaction; do not construct independent connections for inserts.

- [ ] **6. Run GREEN and gates.** Re-run focused IT, `just backend-format`,
      `just backend-check`, then the complete `-Pintegration-test verify` suite.
      Fixtures clean only their own schema/rows; no blanket repository deletion or app DB.
      Authorized commit: `feat(backend): apply catalog seeds atomically`.

## Acceptance

PostgreSQL evidence proves commit/rollback/no-op/conflicts/concurrency, not just mocks.
No change to ordinary UUID generation, catalog edit behavior or ownership semantics.
