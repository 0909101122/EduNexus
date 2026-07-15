from fastapi import APIRouter
from fastapi.responses import JSONResponse

from app.core.config import settings
from app.core.model_registry import get_model_readiness
from app.core.readiness import get_component_configuration, is_ready
from app.core.vector_collections import get_vector_collection_plans

router = APIRouter()


@router.get("/health")
async def health_check():
    return {
        "status": "ok",
        "service": settings.app_name,
        "version": settings.app_version,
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


@router.get("/health/live")
async def liveness_check():
    return {"status": "alive", "service": settings.app_name, "version": settings.app_version}


@router.get("/health/ready")
async def readiness_check():
    ready = is_ready()
    payload = {
        "status": "ready" if ready else "not_ready",
        "service": settings.app_name,
        "version": settings.app_version,
        "components": get_component_configuration(),
        "demo_mode_available": True,
    }
    return JSONResponse(status_code=200 if ready else 503, content=payload)
