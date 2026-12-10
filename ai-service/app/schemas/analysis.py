from datetime import datetime
from enum import StrEnum
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


class Severity(StrEnum):
    CRITICAL = "CRITICAL"
    HIGH = "HIGH"
    WARNING = "WARNING"
    INFO = "INFO"


class AnalysisStatus(StrEnum):
    ANALYSIS_COMPLETED = "ANALYSIS_COMPLETED"
    INSUFFICIENT_DATA = "INSUFFICIENT_DATA"
    ANALYSIS_ESCALATED = "ANALYSIS_ESCALATED"


class RiskLevel(StrEnum):
    LOW = "LOW"
    MEDIUM = "MEDIUM"
    HIGH = "HIGH"


class AnalyzeIncidentRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    incident_id: str = Field(min_length=1, max_length=128)
    analysis_id: str = Field(min_length=1, max_length=128)
    incident_type: str = Field(min_length=1, max_length=64)
    resource_id: str = Field(min_length=1, max_length=128)
    severity: Severity
    observed_value: float | None = None
    threshold: float | None = None
    unit: str | None = Field(default=None, max_length=32)
    playbook_id: str = Field(min_length=1, max_length=64)
    alert_summary: str | None = Field(default=None, max_length=1000)
    detected_at: datetime | None = None


class RecommendationStep(BaseModel):
    model_config = ConfigDict(extra="forbid")

    step: int = Field(ge=1)
    action: str = Field(min_length=1, max_length=500)
    risk: RiskLevel
    reason: str = Field(min_length=1, max_length=500)


class AnalyzeIncidentResponse(BaseModel):
    model_config = ConfigDict(extra="forbid")

    incident_id: str = Field(min_length=1)
    analysis_id: str = Field(min_length=1)
    status: AnalysisStatus
    summary: str = Field(min_length=1, max_length=2000)
    observed_facts: list[str] = Field(default_factory=list)
    possible_causes: list[str] = Field(default_factory=list)
    recommendations: list[RecommendationStep] = Field(default_factory=list)
    playbook_id: str = Field(min_length=1)
    playbook_version: str = Field(min_length=1)
    requires_human_intervention: Literal[True] = True
    model_used: str | None = None
    error_reason: str | None = Field(default=None, max_length=500)


class LlmStructuredDraft(BaseModel):
    """Structured schema requested directly from the LLM before final assembly."""

    model_config = ConfigDict(extra="ignore")

    status: Literal["ANALYSIS_COMPLETED", "INSUFFICIENT_DATA"] = "ANALYSIS_COMPLETED"
    summary: str = Field(min_length=1, max_length=2000)
    observed_facts: list[str] = Field(default_factory=list)
    possible_causes: list[str] = Field(default_factory=list)
    recommendations: list[RecommendationStep] = Field(default_factory=list)
