#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
MODEL=""
USE_CONTAINER=false

while [[ $# -gt 0 ]]; do
  case "$1" in
    --container) USE_CONTAINER=true; shift ;;
    --model) MODEL="$2"; shift 2 ;;
    *) echo "Unknown option: $1" >&2; exit 1 ;;
  esac
done

if [ -z "$MODEL" ] && [ -f "$ROOT_DIR/.env" ]; then
  MODEL="$(grep -E '^OLLAMA_MODEL=' "$ROOT_DIR/.env" | head -n1 | cut -d'=' -f2- || true)"
fi
MODEL="${MODEL:-qwen2.5:3b}"

if [ "$USE_CONTAINER" = true ]; then
  docker exec nightwatch-ollama ollama pull "$MODEL"
else
  ollama pull "$MODEL"
fi
