from typing import Any

import httpx


class JavaInternalClient:
    """Read-only authenticated HTTP client for Java backend /internal/v1/* endpoints."""

    def __init__(
        self,
        base_url: str,
        internal_token: str,
        timeout_seconds: float = 5.0,
        transport: httpx.AsyncBaseTransport | None = None,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.internal_token = internal_token
        self.timeout_seconds = timeout_seconds
        self.transport = transport

    def _headers(self, correlation_id: str) -> dict[str, str]:
        return {
            "X-Internal-Token": self.internal_token,
            "X-Correlation-ID": correlation_id,
            "Accept": "application/json",
        }

    async def get_incident(self, incident_id: str, correlation_id: str) -> dict[str, Any]:
        return await self._get_json(f"/incidents/{incident_id}", correlation_id)

    async def get_resource(self, resource_id: str, correlation_id: str) -> dict[str, Any]:
        # Phase 4 implements /internal/v1/resources/{id}; gracefully return unavailable on 404
        return await self._get_json(f"/resources/{resource_id}", correlation_id)

    async def get_resource_incidents(
        self, resource_id: str, correlation_id: str, limit: int = 5
    ) -> list[dict[str, Any]] | dict[str, Any]:
        safe_limit = max(1, min(limit, 20))
        return await self._get_json(
            f"/resources/{resource_id}/incidents?limit={safe_limit}", correlation_id
        )

    async def _get_json(self, path: str, correlation_id: str) -> Any:
        url = f"{self.base_url}{path}"
        try:
            async with httpx.AsyncClient(
                timeout=self.timeout_seconds, transport=self.transport
            ) as client:
                resp = await client.get(url, headers=self._headers(correlation_id))
                if resp.status_code == 404:
                    return {"available": False, "error": "not_found", "status_code": 404}
                if resp.status_code >= 400:
                    return {"available": False, "error": f"http_{resp.status_code}"}
                return resp.json()
        except httpx.HTTPError as exc:
            return {"available": False, "error": type(exc).__name__}
