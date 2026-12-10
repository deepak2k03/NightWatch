---
id: playbook_template
version: 1.0.0
title: Playbook Template
description: Standard template for NightWatch remediation playbooks.
supported_incident_types:
  - EXAMPLE_INCIDENT_TYPE
last_updated: 2026-12-10
---

# Playbook Template

## Trigger Conditions
- Describe the exact Prometheus metric expression, threshold, and sustained duration that trigger this incident type.

## Required Context
- Affected `resource_id`, `observed_value`, `threshold`, `unit`, and recent metric trend.
- Recent incident history and concurrent alerts on the same host or service.

## Diagnostic Steps
1. Read-only inspection step 1.
2. Read-only inspection step 2.

## Approved Remediation Recommendations
1. **[LOW]** Safe, reversible diagnostic or mitigation recommendation with clear rationale.
2. **[MEDIUM]** Service-level mitigation requiring engineer verification.

## Risk Classification
- **LOW:** Read-only inspection, log collection, non-disruptive checks.
- **MEDIUM:** Graceful reload, traffic drain, temporary scaling, log rotation.
- **HIGH:** Process termination, disk cleanup, service restart (requires explicit owner approval).

## Forbidden Actions
- Never run unverified destructive commands (`rm -rf`, `mkfs`, `dd` to block devices, force `kill -9` on database primaries without inspection).
- Never execute autonomous infrastructure changes without human approval.

## Verification Criteria
- Target metric returns below threshold and remains stable for at least 5 minutes.
- Alertmanager delivers `resolved` event or engineer verifies recovery in Grafana.

## Escalation Criteria
- Issue persists after approved diagnostic steps, root cause cannot be determined safely, or business-critical SLA is impacted.
