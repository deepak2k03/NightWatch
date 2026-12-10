# NightWatch — Service Communication & Resilience

## 1. Communication Channels

| Caller | Callee | Protocol & Auth | Purpose |
| :--- | :--- | :--- | :--- |
| Alertmanager | Java Backend | HTTP `POST /api/v1/webhooks/alertmanager` (`X-Webhook-Token`) | Deliver firing & resolved alerts |
| React Frontend | Java Backend | HTTP `/api/v1/**` (`Authorization: Bearer <JWT>`) | Dashboard CRUD, auth, polling |
| Java Backend | Python AI Service | HTTP `POST /internal/v1/analyze` (`X-Internal-Token`) | Request LangGraph incident analysis |
| Python AI Service | Java Backend | HTTP `GET /internal/v1/**` (`X-Internal-Token`) | Read-only incident/resource/history tools |
| Python AI Service | Prometheus | HTTP `GET /api/v1/query_range` (private network) | Read-only metric evidence enrichment |
| Python AI Service | Ollama | HTTP `POST /api/chat` (private network) | Local LLM structured inference |
| Java Backend | Cassandra | Native CQL port `9042` (private network) | Durable persistence & LWTs |
| Java Backend | Telegram / SMTP | HTTPS / STARTTLS (`BOT_TOKEN` / SMTP creds) | Engineer notifications |

## 2. Resilience Policies

### Correlation IDs
- Every inbound request receives or preserves `X-Correlation-ID`.
- Java attaches `X-Correlation-ID` to MDC logs, Cassandra audit events, and outgoing `ai-service` requests.
- Python echoes `X-Correlation-ID` in logs, tool calls back to Java, and response headers.

### Timeouts & Retries
- **Java → Python `POST /internal/v1/analyze`:** Connect timeout `3s`, read timeout `45s` (`AI_SERVICE_TIMEOUT_MS`), max `2` retries with exponential backoff (`2s`, `5s`) only on transient `502`/`503`/socket timeouts. Uses `analysis_id` as an idempotency key.
- **Python → Java `/internal/v1/*` & Prometheus:** Connect timeout `2s`, read timeout `5s`, max `1` retry.
- **Python → Ollama:** Request timeout `40s` (`OLLAMA_REQUEST_TIMEOUT_SECONDS`), bounded retries (`2`) inside LangGraph on malformed JSON before returning `ANALYSIS_ESCALATED`.
- **Fallback Guarantee:** If `ai-service` fails completely, Java transitions the incident appropriately, attaches the deterministic playbook reference from `playbooks/registry.json`, and still dispatches the engineer notification.

See [contracts/openapi/nightwatch-internal-api.yaml](../contracts/openapi/nightwatch-internal-api.yaml).
