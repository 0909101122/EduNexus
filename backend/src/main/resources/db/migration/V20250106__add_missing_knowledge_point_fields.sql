-- ==========================================
-- 为 knowledge_point 表添加缺失字段
-- ==========================================
-- 原因：
-- 实体类中定义了这些字段，但数据库表中不存在
-- 添加这些字段以保持一致性
-- 执行时间：2025-01-06
-- ==========================================

-- 添加教材版本字段
ALTER TABLE knowledge_point
ADD COLUMN IF NOT EXISTS edition_id VARCHAR(100) COMMENT '教材版本ID（人教版、苏教版、北师大版等）';

-- 添加单元字段
ALTER TABLE knowledge_point
ADD COLUMN IF NOT EXISTS unit VARCHAR(200) COMMENT '单元（第一单元、第二单元等）';

-- 添加章节字段
ALTER TABLE knowledge_point
ADD COLUMN IF NOT EXISTS chapter VARCHAR(200) COMMENT '章节（第一章、第二章等，或具体章节名称）';

-- 创建相关索引
CREATE INDEX IF NOT EXISTS idx_knowledge_point_edition ON knowledge_point(edition_id);
CREATE INDEX IF NOT EXISTS idx_knowledge_point_unit ON knowledge_point(unit);
CREATE INDEX IF NOT EXISTS idx_knowledge_point_chapter ON knowledge_point(chapter);
