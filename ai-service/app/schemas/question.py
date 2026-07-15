from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class QuestionStructureRequest(BaseModel):
    tenant_id: str | None = None
    grade: str | None = None
    subject: str | None = None
    exam_type: str | None = None
    edition: str | None = None
    semester: str | None = None
    markdown: str | None = None
    mineru_json: dict[str, Any] | None = None
    image_urls: list[str] = Field(default_factory=list)
    knowledge_candidates: list[dict[str, Any]] = Field(default_factory=list)


class StructuredQuestion(BaseModel):
    source_index: int | None = None
    question_content: str
    question_type: str | None = None
    options: list[str] = Field(default_factory=list)
    correct_answer: str | list[str] | None = None
    answer_analysis: str | None = None
    knowledge_points: list[dict[str, Any]] = Field(default_factory=list)
    difficulty_level: int | None = Field(default=None, ge=1, le=5)
    estimated_duration_seconds: int | None = None
    confidence: float = Field(default=0.0, ge=0.0, le=1.0)
    needs_review: bool = True
    raw: dict[str, Any] | None = None


class QuestionStructureResponse(BaseResponse):
    questions: list[StructuredQuestion] = Field(default_factory=list)
    processing_mode: str = "rule_demo"
    fallback_required: bool = False
    warnings: list[str] = Field(default_factory=list)
