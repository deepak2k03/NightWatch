#!/usr/bin/env python3
"""Cross-service NightWatch Phase 6 integration & failure-scenario verifier.

Exercises live containers:
  frontend Nginx (:5173) -> java-backend (:8080) -> Cassandra -> ai-service (:8001)
"""

from __future__ import annotations

import json
import os
import sys
import time
import urllib.error
import urllib.request
import uuid
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
FIXTURES = ROOT / "tests" / "fixtures"


def load_env(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.exists():
        return values
    for line in path.read_text(encoding="utf-8").splitlines():
        stripped = line.strip()
        if not stripped or stripped.startswith("#") or "=" not in stripped:
            continue
        key, val = stripped.split("=", 1)
        values[key.strip()] = val.strip()
    return values


ENV = load_env(ROOT / ".env")
BACKEND_URL = os.getenv("NIGHTWATCH_BACKEND_URL", "http://127.0.0.1:8080").rstrip("/")
FRONTEND_URL = os.getenv("NIGHTWATCH_FRONTEND_URL", "http://127.0.0.1:5173").rstrip("/")
ADMIN_EMAIL = ENV.get("NIGHTWATCH_BOOTSTRAP_ADMIN_EMAIL", "admin@nightwatch.local")
ADMIN_PASSWORD = ENV.get("NIGHTWATCH_BOOTSTRAP_ADMIN_PASSWORD", "change-me-bootstrap-admin-password")
WEBHOOK_SECRET = ENV.get("NIGHTWATCH_WEBHOOK_SECRET", "change-me-alertmanager-webhook-token")
INTERNAL_TOKEN = ENV.get("NIGHTWATCH_INTERNAL_API_TOKEN", "change-me-internal-java-python-shared-secret")


def http_call(
    url: str,
    method: str = "GET",
    payload: object | None = None,
    headers: dict[str, str] | None = None,
    timeout: float = 15.0,
) -> tuple[int, str]:
    req_headers = {"Accept": "application/json"}
    if headers:
        req_headers.update(headers)
    data = None
    if payload is not None:
        data = json.dumps(payload).encode("utf-8")
        req_headers["Content-Type"] = "application/json"

    req = urllib.request.Request(url, data=data, headers=req_headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            return resp.status, resp.read().decode("utf-8")
    except urllib.error.HTTPError as err:
        return err.code, err.read().decode("utf-8", errors="replace")


def must_json(url: str, method: str = "GET", payload: object | None = None, headers: dict[str, str] | None = None, expected: int = 200) -> dict | list:
    status, body = http_call(url, method=method, payload=payload, headers=headers)
    assert status == expected, f"{method} {url} expected HTTP {expected}, got {status}: {body}"
    return json.loads(body) if body else {}


def utc_now_iso() -> str:
    return datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")


def login(email: str, password: str) -> tuple[str, dict]:
    resp = must_json(
        f"{BACKEND_URL}/api/v1/auth/login",
        method="POST",
        payload={"email": email, "password": password},
        expected=200,
    )
    assert isinstance(resp, dict)
    return resp["accessToken"], resp["user"]


def ensure_user(admin_hdr: dict[str, str], email: str, full_name: str, password: str, role: str) -> dict:
    users = must_json(f"{BACKEND_URL}/api/v1/users", headers=admin_hdr, expected=200)
    assert isinstance(users, list)
    for user in users:
        if user["email"] == email:
            return user
    created = must_json(
        f"{BACKEND_URL}/api/v1/users",
        method="POST",
        headers=admin_hdr,
        payload={
            "email": email,
            "fullName": full_name,
            "password": password,
            "role": role,
        },
        expected=201,
    )
    assert isinstance(created, dict)
    return created


def find_latest_incident_by_fp(admin_hdr: dict[str, str], resource_id: str, fingerprint: str) -> str:
    page = must_json(
        f"{BACKEND_URL}/api/v1/incidents?resourceId={resource_id}&size=20",
        headers=admin_hdr,
        expected=200,
    )
    assert isinstance(page, dict)
    for item in page["items"]:
        detail = must_json(
            f"{BACKEND_URL}/api/v1/incidents/{item['incidentId']}",
            headers=admin_hdr,
            expected=200,
        )
        assert isinstance(detail, dict)
        if detail["incident"]["fingerprint"] == fingerprint:
            return item["incidentId"]
    raise AssertionError(f"Could not find incident for resource={resource_id} fp={fingerprint}")


def send_resolved(alertname: str, resource_id: str, fingerprint: str, starts_at: str) -> dict:
    payload = {
        "version": "4",
        "receiver": "nightwatch-webhook",
        "status": "resolved",
        "alerts": [
            {
                "status": "resolved",
                "labels": {
                    "alertname": alertname,
                    "severity": "critical",
                    "resource_id": resource_id,
                },
                "annotations": {"summary": f"Recovered {alertname} on {resource_id}"},
                "startsAt": starts_at,
                "endsAt": utc_now_iso(),
                "fingerprint": fingerprint,
            }
        ],
    }
    resp = must_json(
        f"{BACKEND_URL}/api/v1/webhooks/alertmanager",
        method="POST",
        headers={"X-Webhook-Token": WEBHOOK_SECRET},
        payload=payload,
        expected=202,
    )
    assert isinstance(resp, dict)
    return resp


def poll_until_status(admin_hdr: dict[str, str], incident_id: str, target_statuses: set[str], timeout_s: float = 90.0) -> dict:
    deadline = time.monotonic() + timeout_s
    last_detail: dict = {}
    while time.monotonic() < deadline:
        detail = must_json(
            f"{BACKEND_URL}/api/v1/incidents/{incident_id}",
            headers=admin_hdr,
            expected=200,
        )
        assert isinstance(detail, dict)
        last_detail = detail
        if detail["incident"]["status"] in target_statuses:
            return detail
        time.sleep(1.5)
    raise AssertionError(
        f"Timed out waiting for {incident_id} to reach {target_statuses}; last={last_detail.get('incident', {}).get('status')}"
    )


def main() -> int:
    print("[1/6] Testing unauthenticated rejections & RBAC enforcement...")
    code, _ = http_call(f"{BACKEND_URL}/api/v1/incidents")
    assert code == 401, f"Expected 401 without JWT, got {code}"
    code, _ = http_call(
        f"{BACKEND_URL}/api/v1/webhooks/alertmanager",
        method="POST",
        headers={"X-Webhook-Token": "wrong-secret"},
        payload={"version": "4", "status": "firing", "alerts": []},
    )
    assert code == 401, f"Expected 401 with bad webhook token, got {code}"
    code, _ = http_call(
        f"{BACKEND_URL}/internal/v1/resources/demo-nginx",
        headers={"X-Internal-Token": "wrong-internal-secret"},
    )
    assert code == 401, f"Expected 401 with bad internal token, got {code}"

    admin_token, admin_user = login(ADMIN_EMAIL, ADMIN_PASSWORD)
    assert admin_user["role"] == "ADMIN"
    admin_hdr = {"Authorization": f"Bearer {admin_token}"}

    ensure_user(admin_hdr, "e2e-viewer@nightwatch.local", "E2E Viewer", "ViewerPass!2026", "VIEWER")
    ensure_user(admin_hdr, "e2e-engineer@nightwatch.local", "E2E Engineer", "EngineerPass!2026", "ENGINEER")
    viewer_token, _ = login("e2e-viewer@nightwatch.local", "ViewerPass!2026")
    eng_token, _ = login("e2e-engineer@nightwatch.local", "EngineerPass!2026")
    viewer_hdr = {"Authorization": f"Bearer {viewer_token}"}
    eng_hdr = {"Authorization": f"Bearer {eng_token}"}

    code, _ = http_call(
        f"{BACKEND_URL}/api/v1/resources",
        method="POST",
        headers=viewer_hdr,
        payload={
            "resourceId": "forbidden-res",
            "name": "Forbidden",
            "resourceType": "SERVICE",
            "environment": "dev",
            "hostAddress": "http://localhost:9999",
        },
    )
    assert code == 403, f"Expected VIEWER POST /resources -> 403, got {code}"
    code, _ = http_call(f"{BACKEND_URL}/api/v1/audit-logs", headers=eng_hdr)
    assert code == 403, f"Expected ENGINEER GET /audit-logs -> 403, got {code}"

    print("[2/6] Testing multi-alert webhook, duplicate suppression & recovery...")
    now = utc_now_iso()
    fp1 = f"int-multi-1-{uuid.uuid4().hex[:8]}"
    fp2 = f"int-multi-2-{uuid.uuid4().hex[:8]}"
    multi_raw = (FIXTURES / "alertmanager_multi_alert.json").read_text(encoding="utf-8")
    multi_raw = (
        multi_raw.replace("__STARTS_AT__", now)
        .replace("__FINGERPRINT_1__", fp1)
        .replace("__FINGERPRINT_2__", fp2)
    )
    multi_payload = json.loads(multi_raw)

    ack1 = must_json(
        f"{BACKEND_URL}/api/v1/webhooks/alertmanager",
        method="POST",
        headers={"X-Webhook-Token": WEBHOOK_SECRET},
        payload=multi_payload,
        expected=202,
    )
    assert ack1["processedAlerts"] == 2 and ack1["createdIncidents"] == 2, ack1
    ack_dup = must_json(
        f"{BACKEND_URL}/api/v1/webhooks/alertmanager",
        method="POST",
        headers={"X-Webhook-Token": WEBHOOK_SECRET},
        payload=multi_payload,
        expected=202,
    )
    assert ack_dup["createdIncidents"] == 0 and ack_dup["updatedIncidents"] == 2, ack_dup

    inc1 = find_latest_incident_by_fp(admin_hdr, "linux-vm-01", fp1)
    inc2 = find_latest_incident_by_fp(admin_hdr, "linux-vm-01", fp2)
    detail1 = must_json(f"{BACKEND_URL}/api/v1/incidents/{inc1}", headers=admin_hdr, expected=200)
    assert any(ev["eventType"] == "DUPLICATE_ALERT_SUPPRESSED" for ev in detail1["timeline"])

    send_resolved("HighCpuUtilization", "linux-vm-01", fp1, now)
    send_resolved("HighDiskUtilization", "linux-vm-01", fp2, now)
    closed1 = must_json(f"{BACKEND_URL}/api/v1/incidents/{inc1}", headers=admin_hdr, expected=200)
    closed2 = must_json(f"{BACKEND_URL}/api/v1/incidents/{inc2}", headers=admin_hdr, expected=200)
    assert closed1["incident"]["status"] == "AUTO_CLOSED"
    assert closed2["incident"]["status"] == "AUTO_CLOSED"

    print("[3/6] Testing out-of-order / orphan recovery webhook handling...")
    orphan_fp = f"int-orphan-{uuid.uuid4().hex[:8]}"
    orphan_ack = send_resolved("ServiceUnavailable", "demo-nginx", orphan_fp, now)
    assert orphan_ack["createdIncidents"] == 0, orphan_ack
    audits = must_json(f"{BACKEND_URL}/api/v1/audit-logs?limit=25", headers=admin_hdr, expected=200)
    assert any(
        a["eventType"] == "ORPHAN_RECOVERY_IGNORED" and a["incidentId"] == f"UNMATCHED-{orphan_fp}"
        for a in audits
    )

    print("[4/6] Testing unknown/unmapped playbook safe fallback & notification dispatch...")
    fp_missing = f"int-missing-pb-{uuid.uuid4().hex[:8]}"
    missing_raw = (
        (FIXTURES / "alertmanager_missing_playbook.json")
        .read_text(encoding="utf-8")
        .replace("__STARTS_AT__", now)
        .replace("__FINGERPRINT__", fp_missing)
    )
    must_json(
        f"{BACKEND_URL}/api/v1/webhooks/alertmanager",
        method="POST",
        headers={"X-Webhook-Token": WEBHOOK_SECRET},
        payload=json.loads(missing_raw),
        expected=202,
    )
    missing_inc = find_latest_incident_by_fp(admin_hdr, "demo-mysql", fp_missing)
    triaged_detail = poll_until_status(
        admin_hdr,
        missing_inc,
        {"ESCALATED", "AWAITING_ENGINEER", "RECOMMENDATION_READY"},
        timeout_s=150.0,
    )
    assert triaged_detail["incident"]["status"] in {"ESCALATED", "AWAITING_ENGINEER"}
    assert len(triaged_detail["recommendations"]) >= 1
    assert len(triaged_detail["notifications"]) >= 1
    assert triaged_detail["notifications"][0]["deliveryStatus"] == "LOGGED_DEV_ONLY"

    print("[5/6] Testing ENGINEER acknowledge/resolve lifecycle & VIEWER RBAC denial...")
    code, _ = http_call(
        f"{BACKEND_URL}/api/v1/incidents/{missing_inc}/acknowledge",
        method="POST",
        headers=viewer_hdr,
        payload={"note": "Viewer cannot ack"},
    )
    assert code == 403, f"Expected VIEWER acknowledge -> 403, got {code}"

    acked = must_json(
        f"{BACKEND_URL}/api/v1/incidents/{missing_inc}/acknowledge",
        method="POST",
        headers=eng_hdr,
        payload={"note": "Engineer triaging integration test"},
        expected=200,
    )
    assert acked["status"] == "ACKNOWLEDGED"

    resolved = must_json(
        f"{BACKEND_URL}/api/v1/incidents/{missing_inc}/resolve",
        method="POST",
        headers=eng_hdr,
        payload={"resolutionSummary": "Verified service recovery during integration test."},
        expected=200,
    )
    assert resolved["status"] == "RESOLVED"

    final_detail = must_json(f"{BACKEND_URL}/api/v1/incidents/{missing_inc}", headers=admin_hdr, expected=200)
    event_types = {ev["eventType"] for ev in final_detail["timeline"]}
    assert "INCIDENT_ACKNOWLEDGED" in event_types and "INCIDENT_RESOLVED" in event_types

    print("[6/6] Testing frontend Nginx SPA serving & API reverse proxy...")
    status_root, html_root = http_call(f"{FRONTEND_URL}/", headers={"Accept": "text/html"})
    assert status_root == 200 and "NightWatch" in html_root
    status_spa, _ = http_call(f"{FRONTEND_URL}/incidents/{missing_inc}", headers={"Accept": "text/html"})
    assert status_spa == 200
    proxy_summary = must_json(f"{FRONTEND_URL}/api/v1/incidents/summary", headers=eng_hdr, expected=200)
    assert "totalOpen" in proxy_summary

    print("ALL 6 SYSTEM INTEGRATION SUITES PASSED.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
