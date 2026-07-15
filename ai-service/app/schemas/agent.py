from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class AgentRunRequest(BaseModel):
    tenant_id: str | None = None
    user_id: str | None = None
    thread_id: str | None = None
    input: str
    context: dict[str, Any] = Field(default_factory=dict)
    stream: bool = False


class AgentRunResponse(BaseResponse):
    output: str | None = None
    data: dict[str, Any] | None = None
