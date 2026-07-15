-- 知识点链接关系优化：添加题型（子层级）支持
-- 1. 为 student_answer_record 表添加 question_type_id 字段
ALTER TABLE business.student_answer_record 
ADD COLUMN IF NOT EXISTS question_type_id VARCHAR(255);

COMMENT ON COLUMN business.student_answer_record.question_type_id IS '题型ID（知识点内的子层级）';

-- 2. 为 recommendation_record 表添加 question_type_id 字段
ALTER TABLE business.recommendation_record 
ADD COLUMN IF NOT EXISTS question_type_id VARCHAR(255);

COMMENT ON COLUMN business.recommendation_record.question_type_id IS '题型ID（知识点内的子层级）';

-- 3. 创建知识点-题型映射视图（只读，便于查询和展示）
CREATE OR REPLACE VIEW business.v_knowledge_point_question_type_mapping AS
SELECT 
    qkpt.question_type_id,
    qkpt.knowledge_point_id,
    COUNT(DISTINCT qkpt.question_id) AS question_count,
    COUNT(DISTINCT q.id) AS total_questions_in_type
FROM business.question_knowledge_point_type qkpt
LEFT JOIN business.question q ON q.id = qkpt.question_id
WHERE (q.is_active = true OR q.is_active IS NULL)
GROUP BY qkpt.question_type_id, qkpt.knowledge_point_id;

COMMENT ON VIEW business.v_knowledge_point_question_type_mapping IS '知识点-题型映射视图，用于查询每个知识点下的题型（子层级）分布情况';

-- 4. 创建索引以优化查询性能
CREATE INDEX IF NOT EXISTS idx_student_answer_record_question_type_id 
ON business.student_answer_record(question_type_id);

CREATE INDEX IF NOT EXISTS idx_recommendation_record_question_type_id 
ON business.recommendation_record(question_type_id);

-- 5. 创建复合索引以优化"知识点+题型"查询
CREATE INDEX IF NOT EXISTS idx_student_answer_record_kp_type 
ON business.student_answer_record(knowledge_point_id, question_type_id);

CREATE INDEX IF NOT EXISTS idx_recommendation_record_kp_type 
ON business.recommendation_record(knowledge_point_id, question_type_id);

