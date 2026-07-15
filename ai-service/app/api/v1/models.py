from fastapi import APIRouter, Query

from app.schemas.training import ModelListResponse, RegisterModelRequest, RegisterModelResponse
from app.services.model_registry_service import ModelRegistryService

router = APIRouter()
model_registry_service = ModelRegistryService()


@router.get("/registry", response_model=ModelListResponse)
async def list_models(
    tenant_id: str | None = Query(default=None),
    task_type: str | None = Query(default=None),
):
    return await model_registry_service.list_models(tenant_id=tenant_id, task_type=task_type)


@router.post("/registry", response_model=RegisterModelResponse)
async def register_model(request: RegisterModelRequest):
    return await model_registry_service.register_model(request)


@router.post("/registry/{model_id}/activate", response_model=RegisterModelResponse)
async def activate_model(model_id: str, tenant_id: str | None = Query(default=None)):
    return await model_registry_service.activate_model(model_id=model_id, tenant_id=tenant_id)
