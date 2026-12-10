# NightWatch — Glossary

| Term | Definition |
| :--- | :--- |
| **Alertmanager** | Prometheus component that deduplicates, groups, and routes alerts via webhook to NightWatch (`POST /api/v1/webhooks/alertmanager`). |
| **Auto-Closed** | Terminal incident state (`AUTO_CLOSED`) when Alertmanager reports recovery before an engineer acknowledges the incident. |
| **Correlation ID (`X-Correlation-ID`)** | Trace identifier propagated across webhook ingestion, Java logs, Cassandra audit events, Python AI analysis, and notification dispatch. |
| **Fingerprint** | Alertmanager's stable hash of an alert's identifying label set, used by NightWatch to deduplicate repeated deliveries of the same active alert. |
| **Lease (Cassandra LWT)** | Time-bounded lock row in `incident_queue_by_bucket` claimed atomically via `IF lease_owner = null` so concurrent backend workers never double-analyze an incident. |
| **LWT (Lightweight Transaction)** | Cassandra Paxos-backed conditional `INSERT`/`UPDATE` (`IF NOT EXISTS`, `IF status = ?`) used selectively for safety-critical state transitions. |
| **Playbook** | Version-controlled Markdown runbook in `playbooks/` containing diagnostics, risk-classified recommendations, forbidden actions, and verification/escalation criteria. |
| **Reconciliation Sweeper** | Scheduled backend task detecting and repairing partial writes across denormalized Cassandra projection tables. |
| **Stale Lease Sweeper** | Scheduled backend task recovering `ANALYZING` incidents whose worker lease expired without completion. |
