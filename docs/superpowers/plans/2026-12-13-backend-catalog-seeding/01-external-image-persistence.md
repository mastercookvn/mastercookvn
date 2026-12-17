# External Image Persistence Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Store dish image URLs without fabricating attachments or damaging existing data.

**Architecture:** Add a nullable property to `Dish`, retaining the attachment relationship.
The migration changes schema only; a constraint prevents simultaneous image sources.

**Tech Stack:** Java 27, Spring Boot 4.1.2, JPA, PostgreSQL, Flyway; use the repository toolchain.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Implement only after the user approves the plan and execution approach and resolves the pending workspace choice.
- Do not modify old migrations or run experimental SQL against the application database.
- Use English identifiers/page titles and English prose in these design/planning documents;
  actual application user-facing messages remain Vietnamese.
- The URL exception applies only to dish images; supporting and signed documents still use object storage.
- Do not fetch images, create uploader accounts, add dependencies or do frontend work in this task.
- Do not modify/delete `dish.csv` or automatically include it in a commit.

## Review Focus

- Existing databases with attachment images: upgrades must preserve FKs and existing values.
- Direct SQL writes with both sources: the database must reject them, not rely solely on the API.
- Dishes without images: remain valid after upgrade.
- Long URLs with query strings: use `text`, avoiding truncation by default varchar limits.
- Fresh database migrations: the final schema must match the entity and migration chain.

## Why and scope

`Attachment` requires upload metadata and an uploader account. Putting a URL into
`storageKey` would make `AttachmentUrls` concatenate URLs incorrectly and force seeding
to impersonate an uploader. Separate sources reflect the actual data and preserve a future refactoring path.

This task owns the persistence contract, not URL syntax or DTO mapping (Task 2).
The constraint protects exclusivity only; URL validation belongs to the application.

## Files

- Modify: `backend/src/main/java/mastercookvn/mastercookvn/catalog/Dish.java`
- Create: `backend/src/main/resources/db/migration/V11__external_dish_images.sql`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/DishImageMigrationIT.java`
- Modify: `docs/src/specification.md` — object-storage NFR and dish-image exception.
- Modify: `docs/src/models/domain-model.md` — `Dish` and related diagrams.
- Modify: `docs/src/business/accounts-and-catalog/use-case.md` — UC-DM-01 image contract.

`V11` is the next number at planning time. Before implementation, check for migrations
added by others and renumber if needed; do not overwrite existing files.

## Interfaces

- Consumes: `Dish.image` / column `image_id`, the existing nullable FK.
- Produces: `Dish.getExternalImageUrl(): String`,
  `Dish.setExternalImageUrl(String): void`, column `external_image_url text null`.
- Produces: constraint `ck_dishes_single_image_source`:
  `image_id IS NULL OR external_image_url IS NULL`.
- Do not change `BaseEntity`, ID generation, repositories or `AttachmentUrls`.

Example: `(image_id=null, external_image_url='https://example.com/a.jpg?x=1')`
is valid; `(image_id=<existing attachment>, external_image_url=<URL>)` is invalid.

## Implementation steps

- [ ] **1. Write failing migration tests.** In `DishImageMigrationIT`,
      `upgradesExistingAttachmentDishWithoutDataLoss()` creates a dedicated test schema,
      migrates to V10, creates valid attachment/category/dish records, then migrates to latest.
      Assert unchanged `image_id`, `external_image_url == null`, and unchanged category/price.
      `freshSchemaAcceptsEitherSourceOrNeither()` checks all three valid states.
      `databaseRejectsTwoImageSources()` asserts both inserts and updates with two sources violate the constraint.
      `externalImageColumnPreservesLongQueryString()` round-trips a URL longer than 255 characters.
      Fixtures must satisfy actual uploader/account FKs; do not disable constraints.

- [ ] **2. Run to establish RED.**
      `./mvnw -B -ntp -pl backend -am -Pintegration-test -Dit.test=DishImageMigrationIT -Dfailsafe.failIfNoSpecifiedTests=false verify`
      Expect a missing column/migration; a DB connection failure is not valid RED evidence.
      Use only a disposable test database as described in `backend/README.md`.

- [ ] **3. Add the migration and property.** Use a nullable text column and the constraint above.
      Explicitly map the property to the column; do not include seed rows in the migration.
      Retain the old image field and nullable semantics. Update the specification, UC and
      domain model in this task to keep the contract consistent. Do not change pricing/quantity BRs.

- [ ] **4. Run GREEN and check documentation.** Re-run the command from step 2,
      `just backend-format`, `just backend-check`, `pnpm -F @mastercookvn/docs build`.
      Commit only Markdown source, not generated SVGs. Check that the diff contains
      no demo data in migrations and no out-of-scope changes.

- [ ] **5. Review checkpoint.** When commits are authorized, stage only this task's files;
      use the message `feat(backend): support external dish image persistence`.
      Do not commit without test evidence or user authorization.

## Acceptance

Both old/new schema paths PASS on PostgreSQL; documentation explicitly states the exception.
The deliverable is independently reviewable before API changes. No data has been seeded.
