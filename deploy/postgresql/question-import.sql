-- ================================================================
-- 题库录入记录表
-- ================================================================

-- 创建题库录入记录表
CREATE TABLE IF NOT EXISTS question_import_record (
    id BIGSERIAL PRIMARY KEY,
    file_name VARCHAR(255) NOT NULL,              -- 原始文件名
    file_path VARCHAR(500) NOT NULL,              -- 文件存储路径
    file_size BIGINT,                             -- 文件大小（字节）
    file_type VARCHAR(50),                        -- 文件类型（pdf, docx, jpg等）
    
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING', -- 状态：PENDING/PROCESSING/SUCCESS/FAILED
    progress INTEGER DEFAULT 0,                    -- 处理进度（0-100）
    
    ai_provider_id BIGINT,                        -- AI 服务商 ID
    ai_model_id BIGINT,                           -- AI 模型 ID
    
    total_questions INTEGER DEFAULT 0,            -- 总题目数
    success_questions INTEGER DEFAULT 0,          -- 成功导入数
    failed_questions INTEGER DEFAULT 0,           -- 失败数
    
    error_message TEXT,                           -- 错误信息
    analysis_result TEXT,                         -- AI 分析原始结果（JSON）
    
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(50),
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50),
    deleted BOOLEAN DEFAULT FALSE,
    remark TEXT
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_import_status ON question_import_record(status);
CREATE INDEX IF NOT EXISTS idx_import_created ON question_import_record(created_time DESC);
CREATE INDEX IF NOT EXISTS idx_import_created_by ON question_import_record(created_by);

-- 添加注释
COMMENT ON TABLE question_import_record IS '题库录入记录表';
COMMENT ON COLUMN question_import_record.file_name IS '原始文件名';
COMMENT ON COLUMN question_import_record.file_path IS '文件存储路径';
COMMENT ON COLUMN question_import_record.status IS '处理状态：PENDING-等待处理, PROCESSING-处理中, SUCCESS-成功, FAILED-失败';
COMMENT ON COLUMN question_import_record.progress IS '处理进度（0-100）';
COMMENT ON COLUMN question_import_record.analysis_result IS 'AI分析原始结果（JSON格式）';

