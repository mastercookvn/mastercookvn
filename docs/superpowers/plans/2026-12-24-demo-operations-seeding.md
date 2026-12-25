# Catalog Seeding Expansion Implementation Plan

**Goal:** Extend the existing catalog seed with equipment, operational staff, and catering services, then apply it to the homelab using `kubectl`.

**Architecture:** Extend the existing non-web `seed-catalog` command, not a new seed profile. Keep the released catalog data and its marker intact and add small equipment, staff, and service resources under `catalog-seed/`; track their application independently within the same command so an already-applied catalog can receive the additions. A single transaction protects each invocation's required writes, with conflicts reported rather than overwriting data.

**Tech stack:** Java 27, Spring Boot, PostgreSQL, Flyway, JUnit.

**Business references:** `docs/src/specification.md` BR04, BR07, BR12 and BR13; `docs/src/business/accounts-and-catalog/use-case.md` UC-DM-04/05; `docs/src/business/system-parameters.md`; `docs/src/models/domain-model.md`.

## Scope and constraints

- The six supplied accounts already exist. Check their UUID, phone, ACTIVE status and expected role before the first apply; do not create, update, link, unlock, reset passwords, or grant roles to them. Never log credentials or password hashes.
- Account checks: `5c80cb3a-9ff6-4382-b55e-86970b68d1b5` / `0909909909` / `BRANCH_MANAGER`; `4a923c71-b658-4e8d-9f20-167a8c3d502e` / `0900000001` / `CUSTOMER`; `8c1e3a56-27d4-4b90-a681-5ef932dc074b` / `0900000002` / `CONSULTANT`; `f62b190d-83a7-4c51-956e-0d742ab83916` / `0900000003` / `ACCOUNTANT`; `ab5078e2-419c-46d3-8f65-72c190eab834` / `0900000004` / `STOREKEEPER`; `76ec493a-d125-48b0-a397-e85f612c904d` / `0900000005` / `HR_MANAGER`.
- These UUIDs are account IDs; do not assume they are staff or customer profile IDs. Operational staff are separate, unlinked profiles.
- Seed `equipment_types`, `staff`, and `services` only. Services include **dọn dẹp**, **trang trí cổng**, and **karaoke**, provided as catering extras; prices are illustrative.
- Include enough active cooks, servers, drivers, and counters to exercise staffing. Use unique fictional names and phones, avoiding supplied account phones. Seed realistic equipment across `PERSON`, `SETUP_TABLE`, `MEAL`, and `MANUAL` bases where valid; initial stock has `owned = ready`, `in_use = damaged = 0`. All sample quantities and compensation prices are explicitly non-commercial.
- Do not seed `roles`: migration V5 already provides them. Do not seed `business_settings` or `deposit_refund_tiers`: `SettingsHistory.current()` already falls back to `SettingsValues.defaults()`. Preserve existing settings and history.
- Do not seed menu sets in this first iteration: they are optional and require catalog dependencies. Do not seed orders, contracts, reservations, transactions, assignments, audit history, or other fabricated workflow records.
- Preserve the existing `catalog-v1` dataset and checksum byte-for-byte. Add new small files under `backend/src/main/resources/catalog-seed/`, not to the enormous `catalog.json`; update the existing catalog seed loader and command to consume them. Do not read or reformat the large file unnecessarily.
- Ordinary API startup must never seed. Keep the existing `seed-catalog` profile's isolation and reject mixed API/bootstrap profiles. Default dry-run performs no database connection or migration; apply requires `APP_SEED_CATALOG_APPLY=true` and an approved database target.

## Task 1: Extend catalog data and validation

**Files:** Add small data files under `backend/src/main/resources/catalog-seed/`; extend `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/` and its existing tests in `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/`.

- [ ] Define a versioned, stable dataset with deterministic UUIDs, unique staff phones and equipment/service names, and realistic values. Set status and position values to the existing domain enums, not invented roles.
- [ ] Write tests for valid packaged data and invalid duplicates, unknown enum values, negative quantities/prices, and equipment stock invariant violations.
- [ ] Implement validation before any database access. Print counts and a clear demo-data disclaimer, never credentials.
- [ ] Run the focused loader/validator tests and verify invalid datasets fail without attempting database writes.

## Task 2: Extend the catalog apply path

**Files:** Extend `CatalogSeedRunner`, `CatalogSeedApplier`, `CatalogSeedStore` and related catalog seed types under `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/`; add a forward-only Flyway migration only if the existing marker schema cannot represent the additional data safely; extend existing catalog seed tests.

- [ ] Retain and test existing behavior: missing/false apply means validation only; reject invalid apply values, command-line arguments, web mode, and mixed profiles. Verify ordinary `api` startup does not seed.
- [ ] Test a fresh database and an already-applied `catalog-v1` database. On the latter, insert the new records without re-inserting or changing the existing catalog. Check the actual existing marker and checksum rather than assuming they match documentation.
- [ ] Test atomic rollback and concurrent apply against real PostgreSQL. Reuse the catalog guard and lock affected tables in a consistent order; perform account checks, collision checks, necessary inserts, and markers in one transaction.
- [ ] Use stable IDs and a separate version/checksum marker for the added dataset within the same catalog command. An identical rerun reports that each part is already applied without overwriting manager edits; mismatched markers and unmarked ID, name, or phone collisions fail clearly. Never adopt existing records silently.
- [ ] Test missing, locked, wrong-phone, and wrong-role accounts: each must fail before seed writes. Do not check or modify passwords. Test that a retry after a successful apply is non-destructive.
- [ ] Extend the existing catalog seed without weakening its environment protections, checksum validation, or conflict rules. Do not change or remove the existing catalog marker.
- [ ] Run the focused tests and the PostgreSQL integration suite. Do not run database migrations against any target without confirming it is an approved disposable test database.

## Task 3: Documentation, verification, and homelab rollout

**Files:** Update `backend/docs/catalog-seeding.md`, `backend/README.md`, and `docs/src/deploy/homelab-demo.md`; inspect `deploy/` and existing Kubernetes configuration to define a one-off Job using the approved backend image and existing database Secret references.

- [ ] Document account prerequisites, expanded catalog scope, sample prices and phones, dry-run and apply commands, target approval, per-dataset statuses, safe reruns, conflict recovery, and the fact that dry-run cannot validate database state.
- [ ] Document that normal startup, account provisioning, and manager bootstrap remain separate from the existing catalog seeding operation.
- [ ] Run `just backend::format`, `just backend::check`, and `./mvnw -B -ntp -pl backend -am -Pintegration-test verify` against an approved dedicated test database. Report any blocked checks rather than implying they passed.
- [ ] Confirm `git diff` contains no changes to released catalog JSON or unrelated user work.
- [ ] Before homelab writes, use read-only `kubectl` inspection to confirm current context, namespace, existing backend image digest, database service and Secret references, pending migrations, existing catalog marker, and account prerequisites without exposing secrets. Stop if the target, backup/restore policy, credentials, or marker state are uncertain. The catalog runbook and packaged manifest currently show different checksums; investigate the actual homelab marker rather than guessing.
- [ ] Build and release the reviewed backend image using the repository's established workflow; verify the deployed digest before running a one-off Kubernetes Job with `SPRING_PROFILES_ACTIVE=seed-catalog` and `APP_SEED_CATALOG_APPLY=true`. Inject datasource credentials from existing Secret references, never plaintext or command-line values. Do not modify the running API Deployment to seed.
- [ ] Use `kubectl` to observe Job completion and safe logs, verify the new data and unchanged existing catalog, then rerun once to verify the no-op behavior. Report actual commands, target, image digest, statuses, and blockers. Do not delete or reset database data to resolve conflicts.

## Review focus

- A changed or missing account must not cause partial seed writes or credential changes.
- Pre-existing data with a conflicting identity must never be silently adopted or overwritten.
- Concurrent runs must not duplicate data; a failure must roll back both data and marker.
- Repeated runs must not undo edits made after the first apply.
- A validation-only run must not initialize a database or require production credentials.
