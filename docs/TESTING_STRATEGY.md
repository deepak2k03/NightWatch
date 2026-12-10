# NightWatch — Testing Strategy

## 1. Test Pyramid

| Layer | Framework | Scope | Execution Frequency |
| :--- | :--- | :--- | :--- |
| **Java Unit & MVC** | JUnit 5, Mockito, `@WebMvcTest` | State machine, deduplication rules, RBAC, DTO validation, notification logic | Every PR / commit |
| **Java Cassandra Integration** | Testcontainers (`cassandra:5.0`) | CQL migrations, LWT contention, concurrent worker lease claiming, reconciliation | Every PR / Phase gate |
| **Python AI Unit & Guardrails** | Pytest, Ruff, HTTPX `MockTransport` | LangGraph routing, Pydantic schema validation, retry bounds, prompt injection defense, deterministic playbook loader | Every PR / commit |
| **Python Live Ollama (Opt-in)** | Pytest (`@pytest.mark.ollama_integration`) | Real local LLM structured output conformance | Manual / nightly / Phase 3+ gate |
| **Frontend Component & Flow** | Vitest, React Testing Library, MSW | Auth flow, incident table filters, Incident Details view, loading/error/empty states | Every PR / commit |
| **Cross-Service & Fault Scenarios** | Integration & Chaos scripts (`tests/`) | End-to-end Alertmanager → Cassandra → AI → Notification → Recovery | Phase 6 & 7 gates |

## 2. Mandatory Failure Scenarios (Release Gate)

1. Duplicate Alertmanager deliveries do not create duplicate incidents.
2. Multi-alert webhook payloads process every alert independently and atomically.
3. Out-of-order `resolved` events and recovery during `ANALYZING` close cleanly without stale overwrites.
4. Multiple workers claiming `incident_queue_by_bucket` yield exactly one winner via Cassandra LWT.
5. `ai-service` or Ollama outage triggers bounded retries and fallback notification containing raw incident + playbook reference.
6. Invalid LLM JSON triggers bounded repair retries followed by `ANALYSIS_ESCALATED`.
7. Missing playbook returns structured escalation without crashing worker loops.
8. Notification provider outage records `FAILED` delivery status without losing the incident.
9. Backend restart mid-processing recovers via stale-lease expiration.
10. Unauthorized API, webhook, and internal token calls return `401`/`403`.
