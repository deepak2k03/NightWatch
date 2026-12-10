# NightWatch — Implementation Status Tracker

- **Last Updated:** `2026-12-10`
- **Current Development Phase:** `Phase 1 — Infrastructure Foundation (Completed)` → Ready for **Phase 2 — Java Backend Foundation**

## Completed Features

### Phase 0 — Project Foundation
- [x] Workspace & toolchain audit (`e:\NightWatch`), `AGENTS.md`, `.agents/rules/`, `.agents/skills/`, root repo hygiene, `contracts/`, `docs/` specs, Mermaid diagrams, and ADRs `001`–`007`.

### Phase 1 — Infrastructure Foundation
- [x] `docker-compose.yml` with pinned image versions, resource limits, healthchecks, persistent volumes, private internal network (`nightwatch-internal`), and profiles (`core`, `monitoring`, `demo`, `observability`, `ai`, `cassandra-cluster`).
- [x] Apache Cassandra 5.0.2 running healthy with idempotent migration `database/migrations/V001__initial_schema.cql` (15 query-first tables) and `database/seeds/dev_seed.cql`.
- [x] Prometheus (`v2.55.1`), Alertmanager (`v0.27.0`), Node Exporter (`v1.8.2`), Blackbox Exporter (`v0.25.0`), and cAdvisor (`v0.49.1`) running and scraping live metrics.
- [x] Configurable standard (`nightwatch-alerts.yml`) and fast demo (`nightwatch-alerts.demo.yml`) alert rules validated via `promtool` (`HighCpuUtilization`, `ServiceUnavailable`, `HighDiskUtilization`).
- [x] Alertmanager config validated via `amtool`, using local `/etc/alertmanager/webhook-token` excluded from Git.
- [x] Grafana (`11.3.1`) auto-provisioned with Prometheus datasource and 2 JSON dashboards (`Host & Container Health`, `Service Availability & Alerts`).
- [x] Monitored demo targets (`demo-nginx` HTTP `/healthz`, `demo-mysql` TCP `3306`) running and verified.
- [x] Cross-platform PowerShell (`.ps1`) and Bash (`.sh`) scripts in `scripts/` (`setup-local`, `start-development`, `stop-development`, `initialize-database`, `seed-demo-data`, `download-model`, `run-tests`, `reset-demo-environment`).
- [x] Live alert verification: stopping `nightwatch-demo-nginx` fired `ServiceUnavailable` in Prometheus and Alertmanager; restarting `nightwatch-demo-nginx` restored `probe_success == 1`.

## Features In Progress

- None (Phase 1 verified and complete).

## Pending Features

- **Phase 2:** Java 21 Spring Boot backend, Cassandra integration, webhook ingestion, incident lifecycle, LWT durable queue.
- **Phase 3:** Python 3.12 FastAPI + LangGraph + Ollama AI service, initial 3 playbooks + `registry.json`, Java ↔ Python integration.
- **Phase 4:** Resource ownership, JWT + RBAC, Telegram/SMTP/Log notification providers.
- **Phase 5:** React + TypeScript enterprise dashboard.
- **Phase 6 & 7:** Full E2E integration, fault-injection verification, GitHub Actions CI/CD, security/resource audit.

## Known Blockers & Prerequisites

1. **Java 21 Toolchain for Phase 2:** Workstation has `C:\Program Files\Java\jdk-25` and no global `mvn`. Phase 2 will include Maven Wrapper (`mvnw`/`mvnw.cmd`) and can compile/test either with JDK 21 installed or via a `maven:3.9-eclipse-temurin-21` Docker build container (Docker Desktop `29.10.1` is now running and verified).
2. **cAdvisor on Docker Desktop 29.x:** Under Docker Desktop's containerd image store, `cadvisor:v0.49.1` reports cgroup-level metrics (`/`, `/docker`) rather than legacy `overlay2` per-container `name` labels; documented in `docs/MONITORING_GUIDE.md` and `docs/KNOWN_ISSUES.md`.

## Tests & Validation Executed (Phase 1)

- `docker compose` config validation across all 6 profiles (`scripts/run-tests.ps1`): **Passed**.
- `promtool check config` and `promtool check rules` (`nightwatch-alerts.yml`, `nightwatch-alerts.demo.yml`): **Passed** (3 rules each).
- `amtool check-config /etc/alertmanager/alertmanager.yml`: **Passed**.
- Cassandra `V001__initial_schema.cql` executed twice via `scripts/initialize-database.ps1`: **Passed** (`[applied]=True` then `[applied]=False`, idempotent), plus `dev_seed.cql` seeded 3 resources.
- Live Prometheus target scrape (`5/5` targets `up`) and live fault detection (`ServiceUnavailable` firing in Prometheus & Alertmanager on `demo-nginx` stop, followed by recovery): **Passed**.

## Recommended Next Step

Begin **Phase 2 — Java Backend Foundation** (Spring Boot 3.4 / Java 21 modular monolith, Cassandra repositories & Testcontainers suite, Alertmanager webhook ingestion, `IncidentStateMachine`, durable LWT queue, and audit logging).
