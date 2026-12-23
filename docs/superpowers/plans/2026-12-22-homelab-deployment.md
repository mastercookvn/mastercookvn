# Homelab Deployment Implementation Plan

> **For agentic workers:** Use the executing-plans skill for inline execution or subagent-driven-development if explicitly requested. This plan is for review; do not deploy without authorization.

**Goal:** Deploy a publicly accessible MastercookVN demo to the existing homelab Kubernetes cluster using Flux and plain Kustomize.

**Architecture:** Homelab Flux watches this repository and reconciles the application manifests. Next.js and Spring Boot run separately; PostgreSQL runs as a single dedicated instance on a persistent local-path volume, and media uses the existing RustFS service. Manually triggered image releases update their own pinned image references in this repository.

**Tech stack:** Kubernetes, Flux, Kustomize, SOPS/age, Istio Gateway API, cert-manager, PostgreSQL 18, RustFS, GitHub Actions, GHCR.

**Spec:** The approved design is summarized in Global Constraints below; `report/src/chapter4/index.typ` and `report/src/chapter4/deployment.d2` describe the intended deployment and must be checked against the implementation.

## Global Constraints

- This is a public demo using test data, not a production-readiness project. The owner accepts known authentication and trusted-proxy/rate-limit risks; document these before exposure.
- Public hosts are `mastercookvn.kevinnitro.id.vn` and `mastercookvn-api.kevinnitro.id.vn`.
- The Kubernetes namespace is `mastercookvn`; declare it in homelab `kubernetes/cluster/namespaces.yaml` and use it for all deployed application resources.
- Use a dedicated PostgreSQL pod, not CNPG, with a `local-path` PVC. No backup is planned; node or disk failure may destroy all database data.
- Reuse the existing homelab RustFS in the `rustfs` namespace (standalone HelmRelease, service `rustfs-svc:9000`, internal S3 endpoint `http://rustfs-svc.rustfs.svc.cluster.local:9000`, public S3 endpoint `https://rustfs-api.kevinnitro.id.vn`, console `https://rustfs.kevinnitro.id.vn`); do not deploy another object store.
- Provision a dedicated public-read bucket `mastercookvn-assets` in that RustFS. The homelab repo defines no buckets, so creating it and setting anonymous download is an explicit operator step. Backend writes use authenticated S3; browser reads use `STORAGE_PUBLIC_BASE_URL=https://rustfs-api.kevinnitro.id.vn/mastercookvn-assets` because the app builds public URLs rather than presigned URLs.
- Store application manifests in this repository and register a separate Flux Git source and Kustomization in `/home/kevinnitro/projects/homelab`.
- Make homelab repository changes directly on its `main` branch; do not create a feature branch or pull request for them.
- Encrypt Kubernetes secrets with the existing homelab SOPS age recipient; never commit plaintext credentials.
- Keep web and backend releases independent and manually triggered. Successful releases automatically commit immutable image references to this repository; no cross-repository token is needed.
- Bootstrap the first administrator through the existing operator-only mechanism. Seed only PostgreSQL-backed features, through an explicit repeatable operator action; do not seed browser-local workflows.
- No deployment, commits, live secret creation, or live cluster modifications are authorized by approval of this plan alone.

## Review Focus

- Duplicate Flyway versions or nonempty schema must stop rollout without damaging existing data (Task 1).
- A failing or concurrent release must not overwrite the other image or deploy an unpublished image (Task 4).
- A pod restart must preserve PostgreSQL data; losing the node remains an accepted risk (Tasks 2 and 6).
- Missing secrets, wrong API URL, CORS, or proxy behavior must be visible rather than silently treated as success (Tasks 2 and 6).
- Repeated admin bootstrap or seed runs must not overwrite operator changes or duplicate demo records (Tasks 3 and 6).

## File map

- Create `deploy/kustomization.yaml` and focused manifests under `deploy/` for the namespace-scoped workloads, services, PVC, routes, configuration and SOPS-encrypted secrets.
- Modify `.github/workflows/backend.yaml` and `.github/workflows/web.yaml` for release-to-GitOps updates.
- Add an operator-run demo seeding mechanism and tests at locations chosen after inspecting the actual backend domain and migrations; document its exact interface in the implementation.
- Modify homelab `kubernetes/cluster/namespaces.yaml` to declare the `mastercookvn` namespace and add a Flux source and Kustomization following the current `kubernetes/apps/` conventions. Do not modify unrelated homelab applications.
- Add deployment and operator instructions in `docs/` or an existing appropriate deployment document; update the report only if verification establishes a discrepancy and documentation changes are authorized.

## Task 1: Establish deployment prerequisites

**Files:** Read `backend/src/main/resources/db/migration/`, `backend/src/main/resources/application*.properties`, `backend/README.md`, `backend/AUTHENTICATION.md`, `web/src/lib/api/`, `web/src/lib/mediaStorage.ts`, and homelab Gateway, Flux, DNS, RustFS and SOPS configuration.

- [ ] Verify a fresh PostgreSQL 18 database can run all Flyway migrations and start the `api` profile. In particular, investigate the two files currently named `V8__...`; Flyway version collisions must be resolved safely before deployment, without rewriting an already-applied migration.
- [ ] Identify the real S3 media data path and whether browser-facing presigned URLs work with the existing RustFS endpoint. Record discrepancies with the report rather than assuming the backend uploads to S3.
- [ ] Verify GHCR image visibility/pull permissions, the app repository's default branch and direct-push protection, Flux access to the repository, DNS for both hosts, DNS for `rustfs-api.kevinnitro.id.vn`, RustFS bucket provisioning and least-privilege credentials, and the homelab age recipient. Do not print secret values.
- [ ] Identify the backend's actual listen address, required JWT and rate-limit secrets, datasource settings, CORS, health behavior, frontend runtime `API_PUBLIC_URL`, and build-time site URL. Document proxy rate-limit limitations and mixed-version migration restrictions.
- [ ] Record exact commands and results in the deployment instructions. Stop on unresolved prerequisites rather than declaring the demo deployable.

## Task 2: Application manifests and Flux integration

**Files:** Create `deploy/` manifests; modify the homelab namespace and app aggregation files; create homelab Flux `GitRepository` and `Kustomization` resources.

**Interfaces:** Kubernetes services `web:3000`, `backend:8080`, and `postgres:5432` in the `mastercookvn` namespace; HTTPRoutes attach to the existing public wildcard gateway listeners. Flux decrypts SOPS resources using homelab's `sops-age` secret.

- [ ] Add a single-replica PostgreSQL 18 workload with a dedicated `local-path` PVC, a ClusterIP service, secret-backed credentials, and a readiness check using `pg_isready`. Use the image's documented PostgreSQL 18 data-directory and volume layout. Prevent overlapping database instances during updates.
- [ ] Add web and backend workloads and services. Set backend `api` profile, bind to `0.0.0.0`, configure the JDBC service URL, CORS origin, required secret references, and frontend `API_PUBLIC_URL=https://mastercookvn-api.kevinnitro.id.vn`. Configure the site URL at build time where required. Use appropriate resource requests and limits.
- [ ] Use the existing frontend `/api/health` endpoint. For backend probes, use an existing suitable endpoint if verified; otherwise add a minimal health mechanism or use a TCP probe and explicitly document its weaker readiness semantics. Allow enough startup time for Flyway.
- [ ] Configure the existing homelab RustFS for the actual media implementation discovered in Task 1: create the dedicated `mastercookvn-assets` bucket, enable anonymous download, and set `STORAGE_ENDPOINT`, `STORAGE_BUCKET`, `STORAGE_PUBLIC_BASE_URL`, and credentials on the backend. Use scoped credentials where RustFS supports them; otherwise document the root-credential risk. Verify bucket URLs are publicly reachable by browsers. Encrypt secrets with SOPS, never storing plaintext in the repo.
- [ ] Add HTTP-to-HTTPS redirects and HTTPS HTTPRoutes for both public hostnames using the existing gateway and certificate; do not create a duplicate gateway or certificate. Configure any required DNS records or local DNS rewrites.
- [ ] Declare the `mastercookvn` namespace in homelab `kubernetes/cluster/namespaces.yaml` and add the GitRepository and Flux Kustomization with SOPS decryption, pruning and dependencies consistent with the existing repository. Ensure shared Flux substitutions required by the manifests are available to this new Kustomization. Commit these changes directly on the homelab `main` branch.
- [ ] Run `kustomize build deploy` and the appropriate homelab `kustomize build` commands. Check rendered resources, namespace, image references and routes; use server-side dry run when a cluster and its CRDs are available.
- [ ] Review PVC deletion and Flux pruning behavior explicitly. Confirm that manifest changes do not unintentionally delete existing data; keep the accepted absence of backups visible.

## Task 3: Admin provisioning and demo data

**Files:** `backend/src/main/resources/db/migration/`, backend integration tests, the new seed mechanism and deployment/operator documentation.

**Interfaces:** The existing `bootstrap-admin` profile consumes an operator-owned password file and the documented `APP_BOOTSTRAP_ADMIN_*` environment variables. The seed is a separate operator-invoked operation against the intended demo database.

- [ ] Define a small, representative dataset for existing PostgreSQL-backed catalog, inventory and equipment features using the domain specification and actual schema. Do not invent records for unimplemented workflows.
- [ ] Add an integration test against a disposable PostgreSQL 18 database: run migrations, seed an empty database, assert the selected records exist, run the seed again, and assert no duplicates or overwritten user edits. Ensure a failed seed rolls back.
- [ ] Implement the smallest repeatable seed mechanism needed to pass the test. Keep it separate from Flyway schema migrations and normal application startup; avoid fixed passwords and real personal information.
- [ ] Document an explicit operator procedure for the initial manager using the existing non-web profile and owner-only password file. Account for the one-time provisioning guard and recovery procedure; do not pass the password as a command-line argument or commit it.
- [ ] Run the seed integration test and the relevant backend tests. Verify the procedure does not seed on application restart and does not touch browser-local demo state.

## Task 4: Release-to-GitOps automation

**Files:** `.github/workflows/backend.yaml`, `.github/workflows/web.yaml`, `deploy/kustomization.yaml`.

**Interfaces:** Each `workflow_dispatch` release publishes its respective GHCR image and updates only that image in `deploy/kustomization.yaml`. The Flux source watches the branch receiving the commit.

- [ ] Keep existing manual `release` inputs and ordinary CI behavior. Restrict `contents: write` to the release job or step's job; retain the minimum package permissions needed to publish.
- [ ] After a successful push, resolve and commit the published image digest, not `latest` or a mutable user-supplied tag. Use `yq` or Kustomize to update only the matching image entry; validate exactly one entry changed.
- [ ] Check out the watched branch explicitly, reject releases from a ref that is not authorized to deploy, and handle branch protection as a prerequisite. `GITHUB_TOKEN` pushes need not trigger another Actions workflow because Flux observes Git directly.
- [ ] Serialize image update jobs across both workflows, or implement bounded fetch/reapply/retry for rejected pushes, so simultaneous releases preserve both image updates. Fail visibly if a commit cannot be pushed; never commit before image publication succeeds.
- [ ] Exercise the update logic in a disposable Git repository: web and backend updates preserve each other, a failed publication produces no update, a no-op produces no empty commit, and a rejected push is retried or fails clearly.
- [ ] Validate workflow YAML and run the applicable existing web/backend checks. During authorized live rollout, verify the committed digest matches the image actually running.

## Task 5: Operator documentation and report alignment

**Files:** Deployment documentation, `report/src/chapter4/index.typ`, `report/src/chapter4/deployment.d2` if necessary.

- [ ] Document prerequisites, manifest ownership, encrypted secret creation, RustFS bucket and credentials, initial admin bootstrap, one-time demo seed, manual release, rollout checks, rollback and the accepted lack of PostgreSQL backups.
- [ ] Explain the frontend's runtime API configuration, browser-direct API access, relevant CORS and trusted-proxy limitations, unimplemented features and browser-local data. Do not imply that HTTPS makes the demo production-ready.
- [ ] Compare the report's S3 and deployment descriptions with the verified implementation. If documentation changes are needed, follow repository instructions to coordinate report synchronization; preserve Vietnamese and do not commit generated SVGs.

## Task 6: Authorized rollout and acceptance

**Prerequisite:** Obtain explicit approval for live changes; verify current cluster context and repository branch before applying anything. The homelab repository must be on its `main` branch, with changes committed directly there.

- [ ] Apply the homelab GitOps registration through its normal workflow. Confirm Flux fetches the intended app branch, decrypts secrets and reconciles successfully.
- [ ] Confirm PostgreSQL readiness and Flyway migration success, then perform the documented admin bootstrap and seed once. Repeat the seed in a disposable test environment to verify idempotence.
- [ ] Confirm both HTTPS routes, redirect behavior, DNS, certificate, web health, browser-to-API CORS and login, API database access, and RustFS media access from a browser.
- [ ] Restart the PostgreSQL pod and verify data survives on the same PVC; do not simulate node or disk destruction on live data.
- [ ] Trigger each manual release and verify the published immutable digest, Git commit, Flux reconciliation and running image. Check that an independent release does not revert the other image.
- [ ] Record known security, feature, migration, local-storage and data-loss limitations for the demo operator. If any acceptance check fails, report the failure rather than claiming deployment success.
