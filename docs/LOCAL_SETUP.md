# NightWatch — Local Setup & Running the System

## 1. Software Prerequisites (Full Stack)

| Tool | Required Version | Purpose | Notes |
| :--- | :--- | :--- | :--- |
| **Git** | 2.40+ | Version control | Cross-platform |
| **Docker Engine + Compose v2** | Docker 24+ / Compose v2.20+ | Running Cassandra, Prometheus, Alertmanager, exporters, Grafana, demo targets, backend, AI service, frontend, and Testcontainers | Verified on Docker `29.10.1` / Compose `v5.8.1` |
| **Java JDK / Maven** | Java 21 LTS / Maven 3.9+ | Building/testing `backend/` locally | If global `mvn`/JDK 21 is absent, `scripts/run-tests.ps1` runs tests cleanly inside `maven:3.9.9-eclipse-temurin-21-alpine` |
| **Python** | 3.12 | Running/testing `ai-service/` & integration scripts | Pinned to `python:3.12` in Docker & CI |
| **Node.js & npm** | Node 20+ / npm 10+ | Running/testing `frontend/` locally | Verified with Node `v22.20.0`, npm `11.3.0` |
| **Ollama** | Latest stable | Local LLM inference (`qwen3:4b`, `qwen2.5:3b`, or `llama3.2:1b`) | Can run on host (`host.docker.internal:11434`) or via Compose `--profile ai` |

## 2. Hardware Guidelines

- **Lightweight Development Profile (8 GB RAM, 4 vCPU):**
  - Run host-installed Ollama + `llama3.2:1b` (~1.3 GB RAM).
  - Cap Cassandra heap (`CASSANDRA_HEAP_NEWSIZE=128M`, `CASSANDRA_MAX_HEAP_SIZE=512M`).
  - Run `core` + `monitoring` profiles only (skip `observability` Grafana or `cassandra-cluster`).
- **Standard Full Stack Profile (16 GB+ RAM, 4–8 vCPU):**
  - Run `core` + `monitoring` + `demo` + `observability` profiles with `qwen3:4b` or `qwen2.5:3b`.
- **Disk Space:** Reserve at least **15–20 GB** free disk for Docker images, Cassandra volumes, Prometheus TSDB, and Ollama model weights. *(On Windows with limited `C:\` space, configure Docker Desktop disk storage and `PIP_CACHE_DIR` / `npm_config_cache` on a larger drive such as `E:\`.)*

## 3. Corporate & Restricted Workstations (No Docker Desktop / No Admin)

Do **not** assume Docker Desktop, WSL2 admin privileges, or root access are available on locked-down machines:

1. **Approved Linux Dev VM / Remote Dev Container:** Run NightWatch's Docker Compose stack inside an IT-approved Ubuntu/Debian Linux VM (with rootless Docker or Podman + `podman-compose`).
2. **Rootless Podman on Linux / WSL:** Use rootless `podman compose`.
3. **Host-Native Service Execution:** Run Java (`spring-boot:run`), Python (`uvicorn`), and Vite (`npm run dev`) natively while pointing `CASSANDRA_CONTACT_POINTS` and `PROMETHEUS_BASE_URL` to an approved lab host.
4. **Never bypass organizational security controls.**

## 4. Initial Setup & Starting All Services

1. **Initialize `.env` and Alertmanager webhook token:**
   ```powershell
   # PowerShell (Windows)
   .\scripts\setup-local.ps1
   ```
   ```bash
   # Bash (Linux / macOS)
   ./scripts/setup-local.sh
   ```
   Review `.env` and customize secrets, `OLLAMA_BASE_URL`, `OLLAMA_MODEL`, and optional notification credentials (`NOTIFICATION_PROVIDERS`, Telegram, SMTP).

2. **Start the full local stack:**
   ```powershell
   docker compose --profile core --profile monitoring --profile demo --profile observability up -d --build
   ```
   Verify all `12` containers report `healthy`:
   ```powershell
   docker compose --profile core --profile monitoring --profile demo --profile observability ps
   ```

3. **Access local web consoles:**
   - **NightWatch UI:** `http://127.0.0.1:5173` (or `http://localhost:5173`) — sign in using `NIGHTWATCH_BOOTSTRAP_ADMIN_EMAIL` and `NIGHTWATCH_BOOTSTRAP_ADMIN_PASSWORD` from `.env`.
   - **Java Backend API / Swagger:** `http://127.0.0.1:8080/swagger-ui.html` (OpenAPI docs enabled in dev).
   - **Grafana Metrics:** `http://127.0.0.1:3000`
   - **Prometheus:** `http://127.0.0.1:9090`
   - **Alertmanager:** `http://127.0.0.1:9093`

4. **Safe shutdown (preserves persistent volumes) & full test suite:**
   ```powershell
   .\scripts\stop-development.ps1
   .\scripts\run-tests.ps1
   ```

5. **Configure Real Notifications:** See [Notifications Setup & Testing Guide](NOTIFICATIONS_GUIDE.md).
