-- ========================================
-- subject_code & strategy_tag 增量
-- 版本: V20251121_01
-- 说明: 统一学科语义、记录推荐策略
-- ========================================

ALTER TABLE business.student_answer_record
    ADD COLUMN IF NOT EXISTS subject_code VARCHAR(32),
    ADD COLUMN IF NOT EXISTS strategy_tag VARCHAR(32);

COMMENT ON COLUMN business.student_answer_record.subject_code IS '学科英文代码（math/chinese/english）';
COMMENT ON COLUMN business.student_answer_record.strategy_tag IS '推荐策略标签（remediation/consolidation/review/comprehensive）';

CREATE INDEX IF NOT EXISTS idx_answer_student_subject
    ON business.student_answer_record (student_id, subject_code);

-- 尝试使用 question_type/subject 字段进行回填，旧数据不足的留空等待服务层写入
UPDATE business.student_answer_record
SET subject_code = CASE
        WHEN LOWER(question_type) LIKE '%math%' OR question_type IN ('数学', '数') THEN 'math'
        WHEN LOWER(question_type) LIKE '%chinese%' OR question_type IN ('语文', '语') THEN 'chinese'
        WHEN LOWER(question_type) LIKE '%english%' OR question_type IN ('英语') THEN 'english'
        ELSE subject_code
    END
WHERE subject_code IS NULL;

ALTER TABLE business.student_knowledge_mastery
    ADD COLUMN IF NOT EXISTS subject_code VARCHAR(32);

COMMENT ON COLUMN business.student_knowledge_mastery.subject_code IS '学科英文代码';

UPDATE business.student_knowledge_mastery
SET subject_code = CASE
        WHEN subject IN ('数学', 'math', 'MATH') THEN 'math'
        WHEN subject IN ('语文', 'chinese', 'CHINESE') THEN 'chinese'
        WHEN subject IN ('英语', 'english', 'ENGLISH') THEN 'english'
        ELSE subject_code
    END
WHERE subject_code IS NULL;

CREATE INDEX IF NOT EXISTS idx_mastery_student_subject
    ON business.student_knowledge_mastery (student_id, subject_code);

