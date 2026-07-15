from __future__ import annotations

from typing import Any, Literal

from pydantic import BaseModel, Field

from app.schemas.common import BaseResponse


TaskType = Literal[
    "question_structuring",
    "knowledge_linking",
    "difficulty_estimation",
    "recommendation_ranking",
    "answer_analysis",
    "teacher_agent",
    "parent_report",
    "intent_classification",
]


DatasetSourceType = Literal[
    "postgres",
    "jsonl",
    "csv",
    "manual_feedback",
    "teacher_corrections",
    "answer_records",
    "external_api",
]


ModelStatus = Literal["DRAFT", "TRAINING", "EVALUATING", "READY", "ACTIVE", "ARCHIVED", "FAILED"]


class TrainingSample(BaseModel):
    """通用训练样本。

    所有任务都抽象成 input -> expected_output，并保留模型输出与人工反馈。
    """

    tenant_id: str | None = None
    task_type: TaskType
    sample_id: str | None = None
    input: dict[str, Any]
    expected_output: dict[str, Any] | None = None
    model_output: dict[str, Any] | None = None
    human_feedback: dict[str, Any] | None = None
    quality_score: float | None = Field(default=None, ge=0, le=1)
    metadata: dict[str, Any] = Field(default_factory=dict)


class TrainingSampleResponse(BaseResponse):
    sample_id: str
    status: str = "ACCEPTED"
    persisted: bool = False


class DatasetBuildRequest(BaseModel):
    tenant_id: str | None = None
    task_type: TaskType
    dataset_name: str
    source_type: DatasetSourceType
    source_config: dict[str, Any] = Field(default_factory=dict)
    filters: dict[str, Any] = Field(default_factory=dict)
    train_ratio: float = Field(default=0.8, ge=0.1, le=0.95)
    validation_ratio: float = Field(default=0.1, ge=0.0, le=0.5)
    test_ratio: float = Field(default=0.1, ge=0.0, le=0.5)
    min_quality_score: float = Field(default=0.0, ge=0, le=1)


class DatasetBuildResponse(BaseResponse):
    dataset_id: str | None = None
    status: str = "PLANNED"
    task_type: TaskType | None = None
    dataset_name: str | None = None
    split_plan: dict[str, float] = Field(default_factory=dict)
    sample_count_estimate: int | None = None
    fallback_required: bool = False


class TrainJobRequest(BaseModel):
    tenant_id: str | None = None
    task_type: TaskType
    dataset_id: str
    base_model_id: str | None = None
    output_model_name: str
    training_config: dict[str, Any] = Field(default_factory=dict)
    evaluation_config: dict[str, Any] = Field(default_factory=dict)
    auto_register: bool = True


class TrainJobResponse(BaseResponse):
    job_id: str
    status: str = "PENDING"
    model_id: str | None = None
    fallback_required: bool = False


class EvaluationRequest(BaseModel):
    tenant_id: str | None = None
    task_type: TaskType
    model_id: str
    dataset_id: str
    metrics: list[str] = Field(default_factory=list)
    evaluation_config: dict[str, Any] = Field(default_factory=dict)


class EvaluationResult(BaseResponse):
    evaluation_id: str
    status: str = "PLANNED"
    model_id: str
    dataset_id: str
    metrics: dict[str, float] = Field(default_factory=dict)
    report: dict[str, Any] = Field(default_factory=dict)
    fallback_required: bool = False


class ModelRegistryEntry(BaseModel):
    model_id: str
    tenant_id: str | None = None
    task_type: TaskType | str
    name: str
    version: str = "0.1.0"
    base_model: str | None = None
    path: str
    status: ModelStatus = "DRAFT"
    metrics: dict[str, float] = Field(default_factory=dict)
    metadata: dict[str, Any] = Field(default_factory=dict)


class RegisterModelRequest(BaseModel):
    tenant_id: str | None = None
    task_type: TaskType
    name: str
    version: str = "0.1.0"
    base_model: str | None = None
    path: str
    status: ModelStatus = "DRAFT"
    metrics: dict[str, float] = Field(default_factory=dict)
    metadata: dict[str, Any] = Field(default_factory=dict)


class RegisterModelResponse(BaseResponse):
    model: ModelRegistryEntry | None = None


class ModelListResponse(BaseResponse):
    models: list[ModelRegistryEntry] = Field(default_factory=list)
