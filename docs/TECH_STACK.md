# NightWatch — Technology Stack & Selection Rationale

> For formal decision trade-offs and alternatives considered, see [`docs/adr/`](adr/README.md).

## 1. Stack Summary & Exact Versions

| Layer | Technology | Pinned / Target Version | Why It Is Used |
| :--- | :--- | :--- | :--- |
| **Frontend Core** | React, TypeScript, Vite | React `18.3.1`, TS `5.7.2` (`strict`), Vite `6.0.6` | Strict type safety aligned with backend DTOs, fast dev HMR, lightweight static SPA build served via unprivileged Nginx (`127.0.0.1:5173`) |
| **UI, Icons & Charts** | Tailwind CSS, CVA/shadcn patterns, Lucide Icons, Recharts | Tailwind `3.4.17`, Lucide `0.468.0`, Recharts `2.15.0` | Information-dense utility styling without bloated component overhead; crisp SVG distribution charts strictly from live backend aggregates |
| **Client State & Routing** | TanStack Query, React Router | Query `5.62.7`, Router `6.28.2` | Built-in background polling (`VITE_POLL_INTERVAL_MS`, default `5s`), cache invalidation on Acknowledge/Resolve/Assign mutations, and role-guarded routing without premature SSE/WebSocket complexity |
| **Frontend QA** | ESLint, Vitest, React Testing Library, jsdom | ESLint `9.17.0`, Vitest `2.1.8` | Zero-`any` lint enforcement, strict `tsc --noEmit`, and fast component + RBAC workflow tests |
| **Backend Core** | Java 21 LTS, Spring Boot | Java `21`, Spring Boot `3.4.3` | Strong static typing, virtual-thread/LTS stability, clean package-by-feature modular monolith ([ADR-002](adr/002-java-backend.md)) owning webhooks, RBAC, Cassandra, scheduler, and notifications |
| **Backend Starters** | Spring Web, Security (`jjwt 0.12.6`), Validation, Mail, Scheduler, Actuator, SpringDoc OpenAPI `2.8.5` | Managed BOM | Centralized RBAC (`ADMIN`/`ENGINEER`/`VIEWER`), Bean Validation, BCrypt (`12`), SMTP delivery, durable polling schedulers, Prometheus `/actuator/prometheus`, and live Swagger docs |
| **Backend Testing** | JUnit 5, Mockito, Testcontainers (`cassandra:5.0.2`) | Managed BOM | Real Cassandra 5.x CQL migration, LWT contention, and stale-lease recovery tests instead of fragile in-memory DB fakes |
| **Database** | Apache Cassandra | `5.0.2` (Datastax Java Driver `4.18.1`) | High-write time-series/event append speed, linear clustering keys for incident timelines/audits, LWT conditional updates for deduplication & worker leases ([ADR-004](adr/004-apache-cassandra.md)) |
| **AI Service API** | Python 3.12, FastAPI, Pydantic v2, HTTPX | FastAPI `>=0.115.6`, Pydantic `>=2.10.3`, HTTPX `>=0.28.1` | Independent service tailored to the Python AI ecosystem ([ADR-003](adr/003-python-ai-service.md)), strict schema enforcement, async HTTP clients with explicit timeouts |
| **AI Orchestration & LLM** | LangChain, LangGraph, Ollama (`qwen3:4b` / `qwen2.5:3b` / `llama3.2:1b`) | LangGraph `>=0.2.60`, LangChain `>=0.3.14` | Explicit deterministic + LLM state machine (`StateGraph`), bounded repair retries, zero paid cloud LLM APIs, local privacy ([ADR-005](adr/005-local-first-monitoring.md), [ADR-006](adr/006-recommendation-first-remediation.md)) |
| **AI Quality** | Ruff, Pytest | Ruff `>=0.8.4`, Pytest `>=8.3.4` | Fast static lint/security checks (`S` Bandit rules) and deterministic mocked-LLM + opt-in live Ollama tests |
| **Monitoring & Alerting** | Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, Grafana | Prometheus `v2.55.1`, Alertmanager `v0.27.0`, Grafana `11.3.1` | Industry-standard open-source pull metrics TSDB, probe/host/container exporters, alert deduplication/grouping webhooks, and dedicated metrics visualization so React focuses solely on incident ops |
| **Demo Targets** | Nginx, MySQL (demo only) | `nginx:1.27.3-alpine`, `mysql:8.4.3` | Real monitored HTTP/TCP services isolated for safe outage/recovery verification (never used as NightWatch's app database) |
| **Containers & CI/CD** | Docker, Docker Compose v2, GitHub Actions | Compose profiles (`core`, `monitoring`, `demo`, `observability`, `ai`, `cassandra-cluster`) | Reproducible local execution with zero Kubernetes/Kafka operational overhead and automated multi-language CI checks ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)) |

## 2. Explicit Non-Choices (What Is Deliberately Avoided in MVP)

- **No Spring AI in Java:** All LLM/LangGraph/prompt orchestration is isolated in Python `ai-service/` so Java remains purely the deterministic system of record ([ADR-003](adr/003-python-ai-service.md)).
- **No PostgreSQL/MySQL/MongoDB/Redis as App DBs:** Cassandra handles all application tables, queues, and audit logs cleanly without multi-DB operational sprawl ([ADR-004](adr/004-apache-cassandra.md)).
- **No Vector DB / RAG / Autonomous Infra Execution in MVP:** Known alert types map deterministically via `playbooks/registry.json`, and all AI output remains advisory (`requires_human_intervention: true`, [ADR-006](adr/006-recommendation-first-remediation.md)).
- **No Kubernetes or Kafka for MVP:** Compose profiles and Cassandra LWT shard queues avoid distributed cluster overhead on developer laptops.
