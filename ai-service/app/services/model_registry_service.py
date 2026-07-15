from __future__ import annotations

from uuid import uuid4

from app.core.model_registry import get_model_registry
from app.schemas.training import (
    ModelListResponse,
    ModelRegistryEntry,
    RegisterModelRequest,
    RegisterModelResponse,
)


class ModelRegistryService:
    """模型注册表骨架。

    当前不写数据库，只把本地模型位点和注册请求规范化。
    后续可落 PostgreSQL：model_registry / model_versions / model_deployments。
    """

    async def list_models(self, tenant_id: str | None = None, task_type: str | None = None) -> ModelListResponse:
        models: list[ModelRegistryEntry] = []
        for key, spec in get_model_registry().items():
            if task_type and spec.category != task_type and key != task_type:
                continue
            models.append(
                ModelRegistryEntry(
                    model_id=key,
                    tenant_id=tenant_id,
                    task_type=spec.category,
                    name=key,
                    version="planned",
                    base_model=spec.base_model,
                    path=spec.path,
                    status="READY" if spec.assets_ready else "DRAFT",
                    metrics={},
                    metadata={
                        "purpose": spec.purpose,
                        "assets_ready": spec.assets_ready,
                        "required_for_online_path": spec.required_for_online_path,
                    },
                )
            )
        return ModelListResponse(success=True, message="Model slots listed.", models=models)

    async def register_model(self, request: RegisterModelRequest) -> RegisterModelResponse:
        model = ModelRegistryEntry(
            model_id=f"model_{request.task_type}_{uuid4().hex[:12]}",
            tenant_id=request.tenant_id,
            task_type=request.task_type,
            name=request.name,
            version=request.version,
            base_model=request.base_model,
            path=request.path,
            status=request.status,
            metrics=request.metrics,
            metadata=request.metadata,
        )
        return RegisterModelResponse(
            success=True,
            message="Model registration accepted in skeleton mode. Persistence is not wired yet.",
            model=model,
        )

    async def activate_model(self, model_id: str, tenant_id: str | None = None) -> RegisterModelResponse:
        return RegisterModelResponse(
            success=False,
            message=(
                "Model activation requires persistent registry/deployment table. "
                "Skeleton endpoint is ready but no state was changed."
            ),
            model=ModelRegistryEntry(
                model_id=model_id,
                tenant_id=tenant_id,
                task_type="unknown",
                name=model_id,
                version="unknown",
                path="",
                status="DRAFT",
                metadata={"activation_planned": True},
            ),
        )
