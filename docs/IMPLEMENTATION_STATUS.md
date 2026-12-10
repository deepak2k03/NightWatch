# NightWatch — Implementation Status Tracker

- **Last Updated:** `2026-12-10`
- **Current Development Phase:** `Phase 3 — Python AI Service (Completed)` → Ready for **Phase 4 — Resource Ownership, Auth & Notifications**

## Completed Features

### Phase 0 — Project Foundation
- [x] Workspace & toolchain audit, `AGENTS.md`, `.agents/rules/`, `.agents/skills/`, root hygiene, `contracts/`, `docs/` specs, Mermaid diagrams, and ADRs `001`–`007`.

### Phase 1 — Infrastructure Foundation
- [x] `docker-compose.yml` profiles (`core`, `monitoring`, `demo`, `observability`, `ai`, `cassandra-cluster`), Cassandra 5.0.2, Prometheus (`v2.55.1`), Alertmanager (`v0.27.0`), Node Exporter, Blackbox Exporter, cAdvisor, Grafana (`11.3.1`), demo Nginx & MySQL, operational scripts (`scripts/`), and live alert verification.

### Phase 2 — Java Backend Foundation
- [x] Java 21 Spring Boot 3.4.3 modular monolith (`backend/`), startup CQL migrations (`V001`), Alertmanager webhook collector + LWT deduplication, 8-state `IncidentStateMachine`, durable LWT lease scheduler, `NoResourceFoundException` → `404` handling, audit logging, and `15/15` JUnit + Testcontainers tests.

### Phase 3 — Python AI Service
- [x] Playbooks: `high_cpu.md`, `disk_full.md`, `service_down.md`, `playbook_template.md`, and deterministic `playbooks/registry.json`.
- [x] `ai-service/`: Python 3.12 FastAPI, Pydantic v2 contracts, `PlaybookLoader`, read-only `JavaInternalClient` + `PrometheusMonitoringProvider`, 6 read-only `ReadOnlyToolbox` tools, `OllamaLLMProvider` (`qwen3` `think=False` support), `<untrusted_alert_data>` prompt isolation, safety/schema guardrails, and LangGraph `StateGraph`.
- [x] `ai-service` wired into `docker-compose.yml` (`core` profile, private `nightwatch-internal` network, zero public port exposure).
- [x] Live Java → Python → Ollama (`qwen3:4b`) → Cassandra E2E verification (`INC-20261210-4B208B2F` reached `ANALYSIS_COMPLETED` / `AWAITING_ENGINEER` with playbook-grounded steps and `requires_human_intervention=True`).
- [x] Verified Ruff (`0` errors), Pytest deterministic suite (`9/9`), and Java 21 Maven + Testcontainers suite (`15/15`) via `scripts/run-tests.ps1`.

## Features In Progress

- None (Phase 3 verified and complete).

## Pending Features

- **Phase 4:** Resource ownership (`/api/v1/resources`, `/internal/v1/resources/{id}`), full JWT login (`/api/v1/auth/login`, `/api/v1/auth/me`), user/team management, Telegram/SMTP/Log notification providers + delivery tracking.
- **Phase 5:** React + TypeScript enterprise dashboard.
- **Phase 6 & 7:** Full E2E integration, fault-injection verification, GitHub Actions CI/CD, security/resource audit.

## Known Environment Notes

- **Host Storage Relocation:** Docker Desktop disk data was moved to `E:\DockerData` and `pip`/`npm` caches to `E:\DevCache` (`C:\` now `13.41 GB` free, `E:\` `147+ GB` free).
- **CPU Ollama Latency:** Running `qwen3:4b` on CPU takes ~40–110s under concurrent Docker load; `.env` uses `OLLAMA_REQUEST_TIMEOUT_SECONDS=120` and `AI_SERVICE_TIMEOUT_MS=130000`. Switching to `llama3.2:1b` or GPU acceleration reduces latency significantly.

## Tests & Validation Executed (Phase 3)

- `scripts/run-tests.ps1`:
  - `docker compose config -q` across all 6 profiles: **Passed**.
  - JSON validation across repo `.json` files: **Passed**.
  - Java 21 Maven (`mvn -B test -DforkCount=0` including `cassandra:5.0.2` Testcontainers): **15 run, 0 failures, 0 errors, 0 skipped**.
  - Python `ai-service` (`ruff check app tests` + `pytest -m "not ollama_integration"` inside `nightwatch-ai-service:latest`): **Ruff 0 errors, Pytest 9 passed, 1 deselected**.
- Live Java → Python → Ollama (`qwen3:4b`) → Cassandra E2E (`phase3-e2e-003`): **Passed** (`ANALYSIS_COMPLETED` → `AWAITING_ENGINEER`).

## Recommended Next Step

Begin **Phase 4 — Resource Ownership, Auth & Notifications** (JWT `/api/v1/auth/login` + `/auth/me`, `users_by_id` / `users_by_email`, `resources_by_id` / `resource_owners` CRUD + `/internal/v1/resources/{id}`, engineer assignment on incident creation, and `NotificationProvider` implementations for Telegram, SMTP Email, and dev-only Logger).
