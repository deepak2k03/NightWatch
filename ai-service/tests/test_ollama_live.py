import os
from pathlib import Path

import httpx
import pytest

from app.clients.java_internal_client import JavaInternalClient
from app.clients.prometheus_client import PrometheusMonitoringProvider
from app.graphs.incident_graph import IncidentAnalysisGraph
from app.llm.provider import OllamaLLMProvider
from app.retrieval.playbook_loader import PlaybookLoader
from app.schemas.analysis import AnalysisStatus, AnalyzeIncidentRequest, Severity
from app.tools.agent_tools import ReadOnlyToolbox

PLAYBOOKS_DIR = Path(__file__).resolve().parents[2] / "playbooks"


@pytest.mark.ollama_integration
@pytest.mark.asyncio
async def test_live_ollama_incident_analysis() -> None:
    base_url = os.getenv("OLLAMA_BASE_URL", "http://127.0.0.1:11434")
    model = os.getenv("OLLAMA_MODEL", "qwen3:4b")
    provider = OllamaLLMProvider(base_url=base_url, model=model, timeout_seconds=75.0)
    if not await provider.is_reachable():
        pytest.skip(f"Ollama not reachable at {base_url}")

    java_client = JavaInternalClient(
        "http://java-backend:8080/internal/v1",
        "token",
        transport=httpx.MockTransport(lambda req: httpx.Response(404)),
    )
    prom = PrometheusMonitoringProvider(
        "http://prometheus:9090",
        transport=httpx.MockTransport(
            lambda req: httpx.Response(200, json={"status": "success", "data": {"result": []}})
        ),
    )
    toolbox = ReadOnlyToolbox(java_client, prom, PlaybookLoader(PLAYBOOKS_DIR))
    graph = IncidentAnalysisGraph(toolbox, provider, max_retries=2)

    req = AnalyzeIncidentRequest(
        incident_id="INC-LIVE-001",
        analysis_id="ANALYSIS-LIVE-001",
        incident_type="SERVICE_DOWN",
        resource_id="demo-nginx",
        severity=Severity.CRITICAL,
        observed_value=0.0,
        threshold=1.0,
        unit="up",
        playbook_id="service_down",
        alert_summary="Blackbox HTTP probe failed on demo-nginx:8088/healthz",
    )
    resp = await graph.run({"request": req, "correlation_id": "live-ollama-test"})
    assert resp.status in (AnalysisStatus.ANALYSIS_COMPLETED, AnalysisStatus.INSUFFICIENT_DATA)
    assert resp.playbook_id == "service_down"
    assert resp.requires_human_intervention is True
    assert len(resp.recommendations) >= 1
