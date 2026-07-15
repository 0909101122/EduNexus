-- 添加学生专属字段：年级和教材版本
-- 用于学生个性化学习设置

ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS grade VARCHAR(20);
ALTER TABLE sys_user ADD COLUMN IF NOT EXISTS textbook VARCHAR(50);

COMMENT ON COLUMN sys_user.grade IS '年级（学生专属）';
COMMENT ON COLUMN sys_user.textbook IS '教材版本（人教版、苏教版、北师大版）';

