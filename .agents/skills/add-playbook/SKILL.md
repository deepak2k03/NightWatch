---
name: add-playbook
description: >-
  End-to-end NightWatch workflow for authoring a new Markdown remediation playbook,
  registering it in playbooks/registry.json, and validating deterministic lookup.
---

# Workflow: Add Playbook

## When to Activate
- Adding a new remediation playbook or updating an existing playbook version (also usable via `/add-playbook`).

## Steps
1. Load the `playbook-authoring` skill and read `playbooks/templates/playbook_template.md`.
2. Create or update the playbook Markdown file under `playbooks/{infrastructure,application,database}/` with all required metadata, diagnostic steps, risk-classified recommendations, forbidden actions, and verification/escalation criteria.
3. Update `playbooks/registry.json` with deterministic `incident_type` mappings and SemVer version.
4. Validate playbook metadata and deterministic retrieval in `ai-service` / `backend` tests.
5. Update `docs/PLAYBOOK_AUTHORING.md` (if schema changed) and `docs/IMPLEMENTATION_STATUS.md`.
