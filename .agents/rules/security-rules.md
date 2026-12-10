# Security Rules — NightWatch

## Secrets & Credentials
- Never commit `.env` files, API keys, JWT secrets, webhook tokens, Telegram tokens, SMTP passwords, or private keys.
- Validate required secrets at startup in non-dev profiles; reject default placeholder strings (`change-me-*`) when `SPRING_PROFILES_ACTIVE=prod` or `NIGHTWATCH_ENV=prod`.
- Redact tokens, passwords, and `Authorization` / `X-Internal-Token` headers from structured logs and error responses.

## Authentication & Authorization
- Enforce RBAC (`ADMIN`, `ENGINEER`, `VIEWER`) on every Java backend endpoint via Spring Security method/route authorization.
- Hash local passwords using BCrypt (cost >= 12) or Argon2id.
- Require authentication on:
  - Alertmanager webhook (`X-Webhook-Token` or Bearer token).
  - Internal Java ↔ Python APIs (`X-Internal-Token` constant-time comparison).
  - Public REST APIs (`/api/v1/**` except `/api/v1/auth/login` and `/actuator/health`).

## Input Validation, Prompt Injection & Network Hardening
- Validate request sizes, pagination bounds (`size <= 100`), and DTO schemas on both Java and Python boundaries.
- Configure strict CORS allowlists (`NIGHTWATCH_CORS_ALLOWED_ORIGINS`); never use `*` with credentials.
- Treat alert annotations, labels, and resource names as untrusted strings: sanitize/escape in UI and isolate inside data blocks in LLM prompts.
- Enforce rate limiting on auth and webhook endpoints.
- Never allow AI output to trigger OS commands, file writes outside artifacts, or infra changes.
