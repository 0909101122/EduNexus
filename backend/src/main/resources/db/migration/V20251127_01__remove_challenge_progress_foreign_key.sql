-- ==========================================
-- 删除 challenge_progress 表的外键约束
-- 原因：关卡是实时生成的，虚拟关卡ID不在 challenge_stage 表中
-- 版本: V20251127_01
-- ==========================================

-- 删除外键约束
ALTER TABLE challenge_progress 
DROP CONSTRAINT IF EXISTS fk_challenge_progress_stage;

COMMENT ON TABLE challenge_progress IS '闯关进度（关卡ID为虚拟ID：stage_知识点ID，不依赖 challenge_stage 表）';

