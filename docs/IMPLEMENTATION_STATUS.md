# NightWatch — Implementation Status Tracker

- **Last Updated:** `2026-12-10`
- **Current Development Phase:** `Phase 0 — Project Foundation` (awaiting user review & approval before Phase 1)

## Completed Features (Phase 0)

- [x] Inspected existing workspace (`e:\NightWatch` — empty git repo with `.git` on `master`, remote `origin` configured).
- [x] Inspected host toolchain & Antigravity customization conventions (`.agents/rules/*.md`, `.agents/skills/*/SKILL.md` with slash-command support replacing deprecated `.agent/workflows/*.md`).
- [x] Established repository root hygiene (`.gitignore`, `.editorconfig`, `.env.example`, `docker-compose.override.example.yml`, `README.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `SECURITY.md`).
- [x] Created `AGENTS.md`, 11 domain rule files (`.agents/rules/`), and 19 reusable skills (13 domain skills + 6 workflow skills under `.agents/skills/`).
- [x] Created module `README.md` files establishing the repository layout (`frontend/`, `backend/`, `ai-service/`, `database/`, `playbooks/`, `infrastructure/`, `contracts/`, `tests/`, `scripts/`, `docs/`).
- [x] Defined initial OpenAPI 3.1 contracts, JSON Schemas, and payload examples in `contracts/`.
- [x] Authored core documentation: `PROJECT_OVERVIEW.md`, `REQUIREMENTS.md`, `ARCHITECTURE.md`, `TECH_STACK.md`, `PROJECT_STRUCTURE.md`, `INCIDENT_LIFECYCLE.md`, `SERVICE_COMMUNICATION.md`, `API_REFERENCE.md`, `DATABASE_DESIGN.md`, `CASSANDRA_QUERY_PATTERNS.md`, `ENVIRONMENT_VARIABLES.md`, `LOCAL_SETUP.md`, `DEVELOPMENT_GUIDE.md`, `TESTING_STRATEGY.md`, `SECURITY.md`, `KNOWN_ISSUES.md`, `GLOSSARY.md`, `ROADMAP.md`.
- [x] Authored 6 Mermaid architecture/flow diagrams (`docs/diagrams/`) and 7 ADRs (`docs/adr/`).

## Features In Progress

- None (Phase 0 awaiting human review/approval).

## Pending Features

- **Phase 1:** Docker Compose profiles, Cassandra 5.x container, Prometheus, Alertmanager, exporters, Grafana, demo Nginx/MySQL, operational scripts.
- **Phase 2:** Java 21 Spring Boot backend, CQL migrations, webhook ingestion, incident lifecycle, LWT durable queue.
- **Phase 3:** Python 3.12 FastAPI + LangGraph + Ollama AI service, initial 3 playbooks + `registry.json`, Java ↔ Python integration.
- **Phase 4:** Resource ownership, JWT + RBAC, Telegram/SMTP/Log notification providers.
- **Phase 5:** React + TypeScript enterprise dashboard.
- **Phase 6 & 7:** Full E2E integration, fault-injection verification, GitHub Actions CI/CD, security/resource audit.

## Known Blockers & Prerequisites

1. **Docker Engine / Compose Runtime Missing:** Neither `docker` nor `podman` is installed on the workstation (`wsl.exe` is present). Phase 1 container startup and Java Cassandra Testcontainers require Docker Engine/Desktop or an approved Linux VM/Podman environment.
2. **Java Version Mismatch:** Host has `C:\Program Files\Java\jdk-25` and no global `mvn`. Decision needed before Phase 2: install Temurin JDK 21 locally or compile/test inside a `maven:3.9-eclipse-temurin-21` container alongside Maven Wrapper.
3. **Python Version Mismatch:** Host has Python `3.13.7` while target `ai-service` runtime is Python `3.12`. Decision needed before Phase 3: install Python 3.12 alongside 3.13 or use `python:3.12-slim` container for testing.

## Tests & Validation Executed

- Phase 0 contains documentation, contracts, schemas, and agent rules/skills only (no application runtime code yet).
- Verified JSON syntax across all `6` JSON files (`contracts/schemas/*.json`, `contracts/examples/*.json`).
- Verified relative Markdown links across all `78` Markdown files (`0` broken links).

## Outstanding Architectural Decisions

1. **Local vs Containerized Build Toolchain:** Confirm whether Phase 1–3 should install Docker Desktop/WSL2 + JDK 21 + Python 3.12 on this workstation, or target an external Linux dev host.
2. **Ollama Hosting Mode:** Confirm whether containers will connect to the already-installed host Ollama (`http://host.docker.internal:11434`) or run Ollama inside Docker Compose (`ai` profile), and confirm preferred lightweight model (`qwen2.5:3b` vs `llama3.2:1b`) based on workstation RAM/VRAM.

## Recommended Next Step

Review Phase 0 deliverables and resolve the Docker/toolchain prerequisite above, then authorize **Phase 1 — Infrastructure Foundation**.
