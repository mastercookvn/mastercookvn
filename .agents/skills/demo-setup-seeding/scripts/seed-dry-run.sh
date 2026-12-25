#!/usr/bin/env sh
# Data-only seed-catalog validation. Never connects to a database, never writes.
# --build: build the backend jar first (JAVA_HOME must be java 27 via mise).
set -eu

if command -v git >/dev/null 2>&1 && repo_root="$(git rev-parse --show-toplevel 2>/dev/null)"; then
  cd "$repo_root"
else
  cd "$(dirname "$0")/../../../.."
fi

if [ "${1:-}" = "--build" ]; then
  JAVA_HOME="$(mise where java@27)"
  export PATH="$JAVA_HOME/bin:$PATH"
  ./mvnw -B -ntp -pl backend -am package
fi

BACKEND_JAR="${BACKEND_JAR:-$PWD/backend/target/backend-0.0.1-SNAPSHOT.jar}"
if [ ! -f "$BACKEND_JAR" ]; then
  echo "BACKEND_JAR not found at $BACKEND_JAR" >&2
  echo "run with --build or set BACKEND_JAR" >&2
  exit 1
fi

# Clean child environment: only the profile and an explicit false apply flag.
# Inherited Spring overrides are intentionally not forwarded.
SPRING_PROFILES_ACTIVE=seed-catalog APP_SEED_CATALOG_APPLY=false \
  SPRING_DATASOURCE_URL= SPRING_DATASOURCE_USERNAME= SPRING_DATASOURCE_PASSWORD= \
  SPRING_APPLICATION_JSON= \
  java -jar "$BACKEND_JAR"

echo "-----"
echo "Interpretation (see references/seeding.md):"
echo "  VALIDATED + exit 0      packaged data is valid; no database was checked"
echo "  VALIDATION_FAILED       stop; fix data, never hand-edit released JSON"
echo "  any other status/exit   profile/configuration/startup failure; do not proceed"
