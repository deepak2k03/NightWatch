# NightWatch Database (`database/`)

> **Status:** Design defined in Phase 0; CQL schema & migrations implemented in Phase 1–2.

## Purpose & Responsibilities
Houses Apache Cassandra 5.x keyspace initialization, versioned CQL schema migrations (`migrations/`), and development seed scripts (`seeds/`).

## Subdirectories
- `schema/` — Reference consolidated CQL DDL for `nightwatch` keyspace.
- `migrations/` — Sequential, idempotent `V###__*.cql` migration files tracked in `schema_migrations`.
- `seeds/` — Non-production sample resources, resource owners, and demo users.

## Key Design Rules
- Query-first modeling documented in [docs/CASSANDRA_QUERY_PATTERNS.md](../docs/CASSANDRA_QUERY_PATTERNS.md).
- No `ALLOW FILTERING` in normal queries; time-bucketed partitions for bounded growth; selective LWTs for deduplication and worker lease claiming.
- Raw time-series metrics stay in Prometheus, not Cassandra.

See [docs/DATABASE_DESIGN.md](../docs/DATABASE_DESIGN.md) and [`.agents/rules/cassandra-rules.md`](../.agents/rules/cassandra-rules.md).
