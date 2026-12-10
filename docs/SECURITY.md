# NightWatch — Security Architecture

## 1. Threat Model & Trust Boundaries

| Boundary | Threat | Mitigation |
| :--- | :--- | :--- |
| **Alertmanager Webhook** | Spoofed alerts / payload flood | `X-Webhook-Token` validation, request size caps, rate limiting, strict JSON schema validation |
| **Public REST API (`/api/v1/**`)** | Unauthorized access / privilege escalation | JWT auth, Spring Security RBAC (`ADMIN`, `ENGINEER`, `VIEWER`), explicit CORS allowlist, BCrypt/Argon2id hashing |
| **Internal Java ↔ Python (`/internal/v1/**`)** | Internal endpoint exposure or spoofing | Private Docker network (no host port in prod), `X-Internal-Token` constant-time validation |
| **LLM Prompt Pipeline** | Prompt injection via alert labels/logs | Untrusted alert strings placed inside explicit data delimiters; read-only tools only; Pydantic output enforcement |
| **AI Action Scope** | Destructive hallucinated commands | `requires_human_intervention: true` enforced; zero shell/subprocess execution; zero infra mutation tools in MVP |
| **Secrets & Logs** | Credential leakage in git or logs | `.gitignore` excludes `.env`; startup check rejects `change-me-*` in `prod`; token redaction in logs |
| **Cassandra Storage** | Public DB exposure or CQL injection | Private network; prepared statements only; no unauthenticated public CQL port |

## 2. Data Privacy Commitment

Because NightWatch uses local Ollama by default, infrastructure telemetry, alert payloads, and runbooks never leave the local environment unless an organization explicitly swaps `LLMProvider` for an approved enterprise endpoint.
