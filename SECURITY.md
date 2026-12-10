# Security Policy

## Scope & Architecture Security Model

NightWatch processes infrastructure telemetry, alert payloads, and operational runbooks. By design:

- **Default private network:** Apache Cassandra (`9042`) and the Python AI Service (`8001`) are bound to internal Docker networks and must not be exposed publicly by default.
- **Service-to-service authentication:** Java ↔ Python internal endpoints require shared service authentication headers and correlation IDs.
- **Webhook authentication:** Alertmanager webhook requests (`POST /api/v1/webhooks/alertmanager`) require authentication and payload validation.
- **Untrusted alert data:** Alert labels, annotations, and metric metadata are treated as untrusted input to mitigate prompt injection and XSS.
- **Recommendation-only MVP:** The AI agent has strictly read-only tools and cannot execute shell commands or mutate infrastructure.

## Handling Secrets

- Never commit `.env`, credentials, Telegram bot tokens, SMTP passwords, JWT signing keys, or internal service secrets.
- Use `.env.example` as the sanitized template.
- Rotate any credential accidentally exposed in logs or commits immediately.

## Reporting Vulnerabilities

If you discover a security vulnerability in NightWatch:

1. Do **not** open a public issue with exploit details.
2. Document the affected component, reproduction steps, and impact privately for the repository maintainers.
3. Include mitigation suggestions if known.

See [docs/SECURITY.md](docs/SECURITY.md) for the detailed security architecture and threat controls.
