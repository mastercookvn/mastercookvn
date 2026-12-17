# Seed Runbook and Release Evidence Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Operators know how to validate, apply and handle failures without resetting/deleting data.

**Architecture:** The runbook uses Task 6's command and Task 5's PostgreSQL results.
Add only missing artifact smoke evidence; do not rewrite existing tests.

**Tech Stack:** Existing Maven wrapper/just/pnpm gates, packaged Java artifact.

**Spec:** `docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md`

## Global Constraints

- Depends on Tasks 1–6; run apply only against a confirmed disposable test target.
- Do not seed the application DB, start the API, install dependencies or commit without authorization.
- Distinguish data validation from database preflight in documentation; dry-run does not check the DB.
- Do not instruct operators to delete markers/reset the DB/overwrite data to resolve conflicts.
- Do not claim integration PASS if the DB/toolchain is unavailable.

## Review Focus

- JAR running outside the repository: packaged data is complete; no root CSV required.
- Operator omits the apply flag: no data is written.
- DB already has a catalog: explain conflict review, not destructive cleanup.
- Broken hotlinks: avoid implying that the backend verified images.
- Artifact/dependency/configuration changes after testing: old evidence is insufficient for the new delivery.

## Files

- Create: `backend/docs/catalog-seeding.md`
- Modify: `backend/README.md` — link runbook, concise modes/prerequisites.
- Modify: `backend/ARCHITECTURE.md` — seed boundary and external-image exception.
- Create: `docs/superpowers/verification/2026-12-13-backend-catalog-seeding.md`
  (execution evidence, not a fabricated report during planning).
- Modify this plan directory's task checkboxes only to reflect verified progress.

Do not add a new `AGENTS.md` without new enduring rules; operational instructions belong
in the runbook to avoid duplicating policy.

## Interfaces and operator examples

Consumes: Task 6 env configuration/statuses; Task 3 release manifest;
Task 5 marker/no-op/conflict semantics.
Produces: copyable commands, expected outputs, safe recovery instructions.

Build artifact:

```sh
./mvnw -B -ntp -pl backend -am package
```

Default validation (no database required):

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  java -jar backend/target/backend-0.0.1-SNAPSHOT.jar
```

Explicit apply example **only for a separately approved demo/test target**:

```sh
SPRING_PROFILES_ACTIVE=seed-catalog \
  APP_SEED_CATALOG_APPLY=true \
  SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  SPRING_DATASOURCE_USERNAME=mastercookvn_test \
  SPRING_DATASOURCE_PASSWORD=mastercookvn_test \
  java -jar backend/target/backend-0.0.1-SNAPSHOT.jar
```

Recheck actual artifact name from effective POM/output before publishing command.
Credentials above are local test examples only; real secrets supplied through existing
secure environment mechanism, not copied into docs/logs. Dedicated test DB setup is
already in `backend/README.md`; don't introduce another provisioning workflow.

## Implementation steps

- [x] **1. Write runbook against actual behavior.** Explain prerequisites, 10-person
      sample pricing disclaimer, version/checksum, unchanged source/provenance, external
      image limitations, default DB-free validation, explicit apply, migration scope,
      redacted target and quiet-window locks. Show VALIDATED/APPLIED/ALREADY_APPLIED and
      nonzero failures. Rerun preserves manager edits; new version is not an upgrade.
      Explain data-only dry-run cannot predict existing-name collisions.
      Conflicts require reviewing target/provenance; never delete marker or catalog to retry.
      Rollback on failure is automatic, but arbitrary later data removal is not supported.

- [x] **2. Check packaged artifact from outside checkout.** Build actual JAR, copy
      only it into a task-owned directory under `/tmp/opencode`, run default validation
      there with no source CSV/resources beside it and unreachable DB. Sanitize inherited
      profile/apply overrides, `SPRING_APPLICATION_JSON`, `JAVA_TOOL_OPTIONS` and
      `JDK_JAVA_OPTIONS` for the owned child process before setting test configuration.
      Assert exit 0, manifest counts/version/checksum and no persistent DB side effects.
      Explicitly set `APP_SEED_CATALOG_APPLY=false` to avoid inherited apply configuration.
      Use Task 6's subprocess tests for negative modes, not a duplicate manual matrix.

- [ ] **3. Execute required final gates once on final relevant state.**
      `just backend-format`, `just backend-check`,
      `./mvnw -B -ntp -pl backend -am -Pintegration-test verify`,
      `./mvnw -B -ntp -pl backend -am -Papi-review verify`,
      `pnpm exec prettier --check docs/superpowers/plans/2026-12-13-backend-catalog-seeding docs/superpowers/specs/2026-12-13-backend-catalog-seeding-design.md backend/docs/catalog-seeding.md`,
      `pnpm -F @mastercookvn/docs build`.
      Also format/check modified business/domain/README Markdown. Never commit generated SVG.
      If no dependency/service available, record exact blocker and leave that claim unverified.

- [x] **4. Record evidence and limitations.** In verification report, record relevant
      source/artifact and dataset hashes, commands, exit codes, test report locations,
      DB test target without credentials, test counts/results and any blockers.
      Distinguish mocked/unit, real PostgreSQL, real process and packaged JAR evidence.
      Do not claim market prices, recipe correctness, live image reachability or frontend
      display from backend tests. Do not claim application DB has been seeded.

- [ ] **5. Review and handoff.** Inspect `git diff --check` and scoped diff; original
      `dish.csv` unchanged/untracked, no secrets/unrelated/generated output.
      Present result and evidence before asking permission to apply anywhere else.
      Authorized commit: `docs(backend): document safe catalog seeding`.

## Verification budget and ownership

| Claim                                                       | Owner  | Minimum decisive evidence                                |
| ----------------------------------------------------------- | ------ | -------------------------------------------------------- |
| Schema backwards compatibility and source exclusivity       | Task 1 | Old→new + fresh PostgreSQL migration IT                  |
| Image input/mapping semantics                               | Task 2 | Policy units + catalog PostgreSQL IT + API review schema |
| All source records accounted for and decisions reproducible | Task 3 | Provenance tests + human row/price review                |
| Packaged data structurally valid and immutable              | Task 4 | Real resources + negative fixture units                  |
| Atomic, idempotent, conflict-safe writes                    | Task 5 | Committed-state PostgreSQL + concurrent connections      |
| Non-web DB-free default and honest exits                    | Task 6 | Real dry-run context + process IT                        |
| Distribution works without checkout                         | Task 7 | Packaged JAR validation outside repository               |

Do not repeat unchanged evidence merely at every checkpoint. Required final gates still
run; repeat a focused proof if its code/resources/config/DB assumptions changed.
Mocks are a cheaper fallback only for isolated logic, never a substitute for DB claims.

## Execution status — 2026-12-15

The [runbook](../../../../backend/docs/catalog-seeding.md) and
[release evidence](../../verification/2026-12-13-backend-catalog-seeding.md) document
implementation separately from release acceptance. Live PostgreSQL acceptance is
blocked by the previously established authentication failure on the sole approved
disposable test identity; the integration profile must not be retried or redirected.
No application database has been seeded. Task 7 does not stage or commit files.
Unchecked implementation steps remain acceptance limitations, not permission to bypass gates.

The root `dish.csv` is unchanged but was already tracked at Task 7 entry, contrary
to the historical untracked-file assumption. Its tracking status is preserved.

Packaged-JAR dry-run outside the checkout passed with exit 0 and exact manifest
summary. Format, Markdown checks, docs build and diff whitespace checks passed.
Backend-check and API-review each passed 418 unit tests but failed on the existing
43 PMD findings; API-review additionally passed 13 contract tests. Normal package
passed without skip flags; PMD is bound to verify, not package. Step 3 remains
unchecked because integration is NOT RUN and strict gates failed. Step 5 awaits
the caller's independent review/handoff; no commit is authorized.

## Acceptance

Runbook commands match tested artifact; release report separates established claims
from remaining uncertainty. No unrequested deployment, seed execution or data deletion.
