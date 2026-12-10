# NightWatch — Incident Lifecycle & State Machine

## 1. Canonical States

| State | Meaning | Terminal? |
| :--- | :--- | :--- |
| `NEW` | Persisted from Alertmanager firing webhook; queued for background processing. | No |
| `ANALYZING` | Claimed via Cassandra LWT lease by a backend worker; `ai-service` invocation in progress. | No |
| `RECOMMENDATION_READY` | AI analysis succeeded and structured recommendations are persisted. | No |
| `AWAITING_ENGINEER` | Notification dispatched (or queued with fallback playbook if AI failed); waiting on human action. | No |
| `ACKNOWLEDGED` | Assigned/authorized engineer acknowledged ownership of the incident. | No |
| `RESOLVED` | Engineer recorded resolution or Alertmanager confirmed recovery after acknowledgment. | Yes |
| `ESCALATED` | Processing exceeded max retries, lease recovery failed repeatedly, or AI escalated with `ANALYSIS_ESCALATED`. | No (requires human resolution) |
| `AUTO_CLOSED` | Alertmanager delivered a `resolved` event before engineer acknowledgment and recovery criteria were verified. | Yes |

## 2. Allowed Transitions

```text
NEW                   ──► ANALYZING              (Worker acquires LWT lease)
NEW                   ──► AUTO_CLOSED            (Alertmanager resolved before claim)
ANALYZING             ──► RECOMMENDATION_READY   (AI returned ANALYSIS_COMPLETED / INSUFFICIENT_DATA)
ANALYZING             ──► ESCALATED              (Max AI retries exhausted or ANALYSIS_ESCALATED)
ANALYZING             ──► NEW                    (Stale lease recovered by sweeper; retry_count < max)
ANALYZING             ──► AUTO_CLOSED            (Alertmanager resolved during analysis)
RECOMMENDATION_READY  ──► AWAITING_ENGINEER      (Notification dispatch attempted / persisted)
RECOMMENDATION_READY  ──► AUTO_CLOSED            (Alertmanager resolved prior to notification/ack)
AWAITING_ENGINEER     ──► ACKNOWLEDGED           (Engineer/Admin clicks Acknowledge)
AWAITING_ENGINEER     ──► ESCALATED              (Unacknowledged SLA breach / notification exhausted)
AWAITING_ENGINEER     ──► AUTO_CLOSED            (Alertmanager resolved while awaiting engineer)
ACKNOWLEDGED          ──► RESOLVED               (Engineer/Admin submits resolution summary)
ESCALATED             ──► ACKNOWLEDGED           (Engineer/Admin takes ownership)
ESCALATED             ──► RESOLVED               (Engineer/Admin resolves directly)
```

Any transition outside this table **must** be rejected with `409 Conflict` (for API calls) or logged as a concurrency conflict (for LWT updates).

## 3. Deduplication & Out-of-Order Edge Cases

1. **Duplicate firing webhook:** Alertmanager re-sends an identical `fingerprint` while an open incident (`status NOT IN {RESOLVED, AUTO_CLOSED}`) exists for that fingerprint → update `last_seen_at` and record `DUPLICATE_ALERT_SUPPRESSED` audit event; do **not** create a second incident.
2. **New occurrence after closure:** Same `fingerprint` fires after prior incident is `RESOLVED` or `AUTO_CLOSED` → create a **new** `incident_id` with a fresh `active_incident_by_fingerprint` pointer.
3. **Out-of-order `resolved` event:** If `resolved` arrives while `NEW` or `ANALYZING`, record `recovered_at`, transition to `AUTO_CLOSED` (conditional LWT), and discard/archive any late AI recommendation without reopening. If `resolved` arrives for an unknown/already-closed fingerprint, log an audit entry and return `202` idempotently.
4. **Worker crash during `ANALYZING`:** Leases expire after `lease_duration` (e.g., 90s). A stale-lease sweeper resets `ANALYZING` → `NEW` (incrementing `retry_count`) up to `max_retries` (default 3), after which it transitions to `ESCALATED` and notifies the engineer with fallback playbook guidance.

See [diagrams/incident-flow.md](diagrams/incident-flow.md) for the state diagram.
