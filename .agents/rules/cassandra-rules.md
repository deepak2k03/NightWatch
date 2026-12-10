# Apache Cassandra Rules — NightWatch

## Query-First Modeling
- Every table must map directly to documented read/write patterns in `docs/CASSANDRA_QUERY_PATTERNS.md`.
- Never write relational joins or rely on `ALLOW FILTERING` in production code paths.
- Use partition keys + clustering columns (`WITH CLUSTERING ORDER BY`) for natural chronological retrieval.
- Prevent unbounded partitions: bucket high-volume time-series/status tables (e.g., `YYYY-MM` or `YYYY-MM-DD` buckets) and bound partition sizes (< 100 MB / < 100k cells).

## Consistency, LWTs & Denormalization
- Use `LOCAL_QUORUM` for standard reads/writes (configurable to `ONE` only via explicit single-node dev config when needed, though single-node RF=1 satisfies `LOCAL_QUORUM`).
- Use Lightweight Transactions (`IF NOT EXISTS`, `IF status = ... AND lease_owner = ...`) selectively for duplicate-incident prevention, state transitions, and atomic worker lease claiming.
- Document and implement explicit multi-table denormalization synchronization and reconciliation jobs for partial writes (Cassandra has no cross-table ACID transactions).
- Never store raw Prometheus time-series metrics in Cassandra; store only incident evidence snapshots.

## Migrations, TTLs & Testing
- Manage all schema changes via idempotent, versioned CQL scripts in `database/migrations/` executed sequentially and tracked in `schema_migrations`.
- Apply TTLs only where retention policy is explicitly documented (never expire required compliance audit records silently).
- Test CQL repositories, LWT contention, and concurrent claiming against real Cassandra 5.x via Testcontainers.
