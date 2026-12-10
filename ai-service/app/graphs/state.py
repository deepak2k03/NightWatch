from typing import Any, TypedDict

from app.retrieval.playbook_loader import PlaybookDocument
from app.schemas.analysis import AnalyzeIncidentRequest, AnalyzeIncidentResponse


class IncidentGraphState(TypedDict, total=False):
    request: AnalyzeIncidentRequest
    correlation_id: str
    incident_context: dict[str, Any]
    resource_context: dict[str, Any]
    incident_history: list[dict[str, Any]] | dict[str, Any]
    playbook: PlaybookDocument | None
    metrics: dict[str, Any]
    resource_health: dict[str, Any]
    prompt_messages: list[Any]
    raw_llm_output: str
    llm_error: str | None
    validation_error: str | None
    attempt: int
    max_retries: int
    response: AnalyzeIncidentResponse
