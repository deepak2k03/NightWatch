---
name: review-code
description: >-
  End-to-end NightWatch workflow for reviewing a change set against architecture,
  security, Cassandra, testing, and documentation standards.
---

# Workflow: Review Code

## When to Activate
- Auditing pending changes, a PR, or phase completion before advancing (also usable via `/review-code`).

## Steps
1. Inspect `git status` and `git diff` (or target files).
2. Load `code-review` and `security-review` skills and evaluate every rule in `.agents/rules/`.
3. Verify referenced tests were run and documentation (`docs/IMPLEMENTATION_STATUS.md`, `contracts/`, `CHANGELOG.md`) matches the implementation.
4. Report structured findings by severity with exact file paths and a clear pass/block decision.
