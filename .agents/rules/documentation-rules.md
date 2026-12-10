# Documentation Rules — NightWatch

## Mandatory Sync Obligations
Documentation is a first-class engineering deliverable. Update affected docs **in the same task** whenever:
- A module or service boundary changes → `docs/ARCHITECTURE.md`, `docs/PROJECT_STRUCTURE.md`, module `README.md`, and `docs/diagrams/*.md`.
- An endpoint or payload changes → `contracts/` and `docs/API_REFERENCE.md` / `docs/SERVICE_COMMUNICATION.md`.
- A CQL table or query changes → `database/`, `docs/DATABASE_DESIGN.md`, and `docs/CASSANDRA_QUERY_PATTERNS.md`.
- An env var is added/renamed → `.env.example` and `docs/ENVIRONMENT_VARIABLES.md`.
- An architectural decision is made or reversed → new or updated ADR in `docs/adr/`.
- Any feature/fix finishes → `docs/IMPLEMENTATION_STATUS.md` and `CHANGELOG.md`.

## Authoring Standards
- Use Markdown and Mermaid diagrams (`flowchart`, `sequenceDiagram`, `stateDiagram-v2`, `erDiagram`).
- Document **actual implemented behavior**; clearly tag `Planned` or `Experimental` sections.
- Never include real passwords, tokens, or internal host secrets in docs or examples.
- Keep `docs/IMPLEMENTATION_STATUS.md` accurate: date, active phase, completed items, in-progress items, pending items, blockers, failed/pending tests, and recommended next task.
- Only mark a checklist item complete after implementation **and** required tests pass.
