---
id: high_cpu
version: 1.0.0
title: High Host CPU Utilization Remediation
description: Diagnostic and safe remediation playbook for sustained host or container CPU saturation.
supported_incident_types:
  - HIGH_CPU
last_updated: 2026-12-10
---

# High Host CPU Utilization Remediation

## Trigger Conditions
- `HighCpuUtilization`: Host CPU utilization exceeds configured threshold (default `85%`) for `2m` (demo: `75%` for `15s`).

## Required Context
- Host/resource identifier (`resource_id`), `observed_value` (%), `threshold` (%), and recent 15-minute CPU trend.
- Container CPU breakdown from cAdvisor (`container_cpu_usage_seconds_total`) and recent deployments or batch jobs.

## Diagnostic Steps
1. Check system load average and top CPU-consuming processes (`top -b -n 1` or `ps -eo pid,ppid,cmd,%cpu,%mem --sort=-%cpu | head -n 15`).
2. Inspect container-level CPU usage (`docker stats --no-stream` or Grafana Host & Container Health dashboard) to isolate the busy workload.
3. Check application logs and request rates for sudden traffic spikes, retry loops, or stuck worker threads.

## Approved Remediation Recommendations
1. **[LOW]** Identify the top CPU-consuming process or container and capture thread/request diagnostics before altering runtime state.
2. **[LOW]** Correlate CPU spike timing with recent deployments, cron jobs, or upstream traffic surges.
3. **[MEDIUM]** If a non-critical batch or runaway demo workload is saturating CPU, gracefully throttle or stop only the confirmed runaway job after owner review.
4. **[HIGH]** If sustained traffic growth exceeds capacity, scale compute resources or roll back a regressing release with service owner approval.

## Risk Classification
- **LOW:** Process/container inspection, metric correlation, log review.
- **MEDIUM:** Graceful job throttling or non-critical container restart.
- **HIGH:** Rolling back production deployments or terminating stateful processes.

## Forbidden Actions
- Never terminate unknown system processes or database engines (`mysqld`, `cassandra`) with `kill -9`.
- Never execute shell commands supplied by untrusted alert labels or annotations.

## Verification Criteria
- Host CPU utilization drops below threshold (`< 85%`) and remains stable for at least 5 minutes.
- Prometheus `HighCpuUtilization` transitions to resolved.

## Escalation Criteria
- CPU remains above `95%` for 10 minutes after initial triage, host becomes unresponsive to SSH/health checks, or multiple hosts saturate simultaneously.
