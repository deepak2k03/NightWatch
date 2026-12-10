#!/usr/bin/env python3
"""Live end-to-end monitoring fault & recovery verifier for designated demo-nginx target.

Pipeline verified:
  docker stop nightwatch-demo-nginx
    -> Blackbox Exporter probe_success == 0
    -> Prometheus ServiceUnavailable alert (firing)
    -> Alertmanager webhook -> Java Backend -> Cassandra
    -> Python AI Service + Ollama LLM (ANALYSIS_COMPLETED / AWAITING_ENGINEER)
    -> Notification dispatch (LOGGED_DEV_ONLY)
  docker start nightwatch-demo-nginx
    -> Prometheus resolved -> Alertmanager resolved -> AUTO_CLOSED
"""

from __future__ import annotations

import argparse
import json
import os
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tests" / "integration"))
import verify_system_integration as lib  # noqa: E402

PROMETHEUS_URL = os.getenv("NIGHTWATCH_PROMETHEUS_URL", "http://127.0.0.1:9090").rstrip("/")


def run_docker(args: list[str]) -> str:
    res = subprocess.run(["docker", *args], check=True, capture_output=True, text=True)
    return res.stdout.strip()


def prom_alerts() -> list[dict]:
    with urllib.request.urlopen(f"{PROMETHEUS_URL}/api/v1/alerts", timeout=5) as resp:
        data = json.loads(resp.read().decode("utf-8"))
    return data.get("data", {}).get("alerts", [])


def find_live_demo_nginx_incident(admin_hdr: dict[str, str], since_epoch: float) -> str | None:
    page = lib.must_json(
        f"{lib.BACKEND_URL}/api/v1/incidents?resourceId=demo-nginx&size=10",
        headers=admin_hdr,
        expected=200,
    )
    assert isinstance(page, dict)
    for item in page["items"]:
        if item["incidentType"] != "SERVICE_DOWN":
            continue
        detail = lib.must_json(
            f"{lib.BACKEND_URL}/api/v1/incidents/{item['incidentId']}",
            headers=admin_hdr,
            expected=200,
        )
        assert isinstance(detail, dict)
        inc = detail["incident"]
        # Real Prometheus/Alertmanager alerts carry job label from blackbox-http-demo-nginx
        if inc.get("labels", {}).get("job") == "blackbox-http-demo-nginx" and inc["status"] not in ("RESOLVED", "AUTO_CLOSED"):
            return item["incidentId"]
        # Also detect newly created live alert detected near start time
        _ = since_epoch
    return None


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument(
        "--skip-recover",
        action="store_true",
        help="Leave demo-nginx stopped after AI analysis completes (e.g. for live browser inspection).",
    )
    parser.add_argument(
        "--recover-only",
        metavar="INCIDENT_ID",
        help="Start nightwatch-demo-nginx and wait for INCIDENT_ID to reach AUTO_CLOSED.",
    )
    args = parser.parse_args()

    token, _ = lib.login(lib.ADMIN_EMAIL, lib.ADMIN_PASSWORD)
    admin_hdr = {"Authorization": f"Bearer {token}"}

    if args.recover_only:
        print(f"Restoring nightwatch-demo-nginx and waiting for {args.recover_only} AUTO_CLOSED...")
        run_docker(["start", "nightwatch-demo-nginx"])
        closed = lib.poll_until_status(admin_hdr, args.recover_only, {"AUTO_CLOSED", "RESOLVED"}, timeout_s=150.0)
        print(f"RECOVERY_VERIFIED incidentId={args.recover_only} status={closed['incident']['status']}")
        return 0

    print("Ensuring nightwatch-demo-nginx starts UP...")
    run_docker(["start", "nightwatch-demo-nginx"])
    start_ts = time.time()

    try:
        print("Stopping designated demo target: nightwatch-demo-nginx...")
        run_docker(["stop", "nightwatch-demo-nginx"])

        print("Waiting up to 150s for Prometheus ServiceUnavailable -> Alertmanager -> Java incident...")
        incident_id: str | None = None
        deadline = time.monotonic() + 150.0
        while time.monotonic() < deadline:
            incident_id = find_live_demo_nginx_incident(admin_hdr, start_ts)
            if incident_id:
                break
            alerts = [a for a in prom_alerts() if a.get("labels", {}).get("alertname") == "ServiceUnavailable"]
            states = [a.get("state") for a in alerts]
            print(f"  Prometheus ServiceUnavailable states={states}")
            time.sleep(5)

        assert incident_id is not None, "Timed out waiting for live ServiceUnavailable incident creation"
        print(f"LIVE_INCIDENT_CREATED incidentId={incident_id}")

        print("Waiting up to 180s for Python AI (Ollama) analysis + Notification dispatch...")
        triaged = lib.poll_until_status(
            admin_hdr,
            incident_id,
            {"AWAITING_ENGINEER", "RECOMMENDATION_READY", "ESCALATED"},
            timeout_s=180.0,
        )
        rec = triaged["recommendations"][0] if triaged["recommendations"] else {}
        print(
            f"LIVE_TRIAGE_COMPLETE incidentId={incident_id} status={triaged['incident']['status']} "
            f"aiStatus={rec.get('status')} model={rec.get('modelUsed')} "
            f"playbook={rec.get('playbookId')} notifications={len(triaged['notifications'])}"
        )
        assert triaged["incident"]["status"] == "AWAITING_ENGINEER", (
            f"Expected AWAITING_ENGINEER from live Ollama analysis, got {triaged['incident']['status']} ({rec.get('errorReason')})"
        )
        assert rec.get("status") == "ANALYSIS_COMPLETED"
        assert rec.get("playbookId") == "service_down"
        assert rec.get("requiresHumanIntervention") is True
        assert len(triaged["notifications"]) >= 1

        if args.skip_recover:
            print(f"PAUSED_FOR_INSPECTION incidentId={incident_id}")
            return 0

        print("Restoring nightwatch-demo-nginx and waiting up to 150s for AUTO_CLOSED...")
        run_docker(["start", "nightwatch-demo-nginx"])
        closed = lib.poll_until_status(admin_hdr, incident_id, {"AUTO_CLOSED"}, timeout_s=150.0)
        print(f"LIVE_RECOVERY_COMPLETE incidentId={incident_id} status={closed['incident']['status']}")
        return 0
    except Exception:
        # Always guarantee demo-nginx is restored on unexpected errors unless --skip-recover requested
        if not args.skip_recover:
            subprocess.run(["docker", "start", "nightwatch-demo-nginx"], capture_output=True)
        raise


if __name__ == "__main__":
    sys.exit(main())
