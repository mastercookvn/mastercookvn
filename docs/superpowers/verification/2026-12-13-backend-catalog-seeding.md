# Catalog seeding release evidence — 2026-12-15

## Acceptance boundary

Implementation is present on `feat/seeding`. **This is not release approval.**
Live PostgreSQL acceptance is blocked: the sole approved disposable target,
`localhost:5433/mastercookvn_test`, with its approved test identity, previously
failed authentication before DDL. Task 7 does not retry authentication or change
credentials, ports, services or schema. No application database has been seeded.
The integration profile is **NOT RUN**, not passed or counted as JUnit skips.

The [operator runbook](../../../backend/docs/catalog-seeding.md) separates data
validation from database preflight and apply. The approved design's decisions
remain unchanged; only its stale implementation status has been corrected.
Task 6's independent fix review passed the source gate, not database acceptance.

## Immutable dataset

Raw bytes were rechecked without formatting or regenerating JSON/CSV:

| Input                      | SHA-256                                                            |
| -------------------------- | ------------------------------------------------------------------ |
| Original `dish.csv`        | `ca1bcaaeb9902ec3107fa7c3a06198f54e75bc61daae4bfc43a9dc1308790116` |
| Packaged `catalog.json`    | `4dbc5e1b2a1f52720acaeb3407af6950dae1c8b9e89e2767cbc67aa47692f0ae` |
| Packaged `provenance.json` | `7dd0809081705ec253e4933969742359828bd973896047624ea8d54053814554` |
| Dataset checksum           | `9e2ec4faa4f99b121f607b3c82398320c1d1920e0df03bac0e34c28e2c83c796` |

The checksum hashes UTF-8 `catalog-v1\n<catalogSha256>\n<provenanceSha256>\n`.
Manifest version is `catalog-v1`, source row count 200; actual JSON counts match
the manifest: 5 categories, 222 ingredients, 195 dishes and 1,507 recipe lines.
`manifest.json` is also inventoried by raw-byte SHA-256 in the source hash evidence.

The original CSV is unchanged against HEAD. Contrary to the historical design's
untracked-file description, it is **already tracked in the starting checkout**.
Task 7 neither stages nor changes its tracking status.

## Evidence inventory and reproduction

Task-owned raw evidence is under
`.superpowers/sdd/07-runbook-and-verification/evidence/` in the current workspace.
It is not a separately published artifact or a claim of committed release evidence.

- `git-baseline.txt`: HEAD `9a3b532aff5270f863c6a7d9af0358a4da59baff` and early
  working-tree snapshot after initial Task 7 documentation edits; existing Task 5/6
  changes were preserved. Source hashes, not HEAD alone, identify the uncommitted state.
- `source-sha256.txt`: raw-byte hashes of backend production/test sources,
  resources, root/backend POMs, formatter/ruleset, justfile and original CSV.
- `dataset-check.txt`: manifest, independently counted JSON and raw-byte hash checks.
- `java-version.log`: actual Java runtime for sequential Maven invocations.
- `format.log`, `check.log`, `api-review.log`, `package.log`, `gate-exits.txt`:
  required backend commands and their actual outcomes.
- `jar-smoke.py`, `jar-smoke-output.log`, `jar-smoke-execution.json`,
  `artifact-sha256.txt`: isolated executable-JAR proof and hash.
- `current-test-results.json` and `current-test-reports/`: 59 selected unit report
  files and one selected API-review report, isolated from stale target reports.
- Task 6 report and `task-6-fix-1-review.md` retain real-process/fix evidence;
  this task does not repeat a manual negative-mode matrix.

Commands run from the repository root, with Java 27 selected explicitly:

```sh
export JAVA_HOME="$(mise where java@27)"
export PATH="$JAVA_HOME/bin:$PATH"
just backend-format
just backend-check
./mvnw -B -ntp -pl backend -am -Papi-review verify
./mvnw -B -ntp -pl backend -am package
python3 .superpowers/sdd/07-runbook-and-verification/evidence/jar-smoke.py
```

The following command is documented but **NOT RUN** because the approved test
identity is known to fail authentication; no fallback target is permitted:

```sh
TEST_DATABASE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  ./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

## Final-gate results

`just backend-format` exited **0**. The source hash inventory was rechecked
after formatting: all 355 inventoried files were unchanged, including existing
Task 5/6 work and the frozen dataset.

`just backend-check` exited **1**: **418 tests passed**, zero failures, errors or
skips; Spotless passed, then strict PMD reported the same **43 existing unrelated
production findings**. They were neither repaired nor suppressed. PMD reports are
in `backend/target/pmd.xml` and the gate log. A green unit suite is not a green gate.

The initial sequential shell budget interrupted the first API-review attempt
with exit **143**, before a gate conclusion; its partial log is retained as
`api-review-interrupted.log`. No concurrent Maven process remained before restarting
that command with a sufficient outer budget. This interruption is not a test failure
or a passing API-review result.

The completed `./mvnw -B -ntp -pl backend -am -Papi-review verify` exited **1**:
**418 unit tests and 13 `ApiReviewContractIT` tests passed**, zero failures/errors/skips;
Spotless passed, then the same **43 existing unrelated PMD findings** blocked verify.
The 13 tests use the real DB-free API-review context/OpenAPI, not PostgreSQL.

Normal `./mvnw -B -ntp -pl backend -am package` exited **0**, with **418 tests
passed** and no skip/suppression flags. The POM binds PMD/Spotless to `verify`,
so package does not establish a passing strict gate. It produced
`backend/target/backend-0.0.1-SNAPSHOT.jar`.
Current unit XML is under `backend/target/surefire-reports`; the selected contract
XML is `backend/target/failsafe-reports/TEST-mastercookvn.mastercookvn.api.ApiReviewContractIT.xml`.
These target directories also contain **stale earlier-task reports** (including
previous failed DB attempts and the earlier five process tests). Unfiltered directory
totals are not this run's results; use the completed logs and isolated selected
reports. No PostgreSQL tests were executed in Task 7.

`pnpm -F @mastercookvn/docs build` exited **0**, with the existing large-bundle
warning. Diagram working-tree status was identical before and after; no generated
SVG was staged or committed. This builds the published `docs/src` tree, not a
standalone publication or automated link audit of the operator runbook.

The required Prettier check of the full seed plan directory, approved design and
runbook, extended to modified backend README/architecture, release evidence and task
ledger/report, exited **0**. No business/domain Markdown was modified by Task 7.
`git diff --check` exited **0**. Scoped inspection found only intended documentation
changes plus preserved pre-existing Task 5/6 changes; nothing was staged or committed.

## Packaged artifact outside checkout

Artifact SHA-256:
`84d9b4e3e1eafd897206a7b426aedf4a8a36128f50b2571fa0ca93352711f631`.
The source inventory file's SHA-256 is
`e1b44c02d533d2712a3a5d615e69be17f199ee3f81f8a79d431ddc83c26f1552`.
Java was installed Temurin OpenJDK `27.0.1.0.2+1`.

The task-owned `/tmp/opencode/task7-catalog-jar-96fjnbd1` contained only the copied
JAR before and after execution. Embedded manifest/catalog/provenance bytes exactly
matched the frozen source resources; the copied JAR hash matched the build artifact.
No CSV, loose resources or config file was placed beside it.

`python3 .superpowers/sdd/07-runbook-and-verification/evidence/jar-smoke.py`
exited **0**. It launched only the owned Java child, bounded to 45 seconds, with a
new minimal environment (PATH, JAVA_HOME, HOME, TMPDIR, LANG and the three reviewed
Spring/app settings). No inherited Java options, JSON/config/logging/profile/apply
overrides, JWT or storage secrets were forwarded. It explicitly set
`SPRING_PROFILES_ACTIVE=seed-catalog` and `APP_SEED_CATALOG_APPLY=false`.
The datasource URL was a task-reserved, bound but non-listening loopback socket
(`127.0.0.1:55257/unreachable_task7`), not any approved/application PostgreSQL target.
The child terminated naturally with **exit 0**, exact version/checksum/counts,
`VALIDATED` and the no-DB-check/no-write message. No timeout or forced kill occurred.

This proves distribution works without the checkout and successful validation
cannot have written to the unreachable datasource. It is not a live DB snapshot
comparison or PostgreSQL acceptance. Task 6 separately supplies the socket-trap
no-connection/process isolation evidence. No JAR apply was attempted.

## Evidence classes and remaining uncertainty

- Unit/mock/slice and DB-free context tests establish local validation,
  orchestration, profile isolation and effective Hibernate action interpretation.
  They do not establish SQL execution or durable transaction results.
- Task 6 fix-round evidence: 50 focused tests passed (environment 33, runner 10,
  real context 1, profile isolation 6). Installed Hibernate interpreted the final
  settings as `VALIDATE`; its ten-case regression first failed and then passed.
- Task 6 fix-round real-main subprocess evidence: five selected DB-free methods
  passed, including natural successful termination, socket-trap DB isolation,
  rejected unsafe modes/arguments and safe configuration-failure output. These
  are real Java processes, not merely mocked runner tests. The DB-writing methods
  were deselected, not recorded as skips.
- PostgreSQL apply, rerun preservation, rollback, name/ID/checksum/version conflicts,
  concurrent applications, old-to-new/fresh migrations, image-source SQL constraint
  and schema-drift/no-write process acceptance are **UNVERIFIED**. Implemented
  tests and source review do not replace committed-state database evidence.
- External hotlinks, frontend display, expert recipe/allergen correctness and
  market prices are **NOT VERIFIED**. Recipes and 10-person-table prices are demo
  assumptions only. The backend never downloads or checks these external images.

After the owner restores and reauthorizes the sole approved test identity, run
the integration gate and inspect committed-state/concurrency/migration evidence
without pointing tests at the application database. Resolve strict-gate failures
before claiming release readiness. Any relevant source, artifact, dependency or
configuration change requires refreshed evidence; an old JAR hash is insufficient.
