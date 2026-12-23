# Seed dish price rounding

Approved scope: round existing catalog-v1 dish selling prices to the nearest
1,000 VND, with exact halves rounded upward, for more natural demonstration prices.

## Approaches

- Selected: edit frozen sample prices and synchronize provenance, checksums and
  seed-specific validation/tests. No database access or runtime repricing.
- Rejected: runtime rounding, which would introduce a business-rule change.
- Not selected: updating the existing local database.

Ingredients, quantities, recipes, source records, retained source prices and
historical orders remain unchanged. BR04/TS26 runtime pricing stays unchanged.
Existing applied catalog-v1 databases will reject the changed checksum; this is
not an upgrade mechanism.

Implementation choice: preserve the original sample calculation and apply the
new rounding to its frozen result, rather than recalculate from unrounded costs.
Keep the seed audit's final prices consistent at every source-row mapping.
