# NightWatch — Apache Cassandra 5.x Database Design

## 1. Keyspace & Replication Strategy

- **Keyspace:** `nightwatch`
- **Local Development (Single-Node):** `SimpleStrategy`, `replication_factor = 1`.
  - *Honest limitation:* Single-node `RF=1` provides zero hardware fault tolerance or distributed high availability; it is strictly for local development.
- **Cluster / Demo Replication Profile (`cassandra-cluster`):** `NetworkTopologyStrategy`, `datacenter1 = 3`, standard query consistency `LOCAL_QUORUM`, LWT serial consistency `LOCAL_SERIAL`.

## 2. Table Inventory (Query-First Design)

| Table | Partition Key | Clustering Key(s) | Purpose |
| :--- | :--- | :--- | :--- |
| `schema_migrations` | `version` | — | Idempotent CQL migration registry |
| `incidents_by_id` | `incident_id` | — | Authoritative incident record & current state |
| `active_incidents_by_fingerprint` | `fingerprint` | — | Deduplication pointer (`IF NOT EXISTS` LWT) to active `incident_id` |
| `incidents_by_resource` | `(resource_id, bucket_month)` | `detected_at DESC, incident_id ASC` | Recent & historical incidents for a resource |
| `incidents_by_status_bucket` | `(status, bucket_date)` | `detected_at DESC, incident_id ASC` | Dashboard filtering by status and time range |
| `incidents_by_engineer` | `(assigned_engineer_id, bucket_month)` | `detected_at DESC, incident_id ASC` | Incidents assigned to an engineer |
| `incident_queue_by_bucket` | `shard_bucket` | `next_attempt_at ASC, incident_id ASC` | Durable processing queue with LWT lease (`lease_owner`, `lease_expires_at`, `retry_count`) |
| `incident_events_by_id` | `incident_id` | `event_time ASC, event_id ASC` | Chronological incident timeline & audit history |
| `audit_logs_by_day` | `bucket_date` | `event_time DESC, event_id ASC` | Global administrative & system audit log page |
| `recommendations_by_incident` | `incident_id` | `created_at DESC, analysis_id ASC` | AI analysis results & playbook metadata |
| `notifications_by_incident` | `incident_id` | `created_at DESC, notification_id ASC` | Notification delivery attempts, statuses, dedup key |
| `resources_by_id` | `resource_id` | — | Monitored infrastructure inventory & metadata |
| `resource_owners` | `resource_id` | `user_id ASC` | Primary/secondary engineer ownership per resource |
| `users_by_id` | `user_id` | — | Authoritative user account & role (`ADMIN`/`ENGINEER`/`VIEWER`) |
| `users_by_email` | `email` | — | Login lookup by email (`IF NOT EXISTS` uniqueness) |

## 3. Partition Sizing, TTL & Denormalization Rules

1. **Bounded partitions:**
   - `incidents_by_status_bucket` uses `YYYY-MM-DD` (`bucket_date`) + `status`; `incidents_by_resource` and `incidents_by_engineer` use `YYYY-MM` (`bucket_month`).
   - `incident_queue_by_bucket` uses fixed shards (`0`..`7` or `YYYY-MM-DD:<shard>`) and deletes processed entries once transitioned past `NEW`/`ANALYZING` (or moves to terminal state), keeping queue partitions tiny.
2. **TTL policy:**
   - **Never** attach TTL to `incidents_by_id`, `incident_events_by_id`, `audit_logs_by_day`, `recommendations_by_incident`, or `notifications_by_incident`. Audit records must persist.
   - Only ephemeral `active_incidents_by_fingerprint` rows are deleted explicitly when an incident transitions to `RESOLVED` or `AUTO_CLOSED`.
3. **Denormalization synchronization & reconciliation:**
   - Cassandra does not support cross-table ACID transactions.
   - Authoritative state lives in `incidents_by_id` (updated via LWT `IF version = ?` or `IF status = ?`).
   - Query projection tables (`incidents_by_status_bucket`, `incidents_by_resource`, `incidents_by_engineer`) are updated synchronously after `incidents_by_id` succeeds, with a scheduled **Reconciliation Sweeper** verifying projection consistency for recently modified incidents (detecting and healing partial writes).

See [CASSANDRA_QUERY_PATTERNS.md](CASSANDRA_QUERY_PATTERNS.md) and [diagrams/database-architecture.md](diagrams/database-architecture.md).
