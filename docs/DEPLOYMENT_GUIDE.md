# NightWatch — Deployment & Hardening Guide

## 1. Local Full-Stack Startup

For full local development and verification across all NightWatch components:

```powershell
# PowerShell (Windows)
.\scripts\setup-local.ps1
docker compose --profile core --profile monitoring --profile demo --profile observability up -d --build
```

```bash
# Bash (Linux / macOS)
./scripts/setup-local.sh
docker compose --profile core --profile monitoring --profile demo --profile observability up -d --build
```

Verify all 12 containers are `healthy` (`docker compose ps`), then access:
- **NightWatch Console:** `http://127.0.0.1:5173`
- **Grafana Metrics:** `http://127.0.0.1:3000`
- **Prometheus:** `http://127.0.0.1:9090`
- **Alertmanager:** `http://127.0.0.1:9093`

## 2. Non-Dev / Production Hardening Checklist

1. **Secrets & Environment (`NIGHTWATCH_ENV=prod`, `SPRING_PROFILES_ACTIVE=prod`):**
   - [`NightWatchProperties.java`](../backend/src/main/java/com/nightwatch/config/NightWatchProperties.java) refuses startup if `jwt-secret`, `webhook-secret`, `internal-api-token`, or `bootstrap.admin-password` still start with `change-me` or are blank, or if `jwt-secret` is under 32 characters.
   - Replace `infrastructure/alertmanager/webhook-token` via `scripts/setup-local.*` using strong random secrets before starting Alertmanager.
2. **Network Isolation:**
   - `cassandra` (`9042`) and `ai-service` (`8001`) bind only to `nightwatch-internal`. Never publish them publicly.
   - Place TLS termination (e.g., corporate reverse proxy / ingress) in front of `nightwatch-frontend` (`5173`) and `nightwatch-java-backend` (`8080`).
3. **Cassandra Replication (`RF >= 3`):**
   - For multi-node replication demonstrations, include `--profile cassandra-cluster` and set `CASSANDRA_REPLICATION_FACTOR=3` with `LOCAL_QUORUM`. Do **not** claim single-node dev (`RF=1`) provides high availability.
4. **Notification Channels:**
   - Set `NOTIFICATION_PROVIDERS=smtp,telegram` and supply real `SMTP_*` / `TELEGRAM_*` credentials in `.env` (never commit `.env`).
5. **Graceful Shutdown & Volume Persistence:**
   - Stop containers safely without wiping data via `.\scripts\stop-development.ps1` (or `docker compose stop`). Persistent volumes (`cassandra-data`, `prometheus-data`, `grafana-data`, `alertmanager-data`, `ollama-models`) are preserved across normal restarts.
