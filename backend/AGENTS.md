# Backend development

Read the root `AGENTS.md` plus these instructions. Backend documentation lives in the docs site
under `docs/src/backend/`: [architecture](../docs/src/backend/architecture.md),
[implemented workflows](../docs/src/backend/workflows.md),
[authentication](../docs/src/backend/authentication.md),
[development/operations](../docs/src/backend/development.md),
[local acceptance](../docs/src/backend/local-acceptance.md),
[SePay sandbox](../docs/src/backend/sepay-sandbox.md) and the
[catalog seeding runbook](../docs/src/backend/catalog-seeding.md).
Drain instances and in-flight transactions before changing authentication lock/issuance protocols;
rollback requires compatibility review and family revocation, not automatic schema downgrade.

## Specification and scope

- Start with `docs/src/specification.md`, the relevant use cases/workflows under `docs/src/business/`
  and the class model under `docs/src/models/`. Cite the BR/UC identifiers that govern a change.
- Use an agreed API contract when one exists; the frontend's mocks, local storage and pricing tests
  are examples, not the backend specification.
- Keep account/authentication routes and DTOs shared across `api` and `api-review` through the
  `*Operations` interfaces; select implementations by profile, never duplicate controllers or branch
  inside endpoints. Preserve explicit operationIds and the 201 `LoginTokens` registration contract.
- `api-review` is a permissive, localhost-only, DB-free Swagger contract surface returning 501;
  never combine profiles. `api` serves Swagger and the approved passwordless demo-role login
  (`app.demo.accounts` mapping, never auto-created managers); keep the demo exception separate from
  phone/password authentication.
- Write Swagger documentation in English without UC/BR/TS identifiers; Vietnamese stays for user
  data and application messages. Observe `docs/AGENTS.md` when changing docs.
- Implement one complete use case at a time; the class diagram describes the domain, not a request
  to generate every entity, repository or CRUD endpoint.

## Contract decisions (owner resolved)

- **Cancellation:** meals without remaining paid funds cancel immediately in one command. Paid
  previews retain their request-time tier for 15 minutes only; changed money/obligations/service
  state require a fresh preview. A PENDING order without a contract permits whole-order withdrawal only.
- **Target food cost:** explicit manager acceptance takes effect immediately, preserving source
  period/closing key, target, actor and time; reopening marks provenance outdated without rollback.
  No future-month scheduler; undefined actual food cost must not become a zero target.
- **Cancelled equipment drafts:** one issue identity per meal; create an audited new draft revision
  preserving the cancelled revision. No second physical issue, no overwrite of terminal history.

## Java and Spring

- Feature-based layered monolith under `mastercookvn.mastercookvn`; group by business feature.
  Constructor injection; controllers do HTTP mapping/validation, services own business rules and
  transaction boundaries. `ARCHITECTURE`-level rules are in `docs/src/backend/architecture.md`.
- `ApplicationException` messages are public, safe and Vietnamese; `FrameworkExceptionResponses`
  replaces Spring's own binding/parsing text. Introduce feature-owned exception types for expected
  business failures; translate at the boundary. Never swallow exceptions.
- Declare `ApiAccess` on every controller operation (empty list = public); `ApiRoles` for manager
  inheritance. Enforce role unions and record ownership in services; never trust client-submitted
  roles, prices, payment status or resource availability.
- Authentication: header/JSON-only bearer JWT plus rotating refresh families, DB-backed
  revalidation on every request, no cookies/sessions. Account-before-family lock order everywhere;
  expected-failure commits (failed logins, refresh replay) must not roll back counters/revocations.
  Manager administration/provisioning share the administration guard and canonical lock order.
- Rate limits run before bearer validation under `api` with an independent
  `AUTH_RATE_LIMIT_SECRET`; HMAC bucket keys only, never raw phones/IPs; connection peer, not
  forwarded headers, without a reviewed proxy boundary.
- Keep atomic changes within a transaction; capacity reservations, payments and monthly closing
  need explicit database constraints, locking and idempotency — application prechecks alone do not
  prevent concurrent conflicts.
- Avoid Lombok `@Data` on JPA entities. Separate methods with two blank lines and fields with one
  blank line; `eclipse-formatter.xml` preserves this spacing. Construction guidance: builders for
  4+ field/optional-heavy DTOs and fixtures, `@Builder(toBuilder = true)` for immutable copies,
  plain constructors/factories for simple 3-field records; never `@Builder` on `@Entity` classes.

## Domain and persistence

- UUID identifiers, historical snapshots, multi-meal contracts per the specification; enums/constants
  over string literals. `BigDecimal` for money/prices/quantities/ratios with explicit scale/rounding;
  business dates in `Asia/Ho_Chi_Minh`, `YearMonth` for periods, injectable `Clock` for rules.
- Versioned Flyway SQL under `src/main/resources/db/migration/`; never rewrite applied migrations.
  Hibernate validates only — migrations are schema authority. Put uniqueness, referential integrity
  and invariants in PostgreSQL too; document required backfills.

## Verification

- Add focused JUnit tests for actual domain behavior (rounding, deadline boundaries, transitions,
  idempotency); prefer test-first for nontrivial rules. DB-free unit/MVC slice tests `*Test`;
  PostgreSQL/full-context tests `*IT` (`-Pintegration-test`, dedicated test database). Test
  competing transactions against real PostgreSQL where concurrency guarantees matter.
- Run `just backend::format` and `just backend::check` for backend changes, plus
  `./mvnw -B -ntp -pl backend -am -Pintegration-test verify` for persistence changes. For contract
  changes also run `./mvnw -B -ntp -pl backend -am -Papi-review verify`. Do not report integration
  tests as covered by the DB-free check. `just backend::lint` runs PMD (strict, no blanket
  suppressions or threshold raises). Report commands run, results, and concrete blockers.
- Use Prettier/lint/typecheck for affected JS/TS/config files before committing.
