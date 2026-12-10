# Backend Rules — NightWatch

## Package-by-Feature Organization
- Structure `backend/src/main/java/com/nightwatch/` by feature: `collector/`, `incident/`, `monitoring/`, `resource/`, `user/`, `auth/`, `notification/`, `audit/`, `scheduler/`, `integration/ai/`, `config/`, and `common/`.
- Keep `@RestController` classes thin (request parsing, `@Valid`, auth checks, response mapping); place business rules in `@Service` classes.
- Never expose Cassandra `@Table` entities directly in controller signatures; map to explicit request/response DTOs.

## Coding, Resilience & Concurrency
- Use constructor-based dependency injection exclusively (`final` fields; no field `@Autowired`).
- Validate all inputs with Jakarta Validation (`@Valid`, Bean Validation) and handle errors via a central `@RestControllerAdvice` returning consistent RFC-7807 / structured error payloads with `correlationId`.
- Configure explicit HTTP client connect/read timeouts and bounded retries with exponential backoff when calling `ai-service` or external notification APIs.
- Propagate `X-Correlation-ID` across incoming requests, MDC structured logs, Cassandra audit events, and outgoing Java → Python calls.

## Incident Lifecycle & Durable Processing
- Webhook `POST /api/v1/webhooks/alertmanager` must persist incidents and audit records **before** returning `202`/`200` and must **never** block on AI analysis.
- Enforce allowed transitions in an explicit `IncidentStateMachine`; reject invalid transitions.
- Use Cassandra-backed durable polling (`incident_queue_by_bucket`) with atomic LWT lease claiming, retry counters, stale-lease recovery, and escalation—never unbounded in-memory `BlockingQueue`s.
- Expose Spring Actuator health endpoints safely (`show-details: never` publicly; zero leaked secrets).
