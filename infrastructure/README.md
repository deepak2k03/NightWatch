# NightWatch Monitoring & Infrastructure (`infrastructure/`)

> **Status:** Planned (Phase 1) — Directory scaffolded in Phase 0.

## Purpose & Responsibilities
Contains all local-first monitoring, alerting, visualization, and isolated demonstration service definitions:
- `prometheus/` — Scrape configs (`prometheus.yml`) and alert rules (`rules/`).
- `alertmanager/` — Alert grouping and authenticated webhook routing (`alertmanager.yml`).
- `grafana/` — Provisioned datasources and infrastructure metric dashboards.
- `exporters/` — Node Exporter, cAdvisor, and Blackbox Exporter configurations.
- `demo-services/` — Monitored Nginx and MySQL demo targets (never used as app DB).
- `gcp/` — Future extension documentation/placeholders for Google Cloud Monitoring (`MonitoringProvider`).

See [`.agents/rules/infrastructure-rules.md`](../.agents/rules/infrastructure-rules.md).
