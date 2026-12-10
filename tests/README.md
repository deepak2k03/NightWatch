# NightWatch Test Suites (`tests/`)

> **Status:** Strategy defined in Phase 0; suites implemented in Phases 2–7.

## Purpose & Responsibilities
Cross-service and system-level test suites complementing module unit tests (`backend/src/test`, `ai-service/tests`, `frontend/src/**/*.test.*`):
- `integration/` — End-to-end Alertmanager → Java → Cassandra → Python → Notification tests and contract verification.
- `e2e/` — Full-stack browser/API verification flows.
- `chaos/` — Controlled failure & fault-injection verification scripts targeting designated demo containers only.
- `fixtures/` — Deterministic Alertmanager, Prometheus, and LLM JSON fixtures.

See [docs/TESTING_STRATEGY.md](../docs/TESTING_STRATEGY.md) and [`.agents/rules/testing-rules.md`](../.agents/rules/testing-rules.md).
