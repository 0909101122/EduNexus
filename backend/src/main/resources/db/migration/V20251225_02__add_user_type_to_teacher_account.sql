-- 数据库迁移脚本：给 teacher_account 表添加 user_type 字段
-- 版本：V20251225_02
-- 描述：用于区分创建的账户类型（ADMIN / USER）

ALTER TABLE business.teacher_account
ADD COLUMN IF NOT EXISTS user_type VARCHAR(32) DEFAULT 'USER';

-- 验证
SELECT column_name, data_type, column_default
FROM information_schema.columns
WHERE table_schema = 'business' AND table_name = 'teacher_account' AND column_name = 'user_type';


