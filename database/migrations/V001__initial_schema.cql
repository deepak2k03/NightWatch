-- =============================================================================
-- NightWatch V001: Initial Apache Cassandra 5.x Keyspace & Query Tables
-- Idempotent migration script matching docs/DATABASE_DESIGN.md
-- =============================================================================

CREATE KEYSPACE IF NOT EXISTS nightwatch
WITH replication = {
    'class': 'SimpleStrategy',
    'replication_factor': 1
}
AND durable_writes = true;

USE nightwatch;

-- 1. Migration Tracking
CREATE TABLE IF NOT EXISTS schema_migrations (
    version text PRIMARY KEY,
    description text,
    applied_at timestamp
);

-- 2. Authoritative Incident Record
CREATE TABLE IF NOT EXISTS incidents_by_id (
    incident_id text PRIMARY KEY,
    fingerprint text,
    incident_type text,
    resource_id text,
    severity text,
    status text,
    title text,
    summary text,
    observed_value double,
    threshold double,
    unit text,
    playbook_id text,
    assigned_engineer_id text,
    labels map<text, text>,
    annotations map<text, text>,
    correlation_id text,
    detected_at timestamp,
    last_seen_at timestamp,
    acknowledged_at timestamp,
    resolved_at timestamp,
    recovered_at timestamp,
    resolution_summary text,
    updated_at timestamp,
    version bigint
);

-- 3. Active Deduplication Pointer (LWT IF NOT EXISTS)
CREATE TABLE IF NOT EXISTS active_incidents_by_fingerprint (
    fingerprint text PRIMARY KEY,
    incident_id text,
    resource_id text,
    incident_type text,
    created_at timestamp
);

-- 4. Incidents by Resource (Monthly Bucket)
CREATE TABLE IF NOT EXISTS incidents_by_resource (
    resource_id text,
    bucket_month text,
    detected_at timestamp,
    incident_id text,
    incident_type text,
    severity text,
    status text,
    title text,
    PRIMARY KEY ((resource_id, bucket_month), detected_at, incident_id)
) WITH CLUSTERING ORDER BY (detected_at DESC, incident_id ASC);

-- 5. Incidents by Status & Day Bucket
CREATE TABLE IF NOT EXISTS incidents_by_status_bucket (
    status text,
    bucket_date text,
    detected_at timestamp,
    incident_id text,
    resource_id text,
    incident_type text,
    severity text,
    assigned_engineer_id text,
    title text,
    PRIMARY KEY ((status, bucket_date), detected_at, incident_id)
) WITH CLUSTERING ORDER BY (detected_at DESC, incident_id ASC);

-- 6. Incidents Assigned to Engineer (Monthly Bucket)
CREATE TABLE IF NOT EXISTS incidents_by_engineer (
    assigned_engineer_id text,
    bucket_month text,
    detected_at timestamp,
    incident_id text,
    resource_id text,
    incident_type text,
    severity text,
    status text,
    title text,
    PRIMARY KEY ((assigned_engineer_id, bucket_month), detected_at, incident_id)
) WITH CLUSTERING ORDER BY (detected_at DESC, incident_id ASC);

-- 7. Durable Processing Queue & LWT Lease Table
CREATE TABLE IF NOT EXISTS incident_queue_by_bucket (
    shard_bucket text,
    next_attempt_at timestamp,
    incident_id text,
    state text,
    lease_owner text,
    lease_expires_at timestamp,
    retry_count int,
    last_error text,
    created_at timestamp,
    PRIMARY KEY (shard_bucket, next_attempt_at, incident_id)
) WITH CLUSTERING ORDER BY (next_attempt_at ASC, incident_id ASC);

-- 8. Chronological Incident Event History (Immutable Audit Trail)
CREATE TABLE IF NOT EXISTS incident_events_by_id (
    incident_id text,
    event_time timestamp,
    event_id uuid,
    event_type text,
    actor text,
    previous_status text,
    new_status text,
    correlation_id text,
    details text,
    PRIMARY KEY (incident_id, event_time, event_id)
) WITH CLUSTERING ORDER BY (event_time ASC, event_id ASC);

-- 9. Global Audit Log by Day
CREATE TABLE IF NOT EXISTS audit_logs_by_day (
    bucket_date text,
    event_time timestamp,
    event_id uuid,
    incident_id text,
    event_type text,
    actor text,
    correlation_id text,
    details text,
    PRIMARY KEY (bucket_date, event_time, event_id)
) WITH CLUSTERING ORDER BY (event_time DESC, event_id ASC);

-- 10. AI Recommendations per Incident
CREATE TABLE IF NOT EXISTS recommendations_by_incident (
    incident_id text,
    created_at timestamp,
    analysis_id text,
    status text,
    summary text,
    observed_facts list<text>,
    possible_causes list<text>,
    recommendations_json text,
    playbook_id text,
    playbook_version text,
    requires_human_intervention boolean,
    model_used text,
    error_reason text,
    PRIMARY KEY (incident_id, created_at, analysis_id)
) WITH CLUSTERING ORDER BY (created_at DESC, analysis_id ASC);

-- 11. Notification Delivery History per Incident
CREATE TABLE IF NOT EXISTS notifications_by_incident (
    incident_id text,
    created_at timestamp,
    notification_id uuid,
    channel text,
    recipient text,
    delivery_status text,
    dedup_key text,
    attempt_count int,
    provider_message_id text,
    error_message text,
    PRIMARY KEY (incident_id, created_at, notification_id)
) WITH CLUSTERING ORDER BY (created_at DESC, notification_id ASC);

-- 12. Monitored Resources Registry
CREATE TABLE IF NOT EXISTS resources_by_id (
    resource_id text PRIMARY KEY,
    name text,
    resource_type text,
    environment text,
    host_address text,
    health_status text,
    metadata map<text, text>,
    created_at timestamp,
    updated_at timestamp
);

-- 13. Resource Ownership Assignments
CREATE TABLE IF NOT EXISTS resource_owners (
    resource_id text,
    user_id text,
    ownership_role text,
    assigned_at timestamp,
    PRIMARY KEY (resource_id, user_id)
);

-- 14. Users by ID
CREATE TABLE IF NOT EXISTS users_by_id (
    user_id text PRIMARY KEY,
    email text,
    full_name text,
    password_hash text,
    role text,
    telegram_chat_id text,
    active boolean,
    created_at timestamp,
    updated_at timestamp
);

-- 15. Users by Email (Login Lookup)
CREATE TABLE IF NOT EXISTS users_by_email (
    email text PRIMARY KEY,
    user_id text
);

INSERT INTO schema_migrations (version, description, applied_at)
VALUES ('V001', 'Initial NightWatch keyspace and query-first tables', toTimestamp(now()))
IF NOT EXISTS;
