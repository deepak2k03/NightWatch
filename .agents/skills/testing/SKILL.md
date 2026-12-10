---
name: testing
description: >-
  Use when writing, running, or auditing unit, integration, contract, UI, or
  end-to-end failure-scenario tests across NightWatch services.
---

# Testing

## When to Activate
- Implementing any feature or bug fix, verifying phase gates, or testing failure scenarios.

## Required Inputs
- `docs/TESTING_STRATEGY.md`
- `.agents/rules/testing-rules.md`

## Procedure
1. Identify affected test layers:
   - **Java:** unit (`*Test`), MVC/RBAC (`*ControllerTest`), Cassandra Testcontainers (`*IT`).
   - **Python:** Pytest deterministic unit/graph/guardrail tests (`pytest -m "not ollama_integration"`), plus optional live Ollama tests (`pytest -m ollama_integration`).
   - **Frontend:** Vitest + Testing Library component/hook/page tests.
   - **Cross-service:** Contract and E2E tests in `tests/`.
2. For failure scenarios (duplicate alerts, out-of-order recovery, LWT race, Ollama down, invalid AI JSON, notification failure), write explicit assertions proving graceful degradation and audit trail integrity.
3. Run the exact test commands for each touched component after the final edit.
4. Record exact pass/fail/skip counts in your output and in `docs/IMPLEMENTATION_STATUS.md`. Never summarize unrun tests as passing.

## Validation Steps
- Confirm zero unexpected failures or silently skipped assertions.

## References
- `docs/TESTING_STRATEGY.md`
- `.agents/rules/testing-rules.md`

## Expected Outputs
- Reproducible test suites with documented, observed execution results.
