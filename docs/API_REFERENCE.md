# NightWatch — API Reference

Authoritative machine-readable contracts live in [`contracts/`](../contracts/README.md):

- **Public API OpenAPI 3.1:** [contracts/openapi/nightwatch-public-api.yaml](../contracts/openapi/nightwatch-public-api.yaml)
- **Internal Service OpenAPI 3.1:** [contracts/openapi/nightwatch-internal-api.yaml](../contracts/openapi/nightwatch-internal-api.yaml)
- **JSON Schemas:**
  - [analyze-request.schema.json](../contracts/schemas/analyze-request.schema.json)
  - [analyze-response.schema.json](../contracts/schemas/analyze-response.schema.json)
  - [alertmanager-webhook.schema.json](../contracts/schemas/alertmanager-webhook.schema.json)

## Endpoint Summary

### Public & Webhook Endpoints (Java Backend `:8080`)
| Method | Path | Auth | Roles / Header | Purpose |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Public | Credentials | Obtain JWT access token |
| `GET` | `/api/v1/auth/me` | JWT | Any authenticated | Current user profile |
| `POST` | `/api/v1/webhooks/alertmanager` | Token | `X-Webhook-Token` | Ingest Alertmanager alerts (`202`) |
| `GET` | `/api/v1/incidents` | JWT | `ADMIN`, `ENGINEER`, `VIEWER` | Filtered, paginated incidents |
| `GET` | `/api/v1/incidents/summary` | JWT | `ADMIN`, `ENGINEER`, `VIEWER` | Overview KPI counts |
| `GET` | `/api/v1/incidents/{incidentId}` | JWT | `ADMIN`, `ENGINEER`, `VIEWER` | Incident detail, AI recs, timeline |
| `POST` | `/api/v1/incidents/{incidentId}/acknowledge` | JWT | `ADMIN`, `ENGINEER` | Acknowledge incident |
| `POST` | `/api/v1/incidents/{incidentId}/resolve` | JWT | `ADMIN`, `ENGINEER` | Resolve incident with notes |
| `GET`/`POST` | `/api/v1/resources` | JWT | Read: All / Write: `ADMIN` | Monitored resources & owners |
| `POST`/`DELETE` | `/api/v1/resources/{id}/owners` | JWT | `ADMIN` | Assign or remove resource owners |
| `GET` | `/api/v1/playbooks` & `/{id}` | JWT | `ADMIN`, `ENGINEER`, `VIEWER` | View remediation playbooks |
| `GET`/`POST`/`PATCH` | `/api/v1/users` & `/{id}/status` | JWT | Read: `ADMIN`/`ENGINEER`, Write: `ADMIN` | Team & RBAC management |
| `GET` | `/api/v1/audit-logs` | JWT | `ADMIN` | System & admin audit trail |
| `GET`/`PUT` | `/api/v1/settings/notifications` | JWT | `ADMIN` | Notification provider config |

### Internal Endpoints (Private Network Only)
| Method | Path | Owner | Purpose |
| :--- | :--- | :--- | :--- |
| `POST` | `/internal/v1/analyze` | Python `:8001` | Run LangGraph incident analysis |
| `GET` | `/internal/v1/health` | Python `:8001` | Internal AI + Ollama health |
| `GET` | `/internal/v1/incidents/{id}` | Java `:8080` | Read-only incident context for AI tools |
| `GET` | `/internal/v1/resources/{id}` | Java `:8080` | Read-only resource metadata for AI tools |
| `GET` | `/internal/v1/resources/{id}/incidents` | Java `:8080` | Recent incident history for AI tools |
