# NightWatch Operational Scripts (`scripts/`)

> **Status:** Planned (Phase 1 & Phase 7) — Directory scaffolded in Phase 0.

## Purpose & Responsibilities
Cross-platform developer and demo automation scripts (`.sh` and PowerShell `.ps1` equivalents):
- `setup-local` — Verify prerequisites and initialize `.env` from `.env.example`.
- `start-development` / `stop-development` — Start/stop Docker Compose profiles without removing volumes.
- `initialize-database` — Wait for Cassandra health and apply CQL migrations + optional dev seeds.
- `download-model` — Pull configured Ollama model (`qwen2.5:3b` or `llama3.2:1b`).
- `seed-demo-data` — Seed monitored demo resources and engineer ownership.
- `run-tests` — Execute backend, AI service, frontend, contract, and playbook checks.
- `reset-demo-environment` — Destructive reset requiring explicit confirmation flag.
