from __future__ import annotations

from datetime import datetime
from decimal import Decimal
from typing import Any

from sqlalchemy import Boolean, DateTime, ForeignKey, Integer, Numeric, String, Text, UniqueConstraint, func
from sqlalchemy.dialects.postgresql import JSONB
from sqlalchemy.orm import Mapped, mapped_column

from app.db.base import Base


class TimestampMixin:
    created_by: Mapped[str | None] = mapped_column(String(100))
    created_time: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())
    updated_by: Mapped[str | None] = mapped_column(String(100))
    updated_time: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now(), onupdate=func.now())
    deleted: Mapped[bool] = mapped_column(Boolean, default=False, server_default="false")


class AiTrainingSample(Base, TimestampMixin):
    __tablename__ = "ai_training_sample"
    __table_args__ = {"schema": "business"}

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    sample_key: Mapped[str | None] = mapped_column(String(200))
    input: Mapped[dict[str, Any]] = mapped_column(JSONB)
    expected_output: Mapped[dict[str, Any] | None] = mapped_column(JSONB)
    model_output: Mapped[dict[str, Any] | None] = mapped_column(JSONB)
    human_feedback: Mapped[dict[str, Any] | None] = mapped_column(JSONB)
    quality_score: Mapped[Decimal | None] = mapped_column(Numeric(5, 4))
    source_type: Mapped[str | None] = mapped_column(String(100))
    source_ref: Mapped[str | None] = mapped_column(String(200))
    status: Mapped[str] = mapped_column(String(50), default="ACTIVE")
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)


class AiDataset(Base, TimestampMixin):
    __tablename__ = "ai_dataset"
    __table_args__ = {"schema": "business"}

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    dataset_name: Mapped[str] = mapped_column(String(200))
    source_type: Mapped[str] = mapped_column(String(100))
    source_config: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    filters: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    split_config: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    sample_count: Mapped[int] = mapped_column(Integer, default=0)
    status: Mapped[str] = mapped_column(String(50), default="PLANNED")
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)


class AiDatasetSample(Base):
    __tablename__ = "ai_dataset_sample"
    __table_args__ = (
        UniqueConstraint("dataset_id", "sample_id", name="uk_ai_dataset_sample_unique"),
        {"schema": "business"},
    )

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    dataset_id: Mapped[str] = mapped_column(String(50), ForeignKey("business.ai_dataset.id", ondelete="CASCADE"))
    sample_id: Mapped[str] = mapped_column(String(50), ForeignKey("business.ai_training_sample.id", ondelete="CASCADE"))
    split: Mapped[str] = mapped_column(String(50))
    weight: Mapped[Decimal] = mapped_column(Numeric(8, 4), default=1)
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)
    created_time: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=func.now())


class AiTrainingJob(Base, TimestampMixin):
    __tablename__ = "ai_training_job"
    __table_args__ = {"schema": "business"}

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    dataset_id: Mapped[str | None] = mapped_column(String(50), ForeignKey("business.ai_dataset.id", ondelete="SET NULL"))
    base_model_id: Mapped[str | None] = mapped_column(String(100))
    output_model_name: Mapped[str] = mapped_column(String(200))
    output_model_id: Mapped[str | None] = mapped_column(String(100))
    training_config: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    evaluation_config: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    status: Mapped[str] = mapped_column(String(50), default="PENDING")
    progress: Mapped[Decimal] = mapped_column(Numeric(5, 4), default=0)
    message: Mapped[str | None] = mapped_column(Text)
    started_time: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    finished_time: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)


class AiEvaluationResult(Base, TimestampMixin):
    __tablename__ = "ai_evaluation_result"
    __table_args__ = {"schema": "business"}

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    model_id: Mapped[str] = mapped_column(String(100), index=True)
    dataset_id: Mapped[str | None] = mapped_column(String(50), ForeignKey("business.ai_dataset.id", ondelete="SET NULL"))
    training_job_id: Mapped[str | None] = mapped_column(String(50), ForeignKey("business.ai_training_job.id", ondelete="SET NULL"))
    metrics: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    report: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    status: Mapped[str] = mapped_column(String(50), default="PLANNED")
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)


class AiModelRegistry(Base, TimestampMixin):
    __tablename__ = "ai_model_registry"
    __table_args__ = (
        UniqueConstraint("model_id", "version", name="uk_ai_model_registry_model_version"),
        {"schema": "business"},
    )

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    model_id: Mapped[str] = mapped_column(String(100), index=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    model_name: Mapped[str] = mapped_column(String(200))
    version: Mapped[str] = mapped_column(String(100), default="0.1.0")
    base_model: Mapped[str | None] = mapped_column(String(200))
    model_path: Mapped[str] = mapped_column(String(500))
    status: Mapped[str] = mapped_column(String(50), default="DRAFT")
    metrics: Mapped[dict[str, Any]] = mapped_column(JSONB, default=dict)
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)


class AiModelDeployment(Base, TimestampMixin):
    __tablename__ = "ai_model_deployment"
    __table_args__ = {"schema": "business"}

    id: Mapped[str] = mapped_column(String(50), primary_key=True)
    tenant_id: Mapped[str | None] = mapped_column(String(50), index=True)
    task_type: Mapped[str] = mapped_column(String(100), index=True)
    model_registry_id: Mapped[str] = mapped_column(String(50), ForeignKey("business.ai_model_registry.id", ondelete="CASCADE"))
    deployment_name: Mapped[str] = mapped_column(String(200))
    traffic_ratio: Mapped[Decimal] = mapped_column(Numeric(5, 4), default=1)
    status: Mapped[str] = mapped_column(String(50), default="INACTIVE")
    rollback_model_registry_id: Mapped[str | None] = mapped_column(
        String(50),
        ForeignKey("business.ai_model_registry.id", ondelete="SET NULL"),
    )
    metadata_json: Mapped[dict[str, Any]] = mapped_column("metadata", JSONB, default=dict)
