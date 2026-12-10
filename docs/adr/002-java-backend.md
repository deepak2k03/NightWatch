# ADR-002: Java 21 Spring Boot Modular Monolith

- **Status:** Accepted
- **Context:** NightWatch needs strong transactional orchestration around webhooks, incident state transitions, RBAC, Cassandra persistence, durable scheduling, and notification providers without premature operational complexity.
- **Decision:** Implement the primary backend as a Java 21 Spring Boot modular monolith organized by feature (`collector`, `incident`, `monitoring`, `resource`, `user`, `auth`, `notification`, `audit`, `scheduler`, `integration/ai`).
- **Alternatives Considered:** Splitting ingestion, notifications, and incident state into separate Java microservices or Node/Go backends.
- **Consequences:** Single deployable backend artifact, unified Spring Security RBAC, straightforward Testcontainers integration, and clear internal module seams.
- **Trade-offs:** All backend modules scale together as one JVM process; future horizontal workers rely on Cassandra LWT leases to coordinate safely.
