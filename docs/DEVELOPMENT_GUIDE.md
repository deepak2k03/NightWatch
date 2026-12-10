# NightWatch — Development Guide

## Mandatory Workflow for Contributors & AI Agents

Before writing or modifying code:

1. Read [`AGENTS.md`](../AGENTS.md) and relevant rules in `.agents/rules/`.
2. Check [`IMPLEMENTATION_STATUS.md`](IMPLEMENTATION_STATUS.md) and [`ROADMAP.md`](ROADMAP.md).
3. Load the appropriate Antigravity skill from `.agents/skills/<name>/SKILL.md` (or use `/implement-feature`, `/fix-bug`, `/review-code`, `/update-documentation`, `/add-playbook`, `/run-integration-tests`).

## Key Engineering Practices

- **Contract-First APIs:** Edit `contracts/` before changing Java controllers, Python FastAPI schemas, or Frontend TypeScript types.
- **Query-First Cassandra:** Document query patterns in `CASSANDRA_QUERY_PATTERNS.md` and author idempotent `database/migrations/V###__*.cql` files before adding repository methods.
- **Deterministic-First AI:** Keep incident-type → playbook matching, input validation, and state routing in deterministic Python/Java code; keep LLM prompts focused on evidence synthesis and structured recommendation wording.
- **Real Dependencies in Runtime, Mocks in Unit Tests:** Never hardcode fake metrics or stubbed incident responses into production/dev code paths.
- **Documentation Sync:** Keep `docs/`, `CHANGELOG.md`, and `IMPLEMENTATION_STATUS.md` synchronized in every change set.
