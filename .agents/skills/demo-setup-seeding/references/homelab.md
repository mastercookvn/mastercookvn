# Homelab demo operations

Authoritative procedure: `docs/src/deploy/homelab-demo.md` (Vietnamese). It is the
contract; this reference is a working map. Ownership: this repo owns `deploy/`
(PostgreSQL, backend, web, route, image digests, SOPS secrets); the homelab repo
owns namespace, Flux sources/Kustomizations under `kubernetes/apps/mastercookvn/`,
gateway, RustFS and shared SOPS config.

## Preflight first

Run `scripts/homelab-preflight.sh` before anything else. It prints context,
namespace, deployment images/digests, pod readiness, the database service and
Secret names — metadata only, never secret contents. Stop if anything is
unexpected or undocumented.

## Standing risks (from the doc)

- **No approved demo backup**: node/disk/volume loss can take all data. Do not
  delete PVCs or the namespace for rollback; `ReadWriteOnce` has no fencing, so
  never scale PostgreSQL beyond one replica or force-delete pods.
- **Public bucket**: `mastercookvn-assets` is anonymously readable. Only
  non-sensitive test data belongs there; HTTPS is not production hardening.
- **Digest pinning**: `deploy/kustomization.yaml` pins backend/web image digests
  and PostgreSQL `postgres:18` needs a verified digest too. Verify the running
  digest against the approved one, not against assumptions.
- **Migration history**: for an existing DB, inspect `flyway_schema_history`
  read-only first; no checksum repair, no renaming applied scripts, no resets.
  Drain per `docs/src/backend/authentication.md` before auth-protocol changes.
- Public registration can link customers by known name+phone without ownership
  verification — accepted demo risk.

## Release flow (approved rollout only)

1. GitHub Actions: run `Backend` or `Web` from `main` with `release=true`
   (optional tag, default commit SHA). The workflow tests, publishes to GHCR and
   updates the digest + source watermark in `deploy/.image-sources.yaml` on
   `main`. Watch both the publish and the GitOps push; publish success does not
   imply the push succeeded. No automatic `latest`; avoid overlapping rebuilds of
   the same source (watermark cannot distinguish them).
2. Let Flux reconcile (suspend/unsuspend deliberately per GitOps process; never
   delete the namespace or volumes to retry). Verify: source/Kustomization
   revision, pod status/events, logs free of secrets, running digest == approved.
3. TCP probes and `/api/health` prove nothing about functional readiness; check
   API, CORS (`APP_CORS_ALLOWED_ORIGINS` = exact web origin), login, upload and
   browser flows with test data.
4. Rollback is a manual approved GitOps change of digest+watermark together after
   drain and compatibility review — not a workflow button, not a DB downgrade.

## Seed apply (one command)

After an approved release is reconciled, the seed Job on the deployed demo DB is
wrapped by `scripts/seed-homelab.sh`: digest from `deploy/kustomization.yaml`,
unique Job name, `secretKeyRef postgres-credentials`, Complete/Failed wait, status
lines printed (`--datasets showcase` etc.; `--noop` verifies `ALREADY_APPLIED`/
`SKIPPED`). It is mutating and assumes the preflight + quiet-window gates from
`references/seeding.md` / `docs/src/deploy/homelab-demo.md`; completed Jobs stay as
evidence.

## Runtime configuration on the cluster

- Web reads `API_PUBLIC_URL` at runtime; browser calls the API origin directly.
  `NEXT_PUBLIC_SITE_URL` is baked at build.
- Media flow (`/api/media/<key>` → 15-min presigned GET) needs the `MEDIA_S3_*`
  variables and an externally reachable endpoint; do not change the hostname after
  signing. Backend uses the internal S3 endpoint
  `http://rustfs-svc.rustfs.svc.cluster.local:9000` and returns public URLs under
  `https://rustfs-api.kevinnitro.id.vn/mastercookvn-assets`.
- Rate limiting trusts the direct peer address, not forwarded headers.

## Secrets and RustFS

Secrets (`postgres-credentials`, `backend-credentials`) are SOPS/age-encrypted
under `deploy/*.sops.yaml`; edit via the Neovim SOPS bindings described in the
doc, in a trusted environment, never plaintext in Git/logs/history.
`jwt-secret` and `auth-rate-limit-secret` are independent ≥32-byte values.
RustFS bucket/policy changes are separately approved steps.

## Seeding the homelab

Follow `references/seeding.md` for the command itself, plus the cluster gates:

1. Release the reviewed backend image first and verify the deployed digest.
2. Owner may approve either the deployed homelab demo DB
   (`jdbc:postgresql://postgres:5432/mastercookvn`, `postgres-credentials`) or an
   isolated demo DB. Reusing the deployed API datasource/Secret is allowed after
   approval; inject credentials via `secretKeyRef` and never print them. Never target
   production or unclear provenance. Do not modify the API Deployment or add the Job
   to the Kustomization.
3. Use the one-off Job template in `docs/src/deploy/homelab-demo.md` — replace every
   placeholder with the approved target. Optionally set `APP_SEED_CATALOG_DATASETS`
   (subset of `catalog,operations,foodCost,showcase`) to apply only missing datasets,
   e.g. `showcase`, without rechecking legacy markers. Dependencies and collisions are
   still checked.
4. In the approved window: watch Job result and safe logs, verify each selected dataset
   independently (`ALREADY_APPLIED`/`APPLIED`; unselected print `SKIPPED`), then run one
   separate Job expecting the same terminal statuses. Save digest, redacted target,
   statuses and evidence; stop on error, never reset data.

## Manager bootstrap on the cluster

Provisioning/recovery runs as a one-off container (non-web `bootstrap-admin`
profile) with `BACKEND_JAR` set to the image's jar and the password through an
operator-only file mechanism — never arguments or logs. `provision` only before
any manager assignment ever; `recover` needs `APP_BOOTSTRAP_ADMIN_ACCOUNT_ID` and
zero ACTIVE managers. See `docs/src/backend/development.md` § operator-only manager provisioning
and `docs/src/deploy/homelab-demo.md` § Manager ban đầu.

## Demo login mapping (cluster)

`app.demo.accounts.<ROLE>=<account-uuid>` must be provided in the API deployment
configuration; the mapping UI (roles endpoint, one-click toolbar) then issues real
tokens for those accounts. Reviewers get the accounts' full real permissions and
can write the real demo DB — choose accounts accordingly.
