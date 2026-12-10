---
name: project-initialization
description: >-
  Use when initializing NightWatch phases, scaffolding new modules, verifying workspace
  prerequisites, or setting up local development environments from scratch.
---

# Project Initialization

## When to Activate
- Starting a new NightWatch implementation phase (`Phase 1`–`Phase 7`).
- Bootstrapping `backend/`, `ai-service/`, `frontend/`, `database/`, or `infrastructure/` for the first time.
- Onboarding a developer or agent onto a fresh clone.

## Required Inputs
- Target phase from `docs/ROADMAP.md`
- Current state in `docs/IMPLEMENTATION_STATUS.md`
- Local toolchain availability (`docs/LOCAL_SETUP.md`)

## Procedure
1. Read `AGENTS.md`, `.agents/rules/project-rules.md`, and `docs/IMPLEMENTATION_STATUS.md`.
2. Verify prerequisites on the host (`git`, Java 21 / Maven Wrapper, Python 3.12, Node 20+, Docker Engine & Compose v2, Ollama). Document any missing tool as a blocker before running dependent commands.
3. Copy `.env.example` to `.env` if missing and replace every `change-me-*` placeholder with local dev values.
4. Initialize only the module scope authorized for the active phase; pin all dependency versions and commit lockfiles (`pom.xml` / `uv.lock` or `requirements.txt` / `package-lock.json`).
5. Add or update the module's `README.md` with setup, test, and run commands.
6. Update `docs/IMPLEMENTATION_STATUS.md` with verified setup status.

## Validation Steps
- Confirm no secrets or `.env` files are tracked by `git status`.
- Verify module builds cleanly (`./mvnw test`, `pytest`, `npm run build`, or `docker compose config`).

## References
- `docs/LOCAL_SETUP.md`
- `docs/ROADMAP.md`
- `.env.example`

## Expected Outputs
- Reproducible module scaffolding with pinned dependencies, updated `README.md`, and verified build output.
