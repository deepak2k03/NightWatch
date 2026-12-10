# NightWatch Java Backend (`backend/`)

> **Status:** Planned (Phase 2 & Phase 4) — Directory scaffolded in Phase 0.

## Purpose & Responsibilities
Core modular monolith built with Java 21 and Spring Boot. Owns:
- Alertmanager webhook ingestion (`POST /api/v1/webhooks/alertmanager`) and alert normalization.
- Incident lifecycle state machine (`IncidentStateMachine`), deduplication, and durable Cassandra-backed lease processing.
- All Apache Cassandra 5.x reads, writes, CQL migrations, and audit event recording.
- Resource registry, engineer assignment, RBAC (`ADMIN`, `ENGINEER`, `VIEWER`), and authentication.
- Provider-based notifications (Telegram, SMTP Email, dev logging) and internal APIs for `ai-service`.

## Package Layout (Target)
`com.nightwatch.{collector,incident,monitoring,resource,user,auth,notification,audit,scheduler,integration.ai,config,common}`

## Dependencies & Prerequisites
- Java 21 (JDK 21) and Maven Wrapper (`./mvnw` / `mvnw.cmd`)
- Apache Cassandra 5.x
- Python AI Service (`AI_SERVICE_BASE_URL`) for incident analysis

## Setup (Once Phase 2 Is Initialized)
```bash
cd backend
./mvnw test
./mvnw spring-boot:run
```

See [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) and [`.agents/rules/backend-rules.md`](../.agents/rules/backend-rules.md).
