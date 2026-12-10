# NightWatch — Environment Variables

Canonical template: [`.env.example`](../.env.example). Never commit `.env` files containing real credentials.

| Variable | Component | Default (`.env.example`) | Required? | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `NIGHTWATCH_ENV` | Global | `dev` | Yes | Runtime environment (`dev`, `test`, `prod`) |
| `NIGHTWATCH_PROFILE` | Global | `core` | No | Active Compose profile hint |
| `VITE_API_BASE_URL` | Frontend | `http://localhost:8080/api/v1` (Docker builds `/api/v1`) | Yes | Backend REST base URL |
| `VITE_POLL_INTERVAL_MS` | Frontend | `5000` | No | TanStack Query polling interval |
| `VITE_GRAFANA_URL` | Frontend | `http://localhost:3000` | No | External Grafana dashboards link |
| `FRONTEND_PORT` | Frontend | `5173` | No | Host bind port for `nightwatch-frontend` container |
| `SERVER_PORT` | Backend | `8080` | Yes | Spring Boot HTTP port |
| `SPRING_PROFILES_ACTIVE` | Backend | `dev` | Yes | Spring profile (`dev`, `test`, `prod`) |
| `NIGHTWATCH_CORS_ALLOWED_ORIGINS` | Backend | `http://localhost:5173` | Yes | Explicit CORS allowlist |
| `NIGHTWATCH_JWT_SECRET` | Backend | `change-me-...` | Yes | HMAC signing secret (>= 32 chars; rejected if default in `prod`) |
| `NIGHTWATCH_JWT_EXPIRATION_SECONDS` | Backend | `3600` | Yes | JWT TTL |
| `NIGHTWATCH_WEBHOOK_SECRET` | Backend | `change-me-...` | Yes | Alertmanager `X-Webhook-Token` secret |
| `NIGHTWATCH_INTERNAL_API_TOKEN` | Backend + AI | `change-me-...` | Yes | Shared `X-Internal-Token` between Java & Python |
| `NIGHTWATCH_BOOTSTRAP_ADMIN_EMAIL` | Backend | `admin@nightwatch.local` | Dev/Init | Initial admin email (seed/init only) |
| `NIGHTWATCH_BOOTSTRAP_ADMIN_PASSWORD` | Backend | `change-me-...` | Dev/Init | Initial admin password (change before use) |
| `CASSANDRA_CONTACT_POINTS` | Backend | `cassandra` | Yes | Cassandra host(s) |
| `CASSANDRA_PORT` | Backend | `9042` | Yes | Cassandra CQL port |
| `CASSANDRA_LOCAL_DATACENTER` | Backend | `datacenter1` | Yes | Cassandra DC name |
| `CASSANDRA_KEYSPACE` | Backend | `nightwatch` | Yes | Application keyspace |
| `CASSANDRA_REPLICATION_FACTOR` | Database | `1` | Yes | `1` for local dev, `3` for cluster profile |
| `CASSANDRA_CONSISTENCY_LEVEL` | Backend | `LOCAL_QUORUM` | Yes | Default query consistency |
| `CASSANDRA_HEAP_NEWSIZE` / `MAX_HEAP_SIZE` | Database | `128M` / `512M` | No | Tunable JVM heap for RAM-constrained laptops |
| `AI_SERVICE_PORT` | AI Service | `8001` | Yes | FastAPI internal listen port |
| `AI_SERVICE_BASE_URL` | Backend | `http://ai-service:8001` | Yes | Internal URL called by Java |
| `AI_SERVICE_TIMEOUT_MS` | Backend | `45000` | Yes | Java → Python HTTP read timeout |
| `AI_SERVICE_MAX_RETRIES` | Backend | `2` | Yes | Bounded retries on transient failures |
| `JAVA_INTERNAL_BASE_URL` | AI Service | `http://java-backend:8080/internal/v1` | Yes | Java read-only context endpoint |
| `PLAYBOOKS_DIR` | AI Service | `/app/playbooks` | Yes | Playbook directory path |
| `LLM_PROVIDER` | AI Service | `ollama` | Yes | LLM backend abstraction key |
| `OLLAMA_BASE_URL` | AI Service | `http://ollama:11434` | Yes | Ollama endpoint |
| `OLLAMA_MODEL` | AI Service | `qwen2.5:3b` | Yes | Primary local LLM with structured output |
| `OLLAMA_LIGHTWEIGHT_MODEL` | AI Service | `llama3.2:1b` | No | Low-RAM fallback model |
| `PROMETHEUS_BASE_URL` | Backend + AI | `http://prometheus:9090` | Yes | Prometheus HTTP query API |
| `ALERT_CPU_THRESHOLD_PERCENT` | Monitoring | `85` | No | Configurable CPU alert threshold |
| `ALERT_DISK_THRESHOLD_PERCENT` | Monitoring | `85` | No | Configurable disk alert threshold |
| `NOTIFICATION_PROVIDERS` | Backend | `log` | Yes | Comma-separated active providers (`log`, `telegram`, `smtp`) |
| `TELEGRAM_BOT_TOKEN` / `TELEGRAM_DEFAULT_CHAT_ID` | Backend | Empty | When `telegram` enabled | Telegram Bot credentials |
| `SMTP_HOST` / `PORT` / `USERNAME` / `PASSWORD` | Backend | Empty | When `smtp` enabled | SMTP email credentials |
