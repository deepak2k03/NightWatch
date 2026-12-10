# NightWatch — Playbook Authoring Guide

> **Canonical Playbooks Directory:** [`playbooks/`](../playbooks/README.md)  
> **Template:** [`playbooks/templates/playbook_template.md`](../playbooks/templates/playbook_template.md)  
> **Registry:** [`playbooks/registry.json`](../playbooks/registry.json)

## 1. Structure Requirements

Every Markdown remediation playbook under `playbooks/{infrastructure,application,database}/` MUST include:

- Unique `id` and semantic `version` (e.g. `1.0.0`)
- Clear `Title` and `Description`
- Supported incident types (`HIGH_CPU`, `HIGH_DISK`, `SERVICE_DOWN`, etc.)
- Trigger conditions & required context
- Read-only diagnostic steps
- Approved remediation recommendations with explicit `Risk` classification (`LOW`, `MEDIUM`, `HIGH`)
- Forbidden actions (actions agents and operators must avoid without change-control)
- Verification criteria & escalation criteria
- Last updated date

## 2. Authoring Workflow

1. Copy [`playbooks/templates/playbook_template.md`](../playbooks/templates/playbook_template.md) into the appropriate category subdirectory (`infrastructure/`, `application/`, or `database/`).
2. Register the playbook ID, version, file path, category, and `supported_incident_types` in [`playbooks/registry.json`](../playbooks/registry.json).
3. Ensure `AlertNormalizationService` / Prometheus alert labels map the incident type or `playbook_id` cleanly.
4. Validate deterministic retrieval:
   - Run `pytest tests/test_playbook_loader.py` inside `ai-service/`.
   - Confirm `GET /api/v1/playbooks` and `GET /api/v1/playbooks/{id}` return the new playbook cleanly.
   - Check CI registry verification (`.github/workflows/ci.yml`).
