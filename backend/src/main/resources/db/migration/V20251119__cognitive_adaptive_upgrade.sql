-- ========================================
-- Cognitive-Adaptive Engine 基础设施升级
-- 版本: V20251119
-- 目的: 支持 LearningBehavior 枚举、Glicko RD、题目真实时长/难度
-- ========================================

-- 1. 学生能力表：新增 Glicko 体系的 RD 值 (rating_deviation)
ALTER TABLE student_ability
    ADD COLUMN IF NOT EXISTS rating_deviation DOUBLE PRECISION DEFAULT 200.0;

COMMENT ON COLUMN student_ability.rating_deviation IS '能力置信度 (Glicko RD)，数值越小越可信';

-- 2. 题目表：新增数据校准时长与真实难度
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS data_derived_duration INTEGER DEFAULT 0,
    ADD COLUMN IF NOT EXISTS real_difficulty DOUBLE PRECISION DEFAULT 0;

COMMENT ON COLUMN question.data_derived_duration IS '基于真实作答数据的校准时长 (秒)';
COMMENT ON COLUMN question.real_difficulty IS '数据回归得到的真实难度 (0-100)';

-- 3. 作答记录表：记录行为诊断类型
ALTER TABLE student_answer_record
    ADD COLUMN IF NOT EXISTS behavior_type VARCHAR(32);

COMMENT ON COLUMN student_answer_record.behavior_type IS '作答行为类型 (LearningBehavior)';

