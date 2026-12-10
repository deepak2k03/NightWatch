# Changelog

All notable changes to **NightWatch** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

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
