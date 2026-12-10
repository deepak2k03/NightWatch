---
name: fix-bug
description: >-
  End-to-end NightWatch workflow for diagnosing a bug, writing a reproduction test,
  applying a minimal fix, verifying tests, and updating documentation.
---

# Workflow: Fix Bug

## When to Activate
- Fixing any defect, regression, race condition, or failing check in NightWatch (also usable via `/fix-bug`).

## Steps
1. **Triage:** Read `AGENTS.md` and load the `debugging` skill. Identify affected components and correlation traces.
2. **Reproduce:** Write or run a failing test that reproduces the exact bug behavior.
3. **Fix:** Apply a focused, boundary-compliant fix following `.agents/rules/`.
4. **Verify:** Run the new regression test plus the broader module test suite after the final edit.
5. **Review & Sync Docs:** Verify security/architecture compliance, update `docs/KNOWN_ISSUES.md` / `docs/IMPLEMENTATION_STATUS.md` / `CHANGELOG.md` if behavior changed, and report exact observed test results.
