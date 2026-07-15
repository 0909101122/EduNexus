-- 添加 student_answer_record.behavior_type 字段
-- 用于记录作答行为类型（LearningBehavior 枚举）
ALTER TABLE student_answer_record
    ADD COLUMN IF NOT EXISTS behavior_type VARCHAR(32);

COMMENT ON COLUMN student_answer_record.behavior_type IS '作答行为类型 (LearningBehavior: NORMAL/FAST_GUESS/SLOW_THINKING/TIMEOUT)';

