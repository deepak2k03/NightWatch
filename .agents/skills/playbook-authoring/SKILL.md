---
name: playbook-authoring
description: >-
  Use when creating, updating, or validating Markdown remediation playbooks and
  playbooks/registry.json mappings for NightWatch incident types.
---

# Playbook Authoring

## When to Activate
- Adding support for a new incident type or updating diagnostic/remediation steps in `playbooks/`.

## Required Inputs
- Playbook template (`playbooks/templates/playbook_template.md`)
- `playbooks/registry.json`
- `docs/PLAYBOOK_AUTHORING.md`

## Procedure
1. Copy `playbooks/templates/playbook_template.md` into the appropriate category folder (`playbooks/infrastructure/`, `playbooks/application/`, or `playbooks/database/`).
2. Populate all mandatory sections:
   - `id`, `version` (SemVer), `title`, `description`, `supported_incident_types`, `last_updated`.
   - Trigger conditions, required context, diagnostic steps, approved remediation recommendations (with `LOW`/`MEDIUM`/`HIGH` risk tags), forbidden actions, verification criteria, and escalation criteria.
3. Ensure every recommended command is read-only/diagnostic or clearly marked as human-executed (`requires_human_intervention: true`). Never include destructive unguarded commands.
4. Register the playbook and deterministic `incident_type` mapping in `playbooks/registry.json`.
5. Verify both Java backend (`PlaybookRegistry`) and Python `ai-service` (`PlaybookLoader`) can resolve the new ID and version.

## Validation Steps
- Run the playbook metadata & registry validation script/test (`pytest` / CI validator).
- Verify `registry.json` points to existing Markdown files with matching `id` and `version`.

## References
- `docs/PLAYBOOK_AUTHORING.md`
- `playbooks/README.md`

## Expected Outputs
- Schema-valid Markdown playbook file and synchronized `playbooks/registry.json` entry.
