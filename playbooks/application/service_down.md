---
id: service_down
version: 1.0.0
title: Service Availability Failure Remediation
description: Diagnostic and recovery playbook for failed HTTP or TCP Blackbox availability probes.
supported_incident_types:
  - SERVICE_DOWN
last_updated: 2026-12-10
---

# Service Availability Failure Remediation

## Trigger Conditions
- `ServiceUnavailable`: Blackbox Exporter `probe_success == 0` for `1m` (demo: `15s`).

## Required Context
- Target `resource_id`, probed endpoint/port, `observed_value` (`0`), and recent probe duration/status history.
- Container runtime state (`docker ps`), recent container restarts, and downstream dependency health.

## Diagnostic Steps
1. Check container/service process status and recent exit codes (`docker ps -a` and `docker inspect` state).
2. Inspect recent service logs (`docker logs --tail 100 <service>`) for crash traces, configuration syntax errors, or port bind failures.
3. Verify local endpoint responsiveness (`curl -i` / TCP connect test) and upstream/downstream dependency availability.

## Approved Remediation Recommendations
1. **[LOW]** Check the target service status, recent exit code, and last 100 lines of container/service logs to determine whether the process crashed, stopped, or failed health checks.
2. **[LOW]** Verify network reachability, port bindings, and upstream dependencies (e.g., Cassandra, DNS, upstream APIs).
3. **[MEDIUM]** If the service stopped cleanly or crashed from a transient error and configuration checks pass, perform a controlled service start/restart and monitor `/healthz`.
4. **[HIGH]** If a recent configuration or image change caused startup failure, roll back to the last known good configuration with owner approval.

## Risk Classification
- **LOW:** Status check, log inspection, read-only health/port verification.
- **MEDIUM:** Controlled restart of stateless web/proxy containers (e.g., `demo-nginx`).
- **HIGH:** Configuration rollback or restarting stateful database services without crash-recovery review.

## Forbidden Actions
- Never delete service data volumes to force a restart.
- Never disable health checks or Blackbox probes to silence alerts.

## Verification Criteria
- Blackbox `probe_success` returns to `1` and HTTP `/healthz` or TCP connect succeeds consistently for at least 3 minutes.
- Alertmanager delivers `resolved` webhook or engineer verifies recovery.

## Escalation Criteria
- Service enters crash-loop backoff, fails to recover after one controlled restart, or impacts dependent services.
