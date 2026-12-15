# Safe Seed Command Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Provide an opt-in, non-HTTP command that defaults to validating data without accessing a database.

**Architecture:** Follow the bootstrap-admin pattern: an early environment guard, dedicated
profile, runner and context closure in main. Dry-run excludes DB auto-configuration before
context refresh; only apply enables the datasource/migrations and transactional writer.

**Tech Stack:** Java 27, Spring Boot 4.1.2, existing `spring.factories` registration.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Depends on Tasks 4 and 5. Profile `seed-catalog` is incompatible with `api`,
  `api-review`, `bootstrap-admin`; reject before DB initialization.
- Dry-run has no datasource/JPA/Flyway/Quartz, acquires no connection and requires no secrets.
- Apply uses the existing datasource/Flyway; do not skip migrations or disable validation.
- No seeding at API startup, HTTP import endpoint or arbitrary dataset selection.
- Do not log credentials, JDBC query parameters or raw malformed configuration.

## Review Focus

- Unreachable DB configuration: dry-run still exits 0 without a connection attempt.
- `apply=tru` or a mistyped flag must not silently select another mode.
- Mixed profiles or forced web mode must fail before side effects.
- Failed apply must exit nonzero; close the context on both success and failure.
- API/review/bootstrap startup must not create the runner or change existing behavior.

## Files

Create under `backend/src/main/java/mastercookvn/mastercookvn/catalog/seed/`:
`CatalogSeedEnvironment.java`, `CatalogSeedConfiguration.java`, `CatalogSeedRunner.java`.

- Create: `backend/src/main/resources/application-seed-catalog.properties`
- Modify: `backend/src/main/resources/META-INF/spring.factories` — append, retain bootstrap entry.
- Modify: `backend/src/main/java/mastercookvn/mastercookvn/MastercookvnApplication.java`
- Create under `backend/src/test/java/mastercookvn/mastercookvn/catalog/seed/`:
  `CatalogSeedEnvironmentTest.java`, `CatalogSeedRunnerTest.java`,
  `CatalogSeedContextTest.java`, `CatalogSeedProcessIT.java`.
- Extend existing `backend/src/test/java/mastercookvn/mastercookvn/api/ApiReviewProfileTest.java`
  only for seed isolation regression assertion.

## Interfaces and configuration

- `CatalogSeedEnvironment.postProcessEnvironment(ConfigurableEnvironment, SpringApplication): void`
  and `getOrder(): int`, matching existing `BootstrapAdminEnvironment` pattern/order.
- `CatalogSeedRunner.run(ApplicationArguments args): void` loads validated dataset,
  prints safe summary and calls Task 5 applier only in explicit apply mode.
- `CatalogSeedConfiguration` supplies Task 4 loader/policy dependencies in seed mode;
  writer remains conditional on true, injected lazily via provider so dry-run
  has no unresolved datasource dependency.
- Operator properties:
  `SPRING_PROFILES_ACTIVE=seed-catalog`,
  `APP_SEED_CATALOG_APPLY=false` by default; only case-insensitive `true`/`false`
  accepted, otherwise startup error. Mode selection is environment configuration,
  not command arguments. Runner rejects every command-line argument.
- `spring.main.web-application-type=none` is enforced by guard.
  Explicit conflicting web mode rejected, not silently replaced.
- For dry-run only, add datasource/JPA/Flyway/Quartz exclusions already used in
  `application-api-review.properties`; merge with existing exclusions, don't replace.
  Force safety settings at highest property-source priority after checking intent.
- Quartz disabled in both seed modes; no scheduled background work.
  Apply must reject settings that disable required Flyway/schema validation or
  exclude datasource/JPA/Flyway; fail closed instead of pretending to seed safely.
- Success statuses: `VALIDATED`, `APPLIED`, `ALREADY_APPLIED` → process exit 0.
  Validation, conflict, malformed mode/profile, database failure → nonzero.
  Print version/checksum/counts, demo disclaimer and mode. Dry-run must say
  `Chưa kiểm tra xung đột trong database; chưa ghi dữ liệu.`
- Apply target summary includes host/port/database only, no user/password/query.
  Unsupported JDBC URL form prints redacted placeholder, never full raw URL.

## Implementation steps

- [x] **1. Write guard RED tests.** `CatalogSeedEnvironmentTest` covers absent profile
      unchanged, dry-run defaults, explicit true, false, invalid values, mixed profiles,
      web override and merged excludes. Assert conflicts fail before DB beans.
      Tests also reject apply with Flyway disabled or datasource/JPA/Flyway excluded.
      Reuse existing names for Boot 4 exclusions from API-review config, not Boot 3 packages.

- [x] **2. Write runner/context RED tests.** `CatalogSeedRunnerTest` asserts dry-run
      validates once and never resolves applier; apply calls it once; loader failure
      never calls apply; unknown arguments fail. Redaction cases include URL credentials,
      query secrets, IPv6 and malformed URL; logs must not include secret substrings.
      `CatalogSeedContextTest` starts real DB-free dry-run context without mocking runner,
      with invalid/unreachable datasource settings and no JWT/storage credentials.
      Assert no DataSource, EntityManagerFactory, Flyway, Scheduler, JwtDecoder,
      SecurityFilterChain or WebApplicationContext; inspect actual report.
      API/review/bootstrap tests assert seed runner absent, not merely inactive.

- [x] **3. Establish RED.**
      `./mvnw -B -ntp -pl backend -am -Dtest=CatalogSeedEnvironmentTest,CatalogSeedRunnerTest,CatalogSeedContextTest,ApiReviewProfileTest -Dsurefire.failIfNoSpecifiedTests=false test`.
      Compilation/behavior fails before implementation; don't fake DB isolation with
      repository/runner mocks in context test.

- [x] **4. Implement early safety and orchestration.** Register environment processor
      without replacing bootstrap's entry. Profile properties provide defaults; guard
      makes unsafe overrides impossible. Reuse lazy collaborator pattern where needed,
      but do not globally enable lazy init to hide eager DB access.
      Main closes context for `seed-catalog` as it already does for `bootstrap-admin`.
      Startup/runner exceptions propagate to nonzero exit; resource closure must not
      swallow failure. Keep default/API application behavior untouched.

- [ ] **5. Add process-level evidence.** `CatalogSeedProcessIT` launches actual
      `MastercookvnApplication` in bounded subprocesses using test runtime classpath,
      with clean environment (remove inherited profile/apply/JWT/storage/DB overrides).
      Dry-run: unreachable DB, capture exit 0, correct counts/status and prompt termination.
      Invalid mode/mixed profile/extra arg: exit nonzero with no apply side effects.
      Apply: isolated migrated test schema, exit 0/APPLIED then 0/ALREADY_APPLIED;
      a real DB conflict exits nonzero with unchanged baseline.
      Use test-owned schema/search path and explicit test datasource; never inherit
      the main application target. Kill only owned child if timeout, report failure.

- [ ] **6. Verify GREEN.** Focused unit command, `just backend-format`,
      `just backend-check`,
      `./mvnw -B -ntp -pl backend -am -Pintegration-test verify`,
      `./mvnw -B -ntp -pl backend -am -Papi-review verify`.
      Authorized commit: `feat(backend): add safe catalog seed operator mode`.

## Acceptance

Real process dry-run is DB-free and exits, explicit apply uses Task 5 unchanged.
No seed beans or new JWT/storage prerequisites leak into normal application modes.

Implementation evidence is recorded in `.superpowers/sdd/06-safe-seed-command/task-6-report.md`.
Steps 5–6 remain unchecked: DB-free subprocess checks pass, but the apply subprocess
branch and full PostgreSQL verification have not run because the approved test
identity cannot authenticate. The strict verification gate also retains the existing
43 unrelated PMD findings. No full Task 6 acceptance is claimed.
