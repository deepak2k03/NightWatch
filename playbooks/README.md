# NightWatch Remediation Playbooks (`playbooks/`)

> **Status:** Structure defined in Phase 0; initial playbooks & registry populated in Phase 3.

## Purpose & Responsibilities
Version-controlled Markdown remediation playbooks and deterministic mapping registry (`registry.json`) consumed by both `backend/` and `ai-service/`.

## Subdirectories
- `infrastructure/` — Host/OS playbooks (e.g., `high_cpu.md`, `disk_full.md`).
- `application/` — Service availability playbooks (e.g., `service_down.md`).
- `database/` — Database target playbooks (future/demo).
- `templates/` — Canonical `playbook_template.md`.
- `registry.json` — Deterministic `incident_type` → `{playbook_id, version, path}` mapping.

See [`.agents/skills/playbook-authoring/SKILL.md`](../.agents/skills/playbook-authoring/SKILL.md).
