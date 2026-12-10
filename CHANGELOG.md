# Changelog

All notable changes to **NightWatch** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added & Verified — Phase 7 (Quality, CI/CD & Documentation)
- Added GitHub Actions CI pipeline (`.github/workflows/ci.yml`) running `.env`/secret tracking checks, JSON & playbook registry checks, OpenAPI & Docker Compose validation, Java 21 backend tests, Python Ruff/Pytest checks, and Frontend ESLint/TypeScript/Vitest/build.
- Added controlled demo fault-injection scripts (`tests/chaos/run_demo_fault.ps1`, `tests/chaos/run_demo_fault.sh`) requiring explicit confirmation flags and hard duration limits (`<= 180s`) targeting designated demo resources only.
- Completed operational documentation suite (`docs/LANGGRAPH_WORKFLOW.md`, `docs/AI_TOOLS.md`, `docs/PROMPT_MANAGEMENT.md`, `docs/PLAYBOOK_AUTHORING.md`, `docs/DEPLOYMENT_GUIDE.md`, `docs/TROUBLESHOOTING.md`, `docs/DEMO_GUIDE.md`) and updated `docs/KNOWN_ISSUES.md`, `docs/README.md`, `docs/ROADMAP.md`, `docs/IMPLEMENTATION_STATUS.md`, and root `README.md`.
- Completed MVP security & configuration audit (`NightWatchProperties` prod secret guards, private network isolation for Cassandra/ai-service, `.env` gitignore verification) and full cross-markdown link integrity verification.

### Added & Verified — Phase 6 (System Integration)
- Added cross-service Alertmanager webhook fixtures (`tests/fixtures/alertmanager_{service_down,multi_alert,missing_playbook}.json`) and integration documentation (`tests/README.md`).
- Implemented `tests/integration/verify_system_integration.py` covering auth/RBAC denial (`401`/`403`), multi-alert webhooks, duplicate alert suppression, orphan recovery events, unknown/unmapped playbook safe fallback + `LOGGED_DEV_ONLY` notification dispatch, `ENGINEER` acknowledge/resolve lifecycle, and Nginx SPA/API proxy serving.
- Implemented `tests/e2e/verify_live_monitoring_e2e.py` and verified live end-to-end fault-and-recovery against designated `demo-nginx`: Blackbox Exporter → Prometheus `ServiceUnavailable` → Alertmanager → Java/Cassandra (`INC-20261210-924E2C7A`) → Python LangGraph + Ollama (`qwen3:4b`, `ANALYSIS_COMPLETED`, `AWAITING_ENGINEER`, `service_down v1.0.0`) → `NotificationService` → automatic recovery to `AUTO_CLOSED`.
- Aligned `IncidentDetailPage.tsx` `Acknowledge` and `Resolve` button gating with backend `IncidentStateMachine` allowed transitions (`AWAITING_ENGINEER`/`ESCALATED` for acknowledge; `ACKNOWLEDGED`/`ESCALATED` for resolve).

### Added — Phase 5 (Frontend Application)
- Documented enterprise UI standards and semantic color tokens in `docs/FRONTEND_DESIGN_SYSTEM.md`.
- Implemented the React 18 + strict TypeScript + Vite + Tailwind CSS + TanStack Query + Recharts dashboard under `frontend/` (`app/`, `features/`, `components/`, `services/`, `hooks/`, `types/`, `utils/`, `styles/`, `test/`).
- Built all operational screens connected to real Java backend APIs: `Login`, `Overview`, `Incidents`, `IncidentDetails` (metric evidence, AI analysis & parsed steps, playbook viewer, notification delivery logs, timeline, acknowledge/resolve controls), `Resources` (inventory & owner assignment), `Playbooks`, `Team`, `AuditLogs`, and `Settings`.
- Packaged `frontend/` as a multi-stage non-root Nginx SPA container (`nginxinc/nginx-unprivileged:1.27.3-alpine3.20`) with `/api/` reverse proxying in `docker-compose.yml` (`core` profile, port `5173`).
- Added Vitest + React Testing Library integration tests (`4/4` passing) and updated `scripts/run-tests.ps1` / `scripts/run-tests.sh` to run ESLint, Vitest, and production builds cleanly while excluding `node_modules/` from repository JSON walks.

### Added — Phase 4 (Resource Ownership, Auth/RBAC & Notifications)
- Added `spring-boot-starter-mail` and Phase 4 properties (`bootstrap`, `playbooks`, `notifications`) in `backend/` and `docker-compose.yml` (mounting `./playbooks` read-only into `java-backend`).
- Implemented `user/` (`UserStore`, `UserService`, `UserController`, `BootstrapAdminRunner`) with Cassandra LWT email uniqueness (`users_by_email`) and BCrypt cost-12 hashing.
- Implemented `auth/` (`AuthController` with `POST /api/v1/auth/login` and `GET /api/v1/auth/me`) and `GlobalExceptionHandler` `ResponseStatusException` preservation.
- Implemented `resource/` (`ResourceStore`, `ResourceService`, `ResourceController`, `InternalResourceController`), `playbook/` (`PlaybookService`, `PlaybookController`), and `AuditController` (`GET /api/v1/audit-logs`), plus automatic primary-owner assignment on incident creation.
- Implemented provider-based `notification/` (`TelegramNotificationProvider`, `EmailNotificationProvider`, dev-only `LoggingNotificationProvider`, `NotificationStore`, `NotificationService`, `NotificationSettingsController`) with duplicate suppression, delivery tracking (`DELIVERED` vs `LOGGED_DEV_ONLY` vs `FAILED`), and fallback notification on AI escalation.
- Added `docs/AUTHENTICATION.md` and expanded automated tests (`23/23` Java JUnit + Cassandra Testcontainers passing).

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
