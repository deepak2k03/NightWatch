# Sequence Diagrams — Alert-to-Notification & Recovery

```mermaid
sequenceDiagram
    autonumber
    participant Prom as Prometheus
    participant AM as Alertmanager
    participant BE as Java Backend
    participant DB as Cassandra
    participant AI as Python AI Service
    participant Oll as Ollama LLM
    participant Notif as Telegram / Email

    Prom->>AM: Firing alert (HighCpuUtilization)
    AM->>BE: POST /api/v1/webhooks/alertmanager (X-Webhook-Token)
    BE->>DB: INSERT active_incidents_by_fingerprint IF NOT EXISTS (LWT)
    alt New Incident
        BE->>DB: Write incidents_by_id (NEW), projections, queue, audit event
        BE-->>AM: 202 Accepted (non-blocking)
    else Duplicate Alert
        BE->>DB: Update last_seen_at + DUPLICATE_ALERT_SUPPRESSED event
        BE-->>AM: 202 Accepted
    end

    Note over BE,DB: Background Scheduler polls incident_queue_by_bucket
    BE->>DB: Claim lease via LWT (NEW -> ANALYZING)
    BE->>AI: POST /internal/v1/analyze (X-Internal-Token, X-Correlation-ID)
    AI->>BE: GET /internal/v1/incidents/{id} & resources/{id}
    AI->>Prom: GET /api/v1/query_range (read-only metrics)
    AI->>Oll: Structured recommendation request (playbook grounded)
    alt AI Analysis Succeeded
        Oll-->>AI: Valid JSON recommendations
        AI-->>BE: 200 ANALYSIS_COMPLETED
        BE->>DB: Persist recommendation + transition ANALYZING -> RECOMMENDATION_READY
    else AI / Ollama Unavailable
        AI-->>BE: 503 or ANALYSIS_ESCALATED
        BE->>DB: Record failure event + attach deterministic playbook fallback
    end

    BE->>Notif: Dispatch engineer notification (incident + recommendations/playbook)
    BE->>DB: Persist notification delivery status + transition -> AWAITING_ENGINEER

    Note over Prom,BE: Later, infrastructure recovers
    Prom->>AM: Alert resolved
    AM->>BE: POST /api/v1/webhooks/alertmanager (status=resolved)
    BE->>DB: Conditional LWT transition -> AUTO_CLOSED + delete active fingerprint
```
