import secrets

from fastapi import Header, HTTPException

from app.core.config import settings


async def verify_service_token(
    x_service_token: str | None = Header(default=None, alias="X-Service-Token"),
) -> None:
    """可选的服务间认证。

    默认由 Spring Boot 承担用户认证。配置 AI_SERVICE_TOKEN 后，除健康检查外的
    AI 接口必须携带相同的 X-Service-Token。
    """

    expected = settings.ai_service_token
    if not expected:
        return
    if not x_service_token or not secrets.compare_digest(x_service_token, expected):
        raise HTTPException(status_code=401, detail="Invalid AI service token.")
