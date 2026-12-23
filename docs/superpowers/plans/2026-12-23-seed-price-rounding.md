# Seed Price Rounding Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Round frozen demonstration dish prices to the nearest 1,000 VND.

**Architecture:** Change catalog-v1 data and its audit evidence together. Preserve
the existing sample-price calculation, then round its frozen result half-up to
1,000. Do not alter runtime pricing or access the database.

**Tech Stack:** Java, existing backend tests, JSON seed resources.

**Spec:** `docs/superpowers/specs/2026-12-23-seed-price-rounding-design.md`

## Global Constraints

- Exact halves round upward; ingredients and recipes remain unchanged.
- Preserve source records, keys, counts and retained original prices.
- Keep runtime BR04/TS26 behavior unchanged.
- Do not commit automatically or change existing database records.

## Review Focus

- Half-thousand prices round upward; already whole-thousand prices stay unchanged.
- All source-row price decisions match the canonical dish, including merged rows.
- Ingredient prices remain untouched, including prices below 1,000.
- Manifest hashes match final formatted resource bytes.
- Previously applied seeds remain protected by the existing checksum conflict.

---

### Task 1: Round seed prices and synchronize audit evidence

**Files:**

- Modify: `backend/src/main/resources/catalog-seed/v1/{catalog.json,provenance.json,manifest.json,README.md}`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/CatalogSeedValidator.java`
- Modify/test: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/{CatalogCuration.java,CatalogCurationTest.java,CatalogProvenanceTest.java,CatalogSeedLoaderTest.java}`

**Interfaces:**

- Consumes: existing frozen catalog and `CatalogCuration.samplePrice(String, BigDecimal)`.
- Produces: same seed schema and method signatures with whole-thousand dish prices.

- [x] Add regression assertions for all dish prices being divisible by 1,000,
      mixed-salad becoming 162,000, and source-row decisions matching final prices.
      Update curation boundary expectations to cover half-up and minimum 1,000.
- [x] Run focused tests and confirm failure against the old seed.
- [x] Round each frozen dish price with integer arithmetic; synchronize price
      decisions and policy metadata. Preserve all non-price catalog fields and originals.
- [x] Update seed-specific validator and test-only curation calculation to match
      the approved two-stage rounding. Recompute raw-byte hashes and pinned checksum.
- [x] Update the seed README to describe the final tariff rounding separately
      from runtime TS26.
- [x] Run focused seed tests, `just backend-format`, `just backend-check`, and
      `git diff --check`. Compare catalog against its original revision to verify only
      dish prices changed. Review final diff; report results without a commit.

## Execution evidence

- Four regression failures observed before implementation; 78 focused seed tests
  passed after implementation.
- Exactly 82 dish prices changed. Full structural comparison confirms every other
  catalog field, ingredient decision and original source cell is unchanged.
- `just backend-format`, `just backend-check`, and `git diff --check` passed.
- The formatter also inserted two unrelated blank lines in
  `DemoLoginController.java`; those formatter-only edits were restored afterward
  to keep this change seed-only. That file's pre-existing formatting is not fixed here.
- No database access, commits, dependency changes or runtime pricing changes.
- Final full unit-test run after restoring unrelated formatter edits:
  461 tests, zero failures/errors/skips.
- Independent review: no actionable findings; all 200 source-row price decisions
  and final hashes verified. No business documentation/report synchronization needed.
