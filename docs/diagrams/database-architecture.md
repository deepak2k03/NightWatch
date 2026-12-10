# Database Architecture (Cassandra Query Tables)

```mermaid
erDiagram
    INCIDENTS_BY_ID {
        text incident_id PK
        text fingerprint
        text incident_type
        text resource_id
        text severity
        text status
        text assigned_engineer_id
        timestamp detected_at
        timestamp updated_at
        bigint version
    }

    ACTIVE_INCIDENTS_BY_FINGERPRINT {
        text fingerprint PK
        text incident_id
        timestamp created_at
    }

    INCIDENTS_BY_STATUS_BUCKET {
        text status PK
        text bucket_date PK
        timestamp detected_at CK
        text incident_id CK
        text severity
        text resource_id
    }

    INCIDENTS_BY_RESOURCE {
        text resource_id PK
        text bucket_month PK
        timestamp detected_at CK
        text incident_id CK
        text status
        text severity
    }

    INCIDENTS_BY_ENGINEER {
        text assigned_engineer_id PK
        text bucket_month PK
        timestamp detected_at CK
        text incident_id CK
        text status
    }

    INCIDENT_QUEUE_BY_BUCKET {
        text shard_bucket PK
        timestamp next_attempt_at CK
        text incident_id CK
        text lease_owner
        timestamp lease_expires_at
        int retry_count
    }

    INCIDENT_EVENTS_BY_ID {
        text incident_id PK
        timestamp event_time CK
        uuid event_id CK
        text event_type
        text actor
        text correlation_id
    }

    RECOMMENDATIONS_BY_INCIDENT {
        text incident_id PK
        timestamp created_at CK
        text analysis_id CK
        text status
        text playbook_id
        text playbook_version
        text summary
    }

    NOTIFICATIONS_BY_INCIDENT {
        text incident_id PK
        timestamp created_at CK
        uuid notification_id CK
        text channel
        text delivery_status
    }

    RESOURCES_BY_ID {
        text resource_id PK
        text name
        text resource_type
        text environment
    }

    RESOURCE_OWNERS {
        text resource_id PK
        text user_id CK
        text ownership_role
    }

    USERS_BY_ID {
        text user_id PK
        text email
        text role
        boolean active
    }

    INCIDENTS_BY_ID ||--o{ INCIDENT_EVENTS_BY_ID : "audit trail"
    INCIDENTS_BY_ID ||--o{ RECOMMENDATIONS_BY_INCIDENT : "AI analyses"
    INCIDENTS_BY_ID ||--o{ NOTIFICATIONS_BY_INCIDENT : "deliveries"
    RESOURCES_BY_ID ||--o{ RESOURCE_OWNERS : "assigned owners"
    USERS_BY_ID ||--o{ RESOURCE_OWNERS : "owns"
```
