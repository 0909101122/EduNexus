-- ==========================================
-- 知识点导入功能数据库表
-- ==========================================
-- 功能：支持教材PDF/图片导入，AI解析知识点和依赖关系
-- 特点：纯依赖关系，无层级概念
-- 执行时间：2025-11-07
-- ==========================================

-- ==========================================
-- 1. 知识点导入记录表
-- ==========================================
CREATE TABLE IF NOT EXISTS knowledge_point_import_record (
    id BIGSERIAL PRIMARY KEY,
    
    -- 文件信息
    file_name VARCHAR(255) NOT NULL,
    file_path VARCHAR(500),
    file_size BIGINT,
    file_type VARCHAR(50),                        -- pdf/docx/jpg/png/txt
    original_file_url VARCHAR(500),               -- 原文件预览URL
    
    -- 教材基础信息
    grade VARCHAR(50),                            -- 年级（三年级）
    subject_type VARCHAR(50) NOT NULL,            -- 学科（数学）
    edition VARCHAR(100),                         -- 教材版本（人教版）
    semester VARCHAR(20),                         -- 学期（上册/下册）
    import_mode VARCHAR(20) NOT NULL,             -- 导入模式（TEXTBOOK/SUMMARY）
    
    -- 状态信息
    status VARCHAR(20) DEFAULT 'PENDING',         -- PENDING/PROCESSING/PARSED/CONFIRMED/FAILED
    progress INT DEFAULT 0,                       -- 进度（0-100）
    
    -- AI配置
    ai_provider_id VARCHAR(50),                   -- AI提供商ID
    ai_model_id VARCHAR(50),                      -- AI模型ID
    
    -- 统计信息
    total_knowledge_points INT DEFAULT 0,         -- 总知识点数
    confirmed_points INT DEFAULT 0,               -- 已确认数量
    deleted_points INT DEFAULT 0,                 -- 已删除数量
    total_relations INT DEFAULT 0,                -- 总依赖关系数
    
    -- 结果信息
    markdown_content TEXT,                        -- MineRu转换的Markdown
    ai_response TEXT,                             -- AI解析的原始响应
    error_message TEXT,                           -- 错误信息
    
    -- 审计字段
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(50),
    remark TEXT
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_kp_import_status ON knowledge_point_import_record(status);
CREATE INDEX IF NOT EXISTS idx_kp_import_subject ON knowledge_point_import_record(subject_type);
CREATE INDEX IF NOT EXISTS idx_kp_import_created ON knowledge_point_import_record(created_time DESC);

-- ==========================================
-- 2. 知识点导入临时表
-- ==========================================
CREATE TABLE IF NOT EXISTS knowledge_point_import_temp (
    id VARCHAR(50) PRIMARY KEY,                   -- UUID
    import_record_id BIGINT NOT NULL,             -- 关联导入记录
    
    -- 知识点基本信息
    name VARCHAR(200) NOT NULL,                   -- 知识点名称
    description TEXT,                             -- 描述
    keywords TEXT,                                -- 关键词（JSON数组: ["关键词1", "关键词2"]）
    
    -- ✅ 只保留依赖关系（JSON格式）
    prerequisites TEXT,                           -- 前置依赖（JSON数组）
    -- 格式示例: [
    --   {
    --     "targetId": "xxx",
    --     "targetName": "前置知识点名称",
    --     "strength": "MUST",              -- MUST/SHOULD/OPTIONAL
    --     "suggestedMastery": 80,          -- 建议掌握度 0-100
    --     "reason": "依赖原因说明"
    --   }
    -- ]
    
    -- 教材元数据
    subject VARCHAR(50),                          -- 学科
    grade VARCHAR(50),                            -- 年级
    semester VARCHAR(20),                         -- 学期
    edition_id VARCHAR(50),                       -- 教材版本ID
    
    -- 扩展属性
    importance INT DEFAULT 3,                     -- 重要性 (1-5)
    inherent_difficulty INT DEFAULT 3,            -- 固有难度 (1-5)
    avg_time_minutes INT,                         -- 平均学习时间（分钟）
    
    -- 状态
    status VARCHAR(20) DEFAULT 'PENDING',         -- PENDING/CONFIRMED/DELETED
    sort_order INT DEFAULT 0,                     -- 排序
    
    -- 审计字段
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    -- 外键约束
    CONSTRAINT fk_kp_temp_record FOREIGN KEY (import_record_id) 
        REFERENCES knowledge_point_import_record(id) ON DELETE CASCADE
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_kp_temp_record ON knowledge_point_import_temp(import_record_id);
CREATE INDEX IF NOT EXISTS idx_kp_temp_status ON knowledge_point_import_temp(status);
CREATE INDEX IF NOT EXISTS idx_kp_temp_name ON knowledge_point_import_temp(name);

-- ==========================================
-- 说明
-- ==========================================
-- 1. 已删除 level 和 parent_id 字段（改用依赖关系）
-- 2. prerequisites 字段存储前置依赖关系（JSON格式）
-- 3. 依赖强度: MUST（必须）/ SHOULD（建议）/ OPTIONAL（可选）
-- 4. 建议掌握度: 0-100，表示学习当前知识点前需要掌握前置知识点的程度
-- 5. 知识点关系由 Neo4j 管理（PREREQUISITE关系）

