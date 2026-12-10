from pathlib import Path

import httpx
import pytest

from app.clients.java_internal_client import JavaInternalClient
from app.clients.prometheus_client import PrometheusMonitoringProvider
from app.retrieval.playbook_loader import PlaybookLoader
from app.tools.agent_tools import ReadOnlyToolbox

PLAYBOOKS_DIR = Path(__file__).resolve().parents[2] / "playbooks"


@pytest.mark.asyncio
async def test_readonly_tools_validate_arguments_and_handle_http_errors() -> None:
    def java_handler(request: httpx.Request) -> httpx.Response:
        assert request.headers["X-Internal-Token"] == "secret-token"
        if request.url.path == "/internal/v1/incidents/INC-1":
            return httpx.Response(200, json={"incidentId": "INC-1", "status": "ANALYZING"})
        if request.url.path.startswith("/internal/v1/resources/"):
            return httpx.Response(404, json={"message": "not found"})
        return httpx.Response(500)

    def prom_handler(request: httpx.Request) -> httpx.Response:
        query = request.url.params.get("query", "")
        if "probe_success" in query:
            return httpx.Response(
                200, json={"status": "success", "data": {"result": [{"value": [1, "1"]}]}}
            )
        return httpx.Response(
            200, json={"status": "success", "data": {"result": [{"value": [1, "87.5"]}]}}
        )

    java_client = JavaInternalClient(
        "http://java-backend:8080/internal/v1",
        "secret-token",
        transport=httpx.MockTransport(java_handler),
    )
    prom_client = PrometheusMonitoringProvider(
        "http://prometheus:9090",
        transport=httpx.MockTransport(prom_handler),
    )
    toolbox = ReadOnlyToolbox(java_client, prom_client, PlaybookLoader(PLAYBOOKS_DIR))

    inc = await toolbox.get_incident_details("INC-1", "corr-1")
    assert inc["incidentId"] == "INC-1"

    res = await toolbox.get_resource_details("demo-nginx", "corr-1")
    assert res["available"] is False
    assert res["status_code"] == 404

    metrics = await toolbox.get_recent_metrics("linux-vm-01")
    assert metrics["cpu_utilization_percent"] == 87.5
    assert metrics["probe_success"] == 1.0

    health = await toolbox.check_resource_health("demo-nginx")
    assert health["healthy"] is True

    pb = toolbox.get_playbook("high_cpu")
    assert pb["found"] is True
    assert pb["version"] == "1.0.0"

    assert len(toolbox.as_langchain_tools("corr-1")) == 6

    with pytest.raises(ValueError):
        await toolbox.get_incident_details("../secret", "corr-1")
    with pytest.raises(ValueError):
        await toolbox.get_recent_metrics('bad"label')
