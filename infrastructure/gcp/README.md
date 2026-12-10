# Google Cloud Monitoring Provider (Future Extension)

> **Status:** Out of scope for MVP (documented extension seam only).

NightWatch abstracts metric queries behind `MonitoringProvider` in both `backend/` and `ai-service/`. In a future cloud-enabled release:

1. Implement `GcpMonitoringProvider` using the Google Cloud Monitoring API (`projects.timeSeries.list`) and Cloud Alerting webhook adapter.
2. Select the provider via `MONITORING_PROVIDER=gcp` (default: `prometheus`) without altering the incident state machine, Cassandra schema, or LangGraph workflow.
