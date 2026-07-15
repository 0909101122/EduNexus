-- 为学生用户表添加学期字段
-- 用于筛选题目时按学期（上册/下册）进行过滤

ALTER TABLE sys_user
ADD COLUMN IF NOT EXISTS semester VARCHAR(50);

COMMENT ON COLUMN sys_user.semester IS '学期（学生专属，如：上册、下册）';

