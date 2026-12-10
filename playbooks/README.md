# NightWatch Remediation Playbooks (`playbooks/`)

> **Status:** Phase 3 Populated — Initial 3 playbooks (`high_cpu`, `disk_full`, `service_down`), `playbook_template.md`, and `registry.json` validated at startup and in tests.

## Contents
- `registry.json` — Deterministic `incident_type` → `{id, version, path}` catalog.
- `infrastructure/high_cpu.md` (`high_cpu` v1.0.0)
- `infrastructure/disk_full.md` (`disk_full` v1.0.0)
- `application/service_down.md` (`service_down` v1.0.0)
- `templates/playbook_template.md` — Authoring template.

See [`.agents/skills/playbook-authoring/SKILL.md`](../.agents/skills/playbook-authoring/SKILL.md).
