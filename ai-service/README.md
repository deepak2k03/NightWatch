# NightWatch Python AI Agent Service (`ai-service/`)

> **Status:** Planned (Phase 3) — Directory scaffolded in Phase 0.

## Purpose & Responsibilities
Independently executable internal FastAPI service powered by Python 3.12, LangChain, LangGraph, Pydantic v2, HTTPX, and Ollama. Owns:
- `POST /internal/v1/analyze` and `GET /internal/v1/health` on the private network.
- LangGraph incident analysis workflow with deterministic playbook lookup (`playbooks/registry.json`).
- Read-only LangChain tools calling authenticated Java `/internal/v1/*` APIs and read-only Prometheus HTTP APIs.
- Prompt templates, untrusted-input isolation, Pydantic structured output validation, bounded retries, and escalation fallback.

**Strict boundary:** Python never writes directly to Cassandra tables and never executes shell commands or mutates infrastructure.

## Dependencies & Prerequisites
- Python 3.12 (`python:3.12-slim` in Docker)
- Ollama (`OLLAMA_BASE_URL`, default `qwen2.5:3b` or lightweight `llama3.2:1b`)
- Ruff & Pytest

## Setup (Once Phase 3 Is Initialized)
```bash
cd ai-service
ruff check .
pytest -m "not ollama_integration"
```

See [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md), [docs/diagrams/agent-workflow.md](../docs/diagrams/agent-workflow.md), and [`.agents/rules/ai-agent-rules.md`](../.agents/rules/ai-agent-rules.md). (`docs/AI_AGENT_DESIGN.md` will be added in Phase 3.)
