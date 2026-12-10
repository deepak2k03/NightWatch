---
name: debugging
description: >-
  Use when diagnosing failures across Alertmanager webhooks, Java incident processing,
  Cassandra LWTs, Python LangGraph/Ollama calls, or notification delivery.
---

# Debugging

## When to Activate
- Investigating failing tests, dropped/duplicate alerts, stuck `ANALYZING` incidents, Cassandra query errors, or AI service timeouts.

## Required Inputs
- Incident ID or `X-Correlation-ID`
- Relevant service logs / stack trace
- `docs/TROUBLESHOOTING.md` (once populated) and `docs/INCIDENT_LIFECYCLE.md`

## Procedure
1. **Trace by Correlation ID:** Search Java logs (`backend`), Python logs (`ai-service`), and Cassandra `incident_events_by_id` using `correlation_id` or `incident_id`.
2. **Isolate the boundary:**
   - Prometheus/Alertmanager → verify `amtool` / Alertmanager UI / webhook HTTP status and `X-Webhook-Token`.
   - Java → Cassandra → check `incident_queue_by_bucket` lease state (`lease_owner`, `lease_expires_at`, `retry_count`), LWT conditions, and schema migration version.
   - Java → Python → test `GET /internal/v1/health`, verify `X-Internal-Token`, and inspect request/response JSON against `contracts/schemas/`.
   - Python → Ollama → verify `OLLAMA_BASE_URL`, model availability (`ollama list`), and prompt output validation logs.
3. **Reproduce with a minimal test:** Write a failing unit or integration test reproducing the bug before applying a fix.
4. **Fix and verify:** Apply minimal, boundary-respecting fix, re-run affected tests, and update `docs/KNOWN_ISSUES.md` if an operational caveat remains.

## Validation Steps
- Confirm the new regression test passes and no stale leased incidents remain.

## References
- `docs/INCIDENT_LIFECYCLE.md`
- `docs/SERVICE_COMMUNICATION.md`

## Expected Outputs
- Root cause identified, regression test added, fix verified, and troubleshooting notes updated if applicable.
