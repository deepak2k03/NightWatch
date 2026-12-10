import re
from abc import ABC, abstractmethod
from typing import Any

import httpx

SAFE_LABEL_RE = re.compile(r"^[a-zA-Z0-9_.:/-]{1,128}$")


class MonitoringProvider(ABC):
    """Provider abstraction allowing Prometheus replacement (e.g., GCP Monitoring) later."""

    @abstractmethod
    async def get_recent_metrics(self, resource_id: str) -> dict[str, Any]:
        raise NotImplementedError

    @abstractmethod
    async def check_resource_health(self, resource_id: str) -> dict[str, Any]:
        raise NotImplementedError


class PrometheusMonitoringProvider(MonitoringProvider):
    """Read-only Prometheus HTTP query client."""

    def __init__(
        self,
        base_url: str,
        timeout_seconds: float = 5.0,
        transport: httpx.AsyncBaseTransport | None = None,
    ) -> None:
        self.base_url = base_url.rstrip("/")
        self.timeout_seconds = timeout_seconds
        self.transport = transport

    def _sanitize_resource_id(self, resource_id: str) -> str:
        if not SAFE_LABEL_RE.match(resource_id):
            raise ValueError("Invalid resource_id characters")
        return resource_id

    async def _query_instant(self, promql: str) -> float | None:
        try:
            async with httpx.AsyncClient(
                timeout=self.timeout_seconds, transport=self.transport
            ) as client:
                resp = await client.get(
                    f"{self.base_url}/api/v1/query", params={"query": promql}
                )
                if resp.status_code != 200:
                    return None
                data = resp.json()
                results = data.get("data", {}).get("result", [])
                if not results:
                    return None
                return round(float(results[0]["value"][1]), 3)
        except (httpx.HTTPError, KeyError, ValueError, TypeError):
            return None

    async def get_recent_metrics(self, resource_id: str) -> dict[str, Any]:
        rid = self._sanitize_resource_id(resource_id)
        cpu = await self._query_instant(
            f'100 - (avg(rate(node_cpu_seconds_total{{resource_id="{rid}",mode="idle"}}[1m]))'
            " * 100)"
        )
        mem = await self._query_instant(
            f'(1 - (node_memory_MemAvailable_bytes{{resource_id="{rid}"}} / '
            f'node_memory_MemTotal_bytes{{resource_id="{rid}"}})) * 100'
        )
        fs_filter = (
            f'resource_id="{rid}",fstype!~"tmpfs|overlay|squashfs",'
            'mountpoint!~"/parent-distro.*|/run/desktop.*|/usr/lib.*|/mnt/host.*"'
        )
        disk = await self._query_instant(
            f"max((1 - (node_filesystem_avail_bytes{{{fs_filter}}} / "
            f"node_filesystem_size_bytes{{{fs_filter}}})) * 100 "
            "and on (instance, device, mountpoint) (node_filesystem_readonly == 0))"
        )
        probe = await self._query_instant(f'probe_success{{resource_id="{rid}"}}')
        return {
            "provider": "prometheus",
            "resource_id": rid,
            "cpu_utilization_percent": cpu,
            "memory_utilization_percent": mem,
            "disk_utilization_percent": disk,
            "probe_success": probe,
        }

    async def check_resource_health(self, resource_id: str) -> dict[str, Any]:
        rid = self._sanitize_resource_id(resource_id)
        probe = await self._query_instant(f'probe_success{{resource_id="{rid}"}}')
        up_val = await self._query_instant(f'up{{resource_id="{rid}"}}')
        healthy = True
        if probe is not None:
            healthy = probe >= 1.0
        elif up_val is not None:
            healthy = up_val >= 1.0
        else:
            healthy = None  # type: ignore[assignment]
        return {
            "resource_id": rid,
            "healthy": healthy,
            "probe_success": probe,
            "scrape_up": up_val,
        }
