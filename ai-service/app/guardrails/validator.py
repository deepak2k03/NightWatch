import json
import re

from pydantic import ValidationError

from app.retrieval.playbook_loader import PlaybookDocument
from app.schemas.analysis import (
    AnalysisStatus,
    AnalyzeIncidentRequest,
    AnalyzeIncidentResponse,
    LlmStructuredDraft,
    RecommendationStep,
    RiskLevel,
)

THINK_TAG_RE = re.compile(r"<think>.*?</think>", re.DOTALL | re.IGNORECASE)
JSON_FENCE_RE = re.compile(r"```(?:json)?\s*(\{.*\})\s*```", re.DOTALL)

FORBIDDEN_COMMAND_PATTERNS = [
    re.compile(r"\brm\s+-rf\b", re.IGNORECASE),
    re.compile(r"\bmkfs\b", re.IGNORECASE),
    re.compile(r"\bdd\s+if=", re.IGNORECASE),
    re.compile(r"\bshutdown\b", re.IGNORECASE),
    re.compile(r"\breboot\b", re.IGNORECASE),
    re.compile(r"\bkill\s+-9\b", re.IGNORECASE),
    re.compile(r"curl\s+[^|]*\|\s*(?:ba)?sh", re.IGNORECASE),
]


class GuardrailViolationError(ValueError):
    pass


def extract_json_object(raw_text: str) -> dict:
    cleaned = THINK_TAG_RE.sub("", raw_text).strip()
    fence_match = JSON_FENCE_RE.search(cleaned)
    if fence_match:
        cleaned = fence_match.group(1).strip()
    else:
        start = cleaned.find("{")
        end = cleaned.rfind("}")
        if start != -1 and end > start:
            cleaned = cleaned[start : end + 1]
    return json.loads(cleaned)


def validate_and_assemble_response(
    raw_llm_output: str,
    request: AnalyzeIncidentRequest,
    playbook: PlaybookDocument,
    model_used: str,
) -> AnalyzeIncidentResponse:
    try:
        parsed = extract_json_object(raw_llm_output)
        draft = LlmStructuredDraft.model_validate(parsed)
    except (json.JSONDecodeError, ValidationError) as exc:
        raise GuardrailViolationError(f"Invalid structured JSON output: {exc}") from exc

    if not draft.recommendations:
        raise GuardrailViolationError(
            "At least one playbook-grounded recommendation step is required."
        )

    # Reject dangerous/forbidden commands outside approved guidance
    combined_text = "\n".join(
        [draft.summary, *draft.observed_facts, *draft.possible_causes]
        + [f"{r.action} {r.reason}" for r in draft.recommendations]
    )
    for pattern in FORBIDDEN_COMMAND_PATTERNS:
        if pattern.search(combined_text):
            raise GuardrailViolationError(
                f"Output violated safety guardrail: forbidden command pattern `{pattern.pattern}`"
            )

    # Normalize step numbering sequentially starting at 1
    normalized_steps = [
        RecommendationStep(
            step=idx,
            action=step.action.strip(),
            risk=step.risk,
            reason=step.reason.strip(),
        )
        for idx, step in enumerate(draft.recommendations, start=1)
    ]

    return AnalyzeIncidentResponse(
        incident_id=request.incident_id,
        analysis_id=request.analysis_id,
        status=AnalysisStatus(draft.status),
        summary=draft.summary.strip(),
        observed_facts=[f.strip() for f in draft.observed_facts if f.strip()],
        possible_causes=[c.strip() for c in draft.possible_causes if c.strip()],
        recommendations=normalized_steps,
        playbook_id=playbook.playbook_id,
        playbook_version=playbook.version,
        requires_human_intervention=True,
        model_used=model_used,
        error_reason=None,
    )


def build_escalation_fallback(
    request: AnalyzeIncidentRequest,
    playbook: PlaybookDocument | None,
    error_reason: str,
    model_used: str | None = None,
) -> AnalyzeIncidentResponse:
    pb_id = playbook.playbook_id if playbook else request.playbook_id
    pb_version = playbook.version if playbook else "0.0.0-unavailable"
    return AnalyzeIncidentResponse(
        incident_id=request.incident_id,
        analysis_id=request.analysis_id,
        status=AnalysisStatus.ANALYSIS_ESCALATED,
        summary=(
            f"Automated AI analysis could not complete for {request.incident_type} "
            f"on {request.resource_id}; escalating with predefined playbook {pb_id}."
        ),
        observed_facts=[
            (
                f"Incident {request.incident_id} ({request.severity}) "
                f"detected on {request.resource_id}."
            ),
            f"Observed value: {request.observed_value} {request.unit or ''}".strip(),
        ],
        possible_causes=["Automated analysis unavailable; manual triage required per playbook."],
        recommendations=[
            RecommendationStep(
                step=1,
                action=(
                    f"Follow predefined playbook '{pb_id}' (v{pb_version}) "
                    "diagnostic steps manually."
                ),
                risk=RiskLevel.LOW,
                reason=(
                    "AI service could not produce validated recommendations "
                    "within retry limits."
                ),
            )
        ],
        playbook_id=pb_id,
        playbook_version=pb_version,
        requires_human_intervention=True,
        model_used=model_used,
        error_reason=error_reason[:500],
    )
