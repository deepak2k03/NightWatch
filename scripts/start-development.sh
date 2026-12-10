#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
PROFILES=("${@:-core monitoring demo observability}")
if [ "$#" -eq 0 ]; then
  PROFILES=(core monitoring demo observability)
fi

if [ ! -f "$ROOT_DIR/infrastructure/alertmanager/webhook-token" ]; then
  "$ROOT_DIR/scripts/setup-local.sh"
fi

ARGS=(-f "$ROOT_DIR/docker-compose.yml")
for p in "${PROFILES[@]}"; do
  ARGS+=(--profile "$p")
done

docker compose "${ARGS[@]}" up -d
