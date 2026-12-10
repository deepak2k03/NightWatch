#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
docker compose -f "$ROOT_DIR/docker-compose.yml" \
  --profile core --profile monitoring --profile demo \
  --profile observability --profile ai --profile cassandra-cluster \
  down
echo "Stopped NightWatch containers (volumes preserved)."
