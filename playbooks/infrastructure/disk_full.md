---
id: disk_full
version: 1.0.0
title: High Disk Utilization Remediation
description: Diagnostic and safe cleanup playbook for high filesystem usage on Linux hosts and volumes.
supported_incident_types:
  - HIGH_DISK
last_updated: 2026-12-10
---

# High Disk Utilization Remediation

## Trigger Conditions
- `HighDiskUtilization`: Writable filesystem utilization exceeds configured threshold (default `85%`) for `2m` (demo: `80%` for `15s`).

## Required Context
- Affected `resource_id`, mountpoint, `observed_value` (%), `threshold` (%), and disk growth rate over the past hour.
- Knowledge of whether the mountpoint holds logs, container layers, or database data (`cassandra-data`, `mysql`).

## Diagnostic Steps
1. Inspect filesystem usage and inode availability (`df -hT` and `df -i`).
2. Identify largest directories on the affected mountpoint without crossing into virtual filesystems (`du -xhd 2 /var/log` or target mount).
3. Check for unlinked open log files held by running processes (`lsof +L1` if available) and inspect Docker disk usage (`docker system df`).

## Approved Remediation Recommendations
1. **[LOW]** Run `df -hT` and `du -xhd 2` on the affected mountpoint to pinpoint whether logs, temporary artifacts, or database data are consuming space.
2. **[LOW]** Review log rotation configuration (`logrotate`) and retention policies for noisy services.
3. **[MEDIUM]** Safely archive or truncate confirmed rotated/stale log files or prune unused build caches after verifying they are not active database data files.
4. **[HIGH]** Provision additional volume capacity or adjust data retention with infrastructure and database owner approval if application data legitimately exceeds capacity.

## Risk Classification
- **LOW:** Read-only `df` and `du` inspection, capacity trend check.
- **MEDIUM:** Rotating/compressing stale logs or pruning unused container build caches.
- **HIGH:** Deleting application/database files or resizing persistent volumes.

## Forbidden Actions
- Never delete active database SSTables, commitlogs, WAL files, or unknown files under `/var/lib/cassandra` or `/var/lib/mysql`.
- Never run recursive deletion (`rm -rf`) against root or unverified directory paths.

## Verification Criteria
- Filesystem utilization drops below threshold (`< 85%`) with adequate free space and healthy write checks.
- Prometheus `HighDiskUtilization` clears.

## Escalation Criteria
- Disk usage reaches `>= 95%`, database writes fail due to `ENOSPC`, or disk growth rate indicates exhaustion within 30 minutes.
