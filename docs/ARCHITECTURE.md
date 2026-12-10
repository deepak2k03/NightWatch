# NightWatch — System Architecture

## 1. Architectural Style

NightWatch uses a **modular monolith + specialized internal AI service** architecture within a single monorepo:

1. **React Frontend (`frontend/`)** — Single-page incident management and operations console.
2. **Java 21 Spring Boot Backend (`backend/`)** — Authoritative system of record, orchestrator, and security enforcement boundary.
3. **Python 3.12 FastAPI AI Service (`ai-service/`)** — Isolated LangGraph + LangChain + Ollama reasoning engine.
4. **Apache Cassandra 5.x (`database/`)** — Distributed-capable persistent store for incidents, leases, recommendations, users, ownership, notifications, and audit events.
5. **Monitoring Stack (`infrastructure/`)** — Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, Grafana, and demo Nginx/MySQL targets.

## 2. Service Ownership Matrix

| Responsibility | Owner | Rationale |
| :--- | :--- | :--- |
| Alert webhook ingestion & normalization | Java Backend | Single entry point for durable persistence |
| Incident identity & deduplication | Java Backend + Cassandra LWT | Atomic conditional guarantees |
| Incident state machine & audit trail | Java Backend | Authoritative lifecycle & compliance |
| Durable background processing & leases | Java Backend (Spring Scheduler + Cassandra) | Survives restarts; no Kafka needed for MVP |
| Resource registry & engineer assignment | Java Backend | RBAC and ownership domain |
| Authentication & RBAC | Java Backend (Spring Security) | Centralized enforcement |
| Notification dispatch & retries | Java Backend | Provider abstraction & delivery tracking |
| LangGraph workflow & prompt management | Python AI Service | Python AI ecosystem (`langchain`, `langgraph`) |
| Ollama LLM calls & Pydantic validation | Python AI Service | Decoupled model runtime & guardrails |
| Deterministic playbook lookup (`playbooks/`) | Java Backend & Python AI Service | Shared repo playbooks; deterministic matching |
| Raw infrastructure time-series & charts | Prometheus + Grafana | Purpose-built TSDB & visualization |

## 3. Provider Abstractions (Future Extensions)

- **`MonitoringProvider` (Java & Python):** Currently implemented by `PrometheusMonitoringProvider`. Designed so Google Cloud Monitoring (`infrastructure/gcp/`) can be added later without changing incident lifecycle logic.
- **`NotificationProvider` (Java):** Implemented by `TelegramNotificationProvider`, `EmailNotificationProvider`, and dev-only `LoggingNotificationProvider`. Extensible for Microsoft Teams or PagerDuty later.
- **`LLMProvider` (Python):** Implemented by `OllamaLLMProvider`. Configurable for organization-approved models later.

## 4. Network & Trust Boundaries

- **Public / User-Facing:** Frontend (`5173` dev / `80` prod), Java Backend REST API (`8080`), Grafana (`3000`).
- **Internal Monitoring Network:** Prometheus (`9090`), Alertmanager (`9093`), Exporters (`9100`, `9115`, `8080/cadvisor`).
- **Private Application Network (No Public Exposure by Default):** Apache Cassandra (`9042`), Python AI Service (`8001`), Ollama (`11434`).

See [diagrams/system-architecture.md](diagrams/system-architecture.md) and [SERVICE_COMMUNICATION.md](SERVICE_COMMUNICATION.md).
