---
order: 44
---

# Development and operations

Build, run and verify the backend locally. Both frontend and backend run as local processes, not
Docker (Compose only supplies PostgreSQL and object storage). Tool versions are managed by mise.

## Local database

Start PostgreSQL using the root `compose.yaml`, or supply a local PostgreSQL instance. Default
application credentials are `mastercookvn`/`mastercookvn` at
`jdbc:postgresql://localhost:5432/mastercookvn`; override with `SPRING_DATASOURCE_URL`,
`SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD`.

```sh
./mvnw -pl backend spring-boot:run -Dspring-boot.run.profiles=api
```

It requires the normal PostgreSQL datasource, `JWT_SECRET` and `AUTH_RATE_LIMIT_SECRET`, and binds
to localhost by default. It cannot be combined with `api-review`. Login verifies database
credentials and returns access and refresh tokens in JSON. This is not production-ready.

## Migrations

Flyway owns the schema under `backend/src/main/resources/db/migration/`. The initial migration
requires an empty application schema; it does not import or backfill an existing database.

Fresh-database baseline: the local owner confirmed **no existing database** on 2026-12-17, so the
duplicate V8 inventory script is renamed `V13__inventory_workflow.sql` (SQL unchanged) and
`V8__remember_manager_assignment.sql` plus V1–V12 remain unchanged. This is a fresh-database
baseline, **not a verified upgrade path for a legacy database**: if an existing database is
discovered, stop before running migrations, obtain read-only `flyway_schema_history` evidence and
review manager-assignment/audit history before choosing a forward-only reconciliation. Do not
rename an applied script, repair checksums, mark migrations applied manually, or reset the database.

## Verification gates

```sh
just backend::format   # Spotless formatting
just backend::check    # DB-free tests + Spotless + PMD at verify
just backend::lint     # PMD only
```

`just backend::check` and backend CI run Maven `verify`. Findings and analysis failures block
verification; there is no legacy baseline or allowed-violation budget. Details print in build
output and are saved to `backend/target/pmd.xml`. Treat findings as prompts for design
improvements, not metric gaming — never add blanket suppressions or raise limits to pass. Spotless
owns whitespace/wrapping (no Checkstyle gate); Maven compilation is the Java type check.

| Rule                     | Report threshold                              |
| ------------------------ | --------------------------------------------- |
| ExcessiveParameterList   | 5 or more declared parameters                 |
| CyclomaticComplexity     | Method score ≥ 10; class total ≥ 80           |
| CognitiveComplexity      | Method score ≥ 15                             |
| AvoidDeeplyNestedIfStmts | 3 nested `if` levels                          |
| NcssCount                | 50 method/constructor or 500 class statements |
| TooManyFields            | More than 12 non-static, non-final fields     |

PMD 7.30.0 is pinned separately from Maven PMD Plugin 3.28.0 for Java 27. The rules cover
production sources, not tests. The parameter rule checks declarations, not call sites, implicit
record constructors or Lombok-generated constructors. For Neovim, reuse this ruleset with a
Java-27-capable PMD; Maven/CI remain the authoritative gate.

### Integration tests

The default check runs DB-free tests only. For migrations and persistence, provision a separate,
disposable PostgreSQL database named `mastercookvn_test` (login/password of the same name), then:

```sh
./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

Override `TEST_DATABASE_URL`, `TEST_DATABASE_USERNAME`, `TEST_DATABASE_PASSWORD` for another
instance. Do not point integration tests at an application or production database: Flyway applies
migrations there. For contract changes also run `-Papi-review verify` (generated OpenAPI without
PostgreSQL).

`backend/compose.yaml` runs only a disposable PostgreSQL test database (default host port `5433`,
separate project/volume from the application database):

```sh
docker compose -f backend/compose.yaml up --wait
TEST_DATABASE_URL=jdbc:postgresql://localhost:5433/mastercookvn_test \
  ./mvnw -B -ntp -pl backend -am -Pintegration-test verify
```

If port 5433 is taken, set `TEST_DATABASE_PORT` when starting the service and use the same port in
`TEST_DATABASE_URL`. Stop without deleting the volume with `docker compose -f backend/compose.yaml down`.
Never use this database for application data; commands must set `TEST_DATABASE_URL` rather than
connecting to port 5432. Do not start a database service without operator authorization.

### Storage smoke

After explicit authorization and a real object-storage endpoint:

```sh
STORAGE_SMOKE=true ./mvnw -B -ntp -pl backend -am -Pintegration-test \
  -Dtest=PageQueriesTest -Dsurefire.failIfNoSpecifiedTests=false \
  -Dit.test=ObjectStorageSmokeIT verify
```

## Object storage

Root Compose provides the local public assets bucket (`rustfs`, bucket initializer
`rustfs_bucket`). Configure the host-run backend:

```sh
export STORAGE_ENDPOINT=http://127.0.0.1:19000
export STORAGE_PUBLIC_BASE_URL=http://127.0.0.1:19000/assets
export STORAGE_BUCKET=assets
export STORAGE_ACCESS_KEY=mastercookvn
export STORAGE_SECRET_KEY=mastercookvn
export STORAGE_REGION=us-east-1
```

These are local Compose defaults, not deployment credentials. The write endpoint and public URL are
independent; persist only object keys, never either address or credentials. The bucket is
intentionally public — anyone with an object URL can read it, including signed documents and
payment/refund evidence. This is a documented privacy risk, not deployment-approved storage.

## Access logs

Both `api` and `api-review` write `logs/access.YYYY-MM-DD.log` under the application's working
directory (normally `backend/logs/` under `just backend-dev`/`just backend-api-review`). Writes are
immediate, files rotate daily, rotated logs are retained seven days. Restart the backend after
changing configuration. Each completed request records timestamp, method, URL path, final status,
response bytes and elapsed milliseconds — independent of logger levels. The pattern deliberately
excludes query strings, headers, cookies, bodies and authenticated identity, but paths contain
resource identifiers; restrict access to these operational logs. Operator-only profiles do not
enable access logs.

```sh
tail -F backend/logs/access.$(date +%Y-%m-%d).log
```

## Swagger and demo-role login

Chạy `just backend::dev` (profile `api`) rồi mở `http://localhost:8080/swagger-ui.html`.
Không cần bật `api-review`: Swagger trong `api` gọi dịch vụ và database thật.
Giữ các cấu hình datasource, `JWT_SECRET` và `AUTH_RATE_LIMIT_SECRET` như khi chạy API thông thường.

Người vận hành tạo tài khoản một lần qua luồng đăng ký/tạo tài khoản nội bộ; manager đầu tiên vẫn
dùng `bootstrap-admin`. Ánh xạ UUID của các tài khoản hiện có trong cấu hình triển khai, ví dụ file
`application-api.properties` bên ngoài:

```properties
app.demo.accounts.CUSTOMER=00000000-0000-0000-0000-000000000001
app.demo.accounts.CONSULTANT=00000000-0000-0000-0000-000000000002
app.demo.accounts.BRANCH_MANAGER=00000000-0000-0000-0000-000000000003
```

Thay các UUID ví dụ bằng ID thực tế; có thể ánh xạ thêm `ACCOUNTANT`, `STOREKEEPER`, `HR_MANAGER`.
Không có mapping thì không hiện nút vai trò đó; không tự tạo hoặc tìm ngẫu nhiên tài khoản.
`GET /api/v1/demo/roles` liệt kê mapping; `POST /api/v1/demo/session/{role}` phát hành `LoginTokens`
sau khi khóa bản ghi, kiểm tra `ACTIVE` và role thực tế. Thiếu mapping trả
`404 DEMO_ROLE_NOT_CONFIGURED`; tài khoản thiếu, bị khóa hoặc mất role trả `409 DEMO_ACCOUNT_UNAVAILABLE`.
Đăng nhập demo dùng chung giới hạn IP của đăng nhập thường; vượt giới hạn trả `429 AUTH_RATE_LIMITED`.

Toolbar đăng nhập một chạm và tự gắn bearer token cho Swagger. Token chỉ ở bộ nhớ trang; chuyển
vai trò/đăng xuất xóa bearer và thu hồi family cũ qua API đăng xuất thông thường. Nếu thu hồi thất
bại, bearer vẫn bị xóa và toolbar báo lỗi để thử lại. Token hết hạn thì đăng nhập lại; toolbar
không tự refresh. Tải lại/đóng trang không tự thu hồi family, nhưng mất token trong trình duyệt.
`just backend::check` chạy cả test toolbar bằng Node.js.

Đây là tính năng học tập công khai, có cùng hành vi local và triển khai, không có cờ dev/prod.
Khách truy cập có thể dùng **toàn bộ quyền thật** của tài khoản được ánh xạ; các request có thể ghi
database thật. Chọn tài khoản demo phù hợp; role/ownership/status/family vẫn được kiểm tra ở
backend. `api-review` vẫn là chế độ DB-free riêng, không có demo login và trả 501.

## Operator-only manager provisioning and recovery

Normal `api` startup never creates managers from `BOOTSTRAP_MANAGER_*` variables. Use the separate
`bootstrap-admin` command profile (never combined with `api`/`api-review`); it opens no HTTP port,
requires no JWT secret, and closes the application after the command finishes. It still requires
the normal database and migrations, including V8.

Build the backend jar normally and set `BACKEND_JAR` to its path; run the jar with no
command-line arguments, configuration through environment variables only:

```sh
SPRING_PROFILES_ACTIVE=bootstrap-admin \
APP_BOOTSTRAP_ADMIN_ACTION=provision \
APP_BOOTSTRAP_ADMIN_DISPLAY_NAME='Branch manager' \
APP_BOOTSTRAP_ADMIN_PHONE='0900000001' \
APP_BOOTSTRAP_ADMIN_PASSWORD_FILE=/secure/private/manager-password \
java -jar "$BACKEND_JAR"
```

The password file must be a regular, non-symlink UTF-8 file (≤ 4096 bytes) inside an operator-owned
private directory with owner-only permissions (`400` or `600`). Its exact contents are the
password: no trailing newline, no trimming. The normal password policy applies. Never pass the
password in arguments, plaintext configuration, shell history or logs; remove the secret file and
unset configuration afterward.

Provisioning is allowed only before any manager role has ever been assigned; an existing phone is a
conflict, not permission to take over its account. Recovery uses
`APP_BOOTSTRAP_ADMIN_ACTION=recover` with `APP_BOOTSTRAP_ADMIN_ACCOUNT_ID` (an existing manager
UUID) and the same password file, allowed only when no ACTIVE manager remains: it changes the
password, unlocks that manager, clears failed attempts, revokes all its token families and records
an operator audit event. It cannot grant manager to an arbitrary account. Database-free tests cover
eligibility, secret-file handling and non-web wiring; concurrent operator runs still require their
own acceptance.

## Demo catalog seeding

The `seed-catalog` operator command applies packaged demo datasets (dry-run by default;
`APP_SEED_CATALOG_APPLY=true` for writes, never combined with `api`, `api-review` or
`bootstrap-admin`). It never seeds on ordinary startup. See the full
[catalog seeding runbook](./catalog-seeding) for commands, prerequisites, conflict recovery and
target-approval rules, and [homelab demo operations](../deploy/homelab-demo) for deployment.
