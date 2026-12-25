#!/usr/bin/env sh
# Read-only kubectl survey of the mastercookvn homelab namespace.
# Metadata only: never prints Secret contents, pod logs or env values.
set -eu

NS=mastercookvn

fail=0
check() { # <status> <message>
  case "$1" in
  PASS) printf 'PASS  %s\n' "$2" ;;
  WARN) printf 'WARN  %s\n' "$2" ;;
  FAIL)
    printf 'FAIL  %s\n' "$2"
    fail=1
    ;;
  esac
}

command -v kubectl >/dev/null 2>&1 || {
  echo "kubectl not installed" >&2
  exit 1
}

context="$(kubectl config current-context)"
printf 'context: %s\n' "$context"
case "$context" in
*prod* | *production*) check FAIL "context looks like production; confirm the intended cluster" ;;
*) check PASS "context looks non-production ($context); still confirm the intended cluster" ;;
esac

if kubectl get namespace "$NS" >/dev/null 2>&1; then
  check PASS "namespace $NS exists on this context"
else
  check FAIL "namespace $NS not found on context $context"
  for other in "$(kubectl config get-contexts -o name 2>/dev/null)"; do
    [ "$other" = "$context" ] && continue
    if kubectl --context "$other" get namespace "$NS" >/dev/null 2>&1; then
      check WARN "namespace $NS found on other context '$other'; switch with intent before any write"
    fi
  done
  exit 1
fi

for dep in backend web; do
  if image="$(kubectl -n "$NS" get deployment "$dep" -o jsonpath='{.spec.template.spec.containers[0].image}' 2>/dev/null)"; then
    ready="$(kubectl -n "$NS" get deployment "$dep" -o jsonpath='{.status.readyReplicas}' 2>/dev/null)"
    desired="$(kubectl -n "$NS" get deployment "$dep" -o jsonpath='{.spec.replicas}' 2>/dev/null)"
    check PASS "deployment $dep image=$image ready=$ready/${desired:-?}"
  else
    check FAIL "deployment $dep not found"
  fi
done

kubectl -n "$NS" get pods -o wide 2>/dev/null || true

if kubectl -n "$NS" get service postgres >/dev/null 2>&1; then
  check PASS "service postgres exists (API datasource host; never a seed target)"
else
  check WARN "service postgres not found; verify the database service name"
fi

for secret in postgres-credentials backend-credentials; do
  kubectl -n "$NS" get secret "$secret" >/dev/null 2>&1 && check PASS "secret $secret exists" ||
    check WARN "secret $secret missing"
done

if command -v flux >/dev/null 2>&1; then
  flux -n flux-system get kustomizations 2>/dev/null | grep -i mastercook ||
    check WARN "no mastercookvn Kustomization visible to flux CLI"
else
  check WARN "flux CLI not installed; check Kustomization state in the homelab repo"
fi

[ "$fail" -eq 0 ] || exit 1
