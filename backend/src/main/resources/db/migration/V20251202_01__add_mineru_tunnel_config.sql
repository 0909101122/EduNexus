-- 数据库迁移脚本：添加 MinerU 公网访问地址配置
-- 版本：V20251202_01
-- 描述：在 sys_config 表中添加公网访问地址配置，用于 MinerU API 访问本地文件

-- 删除旧配置（如果存在）
DELETE FROM business.sys_config WHERE config_key = 'mineru.public-url';

-- 添加公网访问地址配置
INSERT INTO business.sys_config (id, config_key, config_value, config_group, config_name, config_type, remark, status, created_by, created_time, is_system)
VALUES (
  gen_random_uuid(),
  'mineru.public-url',
  '',
  'mineru',
  'MinerU 文件公网访问地址',
  'STRING',
  '【重要】MinerU API 通过此地址访问本地上传文件。私有化部署时请配置为可被 MinerU 服务访问的 HTTPS 域名；本地开发可使用内网穿透地址。',
  'ACTIVE',
  'system',
  CURRENT_TIMESTAMP,
  0
)
ON CONFLICT (config_key) DO UPDATE
SET 
  config_value = EXCLUDED.config_value,
  config_name = EXCLUDED.config_name,
  remark = EXCLUDED.remark,
  updated_time = CURRENT_TIMESTAMP;

-- 验证插入结果
SELECT config_key, config_value, config_name, remark 
FROM business.sys_config 
WHERE config_key = 'mineru.public-url';

