#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_EXAMPLE="$ROOT_DIR/.env.example"
ENV_FILE="$ROOT_DIR/.env"

if [ ! -f "$ENV_FILE" ]; then
  cp "$ENV_EXAMPLE" "$ENV_FILE"
  echo "Created .env from .env.example. Update change-me-* values before non-local use."
else
  echo ".env already exists; preserving existing configuration."
fi

WEBHOOK_SECRET="$(grep -E '^NIGHTWATCH_WEBHOOK_SECRET=' "$ENV_FILE" | head -n1 | cut -d'=' -f2- || true)"
WEBHOOK_SECRET="${WEBHOOK_SECRET:-change-me-alertmanager-webhook-token}"

mkdir -p "$ROOT_DIR/infrastructure/alertmanager"
printf '%s' "$WEBHOOK_SECRET" > "$ROOT_DIR/infrastructure/alertmanager/webhook-token"
chmod 600 "$ROOT_DIR/infrastructure/alertmanager/webhook-token" || true

docker --version
docker compose version
echo "Setup complete."
