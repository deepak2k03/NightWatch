# ADR-001: Monorepo Repository Organization

- **Status:** Accepted
- **Context:** NightWatch combines a React frontend, Java backend, Python AI agent, CQL schemas, Markdown playbooks, monitoring configs, and shared API contracts. Splitting these into separate repositories during MVP development slows contract evolution and cross-service integration testing.
- **Decision:** Use a single monorepo containing `frontend/`, `backend/`, `ai-service/`, `database/`, `playbooks/`, `infrastructure/`, `contracts/`, `tests/`, `scripts/`, and `docs/`.
- **Alternatives Considered:** Multi-repo setup per service with published SDK/contract packages.
- **Consequences:** Contracts, playbooks, and documentation stay synchronized in atomic commits; CI can validate cross-service compatibility in one pipeline.
- **Trade-offs:** Requires disciplined CI path/scope management and clear directory ownership rules so services do not couple via filesystem shortcuts at runtime.
