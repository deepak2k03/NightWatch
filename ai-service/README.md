# NightWatch Python AI Agent Service (`ai-service/`)

> **Status:** Phase 3 Implemented — FastAPI + LangGraph + LangChain + Ollama + Pydantic v2 guardrails.

## Responsibilities
- Private internal endpoints `POST /internal/v1/analyze` and `GET /internal/v1/health` authenticated with `X-Internal-Token` and traced via `X-Correlation-ID`.
- Deterministic playbook resolution (`playbooks/registry.json`) and LangGraph `StateGraph` orchestration (`app/graphs/incident_graph.py`).
- Strictly read-only tools calling Java `/internal/v1/*` and Prometheus `/api/v1/query`.
- Prompt-injection isolation (`<untrusted_alert_data>`) and Pydantic/safety guardrails enforcing `requires_human_intervention: true`.

## Running Linting & Tests (Containerized Python 3.12)
```powershell
docker exec nightwatch-ai-service ruff check app tests
docker exec nightwatch-ai-service pytest -m "not ollama_integration"
# Opt-in live Ollama test:
docker exec nightwatch-ai-service pytest -m ollama_integration
```

See [docs/AI_AGENT_DESIGN.md](../docs/AI_AGENT_DESIGN.md), [docs/diagrams/agent-workflow.md](../docs/diagrams/agent-workflow.md), and [`.agents/rules/ai-agent-rules.md`](../.agents/rules/ai-agent-rules.md).
