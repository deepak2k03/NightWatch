---
name: run-integration-tests
description: >-
  End-to-end NightWatch workflow for validating prerequisites and running Cassandra,
  Java, Python, Frontend, and cross-service integration tests safely.
---

# Workflow: Run Integration Tests

## When to Activate
- Verifying phase gates or running cross-service integration and failure-scenario suites (also usable via `/run-integration-tests`).

## Steps
1. Load the `testing` skill and check host prerequisites (`docker`, `java`, `python`, `node`, `ollama` if live AI tests are requested).
2. Confirm whether live Ollama or fault-injection tests are authorized; default to deterministic mocked-LLM integration suites unless live execution is requested.
3. Execute component and integration test commands (`./mvnw verify`, `pytest`, `npm test`, contract/playbook validators) and capture exact counts and failures.
4. Update `docs/IMPLEMENTATION_STATUS.md` with observed test results and any blockers.
