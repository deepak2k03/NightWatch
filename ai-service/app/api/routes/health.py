from fastapi import APIRouter, Depends, Request

from app.api.deps import verify_internal_token

router = APIRouter(prefix="/internal/v1", tags=["Health"])


@router.get("/health")
async def internal_health(
    request: Request,
    _: str = Depends(verify_internal_token),
) -> dict:
    llm_provider = request.app.state.llm_provider
    ollama_ok = await llm_provider.is_reachable()
    return {
        "status": "UP",
        "llm_provider": "ollama",
        "model": llm_provider.model_name,
        "ollama_reachable": ollama_ok,
    }
