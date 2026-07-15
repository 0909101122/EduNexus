from __future__ import annotations

from uuid import uuid4

from app.core.config import settings
from app.schemas.training import (
    DatasetBuildRequest,
    DatasetBuildResponse,
    EvaluationRequest,
    EvaluationResult,
    TrainJobRequest,
    TrainJobResponse,
    TrainingSample,
    TrainingSampleResponse,
)


class TrainingService:
    """通用训练流水线骨架。

    当前阶段只定义任务边界，不执行真实训练：
    数据导入 -> Dataset Builder -> Train Job -> Evaluation -> Model Registry。
    """

    async def collect_sample(self, sample: TrainingSample) -> TrainingSampleResponse:
        sample_id = sample.sample_id or f"sample_{sample.task_type}_{uuid4().hex[:12]}"
        return TrainingSampleResponse(
            success=True,
            message=(
                "Training sample accepted in skeleton mode. "
                "Set AI_TRAINING_PERSISTENCE_ENABLED=true after DB migration to persist samples."
            ),
            sample_id=sample_id,
            status="ACCEPTED",
            persisted=settings.ai_training_persistence_enabled and False,
        )

    async def build_dataset(self, request: DatasetBuildRequest) -> DatasetBuildResponse:
        total = request.train_ratio + request.validation_ratio + request.test_ratio
        if abs(total - 1.0) > 0.001:
            return DatasetBuildResponse(
                success=False,
                message="train_ratio + validation_ratio + test_ratio must equal 1.0.",
                status="FAILED",
                task_type=request.task_type,
                dataset_name=request.dataset_name,
                fallback_required=True,
            )

        dataset_id = f"ds_{request.task_type}_{uuid4().hex[:12]}"
        return DatasetBuildResponse(
            success=True,
            message=(
                "Dataset build job planned. Persistence/ETL backend is not wired yet; "
                "request schema is ready for future implementation."
            ),
            dataset_id=dataset_id,
            status="PLANNED",
            task_type=request.task_type,
            dataset_name=request.dataset_name,
            split_plan={
                "train": request.train_ratio,
                "validation": request.validation_ratio,
                "test": request.test_ratio,
            },
            sample_count_estimate=None,
            fallback_required=False,
        )

    async def create_train_job(self, request: TrainJobRequest) -> TrainJobResponse:
        job_id = f"train_{request.task_type}_{uuid4().hex[:12]}"
        model_id = f"model_{request.task_type}_{uuid4().hex[:12]}" if request.auto_register else None
        return TrainJobResponse(
            success=True,
            message=(
                "Training job accepted as a planned job. Real trainer is not wired yet; "
                "no model weights are downloaded or generated."
            ),
            job_id=job_id,
            status="PLANNED",
            model_id=model_id,
            fallback_required=False,
        )

    async def evaluate(self, request: EvaluationRequest) -> EvaluationResult:
        evaluation_id = f"eval_{request.task_type}_{uuid4().hex[:12]}"
        return EvaluationResult(
            success=True,
            message=(
                "Evaluation job planned. Metric calculators are not wired yet; "
                "result object is reserved for future reports."
            ),
            evaluation_id=evaluation_id,
            status="PLANNED",
            model_id=request.model_id,
            dataset_id=request.dataset_id,
            metrics={metric: 0.0 for metric in request.metrics},
            report={
                "task_type": request.task_type,
                "tenant_id": request.tenant_id,
                "note": "placeholder metrics are zero until evaluator is implemented",
            },
            fallback_required=False,
        )

    async def get_training_plan(self) -> dict:
        return {
            "success": True,
            "pipeline": [
                "collect_feedback",
                "build_dataset",
                "train_or_finetune",
                "evaluate",
                "register_model",
                "activate_or_rollback",
            ],
            "supported_task_types": [
                "question_structuring",
                "knowledge_linking",
                "difficulty_estimation",
                "recommendation_ranking",
                "answer_analysis",
                "teacher_agent",
                "parent_report",
                "intent_classification",
            ],
            "feedback_entrypoints": [
                "POST /api/v1/questions/structure/feedback",
                "POST /api/v1/knowledge/link/feedback",
                "POST /api/v1/recommendations/feedback",
                "POST /api/v1/training/samples",
            ],
            "current_stage": "skeleton_only_no_real_training",
        }
