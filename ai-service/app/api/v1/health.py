from fastapi import APIRouter

from app.core.config import settings
from app.core.model_registry import get_model_readiness
from app.core.vector_collections import get_vector_collection_plans

router = APIRouter()


@router.get("/health")
async def health_check():
    return {
        "status": "ok",
        "service": settings.app_name,
        "env": settings.app_env,
        "llmEnabled": settings.enable_llm,
        "models": get_model_readiness(),
        "vectorCollections": {
            key: {
                "name": plan.name,
                "denseDim": plan.dense_dim,
                "sparseEnabled": plan.sparse_enabled,
            }
            for key, plan in get_vector_collection_plans().items()
        },
    }
