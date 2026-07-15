-- ==========================================
-- 章节学习周期字段升级：周次 -> 日期
-- ==========================================
-- 变更内容：
-- 1. 新增 start_date、end_date 字段（DATE），用于记录教学起止日期
-- 2. 删除历史的 recommended_week_start / recommended_week_end 字段
-- 3. 为新字段添加注释，方便文档与实体同步
-- ==========================================

ALTER TABLE chapter
    ADD COLUMN IF NOT EXISTS start_date DATE,
    ADD COLUMN IF NOT EXISTS end_date DATE;

COMMENT ON COLUMN chapter.start_date IS '教学开始日期（YYYY-MM-DD）';
COMMENT ON COLUMN chapter.end_date IS '教学结束日期（YYYY-MM-DD）';

ALTER TABLE chapter
    DROP COLUMN IF EXISTS recommended_week_start,
    DROP COLUMN IF EXISTS recommended_week_end;

