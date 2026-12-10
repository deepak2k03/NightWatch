---
name: security-review
description: >-
  Use when auditing NightWatch code, Dockerfiles, Compose configs, prompts, webhooks,
  or RBAC changes for vulnerabilities, secret leaks, or privilege escalation.
---

# Security Review

## When to Activate
- Before completing a phase, modifying authentication/RBAC, adding webhooks/internal APIs, changing LLM prompts/tools, or editing Docker Compose networking.

## Required Inputs
- `docs/SECURITY.md` and `SECURITY.md`
- `.agents/rules/security-rules.md`

## Procedure
1. **Secrets check:** Scan diff and repo for hardcoded passwords, tokens, keys, or committed `.env` files. Confirm prod startup rejects `change-me-*` defaults.
2. **Network & exposure check:** Confirm Cassandra (`9042`) and `ai-service` (`8001`) are not exposed publicly by default.
3. **Auth & RBAC check:** Verify every endpoint enforces appropriate roles (`ADMIN`, `ENGINEER`, `VIEWER`) or shared tokens (`X-Webhook-Token`, `X-Internal-Token`).
4. **Input & injection check:** Verify `@Valid`/Pydantic validation, pagination limits, SQL/CQL injection safety (prepared statements only), XSS escaping, and prompt-injection delimiters around untrusted alert text.
5. **AI boundary check:** Confirm no tool executes shell commands, accesses unauthorized hosts, or mutates infrastructure.
6. **Logging check:** Confirm secrets/tokens are masked in logs and Actuator health details are restricted.

## Validation Steps
- Run unauthorized access tests (`401`/`403`) and prompt-injection tests.
- Document any findings in `docs/KNOWN_ISSUES.md` or fix before advancing phase gates.

## References
- `docs/SECURITY.md`
- `.agents/rules/security-rules.md`

## Expected Outputs
- Security review checklist outcome with concrete remediation items or verified pass status.
