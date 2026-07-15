from __future__ import annotations

from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse
from app.schemas.knowledge import KnowledgeCandidate
from app.schemas.question import StructuredQuestion


class FeedbackCollectResponse(BaseResponse):
    sample_id: str
    task_type: str
    persisted: bool = False


class QuestionStructureFeedbackRequest(BaseModel):
    tenant_id: str | None = None
    import_record_id: str | None = None
    question_id: str | None = None
    source_markdown: str | None = None
    source_mineru_json: dict[str, Any] | None = None
    model_output: StructuredQuestion | dict[str, Any] | None = None
    corrected_output: StructuredQuestion | dict[str, Any]
    reviewer_id: str | None = None
    accepted: bool = True
    quality_score: float = Field(default=1.0, ge=0, le=1)
    metadata: dict[str, Any] = Field(default_factory=dict)


class KnowledgeLinkFeedbackRequest(BaseModel):
    tenant_id: str | None = None
    question_id: str | None = None
    question_content: str
    subject: str | None = None
    grade: str | None = None
    exam_type: str | None = None
    model_candidates: list[KnowledgeCandidate] | list[dict[str, Any]] = Field(default_factory=list)
    corrected_knowledge_points: list[KnowledgeCandidate] | list[dict[str, Any]]
    reviewer_id: str | None = None
    accepted: bool = True
    quality_score: float = Field(default=1.0, ge=0, le=1)
    metadata: dict[str, Any] = Field(default_factory=dict)


class RecommendationFeedbackRequest(BaseModel):
    tenant_id: str | None = None
    student_id: str
    session_id: str | None = None
    subject: str | None = None
    grade: str | None = None
    shown_question_ids: list[str] = Field(default_factory=list)
    ranked_question_ids: list[str] = Field(default_factory=list)
    selected_question_id: str | None = None
    answered_question_id: str | None = None
    is_correct: bool | None = None
    answer_duration_seconds: int | None = Field(default=None, ge=0)
    mastery_snapshot: dict[str, Any] = Field(default_factory=dict)
    context: dict[str, Any] = Field(default_factory=dict)
    quality_score: float = Field(default=1.0, ge=0, le=1)
    metadata: dict[str, Any] = Field(default_factory=dict)
