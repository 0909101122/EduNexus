-- 数据库迁移脚本：添加本地图片存储功能
-- 版本：V1_0_3
-- 描述：为 question 表添加 Markdown 格式和图片本地路径存储字段

-- 为 question 表添加 Markdown 格式字段
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS question_markdown TEXT;

COMMENT ON COLUMN question.question_markdown IS '题目 Markdown 格式（包含文本和图片引用）';

-- 为 question 表添加题目图片路径字段
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS question_images_path VARCHAR(500);

COMMENT ON COLUMN question.question_images_path IS '题目中的图片本地路径（JSON 格式，相对路径）';

-- 为 question 表添加选项图片路径字段
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS options_images_path VARCHAR(500);

COMMENT ON COLUMN question.options_images_path IS '选项中的图片本地路径（JSON 格式，相对路径）';

-- 创建索引以提高查询性能
CREATE INDEX IF NOT EXISTS idx_question_markdown 
ON question(id) 
WHERE question_markdown IS NOT NULL;

-- 记录迁移完成
-- Flyway 将自动记录此脚本的执行状态
