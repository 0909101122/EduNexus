from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class RecommendationCandidateFeatures(BaseModel):
    knowledge_point_ids: list[str] = Field(default_factory=list)
    difficulty_level: int | None = Field(default=None, ge=1, le=5)
    knowledge_gap: float | None = Field(default=None, ge=0.0, le=1.0)
    novelty: float | None = Field(default=None, ge=0.0, le=1.0)
    similarity: float | None = Field(default=None, ge=0.0, le=1.0)
    prerequisite_ready: float | None = Field(default=None, ge=0.0, le=1.0)
    estimated_duration_seconds: int | None = Field(default=None, ge=0)


class RecommendationRankRequest(BaseModel):
    tenant_id: str | None = None
    student_id: str
    subject: str | None = None
    grade: str | None = None
    candidate_question_ids: list[str] = Field(default_factory=list)
    candidate_features: dict[str, RecommendationCandidateFeatures] = Field(default_factory=dict)
    context: dict[str, Any] = Field(default_factory=dict)
    timeout_ms: int = Field(default=300, ge=50, le=3000)


class RecommendationRankResponse(BaseResponse):
    ranked_question_ids: list[str] = Field(default_factory=list)
    scores: dict[str, float] = Field(default_factory=dict)
    score_details: dict[str, dict[str, float]] = Field(default_factory=dict)
    processing_mode: str = "rule_demo"
    fallback_required: bool = False
