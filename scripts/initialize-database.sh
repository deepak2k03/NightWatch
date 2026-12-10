#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
TIMEOUT="${1:-120}"
ELAPSED=0

until docker exec nightwatch-cassandra cqlsh -e "SELECT release_version FROM system.local;" >/dev/null 2>&1; do
  if [ "$ELAPSED" -ge "$TIMEOUT" ]; then
    echo "Timed out waiting for nightwatch-cassandra." >&2
    exit 1
  fi
  sleep 3
  ELAPSED=$((ELAPSED + 3))
done

for mig in "$ROOT_DIR"/database/migrations/V*.cql; do
  name="$(basename "$mig")"
  echo "Applying migration: $name"
  docker exec nightwatch-cassandra cqlsh -f "/opt/nightwatch/database/migrations/$name"
done
echo "All CQL migrations applied."
