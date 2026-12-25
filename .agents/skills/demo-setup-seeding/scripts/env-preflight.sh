#!/usr/bin/env sh
# Read-only local environment preflight for MasterCookVN demo setup.
# Prints PASS/FAIL/WARN lines; never prints secret values. Exits 1 on any FAIL.
set -eu

fail=0
check() { # <status> <message>
  case "$1" in
    PASS) printf 'PASS  %s\n' "$2" ;;
    WARN) printf 'WARN  %s\n' "$2" ;;
    FAIL) printf 'FAIL  %s\n' "$2"; fail=1 ;;
  esac
}

command -v mise >/dev/null 2>&1 && check PASS "mise installed" || check FAIL "mise not installed"
command -v docker >/dev/null 2>&1 && check PASS "docker installed" || check FAIL "docker not installed"
command -v pnpm >/dev/null 2>&1 && check PASS "pnpm installed" || check FAIL "pnpm not installed"

if command -v java >/dev/null 2>&1; then
  version="$(java -version 2>&1 | head -n1)"
  case "$version" in
    *'"27.'*|*' 27.'*) check PASS "java 27 active ($version)" ;;
    *) check WARN "java is not 27: $version (mise install should provide it)" ;;
  esac
else
  check FAIL "java not on PATH (run: mise install)"
fi

if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  check PASS "docker daemon reachable"
else
  check FAIL "docker daemon not reachable"
fi

compose_project="mastercookvn"
if command -v docker >/dev/null 2>&1 && docker info >/dev/null 2>&1; then
  postgres_state="$(docker compose -p "$compose_project" ps --format '{{.Service}} {{.State}}' 2>/dev/null | awk '$1=="postgres"{print $2}')"
  rustfs_state="$(docker compose -p "$compose_project" ps --format '{{.Service}} {{.State}}' 2>/dev/null | awk '$1=="rustfs"{print $2}')"
  [ "$postgres_state" = "running" ] && check PASS "root compose postgres running" \
    || check WARN "root compose postgres not running (docker compose up -d --wait at repo root)"
  [ "$rustfs_state" = "running" ] && check PASS "root compose rustfs running" \
    || check WARN "root compose rustfs not running"
fi

# Presence only: values are never read or printed.
for var in JWT_SECRET AUTH_RATE_LIMIT_SECRET STORAGE_ENDPOINT STORAGE_ACCESS_KEY STORAGE_SECRET_KEY; do
  if [ -n "${!var:-}" ]; then check PASS "env $var set"; else check WARN "env $var not set"; fi
done

[ -n "${BACKEND_JAR:-}" ] && [ -f "${BACKEND_JAR:-}" ] && check PASS "BACKEND_JAR exists" \
  || check WARN "BACKEND_JAR unset or missing (needed for seed/bootstrap commands)"

[ "$fail" -eq 0 ] || exit 1
