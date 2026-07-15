from __future__ import annotations

from dataclasses import dataclass

from app.core.config import settings


@dataclass(frozen=True)
class VectorCollectionPlan:
    name: str
    object_type: str
    dense_dim: int
    sparse_enabled: bool
    primary_key: str = "id"
    tenant_field: str = "tenant_id"
    dense_field: str = "dense_vector"
    sparse_field: str = "sparse_vector"
    metadata_field: str = "metadata"


def get_vector_collection_plans() -> dict[str, VectorCollectionPlan]:
    return {
        "question": VectorCollectionPlan(
            name=settings.milvus_question_collection,
            object_type="question",
            dense_dim=settings.dense_vector_dim,
            sparse_enabled=True,
        ),
        "knowledge": VectorCollectionPlan(
            name=settings.milvus_knowledge_collection,
            object_type="knowledge",
            dense_dim=settings.dense_vector_dim,
            sparse_enabled=True,
        ),
        "document_chunk": VectorCollectionPlan(
            name=settings.milvus_document_collection,
            object_type="document_chunk",
            dense_dim=settings.dense_vector_dim,
            sparse_enabled=True,
        ),
    }


def get_collection_name(object_type: str) -> str | None:
    plan = get_vector_collection_plans().get(object_type)
    return plan.name if plan else None
