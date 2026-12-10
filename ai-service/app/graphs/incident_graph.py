import logging
from typing import Literal

from langgraph.graph import END, START, StateGraph

from app.graphs.state import IncidentGraphState
from app.guardrails.validator import (
    GuardrailViolationError,
    build_escalation_fallback,
    validate_and_assemble_response,
)
from app.llm.provider import LLMProvider
from app.prompts.incident_analysis import build_analysis_messages
from app.retrieval.playbook_loader import PlaybookNotFoundError
from app.tools.agent_tools import ReadOnlyToolbox

logger = logging.getLogger("nightwatch.ai.graph")


class IncidentAnalysisGraph:
    """Single-agent LangGraph workflow for NightWatch incident analysis."""

    def __init__(
        self,
        toolbox: ReadOnlyToolbox,
        llm_provider: LLMProvider,
        max_retries: int = 2,
    ) -> None:
        self.toolbox = toolbox
        self.llm_provider = llm_provider
        self.max_retries = max(0, max_retries)
        self._compiled = self._build_graph()

    def _build_graph(self):
        builder = StateGraph(IncidentGraphState)

        builder.add_node("validate_incident", self._validate_incident)
        builder.add_node("collect_context", self._collect_context)
        builder.add_node("retrieve_playbook", self._retrieve_playbook)
        builder.add_node("retrieve_metrics", self._retrieve_metrics)
        builder.add_node("analyze_incident", self._analyze_incident)
        builder.add_node("generate_recommendations", self._generate_recommendations)
        builder.add_node("validate_output", self._validate_output)
        builder.add_node("escalate_fallback", self._escalate_fallback)

        builder.add_edge(START, "validate_incident")
        builder.add_edge("validate_incident", "collect_context")
        builder.add_edge("collect_context", "retrieve_playbook")
        builder.add_conditional_edges(
            "retrieve_playbook",
            self._after_playbook,
            {
                "continue": "retrieve_metrics",
                "escalate": "escalate_fallback",
            },
        )
        builder.add_edge("retrieve_metrics", "analyze_incident")
        builder.add_edge("analyze_incident", "generate_recommendations")
        builder.add_edge("generate_recommendations", "validate_output")
        builder.add_conditional_edges(
            "validate_output",
            self._after_validation,
            {
                "valid": END,
                "retry": "generate_recommendations",
                "escalate": "escalate_fallback",
            },
        )
        builder.add_edge("escalate_fallback", END)
        return builder.compile()

    async def run(self, state: IncidentGraphState):
        initial: IncidentGraphState = {
            **state,
            "attempt": 0,
            "max_retries": self.max_retries,
            "llm_error": None,
            "validation_error": None,
        }
        result = await self._compiled.ainvoke(initial)
        return result["response"]

    async def _validate_incident(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        logger.info(
            "Validating incident_id=%s analysis_id=%s type=%s corr=%s",
            req.incident_id,
            req.analysis_id,
            req.incident_type,
            state.get("correlation_id", ""),
        )
        return {"attempt": 0}

    async def _collect_context(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        corr = state.get("correlation_id", "")
        incident_ctx = await self.toolbox.get_incident_details(req.incident_id, corr)
        resource_ctx = await self.toolbox.get_resource_details(req.resource_id, corr)
        history = await self.toolbox.get_incident_history(req.resource_id, corr, limit=5)
        return {
            "incident_context": incident_ctx,
            "resource_context": resource_ctx,
            "incident_history": history,
        }

    async def _retrieve_playbook(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        try:
            pb = self.toolbox.playbook_loader.resolve_for_incident(
                req.incident_type, req.playbook_id
            )
            return {"playbook": pb, "validation_error": None}
        except PlaybookNotFoundError as exc:
            logger.warning("Playbook lookup failed for incident_id=%s: %s", req.incident_id, exc)
            return {"playbook": None, "validation_error": str(exc)}

    def _after_playbook(self, state: IncidentGraphState) -> Literal["continue", "escalate"]:
        return "continue" if state.get("playbook") is not None else "escalate"

    async def _retrieve_metrics(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        metrics = await self.toolbox.get_recent_metrics(req.resource_id)
        health = await self.toolbox.check_resource_health(req.resource_id)
        return {"metrics": metrics, "resource_health": health}

    async def _analyze_incident(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        pb = state["playbook"]
        assert pb is not None
        messages = build_analysis_messages(
            incident_id=req.incident_id,
            incident_type=req.incident_type,
            resource_id=req.resource_id,
            severity=req.severity.value,
            observed_value=req.observed_value,
            threshold=req.threshold,
            unit=req.unit,
            alert_summary=req.alert_summary,
            playbook_id=pb.playbook_id,
            playbook_version=pb.version,
            playbook_content=pb.content,
            metrics={
                "telemetry": state.get("metrics", {}),
                "health": state.get("resource_health", {}),
            },
            history=state.get("incident_history", []),
        )
        return {"prompt_messages": messages}

    async def _generate_recommendations(self, state: IncidentGraphState) -> dict:
        req = state["request"]
        pb = state["playbook"]
        assert pb is not None
        attempt = state.get("attempt", 0) + 1
        messages = state["prompt_messages"]

        if state.get("validation_error"):
            messages = build_analysis_messages(
                incident_id=req.incident_id,
                incident_type=req.incident_type,
                resource_id=req.resource_id,
                severity=req.severity.value,
                observed_value=req.observed_value,
                threshold=req.threshold,
                unit=req.unit,
                alert_summary=req.alert_summary,
                playbook_id=pb.playbook_id,
                playbook_version=pb.version,
                playbook_content=pb.content,
                metrics={
                    "telemetry": state.get("metrics", {}),
                    "health": state.get("resource_health", {}),
                },
                history=state.get("incident_history", []),
                validation_feedback=state["validation_error"],
            )

        try:
            raw = await self.llm_provider.generate_json(messages)
            return {"raw_llm_output": raw, "llm_error": None, "attempt": attempt}
        except Exception as exc:  # noqa: BLE001
            err_msg = f"{type(exc).__name__}: {exc!r}"
            logger.warning(
                "LLM call failed attempt=%d incident_id=%s err=%s",
                attempt,
                req.incident_id,
                err_msg,
            )
            return {
                "raw_llm_output": "",
                "llm_error": err_msg,
                "attempt": attempt,
            }

    async def _validate_output(self, state: IncidentGraphState) -> dict:
        if state.get("llm_error"):
            return {"validation_error": state["llm_error"]}
        req = state["request"]
        pb = state["playbook"]
        assert pb is not None
        try:
            resp = validate_and_assemble_response(
                raw_llm_output=state.get("raw_llm_output", ""),
                request=req,
                playbook=pb,
                model_used=self.llm_provider.model_name,
            )
            return {"response": resp, "validation_error": None}
        except GuardrailViolationError as exc:
            logger.warning(
                "Validation/guardrail failed attempt=%d: %s", state.get("attempt", 0), exc
            )
            return {"validation_error": str(exc)}

    def _after_validation(
        self, state: IncidentGraphState
    ) -> Literal["valid", "retry", "escalate"]:
        if state.get("response") is not None:
            return "valid"
        # Do not burn extra multi-minute timeouts inside the graph if LLM transport failed
        if state.get("llm_error"):
            return "escalate"
        attempt = state.get("attempt", 0)
        max_attempts = 1 + state.get("max_retries", self.max_retries)
        if attempt < max_attempts:
            return "retry"
        return "escalate"

    async def _escalate_fallback(self, state: IncidentGraphState) -> dict:
        reason = state.get("validation_error") or state.get("llm_error") or "Analysis escalated"
        fallback = build_escalation_fallback(
            request=state["request"],
            playbook=state.get("playbook"),
            error_reason=reason,
            model_used=self.llm_provider.model_name,
        )
        return {"response": fallback}
