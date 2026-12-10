# Incident Lifecycle & State Flow Diagram

```mermaid
stateDiagram-v2
    [*] --> NEW: Alertmanager firing webhook persisted

    NEW --> ANALYZING: Worker acquires Cassandra LWT lease
    NEW --> AUTO_CLOSED: Alertmanager resolved before claim

    ANALYZING --> RECOMMENDATION_READY: AI analysis completed
    ANALYZING --> NEW: Stale lease recovered (retries < max)
    ANALYZING --> ESCALATED: Max retries exhausted or AI escalated
    ANALYZING --> AUTO_CLOSED: Alertmanager resolved during analysis

    RECOMMENDATION_READY --> AWAITING_ENGINEER: Notification dispatched (or fallback queued)
    RECOMMENDATION_READY --> AUTO_CLOSED: Alertmanager resolved before notification

    AWAITING_ENGINEER --> ACKNOWLEDGED: Engineer / Admin acknowledges
    AWAITING_ENGINEER --> ESCALATED: Unacknowledged SLA breached
    AWAITING_ENGINEER --> AUTO_CLOSED: Alertmanager resolved prior to ack

    ESCALATED --> ACKNOWLEDGED: Engineer / Admin takes ownership
    ESCALATED --> RESOLVED: Engineer / Admin records resolution

    ACKNOWLEDGED --> RESOLVED: Engineer / Admin submits resolution notes

    RESOLVED --> [*]
    AUTO_CLOSED --> [*]
```
