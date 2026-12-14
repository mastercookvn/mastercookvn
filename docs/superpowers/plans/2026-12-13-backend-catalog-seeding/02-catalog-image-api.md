# Catalog Image API Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Dish CRUD accepts explicit image sources and every catalog view returns the correct URL.

**Architecture:** Share one URL policy between the catalog and seed validator.
Keep `imageUrl` as the display URL and add `externalImageUrl` so editing preserves source information.

**Tech Stack:** Java 27, Spring Boot 4.1.2, existing MVC validation/error handling, JUnit.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Depends on Task 1; do not execute before plan approval and resolution of the pending workspace choice.
- Dish images only; do not change the attachment resolver or add network I/O.
- Do not automatically upgrade HTTP to HTTPS; preserve existing attachment behavior.
- DTOs/inputs/test fixtures with 4 or more fields use builders per `backend/AGENTS.md`.
- Do not change catalog permissions, pagination, pricing or historical snapshots.

## Review Focus

- Replacement updates omitting both sources must remove the image, not retain the old URL.
- Switching attachment ↔ external must clear the previous source.
- External URLs must not require storage-base-URL configuration.
- Dishes in menu sets must resolve images the same way as the dish endpoint.
- Service calls bypassing MVC must still reject invalid URLs/two sources.

## Why and files

`CatalogService.applyDish` currently reads only `imageId`; `toDishView` uses
`AttachmentUrls`. Adding only an entity field would allow storage but not display,
and editing clients could accidentally delete the URL or treat it as an attachment.

- Modify: `backend/src/main/java/mastercookvn/mastercookvn/catalog/CatalogDtos.java`
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/catalog/CatalogService.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/catalog/DishImages.java`
- Create: `backend/src/main/java/mastercookvn/mastercookvn/catalog/InvalidDishImageException.java`
- Create: `backend/src/test/java/mastercookvn/mastercookvn/catalog/DishImagesTest.java`
- Modify: `backend/src/test/java/mastercookvn/mastercookvn/catalog/CatalogServiceTest.java`
- Modify: `backend/src/test/java/mastercookvn/mastercookvn/catalog/CatalogServiceIT.java`
- Modify: `backend/src/test/java/mastercookvn/mastercookvn/api/ApiReviewContractIT.java`
- Update every `DishInput` / `DishView` construction found by symbol search.

## Interfaces

- Consumes: Task 1 entity accessors.
- Produces: `DishImages.normalizeExternalUrl(String value): String`
  (null/blank → null, otherwise strip outer whitespace and validate).
- Produces: `DishImages.validateSources(UUID imageId, String externalImageUrl): void`.
- Produces: `InvalidDishImageException`, `ApplicationException.Kind.INVALID_INPUT`,
  code `INVALID_DISH_IMAGE`, detail `Nguồn ảnh món không hợp lệ.`
- `DishInput` shape: existing fields plus nullable `externalImageUrl: String`
  next to `imageId`; `DishView` similarly exposes it next to `imageUrl`.
- `imageUrl = externalImageUrl != null ? externalImageUrl : attachmentUrls.urlFor(image)`.
  `imageId` remains null for an external-only dish.
- Existing `createDish(DishInput)` / `updateDish(UUID, DishInput)` signatures unchanged.

Policy: absolute URI, case-insensitive scheme `http` or `https`, nonempty host,
no user-info; reject malformed URI, embedded whitespace/control characters and
invalid port. Port absent or 1–65535. Preserve path/query/fragment; no DNS lookup.
Do not rewrite URL encoding or scheme. ASCII/punycode host is accepted; raw Unicode
host without valid URI host is rejected rather than silently transformed.
Blank is no image, not an invalid external source.

Examples: `http://example.com/a.jpg?width=500` accepted unchanged;
`//example.com/a.jpg`, `data:image/png,...`, `https://u:p@example.com/a` rejected.

## Implementation steps

- [ ] **1. Write failing policy tests.** `DishImagesTest` parameterizes valid
      HTTP/HTTPS, uppercase scheme, query/fragment, punycode, null/blank and trimming.
      Reject relative, missing host, user-info, `file`, `data`, `javascript`, spaces,
      newline/control, malformed escapes and ports 0/65536. Assert no HTTP upgrade.
      Test both sources invalid, each single source valid, neither valid.

  ```java
  @Test
  void preservesHttpAndRejectsCredentials() {
      assertThat(DishImages.normalizeExternalUrl(" http://example.com/a.jpg?x=1 "))
              .isEqualTo("http://example.com/a.jpg?x=1");
      assertThatThrownBy(() -> DishImages.normalizeExternalUrl("https://u:p@example.com/a"))
              .isInstanceOf(InvalidDishImageException.class);
  }
  ```

- [ ] **2. Write failing catalog tests.** Add
      `externalImageSurvivesWithoutStorageConfiguration()`,
      `replacementUpdateClearsOmittedImageSources()`,
      `switchingImageSourceClearsPreviousSource()`,
      `menuSetUsesSameImageResolutionAsDish()`,
      `directServiceCallRejectsInvalidImageSource()` to service tests/IT as appropriate.
      Assert old attachment resolver output with configured base still works, and its
      previous null behavior with missing base is unchanged.
      API review test asserts new field in input/output schemas and existing `imageUrl`
      retained; review-mode valid calls remain 501, not fake successful persistence.

- [ ] **3. Establish RED.**
      `./mvnw -B -ntp -pl backend -am -Dtest=DishImagesTest,CatalogServiceTest -Dsurefire.failIfNoSpecifiedTests=false test`.
      Missing fields/policy should fail compile or assertions before implementation.

- [ ] **4. Implement policy and mapping.** Normalize and validate before setting
      either source; validate before looking up an attachment. Assign both fields on
      every replacement. Reuse policy in Task 4. Update schema descriptions so
      `imageUrl` no longer promises only object-storage URLs. Add builders where required,
      update all old constructor callsites, and keep error response conventions.

- [ ] **5. Verify.** Re-run unit command, `just backend-format`,
      `just backend-check`, and
      `./mvnw -B -ntp -pl backend -am -Pintegration-test verify`;
      `./mvnw -B -ntp -pl backend -am -Papi-review verify`.
      Real catalog IT owns mapping/round-trip evidence; schema-only tests do not prove it.

- [ ] **6. Review checkpoint.** Authorized commit:
      `feat(backend): expose external dish images in catalog APIs`.

## Acceptance

Create/update/list/detail/menu-set views agree on image source; no silent fallback
from invalid input and no regression to existing attachment path.
