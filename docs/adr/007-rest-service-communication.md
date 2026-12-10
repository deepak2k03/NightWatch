# ADR-007: Authenticated Internal REST Communication Between Java and Python

- **Status:** Accepted
- **Context:** Java and Python must exchange incident analysis requests and read-only context reliably without introducing Kafka or heavy RPC codegen infrastructure in the MVP.
- **Decision:** Communicate over authenticated internal HTTP/REST JSON endpoints (`/internal/v1/analyze`, `/internal/v1/incidents/{id}`, `/internal/v1/resources/{id}`) secured with `X-Internal-Token` and `X-Correlation-ID`, backed by Cassandra durable queueing in Java and JSON Schemas in `contracts/`.
- **Alternatives Considered:** Kafka event streaming or gRPC.
- **Consequences:** Simple debugging, standard HTTP health checks, contract-tested schemas, and durable retry/lease recovery in Cassandra without broker overhead.
- **Trade-offs:** Analysis is initiated by Java's bounded scheduler polling Cassandra rather than push-based pub/sub; acceptable for MVP latency targets (< 10s claim latency).
