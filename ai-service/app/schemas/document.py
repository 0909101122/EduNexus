from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class ParsedImage(BaseModel):
    url: str
    local_path: str | None = None
    caption: str | None = None


class DocumentParseResponse(BaseResponse):
    task_id: str | None = None
    markdown: str | None = None
    images: list[ParsedImage] = Field(default_factory=list)
    raw_result: dict | None = None
