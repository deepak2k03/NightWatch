# NightWatch — Known Issues & Architectural Limitations

## Known Limitations (By Design in MVP)

1. **Single-node Cassandra in default dev (`RF=1`):** Local development uses 1 Cassandra node (`cassandra:5.0.2`) for resource efficiency and does **not** provide high availability or fault tolerance. Use the `cassandra-cluster` Compose profile with `CASSANDRA_REPLICATION_FACTOR=3` to demonstrate replication.
2. **Docker Desktop host-metric & cAdvisor visibility:** On Windows/macOS Docker Desktop, Node Exporter observes the Linux VM hosting Docker rather than bare-metal host hardware, and `cadvisor:v0.49.1` under Docker Desktop 29.x's containerd image store reports cgroup-level series (`/`, `/docker`) rather than legacy `overlay2` per-container `name` labels. Native Linux hosts expose full host and per-container metrics.
3. **Recommendation-only remediation:** NightWatch MVP never executes remediation commands automatically (`requires_human_intervention: true`). Engineers execute approved playbook steps manually and record resolution.
4. **Polling-based UI updates:** Frontend uses TanStack Query polling (`VITE_POLL_INTERVAL_MS`, default `5000ms`) rather than WebSockets/SSE; updates reflect within one poll interval.
5. **Deterministic playbook mapping only:** MVP maps `incident_type` / `playbook_id` deterministically via `playbooks/registry.json` without vector search or RAG.
6. **`incidents_by_resource` projection summary omits assignee:** `GET /api/v1/incidents?resourceId=...` queries the `incidents_by_resource` denormalized table which does not store `assigned_engineer_id`, so summary rows return `assignedEngineerId: null`; full details (`GET /api/v1/incidents/{id}`) and status-bucket queries (`incidents_by_status_bucket`) include `assignedEngineerId`.
7. **In-memory notification channel toggles:** Updates submitted via `PUT /api/v1/settings/notifications` take effect immediately in runtime memory until backend restart; persistent defaults remain controlled via `NOTIFICATION_PROVIDERS` in `.env`.
8. **Notification credentials in local dev:** Without `SMTP_*` or `TELEGRAM_*` credentials configured in `.env`, local deliveries route through `LoggingNotificationProvider` and record `LOGGED_DEV_ONLY` rather than `DELIVERED`.

## Host Environment Notes (`2026-12-10`)

- **No global `mvn` on Windows host / JDK 25 installed:** Backend Maven tests execute inside `maven:3.9.9-eclipse-temurin-21-alpine` via [`scripts/run-tests.ps1`](../scripts/run-tests.ps1) against Docker Desktop (`29.10.1`).
- **Python 3.13 host vs Python 3.12 runtime:** Host runs Python `3.13.7`; `ai-service` pins Python `3.12` in Docker and CI (`ruff` + `pytest` execute cleanly inside `nightwatch-ai-service`).
- **CPU-only Ollama inference latency:** Running `qwen3:4b` on CPU takes ~`20–100s` per analysis depending on host load (`OLLAMA_REQUEST_TIMEOUT_SECONDS=120`, `AI_SERVICE_TIMEOUT_MS=130000`).
