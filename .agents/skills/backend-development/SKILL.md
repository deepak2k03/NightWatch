---
name: backend-development
description: >-
  Use when implementing Java 21 Spring Boot features, Alertmanager webhook handling,
  incident state transitions, durable schedulers, notifications, or RBAC in backend/.
---

# Backend Development

## When to Activate
- Adding or changing controllers, services, repositories, state machines, schedulers, or security config in `backend/`.

## Required Inputs
- Feature specification (`docs/REQUIREMENTS.md`, `docs/INCIDENT_LIFECYCLE.md`)
- API contract (`contracts/openapi/`, `docs/API_REFERENCE.md`)
- `.agents/rules/backend-rules.md` and `.agents/rules/security-rules.md`

## Procedure
1. Locate the target feature package under `backend/src/main/java/com/nightwatch/<feature>/`.
2. Update or verify API DTOs and OpenAPI schemas before writing controller endpoints.
3. Implement thin `@RestController` endpoints with `@Valid`, `@PreAuthorize` RBAC annotations, and `X-Correlation-ID` propagation.
4. Implement core logic in `@Service` classes using constructor injection:
   - Enforce `IncidentStateMachine` transition rules.
   - Use Cassandra LWTs for deduplication and concurrent lease claiming.
   - Apply bounded retries + timeouts on `ai-service` and notification calls.
   - Emit structured audit events (`audit/`) for every lifecycle and administrative change.
5. Map exceptions through the global `@RestControllerAdvice` without leaking stack traces or secrets.
6. Write JUnit 5 unit tests, `@WebMvcTest` RBAC tests, and Cassandra Testcontainers integration tests.

## Validation Steps
- Run `./mvnw test` (or `./mvnw verify` when integration tests are targeted) and inspect structured logs.

## References
- `docs/ARCHITECTURE.md`
- `docs/INCIDENT_LIFECYCLE.md`
- `docs/DATABASE_DESIGN.md`

## Expected Outputs
- Modular, tested Java feature code conforming to package-by-feature rules and OpenAPI contracts.
