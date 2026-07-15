-- 数据库迁移脚本：创建 teacher_account 表
-- 版本：V20251225_01
-- 描述：为 Admin 管理 teacher 端账号创建专用表（存储账号与密码）

CREATE TABLE IF NOT EXISTS business.teacher_account (
  id VARCHAR PRIMARY KEY DEFAULT gen_random_uuid(),
  username VARCHAR(128) NOT NULL,
  password VARCHAR(512) NOT NULL,
  display_name VARCHAR(256),
  enabled INT DEFAULT 1,
  created_by VARCHAR,
  created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_by VARCHAR,
  updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  remark TEXT
);

-- 唯一索引：username
CREATE UNIQUE INDEX IF NOT EXISTS uq_teacher_account_username ON business.teacher_account(username);

-- 验证：列出新表结构（便于 Flyway 执行后人工验证）
SELECT column_name, data_type
FROM information_schema.columns
WHERE table_schema = 'business' AND table_name = 'teacher_account';


