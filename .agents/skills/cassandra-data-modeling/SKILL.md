---
name: cassandra-data-modeling
description: >-
  Use when designing, migrating, querying, or testing Apache Cassandra 5.x tables,
  partition keys, clustering columns, lightweight transactions, or denormalized writes.
---

# Cassandra Data Modeling

## When to Activate
- Adding a new query pattern, creating a CQL table, authoring a versioned migration, or debugging partition sizing / LWT contention.

## Required Inputs
- Target access pattern (exact `WHERE` predicates, sort order, expected cardinality)
- `docs/DATABASE_DESIGN.md` and `docs/CASSANDRA_QUERY_PATTERNS.md`
- `.agents/rules/cassandra-rules.md`

## Procedure
1. **Query-first analysis:** Start from the exact application query, never from ER normalization. Verify no joins and no `ALLOW FILTERING` are required.
2. **Partition key & bucketing:** Choose a high-cardinality partition key. For unbounded time-ordered tables (status lists, processing queues), add a time bucket (`bucket_date` / `YYYY-MM-DD` or `YYYY-MM`) to keep partitions well below 100 MB and 100,000 cells.
3. **Clustering columns:** Order clustering columns (`CLUSTERING ORDER BY (created_at DESC, incident_id ASC)`) to satisfy sorted pagination directly.
4. **Denormalization & sync:** When an entity is queried by multiple keys (e.g., `incidents_by_id`, `incidents_by_resource`, `incidents_by_status_bucket`, `incidents_by_engineer`), document the write sequence and implement idempotent reconciliation for partial failures.
5. **Lightweight Transactions (LWT):** Use `IF NOT EXISTS` / `IF ...` only for deduplication, state transitions, and atomic lease claiming (`incident_queue_by_bucket`). Measure contention and retry with jitter.
6. **TTL & Audit preservation:** Never attach TTLs to audit history (`incident_events_by_id`) or active incidents; apply TTL only to explicitly ephemeral scratch/lease metadata if documented.
7. **Migrations:** Create an idempotent `V###__description.cql` file in `database/migrations/` and update `docs/DATABASE_DESIGN.md` and `docs/CASSANDRA_QUERY_PATTERNS.md`.
8. **Testing:** Test queries, LWT race conditions, and migrations using Cassandra 5.x Testcontainers.

## Validation Steps
- Execute migration script against a clean Cassandra 5.x container twice to verify idempotency.
- Run Java repository & concurrency tests (`./mvnw test -Dtest=*Cassandra*`).

## References
- `docs/DATABASE_DESIGN.md`
- `docs/CASSANDRA_QUERY_PATTERNS.md`
- `.agents/rules/cassandra-rules.md`

## Expected Outputs
- Documented query pattern, idempotent CQL migration, synchronized repository writes, and passing Cassandra integration tests.
