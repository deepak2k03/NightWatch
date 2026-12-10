# Architecture Rules — NightWatch

## Monorepo & Service Boundaries
- Maintain three primary runtime applications in one repository: `frontend/` (React), `backend/` (Java Spring Boot modular monolith), and `ai-service/` (Python FastAPI AI agent).
- Do not split the Java backend into microservices or introduce message brokers (Kafka/RabbitMQ) for MVP.

## Service Ownership
- **Java (`backend/`) owns:** Webhook ingestion, incident lifecycle state machine, Cassandra schema/writes/reads, durable lease-based background processing, resource & engineer assignment, RBAC/auth, notification dispatch, audit trail, frontend REST APIs, and AI invocation.
- **Python (`ai-service/`) owns:** LangGraph workflow orchestration, LangChain prompts/tools, Ollama/LLM provider abstraction, deterministic playbook retrieval (`playbooks/`), read-only context enrichment via Java internal API + Prometheus, and Pydantic output validation.
- **Grafana (`infrastructure/grafana/`) owns:** Raw time-series visualization. Do not replicate Grafana dashboards inside the React incident UI.

## Prohibitions & Coupling Rules
- Python must **never** connect to or mutate Cassandra application tables directly; it calls authenticated Java `/internal/v1/*` APIs.
- All cross-service payloads must match schemas in `contracts/` before code merges.
- Monitoring queries in Java/Python must use a `MonitoringProvider` abstraction so Prometheus can later be supplemented by Google Cloud Monitoring without rewriting incident logic.
- Notification delivery must use a `NotificationProvider` abstraction (`TelegramNotificationProvider`, `EmailNotificationProvider`, dev-only `LoggingNotificationProvider`).
