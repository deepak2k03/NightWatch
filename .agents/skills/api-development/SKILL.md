---
name: api-development
description: >-
  Use when designing, modifying, or validating REST API contracts, OpenAPI specs,
  JSON Schemas, or Java-Python / Frontend-Backend endpoints in NightWatch.
---

# API Development

## When to Activate
- Introducing or changing any HTTP endpoint (`/api/v1/**` or `/internal/v1/**`), webhook payload, or error format.

## Required Inputs
- `contracts/openapi/` and `contracts/schemas/`
- `docs/API_REFERENCE.md` and `docs/SERVICE_COMMUNICATION.md`

## Procedure
1. Update the authoritative OpenAPI spec / JSON Schema in `contracts/` first.
2. Add realistic sanitized request/response fixtures in `contracts/examples/`.
3. Verify backward compatibility, pagination parameters (`page`, `size <= 100`), auth headers (`Authorization`, `X-Internal-Token`, `X-Webhook-Token`), and `X-Correlation-ID` propagation.
4. Update server implementation (Java Spring Boot controller/DTO or Python FastAPI router/Pydantic model) and frontend TypeScript types/services together.
5. Update `docs/API_REFERENCE.md` and `docs/SERVICE_COMMUNICATION.md`.
6. Add/update contract tests ensuring producer and consumer agree on exact field names, types, and enums.

## Validation Steps
- Validate OpenAPI / JSON Schemas with CI/test validators.
- Run controller `@WebMvcTest` and Python `TestClient` / contract tests.

## References
- `contracts/README.md`
- `docs/API_REFERENCE.md`
- `docs/SERVICE_COMMUNICATION.md`

## Expected Outputs
- Synchronized OpenAPI/JSON schemas, example payloads, documentation, and passing contract tests.
