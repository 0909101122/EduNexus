-- 添加 knowledge_point.grade 字段，支持章节精确匹配年级
ALTER TABLE knowledge_point
    ADD COLUMN IF NOT EXISTS grade VARCHAR(50);

COMMENT ON COLUMN knowledge_point.grade IS '单个年级，便于章节与知识点精确匹配';

-- 对仅包含单个年级的记录进行初始化，避免为空导致的查询遗漏
UPDATE knowledge_point
SET grade = TRIM(grade_range)
WHERE grade IS NULL
  AND grade_range IS NOT NULL
  AND grade_range NOT LIKE '%,%';

-- 创建索引提升按年级筛选的性能
CREATE INDEX IF NOT EXISTS idx_knowledge_point_grade ON knowledge_point(grade);


