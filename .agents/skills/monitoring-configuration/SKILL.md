---
name: monitoring-configuration
description: >-
  Use when configuring Prometheus scrape targets, alert rules, Alertmanager webhooks,
  exporters (Node, cAdvisor, Blackbox), Grafana dashboards, or demo targets.
---

# Monitoring Configuration

## When to Activate
- Adding scrape jobs, tuning alert thresholds, updating Alertmanager webhook routing, provisioning Grafana dashboards, or testing real fault detection.

## Required Inputs
- `docs/MONITORING_GUIDE.md` and `docs/ALERT_CONFIGURATION.md`
- Webhook contract (`contracts/examples/alertmanager-webhook.json`)
- `.agents/rules/infrastructure-rules.md`

## Procedure
1. Configure scrape targets in `infrastructure/prometheus/prometheus.yml` (Node Exporter, cAdvisor, Blackbox Exporter, NightWatch backend/AI `/metrics`).
2. Author or update alert rules in `infrastructure/prometheus/rules/` with clear labels (`severity`, `incident_type`, `resource_id`, `service`) and annotations (`summary`, `description`, `observed_value`, `threshold`, `unit`).
3. Keep production-like thresholds configurable and provide documented faster `demo` thresholds without altering core rule structure.
4. Configure Alertmanager (`infrastructure/alertmanager/alertmanager.yml`) with grouping (`group_by`, `group_wait`, `group_interval`, `repeat_interval`), `send_resolved: true`, and webhook auth header matching `NIGHTWATCH_WEBHOOK_SECRET`.
5. Provision Grafana datasources/dashboards as JSON/YAML code under `infrastructure/grafana/provisioning/` (zero manual click-ops).
6. Document Docker Desktop / Windows vs native Linux host-metric caveats in `docs/MONITORING_GUIDE.md`.

## Validation Steps
- Validate Prometheus config & rules (`promtool check config`, `promtool check rules`).
- Validate Alertmanager config (`amtool check-config`).
- Verify `docker compose config` passes cleanly.

## References
- `docs/MONITORING_GUIDE.md`
- `docs/ALERT_CONFIGURATION.md`

## Expected Outputs
- Validated Prometheus/Alertmanager/Grafana configs that fire and resolve real alerts to the Java webhook.
