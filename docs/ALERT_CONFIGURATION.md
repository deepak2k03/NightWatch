# NightWatch — Alert Configuration

## 1. Initial Alert Rules

NightWatch ships two rule files under [`infrastructure/prometheus/rules/`](../infrastructure/prometheus/rules/):

- **Standard Rules (`nightwatch-alerts.yml`)** — Used by `infrastructure/prometheus/prometheus.yml`.
- **Fast Demo Rules (`nightwatch-alerts.demo.yml`)** — Used by `infrastructure/prometheus/prometheus.demo.yml` for shorter demonstration windows (`15s`).

| Alert Name | `incident_type` | `playbook_id` | Standard Expression & Window | Demo Window |
| :--- | :--- | :--- | :--- | :--- |
| `HighCpuUtilization` | `HIGH_CPU` | `high_cpu` | Host CPU > `85%` for `2m` | `> 75%` for `15s` |
| `ServiceUnavailable` | `SERVICE_DOWN` | `service_down` | Blackbox `probe_success == 0` for `1m` | `15s` |
| `HighDiskUtilization` | `HIGH_DISK` | `disk_full` | Non-tmpfs/overlay disk > `85%` for `2m` | `> 80%` for `15s` |

## 2. Alert Labels & Annotations Contract

Every Prometheus rule includes standardized labels/annotations expected by the Java `collector` module:

- **Labels:** `severity`, `incident_type`, `playbook_id`, `resource_id` (set on scrape job).
- **Annotations:** `summary`, `description`, `observed_value`, `threshold`, `unit`.

## 3. Alertmanager Routing (`infrastructure/alertmanager/alertmanager.yml`)

- **Grouping:** `group_by: ["alertname", "resource_id", "incident_type"]`
- **Timers:** `group_wait: 10s`, `group_interval: 30s`, `repeat_interval: 1h`, `resolve_timeout: 1m`
- **Webhook Receiver:** Sends both `firing` and `resolved` (`send_resolved: true`, max 25 alerts per batch) to `http://host.docker.internal:8080/api/v1/webhooks/alertmanager` with `Authorization: Bearer` read from `/etc/alertmanager/webhook-token` (generated locally by `scripts/setup-local.{ps1,sh}`).
