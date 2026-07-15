-- ========================================
-- 错题复习模式优化：扩展 mistake_records 表
-- 版本: V20251122_01
-- 说明: 添加连续答对次数、掌握状态、移除状态等字段
-- ========================================

-- 1. 添加新字段
ALTER TABLE mistake_records 
ADD COLUMN IF NOT EXISTS consecutive_correct INTEGER DEFAULT 0,
ADD COLUMN IF NOT EXISTS mastered SMALLINT DEFAULT 0,
ADD COLUMN IF NOT EXISTS removed SMALLINT DEFAULT 0,
ADD COLUMN IF NOT EXISTS removed_date TIMESTAMP,
ADD COLUMN IF NOT EXISTS last_review_date TIMESTAMP,
ADD COLUMN IF NOT EXISTS review_count INTEGER DEFAULT 0;

COMMENT ON COLUMN mistake_records.consecutive_correct IS '连续答对次数';
COMMENT ON COLUMN mistake_records.mastered IS '是否已掌握：0-未掌握，1-已掌握';
COMMENT ON COLUMN mistake_records.removed IS '是否已移除：0-未移除，1-已移除';
COMMENT ON COLUMN mistake_records.removed_date IS '移除时间';
COMMENT ON COLUMN mistake_records.last_review_date IS '最后复习时间';
COMMENT ON COLUMN mistake_records.review_count IS '复习次数';

-- 2. 添加唯一约束（如果不存在）
-- PostgreSQL 需要先检查约束是否存在
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint 
        WHERE conname = 'uk_student_question' 
        AND conrelid = 'mistake_records'::regclass
    ) THEN
        ALTER TABLE mistake_records 
        ADD CONSTRAINT uk_student_question UNIQUE (student_id, question_id);
    END IF;
END $$;

-- 3. 添加复合索引（优化错题复习查询）
CREATE INDEX IF NOT EXISTS idx_student_mistake_review 
ON mistake_records(student_id, reviewed, removed, mastered, last_mistake_date);

CREATE INDEX IF NOT EXISTS idx_student_mastered 
ON mistake_records(student_id, mastered, removed);

-- 4. 初始化历史数据
-- 将已复习的错题设置 last_review_date = review_date
UPDATE mistake_records 
SET last_review_date = review_date 
WHERE reviewed = 1 AND last_review_date IS NULL;

-- 5. 初始化 review_count（已复习的错题设置为 1）
UPDATE mistake_records 
SET review_count = 1 
WHERE reviewed = 1 AND review_count = 0;

