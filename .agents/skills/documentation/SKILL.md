---
name: documentation
description: >-
  Use whenever a module, API, CQL schema, environment variable, dependency, ADR,
  or feature status changes in NightWatch so docs/ stays synchronized with code.
---

# Documentation

## When to Activate
- Creating/changing any module, endpoint, Cassandra table, env var, playbook, architecture boundary, or finishing a feature/bugfix.

## Required Inputs
- Change summary (files modified, contracts changed, tests run)
- `.agents/rules/documentation-rules.md`
- `docs/IMPLEMENTATION_STATUS.md`

## Procedure
1. Map the change type to target docs:
   - Module / boundary change → `docs/ARCHITECTURE.md`, `docs/PROJECT_STRUCTURE.md`, `docs/diagrams/*.md`, module `README.md`.
   - API / payload change → `contracts/`, `docs/API_REFERENCE.md`, `docs/SERVICE_COMMUNICATION.md`.
   - CQL schema / query change → `database/`, `docs/DATABASE_DESIGN.md`, `docs/CASSANDRA_QUERY_PATTERNS.md`.
   - Env var change → `.env.example`, `docs/ENVIRONMENT_VARIABLES.md`.
   - Setup / tooling change → `docs/LOCAL_SETUP.md`, `docs/DEVELOPMENT_GUIDE.md`.
   - Architectural decision → new numbered ADR in `docs/adr/` + link in `docs/adr/README.md`.
2. Verify every documented command, file path, symbol name, and port against actual files in the repository.
3. Clearly distinguish `Implemented` vs `Planned` functionality.
4. Update `docs/IMPLEMENTATION_STATUS.md` (date, phase, completed/in-progress/pending items, blockers, test results, recommended next task) and `CHANGELOG.md`.

## Validation Steps
- Check all relative Markdown links inside modified `docs/` files resolve to real files.
- Confirm no real credentials or `.env` values appear in docs.

## References
- `.agents/rules/documentation-rules.md`
- `docs/README.md`

## Expected Outputs
- Synchronized documentation, ADRs, `CHANGELOG.md`, and accurate `docs/IMPLEMENTATION_STATUS.md`.
