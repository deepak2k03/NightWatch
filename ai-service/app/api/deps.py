import hmac

from fastapi import Header, HTTPException, Request, status


def verify_internal_token(
    request: Request,
    x_internal_token: str | None = Header(default=None, alias="X-Internal-Token"),
) -> str:
    expected = request.app.state.settings.nightwatch_internal_api_token
    if not x_internal_token or not hmac.compare_digest(x_internal_token, expected):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Missing or invalid X-Internal-Token",
        )
    return x_internal_token
