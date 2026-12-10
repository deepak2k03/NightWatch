# NightWatch Test Suites (`tests/`)

> **Status:** Active (Phase 6) — Cross-service integration & live monitoring E2E harnesses implemented.

## Structure
- `fixtures/` — Deterministic Alertmanager webhook payloads (`alertmanager_service_down.json`, `alertmanager_multi_alert.json`, `alertmanager_missing_playbook.json`).
- `integration/verify_system_integration.py` — Live cross-service & failure-scenario verifier exercising RBAC/auth tokens (`401`/`403`), multi-alert webhooks, duplicate alert suppression, out-of-order/orphan recovery handling, missing playbook escalation + notification dispatch, `ENGINEER` acknowledge/resolve lifecycle, and Nginx frontend reverse proxy.
- `e2e/verify_live_monitoring_e2e.py` — Full real infrastructure monitoring fault-and-recovery E2E driver using the designated `nightwatch-demo-nginx` container (Blackbox Exporter → Prometheus → Alertmanager → Java → Cassandra → Python/Ollama → Notification → Recovery `AUTO_CLOSED`).
- `chaos/` — Reserved for Phase 7 controlled multi-scenario fault scripts targeting designated demo containers only.

## Usage
Ensure the core/monitoring/demo stack is running (`docker compose --profile core --profile monitoring --profile demo --profile observability up -d`):

```powershell
# Cross-service integration & failure scenarios
python tests/integration/verify_system_integration.py

# Live monitoring E2E fault + Ollama AI + recovery cycle
python tests/e2e/verify_live_monitoring_e2e.py
```

See [docs/TESTING_STRATEGY.md](../docs/TESTING_STRATEGY.md) and [`.agents/rules/testing-rules.md`](../.agents/rules/testing-rules.md).
