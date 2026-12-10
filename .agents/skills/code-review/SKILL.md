---
name: code-review
description: >-
  Use when reviewing NightWatch diffs or pull requests for architecture boundaries,
  code quality, security, Cassandra hygiene, test coverage, and docs synchronization.
---

# Code Review

## When to Activate
- Completing a feature/bugfix or reviewing changes before merging or advancing a phase gate.

## Required Inputs
- `git diff` or modified file list
- `.agents/rules/`

## Procedure
1. **Architecture & boundaries:** Verify Java owns persistence/lifecycle/auth, Python owns LangGraph/LLM/playbooks (never writes Cassandra), and out-of-scope features were not prematurely added.
2. **Code quality:** Check for duplicated logic, oversized functions, missing validation, raw `@Table` entities leaked in DTOs, or hardcoded fake UI metrics.
3. **Cassandra safety:** Check for `ALLOW FILTERING`, unbounded partitions, missing LWTs on state/lease transitions, or unrecorded denormalized writes.
4. **Security:** Check for leaked secrets, missing `@PreAuthorize`/token checks, unescaped untrusted alert text, or shell execution from LLM output.
5. **Testing & truthfulness:** Verify unit/integration tests were actually run after the last edit and cover relevant failure paths.
6. **Documentation:** Verify `contracts/`, `docs/`, `CHANGELOG.md`, and `docs/IMPLEMENTATION_STATUS.md` match the code changes.

## Validation Steps
- List findings ordered by severity (`CRITICAL`, `HIGH`, `MEDIUM`, `LOW`) with exact file/line references; block approval on any unresolved `CRITICAL` or `HIGH` issue.

## References
- `.agents/rules/architecture-rules.md`
- `.agents/rules/security-rules.md`
- `.agents/rules/code-review` (this skill)

## Expected Outputs
- Structured review verdict (`APPROVED` or `CHANGES_REQUESTED`) with actionable file-level findings.
