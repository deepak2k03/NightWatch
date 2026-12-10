# Contributing to NightWatch

Thank you for contributing to **NightWatch**. Please follow the engineering standards established in [AGENTS.md](AGENTS.md) and `.agents/rules/`.

## Before You Start

1. Read [AGENTS.md](AGENTS.md) and [docs/DEVELOPMENT_GUIDE.md](docs/DEVELOPMENT_GUIDE.md).
2. Check [docs/IMPLEMENTATION_STATUS.md](docs/IMPLEMENTATION_STATUS.md) and [docs/ROADMAP.md](docs/ROADMAP.md) to align with the active development phase.
3. Ensure your local environment meets the requirements in [docs/LOCAL_SETUP.md](docs/LOCAL_SETUP.md).

## Engineering Expectations

- **Contract-first changes:** Update `contracts/` and `docs/API_REFERENCE.md` before or alongside endpoint changes.
- **Query-first Cassandra changes:** Document query patterns in `docs/CASSANDRA_QUERY_PATTERNS.md` and add idempotent versioned migrations in `database/migrations/` before changing tables.
- **No unverified claims:** Run relevant automated tests and linters locally and report exact results.
- **No secrets:** Never commit `.env`, API tokens, bot tokens, SMTP passwords, or private keys.
- **Documentation sync:** Update `CHANGELOG.md`, affected `docs/` pages, and `docs/IMPLEMENTATION_STATUS.md` in the same change set.
- **ADRs:** Record significant architectural changes as a new ADR under `docs/adr/`.

## Commit & Pull Request Guidelines

- Use clear, scoped Conventional Commits (e.g., `feat(backend): add alertmanager webhook validator`, `docs(adr): record cassandra query design`).
- Keep PRs focused on a single feature, bug fix, or documentation unit.
- Confirm CI checks pass (Java build/tests, Python Ruff/Pytest, Frontend lint/typecheck/build, contract & playbook validation, Compose validation).
