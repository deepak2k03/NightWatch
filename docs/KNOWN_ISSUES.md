# NightWatch — Known Issues & Architectural Limitations

## Known Limitations (By Design in MVP)

1. **Single-node Cassandra in default dev (`RF=1`):** Local development uses 1 Cassandra node for resource efficiency and does **not** provide high availability or fault tolerance. Use the `cassandra-cluster` Compose profile to demonstrate multi-node replication.
2. **Docker Desktop host-metric & cAdvisor visibility:** On Windows/macOS Docker Desktop, Node Exporter observes the Linux VM hosting Docker rather than bare-metal Windows/macOS hardware, and `cadvisor:v0.49.1` under Docker Desktop 29.x's containerd image store reports cgroup-level series (`/`, `/docker`) instead of legacy `overlay2` per-container `name` labels. Native Linux hosts expose full host and per-container metrics.
3. **Recommendation-only remediation:** NightWatch MVP never executes remediation commands automatically (`requires_human_intervention: true`). Engineers execute steps manually and record resolution.
4. **Polling-based UI updates:** Frontend uses TanStack Query polling (`VITE_POLL_INTERVAL_MS`, default 5s) rather than WebSockets/SSE; updates have up to one poll-interval delay.
5. **Deterministic playbook mapping only:** MVP maps `incident_type` directly via `playbooks/registry.json` without vector search/RAG.

## Current Environment Blockers (Observed `2026-12-10`)

- **Container runtime missing on current workstation:** `docker` / `Docker Desktop` / `podman` is not installed on this Windows host (`wsl.exe` is present). Required before Phase 1 Docker Compose execution and Java Testcontainers runs.
- **JDK 25 vs JDK 21 & missing global `mvn`:** Host has `C:\Program Files\Java\jdk-25` and no global `mvn`. Phase 2 should bundle Maven Wrapper (`./mvnw`) and verify target Java 21 toolchain / Docker multi-stage JDK 21 builds.
- **Python 3.13.7 vs Python 3.12:** Host Python is `3.13.7`; `ai-service` Docker image will pin `python:3.12-slim`, and local virtualenvs should verify wheel compatibility or install Python 3.12.
