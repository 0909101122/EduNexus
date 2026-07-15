-- ==========================================
-- 删除知识点层级概念
-- ==========================================
-- 原因：
-- 1. 知识点表为空，无历史数据依赖
-- 2. 改用 Neo4j 的依赖关系管理知识图谱
-- 3. 简化系统，避免维护两套逻辑（层级 vs 依赖）
-- 执行时间：2025-11-07
-- ==========================================

-- 删除 knowledge_point 表的层级字段
ALTER TABLE knowledge_point DROP COLUMN IF EXISTS level;
ALTER TABLE knowledge_point DROP COLUMN IF EXISTS parent_id;

-- 删除 question 表的层级关联字段
ALTER TABLE question DROP COLUMN IF EXISTS knowledge_point_category_id;
ALTER TABLE question DROP COLUMN IF EXISTS knowledge_point_leaf_id;

-- 注：question 表已有 knowledge_point 字段存储知识点名称
-- 后续可考虑添加 knowledge_point_id 字段直接关联 knowledge_point 表的 ID

