-- 添加 question 表缺失的字段
-- 这些字段在 Question 实体类中已定义，但数据库表中缺失

-- 1. 添加学期字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS semester VARCHAR(64);

COMMENT ON COLUMN question.semester IS '学期（上册、下册）';

-- 2. 添加单元字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS unit VARCHAR(128);

COMMENT ON COLUMN question.unit IS '单元（第一单元、第二单元等）';

-- 3. 添加章节字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS chapter VARCHAR(128);

COMMENT ON COLUMN question.chapter IS '章节（第一章、第二章等，或具体章节名称）';

-- 4. 添加知识点一级分类ID字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS knowledge_point_category_id VARCHAR(64);

COMMENT ON COLUMN question.knowledge_point_category_id IS '知识点一级分类ID（关联 knowledge_point 表）';

-- 5. 添加知识点二级具体ID字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS knowledge_point_leaf_id VARCHAR(64);

COMMENT ON COLUMN question.knowledge_point_leaf_id IS '知识点二级具体ID（关联 knowledge_point 表）';

-- 6. 添加数据校准的答题时长字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS data_derived_duration INTEGER;

COMMENT ON COLUMN question.data_derived_duration IS '数据校准得到的真实答题时长（秒）';

-- 7. 添加真实难度字段
ALTER TABLE question
    ADD COLUMN IF NOT EXISTS real_difficulty DOUBLE PRECISION;

COMMENT ON COLUMN question.real_difficulty IS '数据回归得到的真实难度 (0-1 或 0-100)';

