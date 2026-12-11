# NightWatch

**NightWatch** is an enterprise-grade, AI-powered infrastructure monitoring and incident management platform. It detects real infrastructure failures with Prometheus and Alertmanager, persists durable incident lifecycles and audit trails in Apache Cassandra 5.x via a Java 21 Spring Boot modular monolith, analyzes incidents using a Python 3.12 FastAPI + LangGraph + Ollama AI agent grounded in versioned Markdown playbooks, notifies assigned engineers, verifies recovery, and provides a React + TypeScript operational dashboard.

> **Status:** MVP Complete (Phases 0–7 Completed). See [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) and [docs/ROADMAP.md](docs/ROADMAP.md).

## Key Capabilities (Implemented MVP)

- **Real Infrastructure Monitoring:** Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, and Grafana monitoring real Linux containers and demonstration services (Nginx, MySQL).
- **Durable Incident Management:** Java 21 Spring Boot modular monolith with strict incident state machine, deduplication, Cassandra 5.x LWT lease claiming, bounded retries, and full audit trail.
- **AI-Assisted Incident Analysis:** Python 3.12 FastAPI service running a deterministic-first LangGraph workflow with read-only tools, local Ollama LLM integration, and Pydantic-validated recommendations grounded in `playbooks/`.
- **Engineer Notifications & Recovery:** Provider abstraction (Telegram Bot API, SMTP Email, dev logging provider), engineer assignment via resource ownership, and out-of-order/recovery event handling.
- **Enterprise Dashboard:** React 18, strict TypeScript, Vite, Tailwind CSS, TanStack Query, Lucide Icons, and Recharts served on `http://127.0.0.1:5173`.

## Quick Start

```powershell
.\scripts\setup-local.ps1
docker compose --profile core --profile monitoring --profile demo --profile observability up -d --build
.\scripts\run-tests.ps1
```

## Repository Layout

| Directory | Purpose |
| :--- | :--- |
| [`.agents/`](.agents/rules/project-rules.md) | Antigravity workspace rules and reusable skills / workflow commands |
| [`backend/`](backend/README.md) | Java 21 Spring Boot modular monolith (webhooks, lifecycle, Cassandra, auth, notifications) |
| [`ai-service/`](ai-service/README.md) | Python 3.12 FastAPI + LangGraph + LangChain + Ollama incident analysis service |
| [`frontend/`](frontend/README.md) | React + TypeScript + Vite + Tailwind + shadcn/ui incident management dashboard |
| [`database/`](database/README.md) | Apache Cassandra 5.x CQL schema, versioned migrations, and seed scripts |
| [`playbooks/`](playbooks/README.md) | Version-controlled Markdown remediation playbooks and `registry.json` |
| [`infrastructure/`](infrastructure/README.md) | Prometheus, Alertmanager, exporters, Grafana provisioning, demo services, future GCP stubs |
| [`contracts/`](contracts/README.md) | OpenAPI specs, JSON schemas, and Java–Python / webhook contract examples |
| [`tests/`](tests/README.md) | Cross-service integration, E2E, fault-injection/chaos, and deterministic fixtures |
| [`scripts/`](scripts/README.md) | Local setup, startup, DB init, model pull, demo seeding, and reset scripts |
| [`docs/`](docs/README.md) | Architecture, ADRs, Mermaid diagrams, Cassandra query patterns, runbooks, and status tracker |

## Quick Links

- [Engineering Constitution (`AGENTS.md`)](AGENTS.md)
- [Architecture Overview](docs/ARCHITECTURE.md)
- [Requirements](docs/REQUIREMENTS.md)
- [Local Setup & Prerequisites](docs/LOCAL_SETUP.md)
- [Notifications Setup & Testing Guide](docs/NOTIFICATIONS_GUIDE.md)
- [Deployment & Hardening Guide](docs/DEPLOYMENT_GUIDE.md)
- [Demonstration Guide](docs/DEMO_GUIDE.md)
- [Implementation Status](docs/IMPLEMENTATION_STATUS.md)
- [Security Policy](SECURITY.md)
