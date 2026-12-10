# Changelog

All notable changes to **NightWatch** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added — Phase 3 (Python AI Agent Service & Playbooks)
- Authored versioned Markdown playbooks (`playbooks/infrastructure/high_cpu.md`, `playbooks/infrastructure/disk_full.md`, `playbooks/application/service_down.md`, `playbooks/templates/playbook_template.md`) and deterministic `playbooks/registry.json`.
- Implemented the Python 3.12 FastAPI service under `ai-service/` (`app/graphs/incident_graph.py`, `app/tools/agent_tools.py`, `app/llm/provider.py`, `app/prompts/incident_analysis.py`, `app/guardrails/validator.py`, `app/retrieval/playbook_loader.py`, `app/clients/`), wired privately in `docker-compose.yml` (`core` profile).
- Added `GlobalExceptionHandler` `NoResourceFoundException` → `404` mapping and aligned CPU Ollama/Java read timeouts & lease duration (`120s` / `130s` / `180s`).
- Added `docs/AI_AGENT_DESIGN.md` and updated `ai-service/README.md`, `playbooks/README.md`, `scripts/run-tests.ps1`, `docs/ROADMAP.md`, and `docs/IMPLEMENTATION_STATUS.md`.
- Verified live Java → Python → Ollama (`qwen3:4b`) → Cassandra analysis (`ANALYSIS_COMPLETED`, `AWAITING_ENGINEER`), Ruff (`0` errors), and Pytest (`9/9` deterministic tests).

### Added — Phase 2 (Java Backend Foundation)
- Implemented the Java 21 Spring Boot 3.4.3 modular monolith under `backend/` (`collector`, `incident`, `audit`, `scheduler`, `integration/ai`, `monitoring`, `config`, `common`) with multi-stage non-root `Dockerfile`.
- Added startup idempotent Cassandra 5.x CQL migration runner (`CassandraMigrationRunner` + `db/migration/V001__initial_schema.cql`).
- Implemented Alertmanager webhook ingestion (`POST /api/v1/webhooks/alertmanager`), multi-alert normalization, LWT deduplication (`active_incidents_by_fingerprint`), out-of-order recovery, and 8-state `IncidentStateMachine`.
- Implemented Cassandra-backed durable processing (`IncidentProcessingScheduler`, `StaleLeaseRecoveryScheduler`) with LWT lease claiming, retry backoff, stale lease recovery, projection reconciliation, and graceful AI-unavailable escalation.
- Added `java-backend` service to `docker-compose.yml` (`core` profile) and updated `alertmanager.yml` to deliver webhooks to `http://java-backend:8080/api/v1/webhooks/alertmanager`.
- Verified 15/15 JUnit 5 tests (unit, `@WebMvcTest` RBAC/security, and `cassandra:5.0.2` Testcontainers integration tests).

### Added — Phase 1 (Infrastructure Foundation)
- Added `docker-compose.yml` with Compose profiles (`core`, `monitoring`, `demo`, `observability`, `ai`, `cassandra-cluster`), pinned image versions, resource limits, healthchecks, and private `nightwatch-internal` network.
- Added idempotent Apache Cassandra 5.x migration `database/migrations/V001__initial_schema.cql` and `database/seeds/dev_seed.cql`.
- Configured Prometheus (`prometheus.yml`, `prometheus.demo.yml`), standard and demo alert rules (`nightwatch-alerts.yml`, `nightwatch-alerts.demo.yml`), Alertmanager (`alertmanager.yml`), Blackbox Exporter (`blackbox.yml`), Node Exporter, cAdvisor, demo Nginx/MySQL targets, and provisioned Grafana dashboards.
- Added PowerShell and Bash operational scripts under `scripts/`.
- Added `docs/MONITORING_GUIDE.md` and `docs/ALERT_CONFIGURATION.md`, and updated `docs/LOCAL_SETUP.md`, `docs/KNOWN_ISSUES.md`, `docs/ROADMAP.md`, and `docs/IMPLEMENTATION_STATUS.md`.

### Added — Phase 0 (Project Foundation)
- Established monorepo directory structure (`frontend/`, `backend/`, `ai-service/`, `database/`, `playbooks/`, `infrastructure/`, `contracts/`, `tests/`, `scripts/`, `docs/`).
- Created `AGENTS.md`, 11 Antigravity rule files under `.agents/rules/`, and 19 reusable skills (13 domain skills + 6 slash-command workflow skills) under `.agents/skills/`.
- Created initial documentation suite under `docs/`, including `PROJECT_OVERVIEW.md`, `REQUIREMENTS.md`, `ARCHITECTURE.md`, `TECH_STACK.md`, `PROJECT_STRUCTURE.md`, `INCIDENT_LIFECYCLE.md`, `DATABASE_DESIGN.md`, `CASSANDRA_QUERY_PATTERNS.md`, `API_REFERENCE.md`, `SERVICE_COMMUNICATION.md`, `ENVIRONMENT_VARIABLES.md`, `LOCAL_SETUP.md`, `DEVELOPMENT_GUIDE.md`, `TESTING_STRATEGY.md`, `SECURITY.md`, `ROADMAP.md`, `IMPLEMENTATION_STATUS.md`, `KNOWN_ISSUES.md`, and `GLOSSARY.md`.
- Added 6 Mermaid architecture & sequence diagram documents in `docs/diagrams/` and 7 Architecture Decision Records in `docs/adr/`.
- Defined initial API contracts and JSON schemas in `contracts/` and `.env.example` conventions.
