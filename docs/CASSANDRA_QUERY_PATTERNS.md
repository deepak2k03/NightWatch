# NightWatch — Cassandra Query Patterns

Every table in [DATABASE_DESIGN.md](DATABASE_DESIGN.md) exists strictly to satisfy one or more required queries below without joins or `ALLOW FILTERING`.

| # | Required Access Pattern | Target Table | CQL Query Shape | Consistency | Notes |
| :-: | :--- | :--- | :--- | :--- | :--- |
| Q1 | Retrieve an incident by ID | `incidents_by_id` | `SELECT * FROM incidents_by_id WHERE incident_id = ?` | `LOCAL_QUORUM` | Single-partition point lookup |
| Q2 | Prevent duplicate incident creation for active alert | `active_incidents_by_fingerprint` | `INSERT INTO active_incidents_by_fingerprint (fingerprint, incident_id, created_at) VALUES (?, ?, ?) IF NOT EXISTS` | `LOCAL_QUORUM` / `LOCAL_SERIAL` | Atomic LWT guard; deleted on `RESOLVED`/`AUTO_CLOSED` |
| Q3 | Retrieve incidents by resource (most recent first) | `incidents_by_resource` | `SELECT * FROM incidents_by_resource WHERE resource_id = ? AND bucket_month = ? LIMIT ?` | `LOCAL_QUORUM` | Loops backward across recent months if needed |
| Q4 | Retrieve incidents by status and time range | `incidents_by_status_bucket` | `SELECT * FROM incidents_by_status_bucket WHERE status = ? AND bucket_date = ? AND detected_at >= ? AND detected_at <= ?` | `LOCAL_QUORUM` | Queries bounded day buckets within requested range |
| Q5 | Retrieve incidents assigned to an engineer | `incidents_by_engineer` | `SELECT * FROM incidents_by_engineer WHERE assigned_engineer_id = ? AND bucket_month = ? LIMIT ?` | `LOCAL_QUORUM` | Sorted newest first by clustering key |
| Q6 | Retrieve & atomically claim incidents awaiting processing | `incident_queue_by_bucket` | `SELECT ... WHERE shard_bucket = ? AND next_attempt_at <= ? LIMIT 20` followed by `UPDATE ... SET lease_owner = ?, lease_expires_at = ?, state = 'CLAIMED' WHERE shard_bucket = ? AND next_attempt_at = ? AND incident_id = ? IF lease_owner = null` | `LOCAL_QUORUM` / `LOCAL_SERIAL` | Prevents double-processing across multiple workers |
| Q7 | Retrieve an incident's chronological event history | `incident_events_by_id` | `SELECT * FROM incident_events_by_id WHERE incident_id = ?` | `LOCAL_QUORUM` | `CLUSTERING ORDER BY (event_time ASC)` |
| Q8 | Retrieve AI recommendations for an incident | `recommendations_by_incident` | `SELECT * FROM recommendations_by_incident WHERE incident_id = ?` | `LOCAL_QUORUM` | Newest `analysis_id` first |
| Q9 | Retrieve notification delivery history for an incident | `notifications_by_incident` | `SELECT * FROM notifications_by_incident WHERE incident_id = ?` | `LOCAL_QUORUM` | Includes provider, status, error, attempt count |
| Q10 | Retrieve the owner(s) of a monitored resource | `resource_owners` | `SELECT * FROM resource_owners WHERE resource_id = ?` | `LOCAL_QUORUM` | Joined in Java app memory with `users_by_id` |
| Q11 | Authenticate user by email | `users_by_email` | `SELECT * FROM users_by_email WHERE email = ?` | `LOCAL_QUORUM` | Uniqueness enforced via `IF NOT EXISTS` |
| Q12 | View global audit logs by day | `audit_logs_by_day` | `SELECT * FROM audit_logs_by_day WHERE bucket_date = ? LIMIT ?` | `LOCAL_QUORUM` | Paginated newest first |

## Prohibited Query Anti-Patterns
- **No `ALLOW FILTERING`:** Any query requiring `ALLOW FILTERING` must instead introduce a dedicated query table or bucket key.
- **No `IN` across large partition key sets:** Fan out bounded async queries via Java reactive/executor pools when scanning a few date buckets instead of unbounded `IN (...)` clauses.
- **No unguarded status overwrites:** Status updates on `incidents_by_id` use `IF status = ?` LWT checks to prevent stale worker overwrites after `AUTO_CLOSED` or `RESOLVED`.
