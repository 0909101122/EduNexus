from uuid import uuid4

from app.core.vector_collections import get_collection_name, get_vector_collection_plans
from app.integrations.milvus_client import MilvusVectorStore
from app.schemas.vector import (
    VectorCollectionInitResponse,
    VectorSearchRequest,
    VectorSearchResponse,
    VectorUpsertRequest,
    VectorUpsertResponse,
)
from app.services.embedding_service import EmbeddingService


class VectorService:
    """Milvus 向量服务骨架。

    当前阶段先固定 collection 规划、dense/sparse 约定和降级响应。
    真实实现会在模型权重与 Milvus 初始化完成后接入。
    """

    def __init__(self) -> None:
        self.embedding_service = EmbeddingService()
        self.vector_store = MilvusVectorStore()

    def collection_plans(self) -> dict:
        return {
            key: {
                "name": plan.name,
                "object_type": plan.object_type,
                "dense_dim": plan.dense_dim,
                "sparse_enabled": plan.sparse_enabled,
                "dense_field": plan.dense_field,
                "sparse_field": plan.sparse_field,
                "metadata_field": plan.metadata_field,
            }
            for key, plan in get_vector_collection_plans().items()
        }

    async def init_collections(self) -> VectorCollectionInitResponse:
        collections = self.vector_store.init_collections()
        all_success = all(item.get("success") for item in collections.values())
        return VectorCollectionInitResponse(
            success=all_success,
            message="Milvus collections are ready." if all_success else "Milvus collections are not fully ready.",
            collections=collections,
            fallback_required=not all_success,
        )

    async def upsert(self, request: VectorUpsertRequest) -> VectorUpsertResponse:
        collection_name = get_collection_name(request.object_type)
        if not collection_name:
            return VectorUpsertResponse(
                success=False,
                message=f"Unsupported vector object_type: {request.object_type}",
                fallback_required=True,
            )

        embedding = await self.embedding_service.encode(
            request.text,
            dense_enabled=request.dense_enabled,
            sparse_enabled=request.sparse_enabled,
        )
        if not embedding.model_ready or (embedding.dense_vector is None and embedding.sparse_vector is None):
            return VectorUpsertResponse(
                success=False,
                message=f"{embedding.message} Skip upsert to {collection_name} and let caller fallback.",
                fallback_required=True,
            )

        vector_id = f"{request.object_type}:{request.tenant_id or 'default'}:{request.object_id}:{uuid4().hex[:8]}"
        upsert_result = self.vector_store.upsert(
            collection_name=collection_name,
            vector_id=vector_id,
            tenant_id=request.tenant_id,
            object_id=request.object_id,
            object_type=request.object_type,
            text=request.text,
            dense_vector=embedding.dense_vector,
            sparse_vector=embedding.sparse_vector,
            metadata=request.metadata,
        )
        return VectorUpsertResponse(
            success=bool(upsert_result.get("success")),
            message=str(upsert_result.get("message")),
            vector_id=vector_id if upsert_result.get("success") else None,
            fallback_required=not bool(upsert_result.get("success")),
        )

    async def search(self, request: VectorSearchRequest) -> VectorSearchResponse:
        if request.search_mode not in {"dense", "sparse", "hybrid"}:
            return VectorSearchResponse(
                success=False,
                message=f"Unsupported search_mode: {request.search_mode}",
                results=[],
                fallback_required=True,
            )

        embedding = await self.embedding_service.encode(
            request.query,
            dense_enabled=request.search_mode in {"dense", "hybrid"},
            sparse_enabled=request.search_mode in {"sparse", "hybrid"},
        )
        if not embedding.model_ready or (embedding.dense_vector is None and embedding.sparse_vector is None):
            return VectorSearchResponse(
                success=False,
                message=f"{embedding.message} Vector search is skipped and caller should fallback.",
                results=[],
                fallback_required=True,
            )

        search_result = self.vector_store.search(request=request, embedding=embedding)
        return VectorSearchResponse(
            success=bool(search_result.get("success")),
            message=str(search_result.get("message")),
            results=search_result.get("results", []),
            fallback_required=not bool(search_result.get("success")),
        )
