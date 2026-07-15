from fastapi import APIRouter

from app.schemas.vector import (
    VectorCollectionInitResponse,
    VectorSearchRequest,
    VectorSearchResponse,
    VectorUpsertRequest,
    VectorUpsertResponse,
)
from app.services.vector_service import VectorService

router = APIRouter()
vector_service = VectorService()


@router.get("/collections")
async def get_vector_collections():
    return {
        "success": True,
        "collections": vector_service.collection_plans(),
    }


@router.post("/collections/init", response_model=VectorCollectionInitResponse)
async def init_vector_collections():
    return await vector_service.init_collections()


@router.post("/questions/upsert", response_model=VectorUpsertResponse)
async def upsert_question_vector(request: VectorUpsertRequest):
    request.object_type = "question"
    return await vector_service.upsert(request)


@router.post("/questions/search-similar", response_model=VectorSearchResponse)
async def search_similar_questions(request: VectorSearchRequest):
    return await vector_service.search(request)


@router.post("/knowledge/upsert", response_model=VectorUpsertResponse)
async def upsert_knowledge_vector(request: VectorUpsertRequest):
    request.object_type = "knowledge"
    return await vector_service.upsert(request)


@router.post("/knowledge/search", response_model=VectorSearchResponse)
async def search_knowledge(request: VectorSearchRequest):
    return await vector_service.search(request)


@router.post("/documents/upsert", response_model=VectorUpsertResponse)
async def upsert_document_chunk_vector(request: VectorUpsertRequest):
    request.object_type = "document_chunk"
    return await vector_service.upsert(request)


@router.post("/documents/search", response_model=VectorSearchResponse)
async def search_document_chunks(request: VectorSearchRequest):
    return await vector_service.search(request)
