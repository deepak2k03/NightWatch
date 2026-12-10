#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

if [ "${1:-}" != "--confirm-destructive" ]; then
  echo "Refusing destructive reset without --confirm-destructive. Volumes were NOT deleted." >&2
  exit 1
fi

docker compose -f "$ROOT_DIR/docker-compose.yml" \
  --profile core --profile monitoring --profile demo \
  --profile observability --profile ai --profile cassandra-cluster \
  down -v --remove-orphans
