# NightWatch — LangGraph Incident Analysis Workflow

> **Source:** [`ai-service/app/graphs/incident_graph.py`](../ai-service/app/graphs/incident_graph.py)  
> **State Schema:** [`ai-service/app/graphs/state.py`](../ai-service/app/graphs/state.py)

## 1. Workflow Topology

NightWatch uses a **single-agent**, deterministic-first `StateGraph` (`IncidentAnalysisGraph`):

```mermaid
flowchart TD
    S([START]) --> V[validate_incident]
    V --> C[collect_context]
    C --> P[retrieve_playbook]
    P -->|continue| M[retrieve_metrics]
    P -->|escalate: missing playbook| E[escalate_fallback]
    M --> A[analyze_incident]
    A --> G[generate_recommendations]
    G --> VAL[validate_output]
    VAL -->|valid| END([END])
    VAL -->|retry <= max_retries| G
    VAL -->|escalate| E
    E --> END
```

## 2. Node Responsibilities

1. `validate_incident`: Logs `incident_id`, `analysis_id`, `incident_type`, and `correlation_id`; initializes `attempt = 0`.
2. `collect_context`: Calls strictly read-only tools (`get_incident_details`, `get_resource_details`, `get_incident_history`) via authenticated Java `/internal/v1/**` APIs.
3. `retrieve_playbook`: Performs deterministic lookup using [`PlaybookLoader`](../ai-service/app/retrieval/playbook_loader.py) and `playbooks/registry.json`. If no playbook matches cleanly, routes to `escalate_fallback` rather than letting the LLM hallucinate steps.
4. `retrieve_metrics`: Queries read-only Prometheus metrics (`get_recent_metrics`, `check_resource_health`).
5. `analyze_incident` & `generate_recommendations`: Constructs system + user prompt messages with untrusted input isolation and invokes configured `LLMProvider` (default `OllamaProvider`, model `qwen3:4b` or configured `OLLAMA_MODEL`).
6. `validate_output`: Runs Pydantic + guardrail checks (`validate_and_assemble_response` in [`ai-service/app/guardrails/validator.py`](../ai-service/app/guardrails/validator.py)) enforcing required fields, non-empty recommendations, playbook version echo, and `requires_human_intervention = true`.
7. `escalate_fallback`: Returns structured `ANALYSIS_ESCALATED` output citing the deterministic playbook reference (`build_escalation_fallback`) so Java still notifies the assigned engineer safely.

## 3. Bounded Retries & Timeout Budget

- `AI_SERVICE_MAX_RETRIES` (default `0` in Docker Compose dev for slow CPU inference, `2` in unit tests/fast GPUs) bounds self-repair loops in `validate_output`.
- Java `AI_SERVICE_TIMEOUT_MS` (`130000`) > Python `OLLAMA_REQUEST_TIMEOUT_SECONDS` (`120`) < Cassandra processing lease `lease-duration-seconds` (`180`).
