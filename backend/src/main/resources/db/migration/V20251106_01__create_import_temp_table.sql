-- 创建题目导入临时表
CREATE TABLE IF NOT EXISTS question_import_temp (
    id VARCHAR(32) PRIMARY KEY,
    import_record_id BIGINT NOT NULL,
    
    -- 题目内容
    question_content TEXT,
    options TEXT,  -- JSON 数组: ["A. ...", "B. ...", "C. ...", "D. ..."]
    correct_answer VARCHAR(10),
    answer_analysis TEXT,
    
    -- 图片路径
    question_images_path TEXT,  -- JSON 数组
    options_images_path TEXT,   -- JSON 数组
    
    -- 元数据
    grade VARCHAR(20),
    subject_type VARCHAR(50),
    knowledge_point VARCHAR(100),
    difficulty_level INT,
    
    -- 状态
    status VARCHAR(20) DEFAULT 'PENDING',  -- PENDING/CONFIRMED/DELETED
    sort_order INT,  -- 排序（第几题）
    
    -- 时间戳
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT fk_import_record FOREIGN KEY (import_record_id) 
        REFERENCES question_import_record(id) ON DELETE CASCADE
);

-- 创建索引
CREATE INDEX IF NOT EXISTS idx_temp_import_record ON question_import_temp(import_record_id);
CREATE INDEX IF NOT EXISTS idx_temp_status ON question_import_temp(status);

-- 添加注释
COMMENT ON TABLE question_import_temp IS '题目导入临时表（用于确认前的编辑）';
COMMENT ON COLUMN question_import_temp.status IS '状态: PENDING-待确认, CONFIRMED-已确认, DELETED-已删除';
COMMENT ON COLUMN question_import_temp.sort_order IS '题目排序（在导入批次中的序号）';

