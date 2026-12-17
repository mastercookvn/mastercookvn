# Packaged Dataset Validation Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Validate the entire packaged dataset without a database or repository checkout.

**Architecture:** The loader reads the fixed resource version; a pure validator returns
an immutable validated dataset or errors. Only validated datasets may proceed to apply.

**Tech Stack:** Java 27, existing Jackson JSON stack, JUnit; no additional importer dependency.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Depends on Tasks 2 and 3 for URL policy/resource schema.
- No database, storage, HTTP, JWT, runtime randomness or application pricing settings.
- Do not accept arbitrary operator files/paths/URLs; use one packaged version, `catalog-v1`.
- Use exact BigDecimal, whole-VND money and quantities with at most 6 decimal places; no silent rounding.
- Errors must identify resource/record key/field; do not echo entire raw inputs into logs.

## Review Focus

- Resources modified after release: reject checksum mismatches rather than blindly trusting the manifest.
- Missing recipe references or duplicate alias targets: reject before the transaction.
- Prices exceeding numeric(24,0), quantities exceeding numeric(24,6): fail early instead of writing partially.
- Invalid provenance with an otherwise valid catalog: reject the dataset; do not skip the audit.
- Artifact running outside checkout: the loader still works without reading `dish.csv`.

## Files

Create under `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/`:
`CatalogSeedDataset.java`, `CatalogSeedLoader.java`, `CatalogSeedValidator.java`,
`ValidatedCatalogSeed.java`, `CatalogSeedIds.java`, `InvalidCatalogSeedException.java`.

Create matching tests under `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/`:
`CatalogSeedLoaderTest.java`, `CatalogSeedValidatorTest.java`, `CatalogSeedIdsTest.java`.
Create invalid/minimal fixtures under `backend/src/test/resources/catalog-seed-fixtures/`.

## Interfaces

- `CatalogSeedLoader.load(): ValidatedCatalogSeed` reads classpath
  `catalog-seed/v1/{manifest,catalog,provenance}.json`.
- `CatalogSeedValidator.validate(CatalogSeedDataset dataset): ValidatedCatalogSeed`.
  Dataset carries parsed records and raw-byte hash evidence; shape follows Task 3.
- `ValidatedCatalogSeed` exposes `family(): String`, `version(): String`,
  `checksum(): String`, `categories()`, `ingredients()`, `dishes()`, `counts()`.
  Lists are immutable; category/ingredient/dish/recipe record fields follow Task 3.
  Construction accessible only to validated boundary, not arbitrary public constructor.
- `CatalogSeedIds.id(String entityType, String stableKey): UUID`:
  `UUID.nameUUIDFromBytes(UTF8("mastercookvn:catalog-seed:v1:" + entityType + ":" + stableKey))`.
  entityType is exactly `category`, `ingredient` or `dish`; reject other values.
  The `v1` namespace is frozen identity, not runtime version substitution.
- `InvalidCatalogSeedException` is an unchecked failure carrying ordered
  validation issues; no skipped rows/partial success.

Duplicate/name canonicalization: Unicode NFC, strip/collapse whitespace,
case folding with `Locale.ROOT`; preserve accents (do not equate `Bo` and `Bò`).
Within each entity type require distinct canonical names and keys. Across types
the same name is fine. Reject unexpected fields to catch misspelled resource properties.

## Implementation steps

- [ ] **1. Write failing tests.** `validatesPackagedDatasetWithoutExternalServices()`
      loads real resources and asserts manifest counts/coverage. Negative fixtures cover:
      missing resource, malformed JSON, unknown field, both content hash mismatches,
      datasetChecksum mismatch, duplicate keys/names, broken category/ingredient refs,
      empty recipe, duplicate ingredient per recipe, blank names, unsupported standardUnit,
      nonpositive money/quantity, fractional money, precision/scale overflow, invalid URL.
      Allowed units exactly `g`, `ml`, `piece` for this dataset, not global ingredient CRUD.
      Require active categories/ingredients and available dishes for this demo version.
      Provenance cases: missing record, duplicate record, orphan dish mapping, incomplete
      original-price review, source hash mismatch between manifest and provenance.

- [ ] **2. Pin identity and decimal tests.** `CatalogSeedIdsTest` asserts repeated
      key/type returns same UUID, types distinguish IDs and display-name edits do not
      affect IDs. Pin one computed literal UUID after independently checking the formula.
      Test loader retains `0.000001` exactly and rejects `0.0000001`, quantity integer
      digits >18, money digits >24. Trailing decimal zeros alone must not change value validity.
      Verify resources load through a classloader without any root CSV access.

  ```java
  @Test
  void stableIdsAreIndependentOfEntityDisplayNames() {
      assertThat(CatalogSeedIds.id("dish", "example-dish"))
              .isEqualTo(CatalogSeedIds.id("dish", "example-dish"))
              .isNotEqualTo(CatalogSeedIds.id("ingredient", "example-dish"));
  }
  ```

- [ ] **3. Establish RED.**
      `./mvnw -B -ntp -pl backend -am -Dtest=CatalogSeedLoaderTest,CatalogSeedValidatorTest,CatalogSeedIdsTest -Dsurefire.failIfNoSpecifiedTests=false test`.
      Missing classes/resources or validation assertions should fail, not external services.

- [ ] **4. Implement typed loader/validation boundary.** Use existing Jackson stack;
      look up current JSON deserialization API in Context7 before adding new calls.
      Hash raw bytes before deserializing, validate all rows and provenance, then construct
      immutable validated result. Aggregate ordered errors by resource/key/field.
      Require `family=catalog`, `version=catalog-v1`, sourceRowCount=200 and five categories
      with expected keys/order; dish/ingredient counts come from validated manifest.
      No runtime normalization beyond equality checks: resources already curated.
      Keep IDs shared between writer and tests; do not add setters to `BaseEntity`.

- [ ] **5. Verify GREEN.** Re-run focused tests, `just backend-format`,
      `just backend-check`. Loader tests must run with DB unavailable and no secrets.
      Authorized commit: `feat(backend): validate packaged catalog seed datasets`.

## Acceptance

Only complete, self-consistent, hash-checked resources produce `ValidatedCatalogSeed`.
Neither dry-run nor apply needs the original CSV; no invalid row can be silently ignored.
