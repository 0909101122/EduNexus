-- 创建题目-知识点-题型关联表
-- 支持一道题目关联多个知识点（不同教材版本），每个关联都指定一个题型
CREATE TABLE IF NOT EXISTS business.question_knowledge_point_type (
    id VARCHAR(36) PRIMARY KEY,
    question_id VARCHAR(36) NOT NULL,
    knowledge_point_id VARCHAR(36) NOT NULL,
    question_type_id VARCHAR(36) NOT NULL,
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(100),
    CONSTRAINT fk_qkpt_question FOREIGN KEY (question_id) REFERENCES business.question(id) ON DELETE CASCADE,
    CONSTRAINT uk_qkpt_unique UNIQUE (question_id, knowledge_point_id, question_type_id)
);

-- 创建索引
CREATE INDEX idx_qkpt_question_id ON business.question_knowledge_point_type(question_id);
CREATE INDEX idx_qkpt_knowledge_point_id ON business.question_knowledge_point_type(knowledge_point_id);
CREATE INDEX idx_qkpt_question_type_id ON business.question_knowledge_point_type(question_type_id);

COMMENT ON TABLE business.question_knowledge_point_type IS '题目-知识点-题型关联表，支持一道题目关联多个知识点（不同教材版本）';
COMMENT ON COLUMN business.question_knowledge_point_type.id IS '主键ID';
COMMENT ON COLUMN business.question_knowledge_point_type.question_id IS '题目ID';
COMMENT ON COLUMN business.question_knowledge_point_type.knowledge_point_id IS '知识点ID';
COMMENT ON COLUMN business.question_knowledge_point_type.question_type_id IS '题型ID（用于限制题型）';
COMMENT ON COLUMN business.question_knowledge_point_type.created_time IS '创建时间';
COMMENT ON COLUMN business.question_knowledge_point_type.created_by IS '创建人';
COMMENT ON COLUMN business.question_knowledge_point_type.updated_time IS '更新时间';
COMMENT ON COLUMN business.question_knowledge_point_type.updated_by IS '更新人';

