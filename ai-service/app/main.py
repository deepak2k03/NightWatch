import logging
from contextlib import asynccontextmanager

from fastapi import FastAPI, Request
from fastapi.responses import JSONResponse

from app.api.routes.analyze import router as analyze_router
from app.api.routes.health import router as health_router
from app.clients.java_internal_client import JavaInternalClient
from app.clients.prometheus_client import PrometheusMonitoringProvider
from app.config.settings import Settings, get_settings
from app.graphs.incident_graph import IncidentAnalysisGraph
from app.llm.provider import OllamaLLMProvider
from app.retrieval.playbook_loader import PlaybookLoader
from app.tools.agent_tools import ReadOnlyToolbox


def configure_logging(level: str) -> None:
    logging.basicConfig(
        level=getattr(logging, level.upper(), logging.INFO),
        format='{"time":"%(asctime)s","level":"%(levelname)s","logger":"%(name)s","msg":"%(message)s"}',
    )


def create_app(
    settings: Settings | None = None,
    llm_provider=None,
    playbook_loader: PlaybookLoader | None = None,
    java_client: JavaInternalClient | None = None,
    monitoring_provider: PrometheusMonitoringProvider | None = None,
) -> FastAPI:
    cfg = settings or get_settings()
    configure_logging(cfg.log_level)

    loader = playbook_loader or PlaybookLoader(cfg.playbooks_dir)
    j_client = java_client or JavaInternalClient(
        base_url=cfg.java_internal_base_url,
        internal_token=cfg.nightwatch_internal_api_token,
        timeout_seconds=cfg.java_client_timeout_seconds,
    )
    mon = monitoring_provider or PrometheusMonitoringProvider(
        base_url=cfg.prometheus_base_url,
        timeout_seconds=cfg.prometheus_timeout_seconds,
    )
    provider = llm_provider or OllamaLLMProvider(
        base_url=cfg.ollama_base_url,
        model=cfg.ollama_model,
        temperature=cfg.ollama_temperature,
        timeout_seconds=cfg.ollama_request_timeout_seconds,
    )
    toolbox = ReadOnlyToolbox(j_client, mon, loader)
    graph = IncidentAnalysisGraph(
        toolbox=toolbox,
        llm_provider=provider,
        max_retries=cfg.max_validation_retries,
    )

    @asynccontextmanager
    async def lifespan(application: FastAPI):
        application.state.settings = cfg
        application.state.llm_provider = provider
        application.state.playbook_loader = loader
        application.state.incident_graph = graph
        yield

    application = FastAPI(
        title="NightWatch Python AI Agent Service",
        version="0.1.0",
        docs_url=None if cfg.nightwatch_env.lower() == "prod" else "/docs",
        redoc_url=None,
        lifespan=lifespan,
    )
    application.state.settings = cfg
    application.state.llm_provider = provider
    application.state.playbook_loader = loader
    application.state.incident_graph = graph

    @application.middleware("http")
    async def correlation_middleware(request: Request, call_next):
        corr_id = request.headers.get("X-Correlation-ID", "")
        response = await call_next(request)
        if corr_id:
            response.headers["X-Correlation-ID"] = corr_id
        return response

    @application.get("/health", include_in_schema=False)
    async def liveness():
        return JSONResponse({"status": "UP"})

    application.include_router(analyze_router)
    application.include_router(health_router)
    return application


app = create_app()
