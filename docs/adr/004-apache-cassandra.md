# ADR-004: Apache Cassandra 5.x as Exclusive Application Database

- **Status:** Accepted
- **Context:** NightWatch requires high-throughput append-heavy audit timelines, time-ordered incident queries, and distributed-capable persistence without introducing multiple disparate operational databases.
- **Decision:** Use Apache Cassandra 5.x as the exclusive application database, modeled query-first with time-bucketed partitions, clustering columns, and selective LWTs for deduplication and lease claiming. Do not introduce PostgreSQL, MySQL, MongoDB, or Redis for app state.
- **Alternatives Considered:** PostgreSQL for relational state + Redis for queues, or MongoDB.
- **Consequences:** Single application database engine, native horizontal scalability path, and clean separation from Prometheus time-series metrics.
- **Trade-offs:** No cross-table ACID joins or ad-hoc `ALLOW FILTERING` queries; requires explicit denormalized projection tables, LWT awareness, and a scheduled reconciliation job. Single-node dev mode (`RF=1`) does not provide high availability.
