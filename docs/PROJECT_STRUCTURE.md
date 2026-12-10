# NightWatch — Project Structure

```text
nightwatch/
├── .agents/                    # Antigravity workspace rules & slash-command skills
│   ├── rules/                  # 11 domain & engineering constraint files
│   └── skills/                 # 13 domain skills + 6 workflow skills (SKILL.md)
├── .github/                    # CI/CD workflows (GitHub Actions - Phase 7)
├── ai-service/                 # Python 3.12 FastAPI + LangGraph + Ollama service (Phase 3)
├── backend/                    # Java 21 Spring Boot modular monolith (Phase 2 & 4)
├── contracts/                  # Authoritative OpenAPI specs, JSON Schemas, examples
│   ├── openapi/
│   ├── schemas/
│   └── examples/
├── database/                   # Cassandra 5.x schema, CQL migrations, seeds (Phase 1-2)
├── docs/                       # Architecture, ADRs, diagrams, query patterns, status
│   ├── adr/
│   └── diagrams/
├── frontend/                   # React + TypeScript + Vite dashboard (Phase 5)
├── infrastructure/             # Prometheus, Alertmanager, Grafana, exporters, demos (Phase 1)
├── playbooks/                  # Versioned Markdown remediation playbooks & registry.json
├── scripts/                    # Cross-platform setup, start/stop, DB init, model pull, tests
├── tests/                      # Cross-service integration, E2E, chaos tests & fixtures
├── AGENTS.md                   # Central engineering constitution
├── CHANGELOG.md                # Release & phase changelog
├── CONTRIBUTING.md             # Contribution standards
├── README.md                   # Repository entrypoint
├── SECURITY.md                 # Security policy & reporting
├── .editorconfig               # Cross-IDE formatting conventions
├── .env.example                # Sanitized environment variable template
├── .gitignore                  # Repository exclusions
└── docker-compose.override.example.yml
```

> **Note:** Subdirectories inside `backend/`, `ai-service/`, `frontend/`, `database/`, `playbooks/`, `infrastructure/`, `tests/`, and `scripts/` will be populated strictly in their designated implementation phases to avoid empty placeholder classes.
