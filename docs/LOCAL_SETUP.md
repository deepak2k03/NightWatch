# NightWatch — Local Setup & Prerequisites

## 1. Software Prerequisites (Full Stack)

| Tool | Required Version | Purpose | Observed on Current Workstation (`2026-12-10`) |
| :--- | :--- | :--- | :--- |
| **Git** | 2.40+ | Version control | Installed (`2.47.0.windows.1`) |
| **Docker Engine + Compose v2** | Docker 24+ / Compose v2.20+ | Running Cassandra, Prometheus, Alertmanager, exporters, Grafana, demo targets, and Testcontainers | **Not installed** (`docker` not found; `wsl.exe` present) |
| **Java JDK** | Java 21 LTS | Building/running `backend/` locally | JDK 25 installed (`C:\Program Files\Java\jdk-25`); install Temurin JDK 21 or use containerized Maven build |
| **Maven** | 3.9+ (or `./mvnw`) | Java build & tests | Not installed globally (Phase 2 will commit Maven Wrapper `mvnw`/`mvnw.cmd`) |
| **Python** | 3.12 | Running/testing `ai-service/` locally | Python `3.13.7` installed; use Python 3.12 or `python:3.12-slim` container |
| **Node.js & npm** | Node 20+ / npm 10+ | Running/building `frontend/` | Installed (`Node v22.20.0`, `npm 11.3.0`) |
| **Ollama** | Latest stable | Local LLM inference (`qwen2.5:3b` or `llama3.2:1b`) | Installed (`C:\Users\sman5\AppData\Local\Programs\Ollama\ollama.exe`) |

## 2. Hardware Guidelines

- **Lightweight Development Profile (8 GB RAM, 4 vCPU):**
  - Run host-installed Ollama + `llama3.2:1b` (~1.3 GB RAM).
  - Cap Cassandra heap (`CASSANDRA_HEAP_NEWSIZE=128M`, `CASSANDRA_MAX_HEAP_SIZE=512M`).
  - Run only `core` + `monitoring` profiles (skip `observability` Grafana or `cassandra-cluster`).
- **Standard Full Stack Profile (16 GB+ RAM, 4–8 vCPU):**
  - Run `core` + `monitoring` + `ai` + `demo` + `observability` with `qwen2.5:3b`.
- **Disk Space:** Reserve at least **15–20 GB** free disk for Docker images, Cassandra volumes, Prometheus TSDB, and Ollama weights.

## 3. Corporate & Restricted Windows Alternatives (No Docker Desktop / No Admin)

Do **not** assume Docker Desktop, WSL2 admin privileges, or root access are available on locked-down workstations:

1. **Approved Linux Dev VM / Remote Dev Container:** Run NightWatch's Docker Compose stack inside an IT-approved Ubuntu/Debian Linux VM (with rootless Docker or Podman + `podman-compose`) while editing code locally over SSH.
2. **Rootless Podman on Linux / WSL:** Use rootless `podman compose` where Docker Desktop licensing or admin elevation is restricted.
3. **Host-Native Service Execution:** Run Java (`./mvnw spring-boot:run`), Python (`uvicorn`), and Vite (`npm run dev`) natively on the workstation while pointing `CASSANDRA_CONTACT_POINTS` and `PROMETHEUS_BASE_URL` to an approved Linux lab host.
4. **Never bypass organizational security controls** (proxies, firewall rules, or endpoint policies).

## 4. Initial Repository Setup

```powershell
# 1. Clone or enter workspace
cd e:\NightWatch

# 2. Create local .env from template (replace all change-me-* placeholders)
Copy-Item .env.example .env
```

Container startup scripts (`scripts/`) and `docker-compose.yml` will be added in **Phase 1**.
