# Catalog v1 — curated demonstration data

This is **sample data**, not market quotations, expert recipes, allergen information
or food-safety advice. Quantities and dish selling prices refer to **one standard
10-person table** (BR03, UC-DM-01/03). Raw-style dishes require professional
food-safety review before real service. Recipes are ingredient/cost examples, not
preparation instructions. No source website or image has been fetched or verified.

## Contents and identity

- `catalog.json`: five ordered categories, 222 ingredients, 195 dishes, 1507 recipe lines.
- `provenance.json`: all 200 source records, original ordered cells and ordered
  `sourceHeaders`, source subcategories, explicit curation/merge decisions, ingredient
  aliases and commodity pricing rationale, and frozen dish price calculations.
  Duplicate empty headers are intentionally preserved; cell positions, not dictionary
  keys, identify the original columns. Empty ID cells are not business identities.
- `manifest.json`: family `catalog`, version `catalog-v1`, source/file/dataset hashes
  and actual post-merge counts.

ASCII English keys are assigned identities, not transformations of Vietnamese
display names. Keep a key stable when correcting a label. Subcategories remain
audit-only; they do not add application tags or categories.

Five reviewed duplicate pairs map to one dish each: records 17/21 (duck/cabbage),
25/52 (shrimp/pork/coconut heart; “large” is not another standard table),
44/58 (vinaigrette salad), 181/189 (caramel flan) and 186/188 (mixed fruit).
All affected records explain their merge. A merged dish keeps the first record's
image; alternate original URLs remain in provenance. Named accompaniments, flavors,
species and cooking methods otherwise remain genuine variants.

## Units and frozen prices

Each ingredient has exactly one unit and positive whole-VND unit price. Use `g`
for explicitly weighed inputs, `ml` for explicitly measured liquids and `piece`
only for the counted oysters, eggs/yolks, buns and whole pomelos. Shell-on, shucked,
raw, cooked, dried and rehydrated inputs are distinguished in ingredient decisions.
Never infer density, edible yield or count-to-mass conversions. The test-only
quantity helper accepts `con`/`quả` only after the ingredient's counting meaning
has been reviewed; it is not an automatic alias resolver.

The two `Gạo`/`Gạo tẻ` lines in each of records 115 and 151 describe one 1200g
dry-white-rice quantity, not 2400g. Neither alias normalization nor merging sums
quantities. Ordinary cooking/brewing water is not a stock commodity; purchased broth,
coconut liquids and dry brewing tea have explicit priced identities. Food-contact
banana leaf and a discarded salt crust are cost inputs, not edible portion claims.

All 52 source selling prices were reviewed, including apparently table-sized ones.
Four references survive (records 50, 93, 109, 118); 48 are replaced after portion,
recipe-completeness and cost review. The retained hotpot and seabass references
deliberately have higher sample food cost than 35%; retaining them is a manual
demo tariff choice, not an assertion about market margin. All 148 missing prices
have a frozen assumption. Every canonical dish has its recipe cost and disposition
in `pricePolicy.dishPrices`.

The other 191 dish prices use exact decimal arithmetic:

```text
recipeCost = sum(standardQuantity * currentPrice)
bucket = first unsigned byte of SHA256(UTF8(dishKey)) modulo 11
sample = recipeCost / 0.35 * (0.95 + bucket / 100)
frozenPrice = max(500, round HALF_UP(sample / 500) * 500)
standardPrice = round HALF_UP(frozenPrice / 1000) * 1000
```

The final tariff rounding makes demonstration selling prices whole thousands of
VND (for example, 161,500 becomes 162,000). The four retained references already
meet this increment. Ingredient prices and original source cells are unchanged.

This is a one-time sample-builder policy initially referencing BR04/TS26 defaults,
with separate 1,000-VND demo tariff rounding, **not**
a change to application `RecipePricing` or runtime TS26. All prices are stored final; applying
this version must never recalculate them from current settings, clocks or randomness.
The premium whole-lobster, geoduck, crab and beef dishes intentionally cost more
than vegetable sides. Whole-VND gram/ml prices remain positive, including salt
and broth; no sub-dong commodity is rounded down to zero.

Important assumptions include added pork in named shrimp/pork salads, named vegetables
and sauces missing from copied recipes, corrected dried-seafood identities, true
lobster rather than ordinary shrimp, and mung-bean fruit-shaped cakes rather than
cut fruit. “Vi cá” uses an explicitly labeled **plant-based substitute**, and the
dish display name/description say so. “Cá heo” means the named freshwater fish,
not a marine mammal. Herbal tea is brewed from dry tea, not recursively made from
ready tea. Every row's recipe decision states its specific interpretation.

## Integrity and re-review

Source SHA-256: `ca1bcaaeb9902ec3107fa7c3a06198f54e75bc61daae4bfc43a9dc1308790116`.
The original root CSV is a one-time reference, unchanged and **not required** to
load or test these resources. No CSV importer/generator is shipped.

Hash the final formatted **raw UTF-8 file bytes**, including their final newline.
Never parse/reserialize before checking a hash:

```text
catalogSha256 = SHA256(raw catalog.json)
provenanceSha256 = SHA256(raw provenance.json)
datasetChecksum = SHA256(UTF8("catalog-v1\n" + catalogSha256 + "\n" + provenanceSha256 + "\n"))
```

## Additional packaged families

Released files `operations.json`, `food-cost.json` and `showcase.json` are independent
immutable families in the same packaged directory, not part of the catalog checksum:

- `operations.json`: family `operations`, version `operations-v1`, raw SHA-256
  `b418d837a5e5782a3f325fddb1cddad746712d04e998ec07e9dde16b30f9bea7`.
  Equipment, unlinked staff and services are sample data only.
- `food-cost.json`: family `food-cost`, version `food-cost-v1`, raw SHA-256
  `af6de316aed9f0b77432bf0508749bb0bf63d96711a7a3a1a07b6b8b63f4fd60`.
  Fixed September–November 2026 closed inventory periods, October target-food-cost
  acceptance, and the open December 2026 price proposal use source purchases, meal
  revenue records, count lines and decisions. Dates are fixed for the 2026-12-29
  demo, not derived from the clock. Food-cost seed quantities are in each catalog
  ingredient's standard unit; `chicken` follows the documented NL01 example in grams
  (10 kg opening/600,000 VND, 30 kg purchased/2,100,000 VND, 8 kg closing/540,000 VND,
  2,160,000 VND consumption against 24,000,000 VND dish revenue). It creates no
  accounts, contracts, payments or equipment issues.

  The two orders use channel `ON_BEHALF` and are created by the existing
  `CONSULTANT` account for a separate customer profile; no account is created or
  linked. The file declares `countConvention` `OMITTED_CATALOG_INGREDIENTS_ZERO`:
  each period explicitly lists every ingredient with opening or purchase activity
  (including explicit zeroes), while omitted catalog ingredients are intentionally
  zero and are materialized as full count rows for all 222 ingredients. The loader
  rejects a missing count for any ingredient with opening or purchase activity;
  applying the seed also materializes the omitted zero count rows and is restricted
  to isolated/restored demo databases with explicit preflight as described in the
  runbook.

- `showcase.json`: family `showcase`, version `showcase-v1`, raw SHA-256
  `9a8c7f1e137151aeafa1b66472e068509e3aedca18752b33a6834632f125df64`.
  It fills the screens the other datasets leave empty: six available menu sets of
  seven or eight dishes, five more equipment types, thirteen more unlinked staff (enough
  crew for two ten-table meals on one day), five more services, and four `PENDING`
  on-behalf orders with five `PLANNED` meals between January and March 2027. The orders
  cover one meal, two meals of ten tables each, and a meal served in two sittings
  (30 serving tables on 15 setup tables). They have no survey, contract or payment, so the
  normal workflow starts from them. Meal prices are the sum of the dish and service
  snapshots; none of the dates carries a holiday surcharge and delivery stays zero until
  the survey. Menu sets avoid the six dishes whose external image is known to be broken.
  Customer names, phones `0900000101`–`0900000104`, staff phones `0918000012`–`0918000024`
  and service prices are fictional.

These files are loaded only through the isolated `seed-catalog` profile and tracked
with separate `catalog_seed_runs` markers. Do not format or regenerate them to bypass
checksum or conflict failures. The catalog hash and `catalog.json`/`provenance.json`
remain unchanged; the marker family/checksum is the conflict authority.

Before freezing a replacement dataset, review every source mapping, recipe identity,
unit, alias, price and duplicate decision; preserve originals and explain changes.
Format JSON before hashing, recompute all counts/checksums, and run the two curation
test classes plus backend format/check gates. A released version is immutable:
a changed checksum under the same version is a conflict, not a catalog update.
A new version is not an automatic upgrade mechanism for previously applied data.
