---
name: update-documentation
description: >-
  End-to-end NightWatch workflow for auditing and synchronizing docs/, ADRs, contracts,
  and docs/IMPLEMENTATION_STATUS.md with the current codebase.
---

# Workflow: Update Documentation

## When to Activate
- Synchronizing documentation after code changes or performing a documentation audit (also usable via `/update-documentation`).

## Steps
1. Load the `documentation` skill and `.agents/rules/documentation-rules.md`.
2. Inspect recent code/schema/contract/env changes and list all affected documents under `docs/`, `contracts/`, `.env.example`, and module `README.md`s.
3. Update documentation to reflect actual implemented behavior (tagging planned features clearly), verify relative links, and update `docs/IMPLEMENTATION_STATUS.md` + `CHANGELOG.md`.
4. Report exact files updated and any remaining documentation gaps.
