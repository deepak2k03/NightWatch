# ADR-005: Local-First Open-Source Monitoring with Provider Abstraction

- **Status:** Accepted
- **Context:** NightWatch must run locally at zero cloud cost while keeping a clean architectural path toward future Google Cloud Monitoring integration.
- **Decision:** Standardize MVP monitoring on self-hosted Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, and Grafana, wrapped behind a `MonitoringProvider` interface in Java and Python.
- **Alternatives Considered:** Direct Prometheus HTTP coupling everywhere, or mandatory GCP/Datadog SaaS dependencies.
- **Consequences:** Reproducible zero-cost local monitoring with real host/container/service alerts and an extensible provider boundary (`infrastructure/gcp/`).
- **Trade-offs:** Docker Desktop on Windows/macOS exposes VM-level cAdvisor/Node Exporter metrics rather than bare-metal host metrics; this limitation must be documented clearly.
