---
name: demo-setup-seeding
description: >
  Set up and seed the MasterCookVN demo: local dev environment (PostgreSQL, RustFS,
  backend `api` profile, frontend, manager bootstrap, demo login), demo data seeding
  (catalog/operations/food-cost/showcase dry-run and apply), and homelab deployment
  operations (Flux/GitOps, SOPS secrets, release digests, kubectl seed Job).
  Use this skill whenever the user mentions setting up the local environment, running
  the backend or frontend, demo accounts or demo login, seeding demo data, resetting
  the demo database, the mastercookvn homelab/cluster, kubectl jobs for this repo,
  manager provisioning, or "empty demo data" — even if they only ask about one part.
---

# Demo setup and seeding

Three distinct targets share one command surface. Identify the target first; the
procedures differ and mixing them is the classic failure.

| Target           | What it is                                                                    | Read                    |
| ---------------- | ----------------------------------------------------------------------------- | ----------------------- |
| **Local dev**    | Host-run backend + frontend against local Compose PostgreSQL/RustFS           | `references/local.md`   |
| **Demo seeding** | Non-web `seed-catalog` command writing demo data to an owner-approved demo DB | `references/seeding.md` |
| **Homelab**      | kubectl/Flux operations on the deployed cluster                               | `references/homelab.md` |

## Non-negotiable rules

These come from `docs/src/backend/development.md`, `docs/src/backend/catalog-seeding.md` and
`docs/src/deploy/homelab-demo.md`, which remain the contract. If a doc and this
skill disagree, the doc wins and the skill should be updated.

1. **Spring profiles never combine.** `api`, `api-review`, `seed-catalog` and
   `bootstrap-admin` are mutually exclusive. `SPRING_PROFILES_ACTIVE` holds exactly
   one. Ordinary `api` startup must never seed.
2. **Dry-run never touches a database.** `APP_SEED_CATALOG_APPLY=false` (or omitted)
   validates packaged JSON only and exits. It proves nothing about DB state.
3. **Apply only to an owner-approved demo target.** That may be the deployed
   homelab demo DB (`jdbc:postgresql://postgres:5432/mastercookvn` with
   `postgres-credentials`) or an isolated demo DB/restored copy. Never target
   production or a database with unclear provenance. Credentials go through
   env/`secretKeyRef`, never printed. Prefer `APP_SEED_CATALOG_DATASETS` for
   missing datasets (e.g. `showcase`) instead of editing markers; selected
   datasets still need matching version/checksum and dependencies.
4. **Apply mutates.** It runs the full Flyway chain, locks core tables, writes
   settings/acceptances and changes current ingredient prices. It needs owner
   approval, a read-only preflight of the exact target, and a quiet window. Stop on
   any conflict; never adopt rows, delete markers, or reset a database to force a
   retry.
5. **Secrets never print.** No passwords, tokens or secret contents in commands,
   logs, terminal history or output. Manager bootstrap passwords go through an
   owner-only password file; cluster secrets stay SOPS-encrypted.
6. **Bootstrap manager and accounts are separate operations** from seeding; seed
   never creates, links or changes accounts.

## Decision flow

```
What does the user want?
├─ Run/develop the app locally ........... references/local.md
│   └─ Fresh DB? run scripts/env-preflight.sh, follow local.md workflow 1–2
├─ Put demo data into a local database ... references/seeding.md
│   └─ Dry-run is always safe; apply only to an owner-approved demo target
│      (local test DB, isolated homelab DB or deployed homelab demo DB), after preflight
├─ Deploy/release/operate the homelab .... references/homelab.md
│   └─ Run scripts/homelab-preflight.sh first; mutating steps need the doc's gates
└─ Diagnose a running deployment ......... references/homelab.md (verification)
```

## Scripts

The scripts live inside this skill's `scripts/` folder (`.agents/skills/demo-setup-seeding/scripts/`),
not in the repo root. Resolve their paths relative to the skill directory.
Preflight/dry-run scripts are read-only by design: they never apply seeds, never
start long-running services and never print secret values. `seed-homelab.sh` is
the only mutating script; it wraps the gated apply path and adds no new gates.

- `scripts/env-preflight.sh` — checks mise/docker/pnpm, Compose service health and
  required environment variables (presence only). Run before local workflows.
- `scripts/seed-dry-run.sh` — builds the backend jar if asked (`--build`) and runs
  the data-only `seed-catalog` validation, then prints the expected-status guide.
- `scripts/homelab-preflight.sh` — read-only `kubectl` survey: context, namespace,
  deployments/digests, pod readiness, database service, Secret names (metadata
  only) and Flux application state. Run before any homelab step.
- `scripts/seed-homelab.sh` — one-command seed Job against an owner-approved
  homelab demo DB: reads the approved backend digest from `deploy/kustomization.yaml`,
  renders a uniquely named Job (`secretKeyRef`, credentials never printed), waits
  for Complete/Failed and prints the status lines. `--datasets` selects
  `APP_SEED_CATALOG_DATASETS`; `--noop` re-runs the selection expecting
  `ALREADY_APPLIED`/`SKIPPED` only and fails otherwise. It enforces nothing about
  approval/preflight — those remain the caller's gates.

## Verification mindset

Never claim success from a skipped or partial check. A successful dry-run is not
apply readiness; a ready pod is not a functional app; `ALREADY_APPLIED` is not data
repair. Record what was run, against which target, with what exit code, and stop on
unexplained failures rather than retrying around them.
