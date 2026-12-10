# NightWatch Java Backend (`backend/`)

> **Status:** Phase 2 Implemented — Modular monolith (`collector`, `incident`, `audit`, `scheduler`, `integration.ai`, `monitoring`, `config`, `common`). Phase 4 will add `auth/login`, `user`, `resource`, and `notification` providers.

## Responsibilities
- Alertmanager webhook ingestion (`POST /api/v1/webhooks/alertmanager`) with Bearer/`X-Webhook-Token` auth, multi-alert normalization, and LWT deduplication.
- Explicit 8-state `IncidentStateMachine` (`NEW` → `ANALYZING` → `RECOMMENDATION_READY` → `AWAITING_ENGINEER` → `ACKNOWLEDGED` → `RESOLVED` / `ESCALATED` / `AUTO_CLOSED`).
- Idempotent Cassandra 5.x CQL migrations (`classpath:db/migration/V*.cql`), query-first projections, LWT lease claiming, stale lease recovery, and projection reconciliation.
- Authenticated internal REST client (`RestClientAiAnalysisClient`) with timeouts, exponential backoff, and graceful degradation when `ai-service` is offline.

## Running Tests (Containerized Java 21 + Testcontainers)
```powershell
docker run --rm --add-host=host.docker.internal:host-gateway `
  -v "${PWD}:/workspace" -v nightwatch-m2:/root/.m2 `
  -v /var/run/docker.sock:/var/run/docker.sock `
  -e TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal `
  -w /workspace maven:3.9.9-eclipse-temurin-21-alpine mvn -B test
```

## Running Locally with JDK 21 + Maven
```bash
cd backend
mvn test
mvn spring-boot:run
```

See [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md), [docs/INCIDENT_LIFECYCLE.md](../docs/INCIDENT_LIFECYCLE.md), and [`.agents/rules/backend-rules.md`](../.agents/rules/backend-rules.md).
