# NightWatch — Requirements Specification

## 1. Functional Requirements

| ID | Category | Requirement | Phase |
| :--- | :--- | :--- | :--- |
| FR-01 | Monitoring | Collect real CPU, memory, disk, container, and HTTP/TCP availability metrics via Prometheus and exporters. | Phase 1 |
| FR-02 | Alerting | Evaluate configurable alert rules (`HIGH_CPU`, `SERVICE_DOWN`, `HIGH_DISK`) and deliver firing/resolved webhooks via Alertmanager. | Phase 1 |
| FR-03 | Ingestion | Accept authenticated Alertmanager webhooks (`POST /api/v1/webhooks/alertmanager`), validate multi-alert payloads, persist before returning `202`, and never block on AI analysis. | Phase 2 |
| FR-04 | Deduplication | Prevent duplicate incident creation on repeated Alertmanager notifications while distinguishing genuinely new occurrences after closure/resolution. | Phase 2 |
| FR-05 | Recovery | Handle delayed and out-of-order `resolved` events, including recovery occurring while an incident is `ANALYZING`. | Phase 2 |
| FR-06 | Lifecycle | Enforce an explicit 8-state incident lifecycle (`NEW` → `ANALYZING` → `RECOMMENDATION_READY` → `AWAITING_ENGINEER` → `ACKNOWLEDGED` → `RESOLVED` / `ESCALATED` / `AUTO_CLOSED`). | Phase 2 |
| FR-07 | Durability | Process pending incidents via Cassandra-backed durable polling with atomic LWT leases, retry backoff, and stale-lease recovery. | Phase 2 |
| FR-08 | AI Analysis | Analyze incidents in `ai-service` via LangGraph + Ollama using deterministic playbook mapping and strictly read-only tools. | Phase 3 |
| FR-09 | Fallback | Escalate or fall back cleanly when `ai-service` or Ollama is unavailable or returns invalid JSON, still notifying engineers with raw context + playbook. | Phase 3 |
| FR-10 | Ownership & RBAC | Manage monitored resources, engineer ownership, and RBAC (`ADMIN`, `ENGINEER`, `VIEWER`) enforced on the backend. | Phase 4 |
| FR-11 | Notifications | Deliver notifications via `NotificationProvider` abstractions (`TelegramNotificationProvider`, `EmailNotificationProvider`, dev-only `LoggingNotificationProvider`) with delivery tracking and duplicate suppression. | Phase 4 |
| FR-12 | Audit Trail | Record chronological incident events and administrative actions in Cassandra without silent expiration. | Phase 2–4 |
| FR-13 | Dashboard | Provide React + TypeScript operational UI (Overview, Incidents, Incident Details, Resources, Playbooks, Team, Audit Logs, Settings) polling live backend APIs. | Phase 5 |

## 2. Non-Functional Requirements

- **Security:** Private internal networks for Cassandra and `ai-service`; authenticated internal REST & webhook endpoints; BCrypt/Argon2id passwords; untrusted alert text isolation against prompt injection.
- **Maintainability:** Package-by-feature Java modular monolith; strict TypeScript; contract-first OpenAPI & JSON schemas (`contracts/`).
- **Portability & Budget:** Zero mandatory paid APIs or cloud billing; lightweight Compose profile for RAM-constrained machines.
- **Reliability:** Application continues processing alerts and notifying engineers even when the frontend is closed or Ollama is temporarily offline.

## 3. Explicitly Out of Scope (MVP)

Kubernetes, Kafka/service meshes, multi-cloud monitoring implementation (keep `MonitoringProvider` interface ready for future GCP), autonomous remediation/shell execution, RAG/vector search, LLM fine-tuning, enterprise SSO, billing, multi-tenancy, and full ITSM integrations.
