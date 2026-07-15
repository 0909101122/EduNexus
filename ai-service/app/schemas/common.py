from typing import Any

from pydantic import BaseModel, Field


class BaseResponse(BaseModel):
    success: bool = True
    message: str | None = None


class JobStatusResponse(BaseModel):
    job_id: str
    status: str = Field(description="PENDING/RUNNING/SUCCESS/FAILED/NOT_FOUND")
    message: str | None = None
    result: dict[str, Any] | None = None
