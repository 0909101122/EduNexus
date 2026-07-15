-- AI 通用训练框架表结构
-- 目标：支持多租户、多任务类型的数据集构建、训练、评估、模型注册与部署

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

CREATE TABLE IF NOT EXISTS business.ai_training_sample (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    sample_key VARCHAR(200),
    input JSONB NOT NULL,
    expected_output JSONB,
    model_output JSONB,
    human_feedback JSONB,
    quality_score NUMERIC(5,4),
    source_type VARCHAR(100),
    source_ref VARCHAR(200),
    status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT ck_ai_training_sample_quality_score
        CHECK (quality_score IS NULL OR (quality_score >= 0 AND quality_score <= 1))
);

CREATE TABLE IF NOT EXISTS business.ai_dataset (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    dataset_name VARCHAR(200) NOT NULL,
    source_type VARCHAR(100) NOT NULL,
    source_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    filters JSONB NOT NULL DEFAULT '{}'::jsonb,
    split_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    sample_count INTEGER NOT NULL DEFAULT 0,
    status VARCHAR(50) NOT NULL DEFAULT 'PLANNED',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS business.ai_dataset_sample (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    dataset_id VARCHAR(50) NOT NULL,
    sample_id VARCHAR(50) NOT NULL,
    split VARCHAR(50) NOT NULL,
    weight NUMERIC(8,4) NOT NULL DEFAULT 1.0,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_ai_dataset_sample_dataset
        FOREIGN KEY (dataset_id) REFERENCES business.ai_dataset(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_dataset_sample_sample
        FOREIGN KEY (sample_id) REFERENCES business.ai_training_sample(id) ON DELETE CASCADE,
    CONSTRAINT uk_ai_dataset_sample_unique UNIQUE (dataset_id, sample_id)
);

CREATE TABLE IF NOT EXISTS business.ai_training_job (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    dataset_id VARCHAR(50),
    base_model_id VARCHAR(100),
    output_model_name VARCHAR(200) NOT NULL,
    output_model_id VARCHAR(100),
    training_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    evaluation_config JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    progress NUMERIC(5,4) NOT NULL DEFAULT 0,
    message TEXT,
    started_time TIMESTAMPTZ,
    finished_time TIMESTAMPTZ,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_ai_training_job_dataset
        FOREIGN KEY (dataset_id) REFERENCES business.ai_dataset(id) ON DELETE SET NULL,
    CONSTRAINT ck_ai_training_job_progress
        CHECK (progress >= 0 AND progress <= 1)
);

CREATE TABLE IF NOT EXISTS business.ai_evaluation_result (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    model_id VARCHAR(100) NOT NULL,
    dataset_id VARCHAR(50),
    training_job_id VARCHAR(50),
    metrics JSONB NOT NULL DEFAULT '{}'::jsonb,
    report JSONB NOT NULL DEFAULT '{}'::jsonb,
    status VARCHAR(50) NOT NULL DEFAULT 'PLANNED',
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_ai_evaluation_dataset
        FOREIGN KEY (dataset_id) REFERENCES business.ai_dataset(id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_evaluation_training_job
        FOREIGN KEY (training_job_id) REFERENCES business.ai_training_job(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS business.ai_model_registry (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    model_id VARCHAR(100) NOT NULL,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    model_name VARCHAR(200) NOT NULL,
    version VARCHAR(100) NOT NULL DEFAULT '0.1.0',
    base_model VARCHAR(200),
    model_path VARCHAR(500) NOT NULL,
    status VARCHAR(50) NOT NULL DEFAULT 'DRAFT',
    metrics JSONB NOT NULL DEFAULT '{}'::jsonb,
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uk_ai_model_registry_model_version UNIQUE (model_id, version)
);

CREATE TABLE IF NOT EXISTS business.ai_model_deployment (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    tenant_id VARCHAR(50),
    task_type VARCHAR(100) NOT NULL,
    model_registry_id VARCHAR(50) NOT NULL,
    deployment_name VARCHAR(200) NOT NULL,
    traffic_ratio NUMERIC(5,4) NOT NULL DEFAULT 1.0,
    status VARCHAR(50) NOT NULL DEFAULT 'INACTIVE',
    rollback_model_registry_id VARCHAR(50),
    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_by VARCHAR(100),
    created_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    updated_time TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT fk_ai_model_deployment_model
        FOREIGN KEY (model_registry_id) REFERENCES business.ai_model_registry(id) ON DELETE CASCADE,
    CONSTRAINT fk_ai_model_deployment_rollback_model
        FOREIGN KEY (rollback_model_registry_id) REFERENCES business.ai_model_registry(id) ON DELETE SET NULL,
    CONSTRAINT ck_ai_model_deployment_traffic_ratio
        CHECK (traffic_ratio >= 0 AND traffic_ratio <= 1)
);

CREATE INDEX IF NOT EXISTS idx_ai_training_sample_tenant_task ON business.ai_training_sample(tenant_id, task_type);
CREATE INDEX IF NOT EXISTS idx_ai_training_sample_source ON business.ai_training_sample(source_type, source_ref);
CREATE INDEX IF NOT EXISTS idx_ai_training_sample_status ON business.ai_training_sample(status, deleted);
CREATE INDEX IF NOT EXISTS idx_ai_training_sample_metadata ON business.ai_training_sample USING GIN(metadata);

CREATE INDEX IF NOT EXISTS idx_ai_dataset_tenant_task ON business.ai_dataset(tenant_id, task_type);
CREATE INDEX IF NOT EXISTS idx_ai_dataset_status ON business.ai_dataset(status, deleted);
CREATE INDEX IF NOT EXISTS idx_ai_dataset_sample_dataset ON business.ai_dataset_sample(dataset_id, split);
CREATE INDEX IF NOT EXISTS idx_ai_dataset_sample_sample ON business.ai_dataset_sample(sample_id);

CREATE INDEX IF NOT EXISTS idx_ai_training_job_tenant_task ON business.ai_training_job(tenant_id, task_type);
CREATE INDEX IF NOT EXISTS idx_ai_training_job_status ON business.ai_training_job(status, deleted);
CREATE INDEX IF NOT EXISTS idx_ai_evaluation_model ON business.ai_evaluation_result(model_id, status);
CREATE INDEX IF NOT EXISTS idx_ai_model_registry_tenant_task ON business.ai_model_registry(tenant_id, task_type);
CREATE INDEX IF NOT EXISTS idx_ai_model_registry_status ON business.ai_model_registry(status, deleted);
CREATE INDEX IF NOT EXISTS idx_ai_model_deployment_tenant_task ON business.ai_model_deployment(tenant_id, task_type, status);

COMMENT ON TABLE business.ai_training_sample IS 'AI训练样本表，沉淀题目结构化、知识点链接、推荐排序等任务的输入输出和人工反馈';
COMMENT ON TABLE business.ai_dataset IS 'AI训练数据集表，记录不同任务的数据集构建配置和状态';
COMMENT ON TABLE business.ai_dataset_sample IS 'AI数据集样本关联表，记录样本所属 train/validation/test 切分';
COMMENT ON TABLE business.ai_training_job IS 'AI训练/微调任务表';
COMMENT ON TABLE business.ai_evaluation_result IS 'AI模型评估结果表';
COMMENT ON TABLE business.ai_model_registry IS 'AI模型注册表，记录模型版本、路径、指标和状态';
COMMENT ON TABLE business.ai_model_deployment IS 'AI模型部署表，支持按租户和任务类型启用、灰度和回滚';
