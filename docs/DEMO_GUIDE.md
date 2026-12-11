# NightWatch — Demonstration Guide

> **Safety Notice:** All demo scenarios target strictly isolated demo resources (`nightwatch-demo-nginx` or bounded ephemeral containers capped at `<= 180s`) and require explicit confirmation.  
> **Notification Prerequisites:** To receive real Telegram or Email notifications during demos instead of dev-only `LOGGED_DEV_ONLY` logs, configure providers and resource ownership first per [Notifications Setup & Testing Guide](NOTIFICATIONS_GUIDE.md).

## 1. Automated Live Monitoring → Ollama → UI → Recovery Demo

Run the scripted end-to-end verifier against designated `nightwatch-demo-nginx`:

```powershell
python tests/e2e/verify_live_monitoring_e2e.py
```

What this demonstrates live:
1. Stops `nightwatch-demo-nginx`, causing Blackbox Exporter `probe_success == 0`.
2. Waits for Prometheus `ServiceUnavailable` (`pending` -> `firing`) and Alertmanager webhook delivery to Java `:8080`.
3. Java deduplicates, persists the incident in Cassandra, assigns primary resource owner, and queues processing via LWT lease.
4. Python `ai-service` queries Java internal APIs + Prometheus + local Ollama (`qwen3:4b`) and emits structured `service_down` recommendations (`requires_human_intervention: true`).
5. Java persists `LOGGED_DEV_ONLY` notification and transitions incident to `AWAITING_ENGINEER`.
6. Restores `nightwatch-demo-nginx`, triggering Prometheus recovery detection and automatic transition to `AUTO_CLOSED`.

## 2. Controlled Interactive Fault Injection (`tests/chaos/`)

```powershell
# Trigger demo outage (explicit confirmation required)
.\tests\chaos\run_demo_fault.ps1 -Scenario service-down -ConfirmDemoFault

# Inspect live in NightWatch UI: http://127.0.0.1:5173
# Inspect raw Blackbox & host metrics in Grafana: http://127.0.0.1:3000

# Restore demo target cleanly
.\tests\chaos\run_demo_fault.ps1 -Scenario recover
```

Linux / macOS alternative:
```bash
./tests/chaos/run_demo_fault.sh service-down 150 --yes
./tests/chaos/run_demo_fault.sh recover
```
