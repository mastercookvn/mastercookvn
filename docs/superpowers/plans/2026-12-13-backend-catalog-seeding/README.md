# Backend Catalog Seeding

Goal: create a sample catalog from `dish.csv` with external image URLs and an
explicitly invoked, rerun-safe seed command. The design is approved. Subagent-driven
implementation was selected and is currently paused pending workspace choice and
completion of this translation; no implementation or seeding has run.
Database seeding is not authorized.

- [Approved design](../../specs/2026-12-13-backend-catalog-seeding-design.md)
- [Task 1 — External image persistence and contract](01-external-image-persistence.md)
- [Task 2 — Catalog image API behavior](02-catalog-image-api.md)
- [Task 3 — Curated dataset and provenance](03-curated-dataset.md)
- [Task 4 — Packaged dataset validation](04-dataset-validation.md)
- [Task 5 — Atomic seed application](05-atomic-seed-application.md)
- [Task 6 — Safe operator command](06-safe-seed-command.md)
- [Task 7 — Operator runbook and release evidence](07-runbook-and-verification.md)

Dependency order: `1 → 2`; `{2, 3} → 4`; `{1, 4} → 5 → 6 → 7`.
Each task's scope, rationale, interfaces and verification are in its corresponding file.
