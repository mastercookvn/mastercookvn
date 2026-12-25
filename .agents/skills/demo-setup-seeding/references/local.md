# Local development environment

Authoritative sources: root `AGENTS.md`, `docs/src/backend/development.md`, `web/README.md`,
`web/AGENTS.md`. Tool versions come from `mise.toml` (Java 27, Node, pnpm).

## Workflow 1 — Fresh machine / fresh clone

```sh
mise install                 # Java 27, Node, pnpm per mise.toml
pnpm install                 # at repo root
docker compose up -d --wait  # root compose: postgres (5432) + rustfs (19000)
```

- Root `compose.yaml` gives `mastercookvn`/`mastercookvn`/`mastercookvn` on
  `localhost:5432` and RustFS on `127.0.0.1:19000` with a public `assets` bucket
  (`rustfs_bucket` service creates it; local demo credentials only).
- Backend and frontend run on the host, not in Docker.

## Workflow 2 — Run the backend (`api` profile)

```sh
docker compose up -d postgres

export JWT_SECRET="$(openssl rand -base64 48)"          # no default; api fails startup without it
export AUTH_RATE_LIMIT_SECRET="$(openssl rand -base64 48)"
export STORAGE_ENDPOINT=http://127.0.0.1:19000
export STORAGE_PUBLIC_BASE_URL=http://127.0.0.1:19000/assets
export STORAGE_BUCKET=assets
export STORAGE_ACCESS_KEY=mastercookvn
export STORAGE_SECRET_KEY=mastercookvn
export STORAGE_REGION=us-east-1

just backend::dev   # ./mvnw -pl backend spring-boot:run -Dspring-boot.run.profiles=api
```

- Datasource defaults to `jdbc:postgresql://localhost:5432/mastercookvn`;
  override with `SPRING_DATASOURCE_URL/USERNAME/PASSWORD`.
- Swagger: <http://localhost:8080/swagger-ui.html> (the `api` profile serves it;
  `api-review` is only the DB-free 501 contract surface used for `api:types`).
- Access logs: `backend/logs/access.YYYY-MM-DD.log`, rotated after 7 days.
- Never combine `api` with `api-review`, `seed-catalog` or `bootstrap-admin`.

## Workflow 3 — Run the frontend

```sh
cp web/.env.example web/.env.local   # already defaults API_PUBLIC_URL to localhost:8080
pnpm --filter @mastercookvn/web dev  # http://localhost:3000
```

- The browser calls Spring directly; Spring must allow the web origin:
  `APP_CORS_ALLOWED_ORIGINS=http://localhost:3000` on the backend.
- `API_PUBLIC_URL` is server-only and read at request time; `NEXT_PUBLIC_SITE_URL`
  is inlined at build time (only matters for `next build`).
- Media redirect (`/api/media/<key>`) needs `MEDIA_S3_*` variables; leave empty for
  local `public/images/`.

## Workflow 4 — First accounts

No account is ever seeded automatically.

1. **Manager bootstrap** (operator-only, separate profile, normal DB + migrations
   including V8 required). Build the jar, then from an operator-owned directory:

   ```sh
   ./mvnw -B -ntp -pl backend -am package
   export JAVA_HOME="$(mise where java@27)"; export PATH="$JAVA_HOME/bin:$PATH"
   printf %s 'a-password-meeting-policy' > /secure/private/manager-password  # chmod 600, no trailing newline
   SPRING_PROFILES_ACTIVE=bootstrap-admin \
     APP_BOOTSTRAP_ADMIN_ACTION=provision \
     APP_BOOTSTRAP_ADMIN_DISPLAY_NAME='Branch manager' \
     APP_BOOTSTRAP_ADMIN_PHONE='0909909909' \
     APP_BOOTSTRAP_ADMIN_PASSWORD_FILE=/secure/private/manager-password \
     java -jar backend/target/backend-0.0.1-SNAPSHOT.jar
   ```

   `provision` works only before **any** manager assignment ever; otherwise use
   `recover` + `APP_BOOTSTRAP_ADMIN_ACCOUNT_ID` (requires zero ACTIVE managers).
   Delete the password file afterwards; never pass passwords as arguments.

2. **Internal accounts** (consultant/accountant/storekeeper/HR) are created through
   the manager's UI (Cài đặt › Tài khoản) or the account APIs.

3. **Demo login mapping** maps roles to existing account UUIDs in an external
   `application-api.properties`:

   ```properties
   app.demo.accounts.CONSULTANT=<real-account-uuid>
   app.demo.accounts.ACCOUNTANT=<real-account-uuid>
   ```

   `GET /api/v1/demo/roles` lists the mapping; missing mapping means no button.
   Demo accounts hold **full real permissions** and write the real DB.

## Schema types after API changes

```sh
just backend::api-review        # DB-free profile
pnpm -F @mastercookvn/web api:types
```

## Dedicated test database (never the dev one)

`backend/compose.yaml` runs a disposable PostgreSQL on `127.0.0.1:5433`
(`mastercookvn_test` / `mastercookvn_test`), separate volume from the dev DB:

```sh
docker compose -f backend/compose.yaml up -d --wait
TEST_DATABASE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  ./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

Never point integration tests or seed applies at the dev database on 5432.

## Preflight

`scripts/env-preflight.sh` reports mise/docker/pnpm presence, Compose service
health and whether required variables are set (it never prints values). Resolve its
failures before proceeding instead of guessing.
