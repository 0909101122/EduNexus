from typing import Any

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


class VectorUpsertRequest(BaseModel):
    tenant_id: str | None = None
    object_id: str
    object_type: str = Field(description="question/knowledge/document_chunk")
    text: str
    dense_enabled: bool = True
    sparse_enabled: bool = True
    metadata: dict[str, Any] = Field(default_factory=dict)


class VectorUpsertResponse(BaseResponse):
    vector_id: str | None = None
    fallback_required: bool = False


class VectorSearchRequest(BaseModel):
    tenant_id: str | None = None
    query: str
    scenario: str = Field(
        default="similar_question",
        description="similar_question/deduplicate/knowledge_link/document_rag/exam_term_search/mistake_recall",
    )
    search_mode: str = Field(default="hybrid", description="dense/sparse/hybrid")
    top_k: int = Field(default=10, ge=1, le=100)
    candidate_k: int = Field(default=50, ge=1, le=500)
    dense_weight: float | None = Field(default=None, ge=0, le=1)
    sparse_weight: float | None = Field(default=None, ge=0, le=1)
    filters: dict[str, Any] = Field(default_factory=dict)
    rerank: bool = True


class VectorSearchResult(BaseModel):
    object_id: str
    score: float
    dense_score: float | None = None
    sparse_score: float | None = None
    rerank_score: float | None = None
    metadata: dict[str, Any] = Field(default_factory=dict)


class VectorSearchResponse(BaseResponse):
    results: list[VectorSearchResult] = Field(default_factory=list)
    fallback_required: bool = False


class VectorCollectionInitResponse(BaseResponse):
    collections: dict[str, dict[str, Any]] = Field(default_factory=dict)
    fallback_required: bool = False
