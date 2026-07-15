-- 将 sys_user.textbook 从代码版本迁移到文字版本
-- 例如: 'bj' -> '北师大版', 'rj' -> '人教版'

UPDATE sys_user
SET textbook = CASE
    WHEN textbook = 'bj' THEN '北师大版'
    WHEN textbook = 'rj' THEN '人教版'
    WHEN textbook = 'sj' THEN '苏教版'
    WHEN textbook = 'dg' THEN '地理版'
    WHEN textbook = 'custom' THEN '其他'
    ELSE textbook -- 已经是文字版本的保持不变
END
WHERE textbook IS NOT NULL;
