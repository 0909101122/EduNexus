-- 知识点链接关系优化：创建题型（子层级）统计视图
-- 用于数据检查和运营分析

CREATE OR REPLACE VIEW business.v_question_type_statistics AS
SELECT 
    kp.id AS knowledge_point_id,
    kp.name AS knowledge_point_name,
    kp.grade,
    kp.subject_type,
    qkpt.question_type_id,
    COUNT(DISTINCT qkpt.question_id) AS question_count,
    COUNT(DISTINCT CASE WHEN q.is_active = true OR q.is_active IS NULL THEN q.id END) AS active_question_count,
    ROUND(AVG(q.difficulty_level), 2) AS avg_difficulty,
    MIN(q.difficulty_level) AS min_difficulty,
    MAX(q.difficulty_level) AS max_difficulty
FROM business.knowledge_point kp
LEFT JOIN business.question_knowledge_point_type qkpt ON kp.id = qkpt.knowledge_point_id
LEFT JOIN business.question q ON qkpt.question_id = q.id
GROUP BY kp.id, kp.name, kp.grade, kp.subject_type, qkpt.question_type_id
HAVING qkpt.question_type_id IS NOT NULL
ORDER BY kp.grade, kp.subject_type, kp.name, question_count DESC;

COMMENT ON VIEW business.v_question_type_statistics IS '题型（子层级）统计视图，用于查看每个知识点下的题型分布、题量、难度等信息';

