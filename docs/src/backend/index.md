---
order: 40
---

# Backend

Java 27, Spring Boot 4.1.2, Maven (root wrapper, tool versions via mise). Spring Data JPA on
PostgreSQL; Flyway owns the schema in `backend/src/main/resources/db/migration/` and Hibernate
validates mappings at startup without creating or updating tables.

Runbook and development instructions live in `backend/AGENTS.md`; the specification contract is
`docs/src/specification.md`, `docs/src/business/` and `docs/src/models/domain-model.md`. The pages
below describe the implemented backend.

## Profiles

Profiles are mutually exclusive; combining any two fails startup. Each is chosen with
`SPRING_PROFILES_ACTIVE` and documented on [development](./development).

| Profile           | Purpose                                                                                                            |
| ----------------- | ------------------------------------------------------------------------------------------------------------------ |
| `api`             | The real application: PostgreSQL datasource, role authorization, phone/password login, Swagger and demo-role login |
| `api-review`      | Localhost-only, DB-free Swagger contract surface; every valid application request intentionally returns 501        |
| `bootstrap-admin` | Non-web operator command for manager provisioning/recovery; opens no HTTP port                                     |
| `seed-catalog`    | Non-web operator command applying the packaged demo catalog datasets (dry-run by default)                          |

## Page map

| Page                                         | Content                                                                              |
| -------------------------------------------- | ------------------------------------------------------------------------------------ |
| [Architecture](./architecture)               | Layering decision, package responsibilities, authorization and error contracts       |
| [Implemented workflows](./workflows)         | Per-feature behavior, locks, idempotency and persistence guarantees                  |
| [Authentication](./authentication)           | Endpoint/error matrix, token lifecycle, rate limits, rollout preflight               |
| [Development](./development)                 | Build, run, databases, storage, demo login, manager provisioning, verification gates |
| [Local acceptance](./local-acceptance)       | Acceptance status, 38-UC evidence map and remaining external acceptance              |
| [SePay sandbox](./sepay-sandbox)             | Teaching-deployment Payment Gateway Sandbox configuration and teacher acceptance     |
| [Catalog seeding runbook](./catalog-seeding) | Operator runbook for the `seed-catalog` command and demo datasets                    |
