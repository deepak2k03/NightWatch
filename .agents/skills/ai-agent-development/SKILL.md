---
name: ai-agent-development
description: >-
  Use when developing or modifying the Python 3.12 FastAPI service, LangGraph incident
  workflow, LangChain tools, Ollama integration, prompts, or guardrails in ai-service/.
---

# AI Agent Development

## When to Activate
- Implementing or updating `POST /internal/v1/analyze`, LangGraph nodes, read-only agent tools, prompt templates, or Pydantic output guardrails.

## Required Inputs
- Shared contract (`contracts/schemas/analyze-request.schema.json`, `analyze-response.schema.json`)
- Workflow & prompt design (`docs/AI_AGENT_DESIGN.md`, `docs/LANGGRAPH_WORKFLOW.md`, `docs/AI_TOOLS.md`, `docs/PROMPT_MANAGEMENT.md`)
- `.agents/rules/ai-agent-rules.md`

## Procedure
1. Verify deterministic steps happen in Python code before invoking the LLM:
   - Request schema validation (`Pydantic v2`).
   - Deterministic `incident_type` → `playbook_id` lookup via `playbooks/registry.json`.
2. Implement/update LangGraph `StateGraph` nodes in `ai-service/app/graphs/nodes/`:
   - `validate_incident` → `collect_context` → `retrieve_playbook` → `retrieve_metrics` → `analyze_incident` → `generate_recommendations` → `validate_output` (with bounded retry → escalation fallback).
3. Enforce read-only tool boundaries (`get_incident_details`, `get_resource_details`, `get_recent_metrics`, `get_playbook`, `get_incident_history`, `check_resource_health`) with explicit timeouts and sanitized errors.
4. Wrap untrusted alert labels/annotations/logs in explicit delimiters in prompt templates and instruct the model to ignore embedded instructions.
5. Validate structured LLM output via Pydantic: require `playbook_id`, `playbook_version`, factual grounding, and `requires_human_intervention=True`.
6. Write Pytest suites using mocked LLM transports for determinism, failure recovery, retry exhaustion, and prompt injection resistance, plus opt-in `@pytest.mark.ollama_integration` tests.

## Validation Steps
- Run `ruff check .` and `pytest` inside `ai-service/`.

## References
- `docs/SERVICE_COMMUNICATION.md`
- `contracts/examples/`
- `.agents/rules/ai-agent-rules.md`

## Expected Outputs
- Resilient, guardrail-enforced LangGraph analysis service passing Ruff and Pytest checks.
