from fastapi import APIRouter, Depends, Header, Request

from app.api.deps import verify_internal_token
from app.schemas.analysis import AnalyzeIncidentRequest, AnalyzeIncidentResponse

router = APIRouter(prefix="/internal/v1", tags=["AI Analysis"])


@router.post("/analyze", response_model=AnalyzeIncidentResponse)
async def analyze_incident(
    payload: AnalyzeIncidentRequest,
    request: Request,
    _: str = Depends(verify_internal_token),
    x_correlation_id: str = Header(default="", alias="X-Correlation-ID"),
) -> AnalyzeIncidentResponse:
    graph = request.app.state.incident_graph
    return await graph.run(
        {
            "request": payload,
            "correlation_id": x_correlation_id,
        }
    )
