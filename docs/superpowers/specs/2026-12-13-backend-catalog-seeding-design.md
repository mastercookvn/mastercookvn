# Backend Catalog Seeding Design

## Status and intent

**Status:** The user approved the design on 2026-12-13. Implementation is present
on `feat/seeding`; database acceptance remains blocked by authentication failure
for the approved disposable test identity. No application database has been seeded.
Database apply requires separate authorization; DB-free evidence is not release approval.

Goal: use `dish.csv` to create a usable sample backend catalog comprising dish
categories, dishes, ingredients and recipe quantities for a standard 10-person table.
This is demo data based partly on assumptions, not a commercial price list or
expert-verified recipes.

The user requires a thoroughly explained plan with **each task in a separate file**,
rather than repeating the authentication plan's single-file task structure.

## Confirmed decisions

- Missing prices may be filled with reasonable sample prices and spelling errors
  corrected using judgment. No per-row confirmation is required.
- For ambiguous content, choose a reasonable interpretation and record the decision.
- Use external image URLs for now; the user will refactor to object storage later.
- Planned implementation is limited to `backend/` and related documentation; no frontend work.

## Existing state and constraints

- `dish.csv` contains 200 rows: 59 Cold Appetizer, 30 Hot Appetizer, 89 Main Course,
  21 Desserts and 1 Beverages. Selling prices are missing from 148 rows; ingredient prices are absent.
- `Dish` currently has one `DishCategory`, a positive selling price, availability status
  and an optional `Attachment`. Subcategories/tags do not exist.
- `CatalogService` already implements catalog and recipe-quantity operations; do not create parallel CRUD.
- `Attachment` represents an uploaded object with a storage key, metadata and uploader account.
  Do not fabricate attachments to hold URLs or create accounts solely to seed images.
- BR03, BR04, UC-DM-01 and UC-DM-03 govern standard tables, prices and quantities.
  An ingredient's standard unit cannot change after creation.
- The specification currently requires object storage for images. During implementation,
  explicitly reflect the new decision in the specification and domain model rather than ignoring the conflict.
- Do not modify applied migrations; add a migration using the next available number at implementation time.
- `dish.csv` is the user's untracked file; leave it unchanged and do not automatically include it in a commit.

## Approaches

### Image storage

1. Download images into object storage: consistent with the existing model, but requires
   handling downloads, buckets, metadata and uploader identity as part of seeding.
2. Add a separate URL image source for dishes: simpler data ingestion, but requires model,
   validation, response-mapping and documentation changes; URLs may break or block hotlinking.

**The user chose option 2**, because object storage will be refactored later.
Retain attachment support rather than breaking the existing model.

### Seed delivery — proposed engineering choice

1. Include sample data in a default migration: simple, but installs demo data in every database.
2. Provide a separate, explicitly invoked backend seed command using a curated dataset:
   separates demo data from schema, validates before writing and supports reruns.
3. Import arbitrary CSV files over HTTP: expands into an unrequested administration feature.

**Option 2 was selected in the approved design.** This engineering choice was proposed
by the design author and accepted as part of the overall design.

## External dish images

- Add nullable `Dish.externalImageUrl`; retain the existing `Dish.image`.
- A dish has at most one image source: an attachment, an external URL, or no image.
  Enforce this at the application boundary and in the database.
- Add optional `externalImageUrl` to input and retain `imageId`. Reject requests providing both.
  Preserve replacement-style updates: both empty means remove the image.
- Keep output `imageUrl` as the resolved display URL; return external URLs directly
  and resolve attachments as before. `imageId` is null for an external URL.
  Add output `externalImageUrl` so administration clients can identify the source when editing.
- Accept only absolute `http`/`https` URLs with a host and no credentials.
  Reject relative URLs, `file:`, `data:` and script URLs; do not upgrade HTTP to HTTPS automatically.
- The backend only stores and returns URLs; it does not fetch, proxy, inspect MIME types or check reachability.
  Do not add upload/download features or change `AttachmentUrls` to treat URLs as object keys.
- Broken images do not block seeding; blank images mean no image. Malformed URLs must be
  repaired or removed during curation with an explicit reason, not silently skipped during import.
- The external-URL exception applies only to dish images; signed documents and supporting
  documents retain the existing attachment/object-storage contract.

## Curated sample dataset

- Leave `dish.csv` unchanged. Place curated data and provenance in a seed area under
  `backend/`; the running artifact must not depend on a repository-root file.
- Review the dataset before execution; include a version, source checksum and stable seed keys.
  Do not use the sheet's empty ID column as a business key.
- Five categories: Khai vị lạnh, Khai vị nóng, Món chính, Tráng miệng, Đồ uống,
  in sheet order. Keep subcategories only in provenance; do not add a tagging system.
- Normalize Unicode, whitespace and Vietnamese names. Correct `Kem vali` to `Kem vani`
  and `Chè hặp cẳm` to `Chè thập cẩm`; record before/after/reason for other judgment-based corrections.
- Remove internal instructions from dish names. For preparation alternatives joined by `/`,
  select one variant; do not automatically expand them into multiple dishes.
- Distinguish genuine variants; merge duplicates only after reviewing names, recipes and descriptions.
  Map every source row to its target; do not promise 200 dishes after curation.
- Recipes clearly inconsistent with dish names may be replaced with reasonable sample recipes,
  with provenance recorded. Examples include a shrimp-and-pork dish missing pork or mung-bean
  cakes listing fruit ingredients. Do not claim recipes or allergen information have been verified.

### Quantities and ingredient identity

- Parse decimal commas correctly: `1,2kg` = 1200 g; convert liters to ml.
  Use exact decimals, not floating point.
- Proposed standard units: `g`, `ml`, `piece`; convert the Vietnamese count units
  `con`/`quả` to piece only when they represent the same counting meaning for that ingredient.
  Do not guess conversions from mass to volume or count.
- Normalize aliases through a controlled mapping; do not merge distinct ingredients merely
  because their names are similar. An ingredient cannot have two recipe lines in one dish.
- Review aliases known to refer to the same ingredient within a recipe to avoid double counting.
  For example, `Gạo` and `Gạo tẻ` may be duplicate data; do not automatically sum both.
- Each ingredient has one standard unit and one consistent current price throughout the dataset.

### Sample prices

- Existing prices are references only: some appear to be per-portion/retail prices;
  do not assume they are per-table prices. Review all 52 existing prices, retain reasonable
  per-table prices and replace unsuitable ones; preserve originals and adjustment reasons in provenance.
- Choose sample ingredient prices by commodity group, in whole VND per standard unit.
  Use reasonable positive gram/ml prices; do not force prices below 1 dong to zero.
  If an ingredient is unsuitable for that unit, review the unit before freezing the dataset.
- Calculate recipe costs from sample prices, using the default 35% target food cost
  and TS26's default 500-dong increment as references for reasonable sample selling prices by dish group.
- Any pseudorandom variation must be bounded and reproducible from the stable seed key;
  store final prices in the dataset. Do not regenerate prices on each run or use current
  settings to reprice a released dataset on rerun.
- Do not describe sample prices as market quotations or change application pricing policy automatically.

## Seed execution and safety

- The backend command is explicitly opt-in, opens no HTTP server and uses a dedicated
  `seed-catalog` profile. Never seed on API startup or run alongside `api`, `api-review` or `bootstrap-admin`.
- Default to validate/dry-run: print the version, category/dish/ingredient/recipe-line
  counts, errors and planned changes. Writing requires a separate apply flag.
- Dry-run performs dataset-only checks without connecting to a database or running migrations.
  Only apply uses the normal datasource and migrations; clearly print the target without credentials.
- Validate the complete dataset first; apply creates categories, ingredients, dishes and
  recipe lines in one transaction. Any failure rolls back all data from that application.
- Derive stable UUIDs from seed keys; do not use dish names as permanent identifiers.
  Add a seed-run marker containing the dataset version/checksum in the same transaction.
- Serialize applications through a dedicated database guard; check the marker after acquiring it.
  Two processes must not create two datasets concurrently.
- If the same version/checksum has already been applied, report that and perform no writes.
  The same version with a different checksum is a conflict.
- Reject ID collisions, existing seed data without a marker, or names colliding with the
  existing catalog and require review; do not adopt other records as seed-owned.
- Do not overwrite manager edits, delete data to rerun, or reset the database.
  A new dataset version is not an upgrade mechanism for the old catalog: fail explicitly
  until a separate upgrade requirement exists.
- Do not create fake accounts, tokens, orders, menu sets, stock or purchase history.
  The command must not require a JWT secret, object storage or upload permissions.

## Verification expectations

- Unit tests: valid/invalid URLs, simultaneous image sources, source selection and image-clearing
  updates; decimal-comma/unit parsing; aliases and duplicate recipes; stable prices/IDs; provenance coverage.
- Context/profile tests: seed mode opens no web server, never runs automatically in API/review/bootstrap,
  and dry-run initializes no database and terminates with the correct exit status.
- PostgreSQL IT: new migrations over old data; image-source constraint; seed data and recipe
  relationships; rollback; rerun; conflicts; competing applications; preservation of user edits.
- Test catalog views, including dishes in menu sets; external URLs must not require a storage base URL.
  Separately test that the existing attachment path still works.
- Integration tests use a dedicated test database, not manual seeds or the application database.
- During implementation: `just backend-format`, `just backend-check`,
  `./mvnw -B -ntp -pl backend -am -Pintegration-test verify` and
  `./mvnw -B -ntp -pl backend -am -Papi-review verify` when the contract changes.
  Report actual blockers; do not treat mocks as database evidence.

## Plan packaging and approval

After design approval, create a dedicated plan directory whose `README.md` contains
only the goal, dependency order and links. Each task has its own Markdown file explaining
context, rationale, scope, exact files, input/output examples, decisions, steps,
test cases, verification commands and acceptance criteria.

Expected task groups: image-contract updates; model/migrations; catalog mapping and
validation; dataset curation and provenance; seed command/safety; database evidence;
operator documentation and handoff. Do not consolidate task details into the README.

Do not implement, seed a database, start services, install dependencies or commit during
this design phase. Use writing-plans to finalize the task breakdown only after approval.
These design and planning documents use English as explicitly requested by the user;
actual application user-facing content remains Vietnamese.
