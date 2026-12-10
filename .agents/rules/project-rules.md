# Project Rules — NightWatch

## Scope & MVP Discipline
- Build **NightWatch** incrementally by phase (`Phase 0` through `Phase 7`) as defined in `docs/ROADMAP.md`.
- Never skip phase validation gates or hide failing tests/builds.
- Keep out-of-scope items (Kubernetes, Kafka, RAG/vector search, autonomous infra mutations, enterprise SSO, multi-tenancy) out of the MVP while preserving clean extension points.

## Non-Negotiable Technology Stack
- **Frontend:** React, TypeScript (strict), Vite, Tailwind CSS, shadcn/ui, TanStack Query, React Router, Lucide Icons, Recharts.
- **Backend:** Java 21, Spring Boot, Spring Data Cassandra, Spring Security, Spring Validation, Spring Scheduler, Maven, OpenAPI/Swagger, JUnit 5, Testcontainers.
- **AI Service:** Python 3.12, FastAPI, LangChain, LangGraph, Pydantic, HTTPX, Ollama, Pytest, Ruff. **Never use Spring AI.**
- **Database:** Apache Cassandra 5.x (CQL) exclusively for application data. Never add PostgreSQL, MySQL, MongoDB, or Redis as app DBs (MySQL is permitted only inside `infrastructure/demo-services/` as a monitored target).
- **Monitoring:** Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, Grafana.

## Zero-Paid-Cloud & Real-Implementation Policy
- Default local execution must require **$0 cloud spend** and no paid LLM/SaaS/auth APIs.
- Use real Prometheus, real Alertmanager, real Cassandra, and real Ollama in dev/integration environments; restrict mocks strictly to automated tests and isolated fixtures.
- Report only verified facts, exact file paths, and observed test results.
