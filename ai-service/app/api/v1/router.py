from fastapi import APIRouter, Depends

from app.api.v1 import agents, demo, documents, health, jobs, knowledge, models, questions, recommendations, training, vector
from app.core.security import verify_service_token

api_router = APIRouter()
api_router.include_router(health.router, tags=["health"])
protected = [Depends(verify_service_token)]
api_router.include_router(documents.router, prefix="/documents", tags=["documents"], dependencies=protected)
api_router.include_router(questions.router, prefix="/questions", tags=["questions"], dependencies=protected)
api_router.include_router(knowledge.router, prefix="/knowledge", tags=["knowledge"], dependencies=protected)
api_router.include_router(vector.router, prefix="/vector", tags=["vector"], dependencies=protected)
api_router.include_router(
    recommendations.router,
    prefix="/recommendations",
    tags=["recommendations"],
    dependencies=protected,
)
api_router.include_router(agents.router, prefix="/agents", tags=["agents"], dependencies=protected)
api_router.include_router(jobs.router, prefix="/jobs", tags=["jobs"], dependencies=protected)
api_router.include_router(training.router, prefix="/training", tags=["training"], dependencies=protected)
api_router.include_router(models.router, prefix="/models", tags=["models"], dependencies=protected)
api_router.include_router(demo.router, prefix="/demo", tags=["demo"], dependencies=protected)
