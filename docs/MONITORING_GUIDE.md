# NightWatch — Monitoring Guide

## 1. Monitoring Architecture

NightWatch separates **raw infrastructure telemetry & visualization** from **incident lifecycle & AI triage**:

- **Prometheus (`prom/prometheus:v2.55.1`):** Scrapes exporters on `nightwatch-internal`, stores 7 days of TSDB data by default, evaluates alert rules, and exposes read-only PromQL query APIs (`http://localhost:9090` locally / `http://prometheus:9090` internally).
- **Node Exporter (`prom/node-exporter:v1.8.2`):** Collects Linux CPU, memory, filesystem, and network metrics for `resource_id="linux-vm-01"`.
- **cAdvisor (`gcr.io/cadvisor/cadvisor:v0.49.1`):** Collects container CPU, memory working set, and network/disk I/O across running containers.
- **Blackbox Exporter (`prom/blackbox-exporter:v0.25.0`):** Executes real HTTP (`http_2xx`) and TCP (`tcp_connect`) availability probes against monitored targets (`demo-nginx` on `http://demo-nginx:8088/healthz` and `demo-mysql` on `demo-mysql:3306`).
- **Alertmanager (`prom/alertmanager:v0.27.0`):** Groups firing and resolved alerts and dispatches authenticated webhooks (`send_resolved: true`) to the Java backend.
- **Grafana (`grafana/grafana:11.3.1`):** Auto-provisions the Prometheus datasource (`infrastructure/grafana/provisioning/datasources/prometheus.yml`) and two dashboards (`infrastructure/grafana/dashboards/`):
  - `NightWatch — Host & Container Health`
  - `NightWatch — Service Availability & Alerts`

## 2. Windows / macOS Docker Desktop Metric Limitations

On **native Linux**, Node Exporter and cAdvisor read the real host kernel, disks, and container layers directly.
On **Windows or macOS Docker Desktop**:
1. `node-exporter` observes CPU, memory, and disk utilization of the **Docker Desktop Linux VM**, not bare-metal Windows/macOS hardware. Read-only virtual mounts (`/parent-distro`, `/run/desktop`, `/usr/lib`, `/mnt/host`) are filtered out in `nightwatch-alerts.yml` via `node_filesystem_readonly == 0`.
2. `cadvisor` (`v0.49.1`) on Docker Desktop 29.x with the containerd image store emits cgroup-level metrics (`/`, `/docker`, `/restricted`) rather than legacy overlay2 per-container `name` labels. Full per-container label attribution works on native Linux Docker with `overlay2`.

## 3. Future Cloud Monitoring Abstraction

All NightWatch backend and AI metric lookups target a `MonitoringProvider` interface (`MONITORING_PROVIDER=prometheus` by default). See [`infrastructure/gcp/README.md`](../infrastructure/gcp/README.md) for the planned Google Cloud Monitoring extension path.
