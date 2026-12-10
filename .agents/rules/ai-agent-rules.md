# AI Agent Rules — NightWatch

## Service & Framework Constraints
- Implement `ai-service/` in Python 3.12 with FastAPI, Pydantic v2, HTTPX, LangChain, LangGraph, Ruff, and Pytest.
- Expose `POST /internal/v1/analyze` and `GET /internal/v1/health` only on the private Docker network; require `X-Internal-Token` and `X-Correlation-ID`.
- Use modern non-deprecated LangChain / LangGraph APIs (`StateGraph`, typed `TypedDict`/Pydantic state, `with_structured_output` or validated JSON parsing).
- Keep a single primary LangGraph agent workflow; do not introduce multi-agent swarms without an ADR.

## Deterministic-First & LLM Abstraction
- Use deterministic Python logic for incident-type-to-playbook matching (`playbooks/registry.json`), input validation, and state routing. Do not ask the LLM to guess which playbook file to pick.
- Abstract LLM creation behind `app/llm/provider.py` with Ollama (`OLLAMA_BASE_URL`, `OLLAMA_MODEL`) as default and configurable timeouts/temperature.

## Tools & Guardrails
- All LangChain/agent tools (`get_incident_details`, `get_resource_details`, `get_recent_metrics`, `get_playbook`, `get_incident_history`, `check_resource_health`) must be strictly read-only, schema-validated, timeout-bounded, and credential-safe.
- Enforce strict guardrails: ground every recommendation in the retrieved playbook and observed metrics, separate `observed_facts` / `summary` from `possible_causes`, include `playbook_id` + `playbook_version`, and force `requires_human_intervention: true`.
- Never execute shell commands (`subprocess`, `os.system`, `eval`) from LLM output or alert payloads.
- Treat alert labels, annotations, and logs as untrusted data wrapped in delimited prompt sections to resist prompt injection.
- On invalid output or LLM failure, perform bounded retries, then return a structured escalation/fallback payload so Java still notifies the engineer.
