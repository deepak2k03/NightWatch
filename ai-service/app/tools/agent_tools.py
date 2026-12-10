import re
from typing import Any

from langchain_core.tools import tool

from app.clients.java_internal_client import JavaInternalClient
from app.clients.prometheus_client import MonitoringProvider
from app.retrieval.playbook_loader import PlaybookLoader, PlaybookNotFoundError

SAFE_ID_RE = re.compile(r"^[a-zA-Z0-9_.:/-]{1,128}$")


def _validate_id(value: str, field_name: str) -> str:
    if not value or not SAFE_ID_RE.match(value.strip()):
        raise ValueError(f"Invalid {field_name}: disallowed characters or length")
    if ".." in value:
        raise ValueError(f"Invalid {field_name}: path traversal rejected")
    return value.strip()


class ReadOnlyToolbox:
    """Strictly read-only, schema-validated toolset for incident context retrieval."""

    def __init__(
        self,
        java_client: JavaInternalClient,
        monitoring_provider: MonitoringProvider,
        playbook_loader: PlaybookLoader,
    ) -> None:
        self.java_client = java_client
        self.monitoring_provider = monitoring_provider
        self.playbook_loader = playbook_loader

    async def get_incident_details(self, incident_id: str, correlation_id: str) -> dict[str, Any]:
        safe_id = _validate_id(incident_id, "incident_id")
        return await self.java_client.get_incident(safe_id, correlation_id)

    async def get_resource_details(self, resource_id: str, correlation_id: str) -> dict[str, Any]:
        safe_id = _validate_id(resource_id, "resource_id")
        return await self.java_client.get_resource(safe_id, correlation_id)

    async def get_recent_metrics(self, resource_id: str) -> dict[str, Any]:
        safe_id = _validate_id(resource_id, "resource_id")
        return await self.monitoring_provider.get_recent_metrics(safe_id)

    def get_playbook(self, playbook_id: str) -> dict[str, Any]:
        safe_id = _validate_id(playbook_id, "playbook_id")
        try:
            pb = self.playbook_loader.get_by_id(safe_id)
            return {
                "found": True,
                "playbook_id": pb.playbook_id,
                "version": pb.version,
                "title": pb.title,
                "content": pb.content,
            }
        except PlaybookNotFoundError as exc:
            return {"found": False, "error": str(exc)}

    async def get_incident_history(
        self, resource_id: str, correlation_id: str, limit: int = 5
    ) -> list[dict[str, Any]] | dict[str, Any]:
        safe_id = _validate_id(resource_id, "resource_id")
        return await self.java_client.get_resource_incidents(safe_id, correlation_id, limit=limit)

    async def check_resource_health(self, resource_id: str) -> dict[str, Any]:
        safe_id = _validate_id(resource_id, "resource_id")
        return await self.monitoring_provider.check_resource_health(safe_id)

    def as_langchain_tools(self, correlation_id: str) -> list[Any]:
        """Return LangChain @tool wrappers bound to a specific correlation_id."""
        toolbox = self

        @tool("get_incident_details")
        async def lc_get_incident_details(incident_id: str) -> dict[str, Any]:
            """Retrieve read-only incident details from the NightWatch Java backend."""
            return await toolbox.get_incident_details(incident_id, correlation_id)

        @tool("get_resource_details")
        async def lc_get_resource_details(resource_id: str) -> dict[str, Any]:
            """Retrieve read-only resource metadata and ownership details."""
            return await toolbox.get_resource_details(resource_id, correlation_id)

        @tool("get_recent_metrics")
        async def lc_get_recent_metrics(resource_id: str) -> dict[str, Any]:
            """Query read-only Prometheus metrics for a resource."""
            return await toolbox.get_recent_metrics(resource_id)

        @tool("get_playbook")
        def lc_get_playbook(playbook_id: str) -> dict[str, Any]:
            """Retrieve an approved NightWatch remediation playbook by ID."""
            return toolbox.get_playbook(playbook_id)

        @tool("get_incident_history")
        async def lc_get_incident_history(
            resource_id: str, limit: int = 5
        ) -> list[dict[str, Any]] | dict[str, Any]:
            """Retrieve recent historical incidents for a monitored resource."""
            return await toolbox.get_incident_history(resource_id, correlation_id, limit=limit)

        @tool("check_resource_health")
        async def lc_check_resource_health(resource_id: str) -> dict[str, Any]:
            """Check current Blackbox/Prometheus availability health for a resource."""
            return await toolbox.check_resource_health(resource_id)

        return [
            lc_get_incident_details,
            lc_get_resource_details,
            lc_get_recent_metrics,
            lc_get_playbook,
            lc_get_incident_history,
            lc_check_resource_health,
        ]
