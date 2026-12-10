#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

echo "==> Validating docker-compose.yml across all profiles..."
docker compose -f "$ROOT_DIR/docker-compose.yml" \
  --profile core --profile monitoring --profile demo \
  --profile observability --profile ai --profile cassandra-cluster \
  config -q

echo "==> Validating JSON files..."
python3 -c "import json, pathlib; [json.loads(p.read_text(encoding='utf-8')) for p in pathlib.Path('$ROOT_DIR').rglob('*.json') if not any(part in {'node_modules', 'target', 'dist', '.venv', '.git'} for part in p.parts)]"

if [ -f "$ROOT_DIR/backend/mvnw" ]; then
  echo "==> Running backend tests..."
  (cd "$ROOT_DIR/backend" && ./mvnw test)
fi

if [ -f "$ROOT_DIR/ai-service/pyproject.toml" ]; then
  echo "==> Running ai-service tests..."
  (cd "$ROOT_DIR/ai-service" && pytest -m "not ollama_integration")
fi

if [ -f "$ROOT_DIR/frontend/package.json" ]; then
  echo "==> Running frontend lint, tests, and production build..."
  (cd "$ROOT_DIR/frontend" && npm run lint && npm test && npm run build)
fi

echo "All available checks passed."
