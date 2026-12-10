# Testing Rules — NightWatch

## Test Pyramid & Real Integrations
- **Java (`backend/`):** JUnit 5 + Mockito for unit/state-machine tests; `@WebMvcTest` for controllers & RBAC; Testcontainers (`cassandra:5.0`) for repository, LWT, concurrent lease claiming, and migration tests.
- **Python (`ai-service/`):** Pytest + HTTPX `MockTransport`/mocked LLM for deterministic workflow, schema validation, retry limit, and prompt-injection tests; separate `@pytest.mark.ollama_integration` opt-in tests against live Ollama.
- **Frontend (`frontend/`):** Vitest + React Testing Library for component, auth flow, loading/error state, and Incident Details tests; mocked API handlers (MSW) for unit/component specs.
- **System (`tests/`):** Contract validation against `contracts/`, end-to-end alert → Cassandra → AI → notification → recovery verification.

## Mandatory Failure Scenarios
Every release candidate must cover automated tests for:
1. Duplicate alert delivery & multiple alerts in one Alertmanager webhook payload.
2. Out-of-order `resolved` events and infrastructure recovery during `ANALYZING`.
3. Concurrent workers attempting LWT lease claim on the same incident.
4. `ai-service` or Ollama unavailable (verify fallback engineer notification).
5. Malformed/invalid AI response & missing playbook handling.
6. Notification provider failure + retry without duplicate spam.
7. Unauthorized API/webhook/internal access (`401`/`403`).

## Reporting Integrity
- Never mark a test or feature complete unless the test suite actually ran and passed after the latest edit. Report exact commands, scopes, skips, and failures.
