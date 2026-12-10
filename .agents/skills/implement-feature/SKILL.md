---
name: implement-feature
description: >-
  End-to-end NightWatch workflow for implementing a new feature across contracts,
  database, backend, AI service, frontend, tests, and documentation.
---

# Workflow: Implement Feature

## When to Activate
- Implementing any planned feature from `docs/ROADMAP.md` or user request (also usable via `/implement-feature`).

## Steps
1. **Context & Rules:** Read `AGENTS.md`, relevant `.agents/rules/*.md`, and `docs/IMPLEMENTATION_STATUS.md`.
2. **Design & Contracts:** Confirm the target phase and update `contracts/`, `docs/CASSANDRA_QUERY_PATTERNS.md`, or `docs/adr/` if contracts, tables, or architectural decisions change.
3. **Plan:** Outline affected modules, dependencies, and test plan before editing code.
4. **Implement:** Load the relevant domain skill (`backend-development`, `ai-agent-development`, `frontend-development`, `cassandra-data-modeling`, or `monitoring-configuration`) and implement cleanly.
5. **Test:** Run all relevant unit, contract, and integration tests after the final edit.
6. **Review:** Run `security-review` and `code-review` checks on the diff.
7. **Sync Docs:** Load `documentation` skill to update affected `docs/`, `CHANGELOG.md`, and `docs/IMPLEMENTATION_STATUS.md`.
8. **Report:** Summarize implemented changes, files touched, tests actually executed with exact results, docs updated, known limitations, and next recommended step.
