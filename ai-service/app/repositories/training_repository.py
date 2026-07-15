from __future__ import annotations

from uuid import uuid4

from sqlalchemy import select
from sqlalchemy.ext.asyncio import AsyncSession

from app.db.training_models import (
    AiDataset,
    AiEvaluationResult,
    AiModelRegistry,
    AiTrainingJob,
    AiTrainingSample,
)
from app.schemas.training import (
    DatasetBuildRequest,
    EvaluationRequest,
    RegisterModelRequest,
    TrainJobRequest,
    TrainingSample,
)


class TrainingRepository:
    """AI 训练框架持久化仓储。

    该仓储只封装数据库写入/查询，不决定业务流程。
    """

    def __init__(self, session: AsyncSession) -> None:
        self.session = session

    async def create_training_sample(self, sample: TrainingSample) -> AiTrainingSample:
        record = AiTrainingSample(
            id=sample.sample_id or f"sample_{uuid4().hex[:16]}",
            tenant_id=sample.tenant_id,
            task_type=sample.task_type,
            sample_key=sample.sample_id,
            input=sample.input,
            expected_output=sample.expected_output,
            model_output=sample.model_output,
            human_feedback=sample.human_feedback,
            quality_score=sample.quality_score,
            source_type=sample.metadata.get("source_type"),
            source_ref=sample.metadata.get("source_ref"),
            status="ACTIVE",
            metadata_json=sample.metadata,
        )
        self.session.add(record)
        await self.session.flush()
        return record

    async def create_dataset(self, request: DatasetBuildRequest, dataset_id: str) -> AiDataset:
        record = AiDataset(
            id=dataset_id,
            tenant_id=request.tenant_id,
            task_type=request.task_type,
            dataset_name=request.dataset_name,
            source_type=request.source_type,
            source_config=request.source_config,
            filters=request.filters,
            split_config={
                "train": request.train_ratio,
                "validation": request.validation_ratio,
                "test": request.test_ratio,
                "min_quality_score": request.min_quality_score,
            },
            sample_count=0,
            status="PLANNED",
            metadata_json={},
        )
        self.session.add(record)
        await self.session.flush()
        return record

    async def create_training_job(self, request: TrainJobRequest, job_id: str, model_id: str | None) -> AiTrainingJob:
        record = AiTrainingJob(
            id=job_id,
            tenant_id=request.tenant_id,
            task_type=request.task_type,
            dataset_id=request.dataset_id,
            base_model_id=request.base_model_id,
            output_model_name=request.output_model_name,
            output_model_id=model_id,
            training_config=request.training_config,
            evaluation_config=request.evaluation_config,
            status="PLANNED",
            progress=0,
            message="Training job planned in skeleton mode.",
            metadata_json={"auto_register": request.auto_register},
        )
        self.session.add(record)
        await self.session.flush()
        return record

    async def create_evaluation_result(self, request: EvaluationRequest, evaluation_id: str) -> AiEvaluationResult:
        record = AiEvaluationResult(
            id=evaluation_id,
            tenant_id=request.tenant_id,
            task_type=request.task_type,
            model_id=request.model_id,
            dataset_id=request.dataset_id,
            training_job_id=None,
            metrics={metric: 0.0 for metric in request.metrics},
            report={"evaluation_config": request.evaluation_config},
            status="PLANNED",
            metadata_json={},
        )
        self.session.add(record)
        await self.session.flush()
        return record

    async def register_model(self, request: RegisterModelRequest, model_id: str) -> AiModelRegistry:
        record = AiModelRegistry(
            id=f"registry_{uuid4().hex[:16]}",
            model_id=model_id,
            tenant_id=request.tenant_id,
            task_type=request.task_type,
            model_name=request.name,
            version=request.version,
            base_model=request.base_model,
            model_path=request.path,
            status=request.status,
            metrics=request.metrics,
            metadata_json=request.metadata,
        )
        self.session.add(record)
        await self.session.flush()
        return record

    async def list_registered_models(self, tenant_id: str | None = None, task_type: str | None = None) -> list[AiModelRegistry]:
        stmt = select(AiModelRegistry).where(AiModelRegistry.deleted.is_(False))
        if tenant_id is not None:
            stmt = stmt.where(AiModelRegistry.tenant_id == tenant_id)
        if task_type is not None:
            stmt = stmt.where(AiModelRegistry.task_type == task_type)
        result = await self.session.execute(stmt.order_by(AiModelRegistry.created_time.desc()))
        return list(result.scalars().all())
