# NightWatch — Authentication & Authorization

## 1. Roles & Permissions Matrix

| Capability | `ADMIN` | `ENGINEER` | `VIEWER` |
| :--- | :---: | :---: | :---: |
| View incidents, summary, details, timeline, playbooks, resources | Yes | Yes | Yes |
| Acknowledge / Resolve incidents | Yes | Yes | No (`403`) |
| List team users (`GET /api/v1/users`) | Yes | Yes | No (`403`) |
| Create / enable / disable users (`POST /api/v1/users`, `PATCH .../status`) | Yes | No (`403`) | No (`403`) |
| Create/update resources & assign owners (`POST /api/v1/resources/**`) | Yes | No (`403`) | No (`403`) |
| View global audit logs (`GET /api/v1/audit-logs`) | Yes | No (`403`) | No (`403`) |
| View / update notification settings (`GET`/`PUT /api/v1/settings/notifications`) | Yes | No (`403`) | No (`403`) |

## 2. Authentication Mechanisms

1. **Dashboard Users (`JWT`):**
   - `POST /api/v1/auth/login` verifies BCrypt-hashed passwords (cost factor `12`) against `users_by_email` / `users_by_id`, verifies `active == true`, and returns a signed HS256 JWT (`Authorization: Bearer <token>`).
   - `BootstrapAdminRunner` creates the initial admin account on startup using `NIGHTWATCH_BOOTSTRAP_ADMIN_EMAIL` / `NIGHTWATCH_BOOTSTRAP_ADMIN_PASSWORD` only if it does not yet exist; production startup rejects `change-me-*` placeholder values.
2. **Alertmanager Webhook (`/api/v1/webhooks/alertmanager`):**
   - Authenticated via constant-time comparison against `NIGHTWATCH_WEBHOOK_SECRET` in `Authorization: Bearer` or `X-Webhook-Token`.
3. **Internal Java ↔ Python API (`/internal/v1/**`):**
   - Authenticated via constant-time comparison against `NIGHTWATCH_INTERNAL_API_TOKEN` in `X-Internal-Token` on the private `nightwatch-internal` network.

## 3. Future Enterprise SSO Seam

Spring Security isolates token parsing inside `JwtAuthenticationFilter` (`SecurityConfig`), allowing future OIDC / OAuth2 Resource Server JWT validation (e.g., Keycloak, Okta, Google Workspace) without altering service-layer `@PreAuthorize` rules.
