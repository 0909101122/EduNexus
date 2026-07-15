-- ========================================
-- 创建错题记录表（PostgreSQL 版本）
-- 版本: V20251031
-- ========================================

-- 创建错题记录表
CREATE TABLE IF NOT EXISTS mistake_records (
    id VARCHAR(36) PRIMARY KEY,
    student_id VARCHAR(36) NOT NULL,
    question_id VARCHAR(36) NOT NULL,
    knowledge_point_id VARCHAR(36),
    subject VARCHAR(50),
    difficulty VARCHAR(20) DEFAULT 'medium',
    total_mistakes INTEGER DEFAULT 1,
    first_mistake_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_mistake_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    reviewed SMALLINT DEFAULT 0,
    review_date TIMESTAMP,
    note TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    -- 外键约束
    CONSTRAINT fk_mistake_student FOREIGN KEY (student_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    CONSTRAINT fk_mistake_question FOREIGN KEY (question_id) REFERENCES question(id) ON DELETE CASCADE
);

-- 添加表注释
COMMENT ON TABLE mistake_records IS '学生错题记录表';
COMMENT ON COLUMN mistake_records.id IS '错题ID';
COMMENT ON COLUMN mistake_records.student_id IS '学生ID';
COMMENT ON COLUMN mistake_records.question_id IS '题目ID';
COMMENT ON COLUMN mistake_records.knowledge_point_id IS '知识点ID';
COMMENT ON COLUMN mistake_records.subject IS '科目';
COMMENT ON COLUMN mistake_records.difficulty IS '难度：easy/medium/hard';
COMMENT ON COLUMN mistake_records.total_mistakes IS '错误次数';
COMMENT ON COLUMN mistake_records.first_mistake_date IS '首次出错时间';
COMMENT ON COLUMN mistake_records.last_mistake_date IS '最后出错时间';
COMMENT ON COLUMN mistake_records.reviewed IS '是否已复习：0-未复习，1-已复习';
COMMENT ON COLUMN mistake_records.review_date IS '复习时间';
COMMENT ON COLUMN mistake_records.note IS '学生笔记';
COMMENT ON COLUMN mistake_records.created_at IS '创建时间';
COMMENT ON COLUMN mistake_records.updated_at IS '更新时间';

-- 创建索引加速查询
CREATE INDEX IF NOT EXISTS idx_mistake_student_id ON mistake_records(student_id);
CREATE INDEX IF NOT EXISTS idx_mistake_question_id ON mistake_records(question_id);
CREATE INDEX IF NOT EXISTS idx_mistake_reviewed ON mistake_records(reviewed);
CREATE INDEX IF NOT EXISTS idx_mistake_last_mistake_date ON mistake_records(last_mistake_date);
CREATE INDEX IF NOT EXISTS idx_mistake_student_reviewed ON mistake_records(student_id, reviewed);

-- 创建触发器：自动更新 updated_at
CREATE OR REPLACE FUNCTION update_mistake_records_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trigger_mistake_records_updated_at
    BEFORE UPDATE ON mistake_records
    FOR EACH ROW
    EXECUTE FUNCTION update_mistake_records_updated_at();

-- 创建统计视图
CREATE OR REPLACE VIEW v_mistake_stats AS
SELECT 
    student_id,
    COUNT(*) as total_mistakes,
    SUM(CASE WHEN reviewed = 1 THEN 1 ELSE 0 END) as reviewed_count,
    SUM(CASE WHEN reviewed = 0 THEN 1 ELSE 0 END) as unreview_count,
    MAX(last_mistake_date) as latest_mistake_date
FROM mistake_records
GROUP BY student_id;
