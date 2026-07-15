-- ========================================
-- 修改题目图片路径字段长度
-- ========================================
-- 作者: 业务集成团队
-- 日期: 2025-11-03
-- 说明: 将 question_images_path 和 options_images_path 从 VARCHAR(500) 改为 TEXT
--      以支持存储多张图片的完整路径信息
-- ========================================

-- 1. 修改 question_images_path 字段类型
ALTER TABLE question 
ALTER COLUMN question_images_path TYPE TEXT;

-- 2. 修改 options_images_path 字段类型
ALTER TABLE question 
ALTER COLUMN options_images_path TYPE TEXT;

-- 3. 添加注释
COMMENT ON COLUMN question.question_images_path IS '题目图片路径（JSON 格式，TEXT 类型支持任意长度）';
COMMENT ON COLUMN question.options_images_path IS '选项图片路径（JSON 格式，TEXT 类型支持任意长度）';

