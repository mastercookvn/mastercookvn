# Curated Catalog Dataset Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Turn 200 source rows into reviewable demo data with usable quantities and prices.

**Architecture:** Curate once into packaged JSON resources; do not import arbitrary CSV
at backend runtime. Keep separate provenance explaining every decision and duplicate merge.

**Tech Stack:** UTF-8 JSON, Java 27 test-only curation helpers, existing Jackson stack;
do not add Python/CSV dependencies or a runtime importer.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Leave the untracked `dish.csv` unchanged; do not stage, reformat or move it.
- Sample data, not market prices/expert recipes; quantities and dish prices are for a 10-person table.
- Prices are positive whole VND; quantities are positive with at most 6 decimal places.
- Do not extend the model with tags/subcategories or fetch URLs.
- This task covers data and test-only helpers; the runtime loader belongs to Task 4.

## Review Focus

- `1,2kg` must become 1200 g, not 12 or 1.2 g.
- Two aliases within one dish must not be automatically summed and double counted.
- Existing prices may be per-portion: review all 52, not just fill the 148 blanks.
- Merging dishes must not lose traceability for any source row.
- Reruns must not generate new prices or depend on current settings.

## Why and files

The source contains name errors, internal instructions, recipes inconsistent with dishes
and no ingredient prices. Direct import would produce a working API with incorrect
quantities/prices. Curated resources separate human judgment from a small, verifiable seed program.

- Create under `backend/src/main/resources/catalog-seed/v1/`:
  `catalog.json`, `provenance.json`, `manifest.json`, `README.md`.
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogCuration.java`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogCurationTest.java`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/CatalogProvenanceTest.java`

## Interfaces and resource format

Version/family: `catalog-v1` / `catalog`. Stable keys ASCII English slugs assigned
once, independent of display name; do not regenerate keys after spelling edits.

`catalog.json`:

```json
{
  "categories": [
    {
      "key": "cold-appetizer",
      "name": "Khai vị lạnh",
      "sortOrder": 1,
      "active": true
    }
  ],
  "ingredients": [
    {
      "key": "white-rice",
      "name": "Gạo tẻ",
      "standardUnit": "g",
      "currentPrice": 20,
      "active": true
    }
  ],
  "dishes": [
    {
      "key": "example-dish",
      "categoryKey": "cold-appetizer",
      "name": "Món mẫu",
      "description": null,
      "externalImageUrl": null,
      "standardPrice": 100000,
      "available": true,
      "recipe": [{ "ingredientKey": "white-rice", "standardQuantity": 100 }]
    }
  ]
}
```

This example illustrates the schema, not a required recipe/price for an actual dish.
Numeric values must deserialize into exact decimals, not floating point.

`provenance.json` contains `sourceFile`, `sourceSha256`, `sourceRowCount: 200`,
`rows` (exactly one entry per `sourceRecord` 1..200, excluding the header),
`ingredientDecisions`, `pricePolicy`. Each row entry contains `dishKey`, `original`
(all original cells), `sourceSubcategory`, `decisions`.
Each decision contains `field`, `before`, `after`, `reason`, `kind`
(`NORMALIZATION`, `ASSUMPTION`, `MERGE`, `PRICE_REVIEW`, `IMAGE_REPAIR`).
If unchanged, `decisions` is empty; retain the original data nonetheless. Multiple sourceRecord
values may map to one dishKey, but every affected row must explain the merge.
Ingredient decisions record aliases, standardUnit, sample unit price and rationale.

`manifest.json`: `family`, `version`, `sourceSha256`, `sourceRowCount`,
`catalogSha256`, `provenanceSha256`, `datasetChecksum`, `counts`
(`categories`, `ingredients`, `dishes`, `recipeLines`).
Calculate SHA-256 over each JSON file's raw UTF-8 bytes after final formatting.
`datasetChecksum = SHA256(UTF8("catalog-v1\n" + catalogSha256 + "\n" + provenanceSha256 + "\n"))`;
Do not hash the manifest into itself. Recompute at runtime rather than trusting declared checksums.

Test-only helper interfaces:
`CatalogCuration.quantity(String text, String targetUnit): BigDecimal`;
`CatalogCuration.samplePrice(String dishKey, BigDecimal recipeCost): BigDecimal`.
Do not call these from production. Alias/recipe decisions are curated data, not fuzzy
matching. `quantity` supports only approved conversions within the same dimension.

## Implementation steps

- [ ] **1. Record baseline without modifying input.** Calculate source SHA-256; confirm
      200 source records, category counts 59/30/89/21/1, 148 missing selling prices.
      Store original cells and record numbers in provenance. Count multiline/quoted CSV
      cells by record, not physical line. Do not use the empty ID column.

- [ ] **2. Write RED tests for curation decisions.** `CatalogCurationTest` asserts
      `quantity("1,2kg", "g") == 1200`, `quantity("0,5l", "ml") == 500`,
      count conversions only for approved count units; reject mass→volume and unparseable
      quantities. A decimal comma is not a thousands separator.
      The price helper must be repeatable by key, positive, integral and a multiple of 500.
      `CatalogProvenanceTest` asserts no missing/duplicate records in 1..200,
      `PRICE_REVIEW` for all 52 original-price rows, source mappings for every dish,
      and before/after/reason for corrections to `Kem vali` and `Chè hặp cẳm`.
      Run `./mvnw -B -ntp -pl backend -am -Dtest=CatalogCurationTest,CatalogProvenanceTest -Dsurefire.failIfNoSpecifiedTests=false test`;
      expect missing helpers/resources or failed assertions.

  ```java
  @Test
  void convertsDecimalCommaWithoutFloatingPoint() {
      assertThat(CatalogCuration.quantity("1,2kg", "g")).isEqualByComparingTo("1200");
      assertThat(CatalogCuration.quantity("0,5l", "ml")).isEqualByComparingTo("500");
      assertThatThrownBy(() -> CatalogCuration.quantity("1kg", "ml"))
              .isInstanceOf(IllegalArgumentException.class);
  }
  ```

- [ ] **3. Curate identities, names and recipes.** Create five categories in design order.
      Normalize Unicode NFC and whitespace; remove internal instructions, select one
      slash-separated variant and retain genuine variants. Review duplicates using
      name + recipe + description and record merge mappings. Correct recipes inconsistent
      with names using judgment and recorded reasons. Normalize ingredients through a
      reviewed alias list, fixing one unit per ingredient; review `Gạo`/`Gạo tẻ` before
      removing duplicate lines, without automatic summation.
      Every dish has a nonempty recipe, with each ingredient appearing once.
      Repair/remove invalid URLs with `IMAGE_REPAIR`; preserve valid http URLs unchanged.

- [ ] **4. Freeze sample prices.** Assign positive whole-VND ingredient unit prices;
      record rationale by commodity group/unit and do not round sub-dong prices to 0.
      For dishes with missing prices or unsuitable per-portion prices: recipeCost = sum of quantity × unitPrice;
      baseline = recipeCost / 0.35; multiplier = `0.95 + bucket / 100`,
      bucket = first unsigned byte of SHA-256(UTF8(dishKey)) modulo 11.
      Round HALF_UP to 500 VND, minimum 500; this is a sample-builder choice,
      not a change to application `RecipePricing`. Review outliers and record override reasons.
      Retain original prices that are reasonable per table; record a review disposition for every original price.
      Store final prices in the catalog; do not recalculate during apply.

- [ ] **5. Complete audit and hashes.** The resource README explains the demo disclaimer,
      units, stable keys, version/checksum and re-review process; do not duplicate the operator runbook.
      Complete provenance before formatting and hashing. Manifest counts are actual
      post-merge counts, not a hardcoded 200 dishes. Verify hashes after final formatting.

- [ ] **6. Run GREEN and review data.** Re-run step 2 tests and
      `just backend-format`, `just backend-check`. Review every source row and all
      ingredient price/unit decisions; tests cannot establish recipe quality or market prices.
      Authorized commit: `feat(backend): curate versioned sample catalog data`.

## Acceptance

All 200 rows are traceable; all prices/quantities are usable and assumptions explicit.
Resources are self-contained and require no root CSV at runtime. The manifest is reproducible after formatting.
