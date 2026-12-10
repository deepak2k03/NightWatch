# NightWatch — AI Agent Design

## 1. Architecture Overview

`ai-service` is an independently executable Python 3.12 FastAPI service running strictly on the private `nightwatch-internal` Docker network (`:8001`). It receives `POST /internal/v1/analyze` requests from the Java backend (`RestClientAiAnalysisClient`) authenticated via `X-Internal-Token` and traced via `X-Correlation-ID`.

## 2. Deterministic-First LangGraph Workflow

Implemented in [`ai-service/app/graphs/incident_graph.py`](../ai-service/app/graphs/incident_graph.py):

1. `validate_incident` — Validates request payload against Pydantic `AnalyzeIncidentRequest`.
2. `collect_context` — Calls read-only Java `/internal/v1/incidents/{id}`, `/internal/v1/resources/{id}`, and `/internal/v1/resources/{id}/incidents`.
3. `retrieve_playbook` — Deterministically maps `incident_type` → `playbook_id` via `playbooks/registry.json` (`PlaybookLoader`); routes to `escalate_fallback` if missing.
4. `retrieve_metrics` — Queries Prometheus (`MonitoringProvider`) for current host/service telemetry and `probe_success`.
5. `analyze_incident` — Builds versioned system/user messages (`PROMPT_VERSION = 1.0.0`), isolating untrusted alert strings inside `<untrusted_alert_data>...</untrusted_alert_data>`.
6. `generate_recommendations` — Invokes `LLMProvider` (`OllamaLLMProvider` using `ChatOllama(..., format="json")`).
7. `validate_output` — Strips `<think>...</think>` if emitted, validates JSON against `LlmStructuredDraft`, blocks forbidden command patterns (`rm -rf`, `mkfs`, `dd if=`, `kill -9`, `curl | sh`, `shutdown`, `reboot`), and enforces `requires_human_intervention = true` plus matching `playbook_id`/`playbook_version`.
8. Bounded retries (`max_retries = 2`) repair malformed outputs; exhaustion or Ollama outage routes to `escalate_fallback` (`ANALYSIS_ESCALATED`).

## 3. Read-Only Tools (`ai-service/app/tools/agent_tools.py`)

- `get_incident_details`
- `get_resource_details`
- `get_recent_metrics`
- `get_playbook`
- `get_incident_history`
- `check_resource_health`

All tools validate IDs (rejecting path traversal and disallowed label characters), enforce explicit timeouts, and never mutate Cassandra or infrastructure.
