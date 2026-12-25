#!/usr/bin/env sh
# One-command catalog seed Job against an owner-approved homelab demo database.
#
# Wraps the manual steps documented in references/seeding.md and
# docs/src/deploy/homelab-demo.md: reads the approved backend digest from
# deploy/kustomization.yaml (GitOps source of truth), renders a uniquely named
# Job, applies it, waits for Complete/Failed and prints the seed status lines.
#
# Mutating: it applies seeds. Owner approval, a quiet window and a read-only
# preflight of the target remain prerequisites (run scripts/homelab-preflight.sh).
# Credentials are injected via secretKeyRef; the script never reads or prints
# Secret values. Job manifests/logs may be kept as evidence; nothing else is
# modified (no API Deployment, no Kustomization, no markers).
#
# Usage:
#   seed-homelab.sh [--datasets catalog,operations,foodCost,showcase] [--noop]
#                   [--namespace mastercookvn] [--datasource jdbc:...]
#                   [--secret postgres-credentials] [--context ctx] [--timeout 600]
set -eu

usage() {
  echo "Usage: $0 [--datasets catalog,operations,foodCost,showcase] [--noop]"
  echo "          [--namespace mastercookvn] [--datasource jdbc:...]"
  echo "          [--secret postgres-credentials] [--context ctx] [--timeout 600]"
}

datasets=""
mode="apply"
ns="mastercookvn"
datasource="jdbc:postgresql://postgres:5432/mastercookvn"
secret="postgres-credentials"
context=""
timeout=600

while [ $# -gt 0 ]; do
  case "$1" in
  --datasets)
    datasets="$2"
    shift 2
    ;;
  --datasets=*)
    datasets="${1#*=}"
    shift
    ;;
  --noop)
    mode="noop"
    shift
    ;;
  --namespace)
    ns="$2"
    shift 2
    ;;
  --datasource)
    datasource="$2"
    shift 2
    ;;
  --secret)
    secret="$2"
    shift 2
    ;;
  --context)
    context="$2"
    shift 2
    ;;
  --timeout)
    timeout="$2"
    shift 2
    ;;
  -h | --help)
    usage
    exit 0
    ;;
  *)
    echo "unknown argument: $1" >&2
    usage >&2
    exit 1
    ;;
  esac
done

kubectl_cmd="kubectl"
[ -n "$context" ] && kubectl_cmd="kubectl --context $context"
active_context="$($kubectl_cmd config current-context)"
case "$active_context" in
*prod*)
  echo "refusing context that looks like production: $active_context" >&2
  exit 1
  ;;
esac
printf 'context: %s\n' "$active_context"

datasets_env=""
if [ -n "$datasets" ]; then
  for token in $(printf '%s\n' "$datasets" | tr ',' '\n' | sed 's/^[[:space:]]*//;s/[[:space:]]*$//'); do
    case "$(printf '%s' "$token" | tr '[:upper:]' '[:lower:]')" in
    catalog | operations | foodcost | showcase) datasets_env="${datasets_env:+$datasets_env,}$token" ;;
    *)
      echo "unknown dataset '$token' (allowed: catalog, operations, foodCost, showcase)" >&2
      exit 1
      ;;
    esac
  done
fi
if [ -n "$datasets_env" ]; then
  slug="$(printf '%s' "$datasets_env" | tr '[:upper:]' '[:lower:]' | tr ',' '-')"
else
  slug="all"
fi

if command -v git >/dev/null 2>&1 && repo_root="$(git rev-parse --show-toplevel 2>/dev/null)"; then
  cd "$repo_root"
else
  cd "$(dirname "$0")/../../../.."
fi

image="ghcr.io/mastercookvn/mastercookvn/backend"
digest="$(awk -v img="$image" '
  $1=="-" && $2=="name:" && $3==img {inblock=1; next}
  $1=="-" && $2=="name:" {inblock=0}
  inblock && $1=="digest:" {print $2; exit}
' deploy/kustomization.yaml)"
case "$digest" in
sha256:[0-9a-f][0-9a-f][0-9a-f][0-9a-f][0-9a-f][0-9a-f]*) ;;
*)
  echo "backend digest not found or malformed in deploy/kustomization.yaml; release first" >&2
  exit 1
  ;;
esac
printf 'digest: %s\n' "$digest"

stamp="$(date +%Y%m%d-%H%M%S)"
noop_tag=""
[ "$mode" = "noop" ] && noop_tag="-noop"
job="catalog-seed-${slug}${noop_tag}-${stamp}"
job_file="$(mktemp)"
trap 'rm -f "$job_file"' EXIT

{
  cat <<EOF
apiVersion: batch/v1
kind: Job
metadata:
  name: $job
  namespace: $ns
spec:
  backoffLimit: 0
  template:
    spec:
      restartPolicy: Never
      containers:
        - name: seed
          image: $image@$digest
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: seed-catalog
            - name: APP_SEED_CATALOG_APPLY
              value: "true"
EOF
  if [ -n "$datasets_env" ]; then
    cat <<EOF
            - name: APP_SEED_CATALOG_DATASETS
              value: $datasets_env
EOF
  fi
  cat <<EOF
            - name: SPRING_DATASOURCE_URL
              value: $datasource
            - name: SPRING_DATASOURCE_USERNAME
              valueFrom:
                secretKeyRef:
                  name: $secret
                  key: username
            - name: SPRING_DATASOURCE_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: $secret
                  key: password
EOF
} >"$job_file"

echo "applying owner-approved seed; assumes preflight + quiet window (references/seeding.md)"
$kubectl_cmd apply -f "$job_file"

elapsed=0
while [ "$elapsed" -lt "$timeout" ]; do
  conditions="$($kubectl_cmd -n "$ns" get job "$job" -o jsonpath='{range .status.conditions[*]}{.type}{"\n"}{end}' 2>/dev/null || true)"
  case "$conditions" in
  *Complete*) break ;;
  *Failed*)
    echo "Job $job FAILED; last logs:" >&2
    $kubectl_cmd -n "$ns" logs "job/$job" --tail=120 >&2 || true
    exit 1
    ;;
  esac
  sleep 5
  elapsed=$((elapsed + 5))
done
if [ "$elapsed" -ge "$timeout" ]; then
  echo "Job $job did not complete within ${timeout}s; inspect logs manually" >&2
  exit 1
fi

statuses="$($kubectl_cmd -n "$ns" logs "job/$job" | grep -E '^(catalog=|operations=|foodCost=|showcase=|target=)' || true)"
printf '%s\n' "$statuses"

if [ "$mode" = "noop" ]; then
  if printf '%s\n' "$statuses" | grep -qE '=APPLIED( |$)'; then
    echo "noop run unexpectedly applied a dataset; expected ALREADY_APPLIED/SKIPPED only" >&2
    exit 1
  fi
  echo "noop verification OK"
fi
