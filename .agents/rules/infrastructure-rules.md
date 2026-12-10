# Infrastructure & Monitoring Rules — NightWatch

## Docker Compose & Profiles
- Maintain reproducible `docker-compose.yml` using Compose profiles: `core`, `monitoring`, `ai`, `demo`, `observability`, and `cassandra-cluster`.
- Pin container image versions explicitly (never use `:latest` in committed Compose files).
- Run containers as non-root where supported, configure `healthcheck`s, `depends_on` (`condition: service_healthy`), reasonable memory/CPU limits, and persistent named volumes.
- Keep `cassandra` and `ai-service` on internal networks with no host port exposure in production profile (dev debug ports optional via override).
- Never delete named volumes on normal stop scripts; require explicit confirmation flags (`--confirm-destructive`) for volume resets.

## Monitoring & Demo Services
- Prometheus must scrape real Node Exporter, cAdvisor, Blackbox Exporter, and NightWatch backend/AI metrics endpoints.
- Alert rules (`infrastructure/prometheus/rules/`) must define configurable thresholds (default: CPU > 85% for 2m, Service down for 1m, Disk > 85%) with separate `demo` overrides for faster validation.
- Alertmanager (`infrastructure/alertmanager/`) must route firing and resolved webhooks to `POST /api/v1/webhooks/alertmanager` with `send_resolved: true` and bearer/shared-token auth.
- Demo services (`demo-nginx`, `demo-mysql`) exist solely as monitored targets; MySQL must never store NightWatch application data.
- Fault injection scripts in `scripts/` or `tests/chaos/` must target only named demo containers, enforce bounded durations, require confirmation, and clean up automatically.
