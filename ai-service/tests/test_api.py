import json
from pathlib import Path

import httpx
from fastapi.testclient import TestClient

from app.clients.java_internal_client import JavaInternalClient
from app.clients.prometheus_client import PrometheusMonitoringProvider
from app.config.settings import Settings
from app.llm.provider import LLMProvider
from app.main import create_app
from app.retrieval.playbook_loader import PlaybookLoader

PLAYBOOKS_DIR = Path(__file__).resolve().parents[2] / "playbooks"


class StubLlm(LLMProvider):
    @property
    def model_name(self) -> str:
        return "stub-model"

    async def generate_json(self, messages) -> str:
        return json.dumps(
            {
                "status": "ANALYSIS_COMPLETED",
                "summary": "demo-nginx health probe failed.",
                "observed_facts": ["Blackbox probe_success is 0."],
                "possible_causes": ["Nginx container stopped or crashed."],
                "recommendations": [
                    {
                        "step": 1,
                        "action": "Check container status and recent logs for demo-nginx.",
                        "risk": "LOW",
                        "reason": "Determine why /healthz stopped responding.",
                    }
                ],
            }
        )

    async def is_reachable(self) -> bool:
        return True


def _build_test_client() -> TestClient:
    cfg = Settings(
        nightwatch_internal_api_token="test-internal-secret",
        playbooks_dir=str(PLAYBOOKS_DIR),
    )
    java_client = JavaInternalClient(
        "http://java-backend:8080/internal/v1",
        "test-internal-secret",
        transport=httpx.MockTransport(lambda req: httpx.Response(200, json=[])),
    )
    prom = PrometheusMonitoringProvider(
        "http://prometheus:9090",
        transport=httpx.MockTransport(
            lambda req: httpx.Response(200, json={"status": "success", "data": {"result": []}})
        ),
    )
    app = create_app(
        settings=cfg,
        llm_provider=StubLlm(),
        playbook_loader=PlaybookLoader(PLAYBOOKS_DIR),
        java_client=java_client,
        monitoring_provider=prom,
    )
    return TestClient(app)


def test_internal_endpoints_require_valid_token() -> None:
    client = _build_test_client()
    r_health = client.get("/internal/v1/health")
    assert r_health.status_code == 401

    r_analyze = client.post("/internal/v1/analyze", json={})
    assert r_analyze.status_code == 401


def test_analyze_endpoint_returns_validated_response_and_correlation_id() -> None:
    client = _build_test_client()
    payload = {
        "incident_id": "INC-20261210-001",
        "analysis_id": "ANALYSIS-001",
        "incident_type": "SERVICE_DOWN",
        "resource_id": "demo-nginx",
        "severity": "CRITICAL",
        "observed_value": 0.0,
        "threshold": 1.0,
        "unit": "up",
        "playbook_id": "service_down",
        "alert_summary": "demo-nginx unreachable",
    }
    resp = client.post(
        "/internal/v1/analyze",
        json=payload,
        headers={
            "X-Internal-Token": "test-internal-secret",
            "X-Correlation-ID": "corr-api-1",
        },
    )
    assert resp.status_code == 200
    assert resp.headers["X-Correlation-ID"] == "corr-api-1"
    body = resp.json()
    assert body["status"] == "ANALYSIS_COMPLETED"
    assert body["playbook_id"] == "service_down"
    assert body["playbook_version"] == "1.0.0"
    assert body["requires_human_intervention"] is True
    assert body["recommendations"][0]["step"] == 1
