# NightWatch — Read-Only AI Agent Tools

> **Source:** [`ai-service/app/tools/agent_tools.py`](../ai-service/app/tools/agent_tools.py)

All tools exposed to the AI agent via `ReadOnlyToolbox` are strictly **read-only**, enforce ID validation (`SAFE_ID_RE = ^[a-zA-Z0-9_.:/-]{1,128}$`, rejecting `..` path traversal), carry `X-Correlation-ID`, and honor HTTP client timeouts. No tool executes shell commands or modifies Cassandra or monitored infrastructure.

## Tool Catalog

| Tool Name | Upstream Target | Input Schema | Output | Access Boundary |
| :--- | :--- | :--- | :--- | :--- |
| `get_incident_details` | Java `GET /internal/v1/incidents/{incidentId}` | `incident_id: str` | Normalized incident JSON + labels + annotations | Requires `X-Internal-Token` |
| `get_resource_details` | Java `GET /internal/v1/resources/{resourceId}` | `resource_id: str` | Resource metadata + owner roster | Requires `X-Internal-Token` |
| `get_incident_history` | Java `GET /internal/v1/resources/{resourceId}/incidents?limit=N` | `resource_id: str`, `limit: int` | Recent historical incidents on same resource | Read-only bounded history |
| `get_recent_metrics` | Prometheus `/api/v1/query` | `resource_id: str` | CPU, memory, disk, and probe metric snapshots | Read-only Prometheus query API |
| `check_resource_health` | Prometheus `/api/v1/query` (`probe_success`, `up`) | `resource_id: str` | Current availability probe status | Read-only Prometheus query API |
| `get_playbook` | Local [`playbooks/`](../playbooks/README.md) | `playbook_id: str` | Playbook metadata (`version`, `title`) + Markdown body | Read-only filesystem mount |

## Safety & Testing

- Input ID validation runs before any upstream HTTP request (`_validate_id`).
- Unit tests in [`ai-service/tests/test_tools.py`](../ai-service/tests/test_tools.py) verify ID validation, path traversal rejection, and deterministic mocked responses.
