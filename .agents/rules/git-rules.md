# Git & CI/CD Rules — NightWatch

## Branching & Commits
- Use concise, imperative Conventional Commits: `<type>(<scope>): <summary>` (`feat`, `fix`, `docs`, `chore`, `refactor`, `test`, `ci`).
- Keep commits focused and atomic; do not bundle unrelated refactoring with bug fixes.

## Repository Hygiene
- Never commit `.env`, `.env.local`, build outputs (`target/`, `dist/`), virtualenvs (`.venv/`), `node_modules/`, Cassandra/Prometheus/Grafana volumes, or Ollama weights.
- Verify `.gitignore` covers any newly generated tool caches before staging.

## CI/CD Gates (`.github/workflows/`)
All PRs and main-branch builds must validate:
1. Java compile + JUnit tests (`backend/`).
2. Python `ruff check` + `pytest` (`ai-service/`).
3. Frontend `eslint` + `tsc --noEmit` + `vite build` + `vitest` (`frontend/`).
4. JSON Schema / OpenAPI contract validation (`contracts/`).
5. Playbook metadata & `registry.json` validation (`playbooks/`).
6. `docker compose config` validation & secret scanning.

## Safety Restrictions
- Never run `git push`, create remote repos, publish artifacts, or force-push (`git push --force`) without explicit user authorization.
- Never run destructive `git reset --hard` or `git clean -fdx` without user confirmation.
