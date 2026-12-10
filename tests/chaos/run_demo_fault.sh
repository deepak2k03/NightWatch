#!/usr/bin/env bash
set -euo pipefail

# Controlled fault-injection script targeting ONLY designated NightWatch demo resources.
SCENARIO="${1:-}"
DURATION="${2:-150}"
CONFIRM="${3:-}"

if [[ -z "$SCENARIO" ]]; then
  echo "Usage: $0 <service-down|cpu-spike|disk-pressure|recover> [duration_seconds<=180] [--yes]"
  exit 2
fi

if [[ "$DURATION" -gt 180 || "$DURATION" -lt 15 ]]; then
  echo "ERROR: duration_seconds must be between 15 and 180."
  exit 2
fi

if [[ "$SCENARIO" != "recover" && "$CONFIRM" != "--yes" ]]; then
  echo "Refusing fault injection without explicit --yes confirmation."
  exit 2
fi

cleanup() {
  docker rm -f nightwatch-chaos-cpu nightwatch-chaos-disk >/dev/null 2>&1 || true
}
trap cleanup EXIT

case "$SCENARIO" in
  service-down)
    echo "[DEMO] Stopping designated demo container: nightwatch-demo-nginx"
    docker stop nightwatch-demo-nginx
    ;;
  cpu-spike)
    echo "[DEMO] Running bounded CPU load container (${DURATION}s, 2 CPUs)..."
    docker run --rm --name nightwatch-chaos-cpu --cpus="2.0" --memory="64m" alpine:3.20 \
      sh -c "timeout ${DURATION} sh -c 'yes > /dev/null & yes > /dev/null & wait'" || true
    ;;
  disk-pressure)
    echo "[DEMO] Running isolated disk-pressure container (${DURATION}s, never fills host OS)..."
    docker run --rm --name nightwatch-chaos-disk --memory="128m" alpine:3.20 \
      sh -c "mkdir -p /tmp/demo-fill && dd if=/dev/zero of=/tmp/demo-fill/blob bs=1M count=64 2>/dev/null && sleep ${DURATION} && rm -rf /tmp/demo-fill"
    ;;
  recover)
    cleanup
    docker start nightwatch-demo-nginx
    echo "Demo environment restored cleanly."
    ;;
  *)
    echo "Unknown scenario: $SCENARIO"
    exit 2
    ;;
esac
