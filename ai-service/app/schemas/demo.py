from typing import Any

from pydantic import BaseModel, Field

from app.schemas.agent import AgentRunResponse
from app.schemas.common import BaseResponse
from app.schemas.knowledge import KnowledgeLinkResponse, KnowledgePointInput
from app.schemas.question import QuestionStructureResponse
from app.schemas.recommendation import RecommendationCandidateFeatures, RecommendationRankResponse


class DemoRecommendationCandidate(BaseModel):
    question_id: str
    features: RecommendationCandidateFeatures = Field(default_factory=RecommendationCandidateFeatures)


class DemoRunRequest(BaseModel):
    tenant_id: str | None = None
    student_id: str = "demo-student"
    subject: str | None = None
    grade: str | None = None
    exam_type: str | None = None
    markdown: str | None = None
    mineru_json: dict[str, Any] | None = None
    knowledge_candidates: list[KnowledgePointInput] = Field(default_factory=list)
    recommendation_candidates: list[DemoRecommendationCandidate] = Field(default_factory=list)
    student_profile: dict[str, Any] = Field(default_factory=dict)


class DemoKnowledgeLinkResult(BaseModel):
    source_index: int
    question_content: str
    result: KnowledgeLinkResponse


class DemoRunResponse(BaseResponse):
    processing_mode: str = "rule_demo"
    question_structure: QuestionStructureResponse
    knowledge_links: list[DemoKnowledgeLinkResult] = Field(default_factory=list)
    recommendation: RecommendationRankResponse | None = None
    teacher_report: AgentRunResponse | None = None
    parent_report: AgentRunResponse | None = None
    persistence_payload: dict[str, Any] = Field(default_factory=dict)
    manual_review_required: bool = True
