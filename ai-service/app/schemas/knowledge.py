from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class KnowledgePointInput(BaseModel):
    knowledge_point_id: str
    name: str
    keywords: list[str] = Field(default_factory=list)
    aliases: list[str] = Field(default_factory=list)
    subject: str | None = None
    grade: str | None = None
    metadata: dict[str, Any] = Field(default_factory=dict)


class KnowledgeLinkRequest(BaseModel):
    tenant_id: str | None = None
    question_id: str | None = None
    question_content: str
    subject: str | None = None
    grade: str | None = None
    exam_type: str | None = None
    candidate_limit: int = Field(default=10, ge=1, le=50)
    knowledge_candidates: list[KnowledgePointInput] = Field(default_factory=list)


class KnowledgeCandidate(BaseModel):
    knowledge_point_id: str
    name: str
    score: float
    is_primary: bool = False
    reason: str | None = None


class KnowledgeLinkResponse(BaseResponse):
    candidates: list[KnowledgeCandidate] = Field(default_factory=list)
    processing_mode: str = "keyword_rule_demo"
    requires_manual_review: bool = True
