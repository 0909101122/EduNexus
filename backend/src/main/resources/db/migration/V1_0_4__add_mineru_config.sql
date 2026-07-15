-- 数据库迁移脚本：添加 MineRu API 配置
-- 版本：V1_0_4
-- 描述：在 sys_config 表中添加 MineRu API Key 和 Service URL 配置

-- 删除旧配置（如果存在）
DELETE FROM sys_config WHERE config_key IN ('mineru_api_key', 'mineru_service_url');

-- 添加 MineRu API Key 配置
INSERT INTO sys_config (id, config_key, config_value, config_group, config_name, config_type, remark, status, created_by, created_time, is_system)
VALUES (
  'mineru_api_key_001',
  'mineru_api_key',
  '',
  'mineru',
  'MineRu API Key',
  'string',
  'MineRu API Key（从官网申请后在后台配置或通过环境变量注入，不在代码仓库中保存密钥）',
  'ACTIVE',
  'system',
  CURRENT_TIMESTAMP,
  1
);

-- 添加 MineRu Service URL 配置
INSERT INTO sys_config (id, config_key, config_value, config_group, config_name, config_type, remark, status, created_by, created_time, is_system)
VALUES (
  'mineru_service_url_001',
  'mineru_service_url',
  'https://api.mineru.net',
  'mineru',
  'MineRu 服务地址',
  'string',
  'MineRu API 服务地址',
  'ACTIVE',
  'system',
  CURRENT_TIMESTAMP,
  1
);

-- 验证插入结果
SELECT config_key, config_value, remark FROM sys_config WHERE config_group = 'mineru' ORDER BY config_key;
