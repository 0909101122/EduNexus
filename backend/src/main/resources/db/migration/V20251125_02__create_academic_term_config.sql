-- ==========================================
-- 学年/学期配置与操作日志
-- 版本: V20251125_02
-- 说明:
--   1. 新建 academic_term_config 表，统一维护各学科/年级/教材/学年的学期起止日期
--   2. 新建 academic_term_config_log 表，记录所有增删改启停操作
-- ==========================================

-- 1. 学年/学期配置表
CREATE TABLE IF NOT EXISTS academic_term_config (
    id VARCHAR(50) PRIMARY KEY,
    academic_year VARCHAR(20) NOT NULL,
    term VARCHAR(10) NOT NULL,
    subject VARCHAR(50) NOT NULL,
    grade VARCHAR(50) NOT NULL,
    textbook_version VARCHAR(100) NOT NULL,
    default_start_date DATE NOT NULL,
    default_end_date DATE NOT NULL,
    global_offset_days INTEGER NOT NULL DEFAULT 0,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    remark TEXT,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    created_by VARCHAR(50),
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_by VARCHAR(50)
);

COMMENT ON TABLE academic_term_config IS '学年/学期教学时间配置表（全局偏移）';
COMMENT ON COLUMN academic_term_config.academic_year IS '学年，例如 2025-2026';
COMMENT ON COLUMN academic_term_config.term IS '学期：UPPER=上学期、LOWER=下学期';
COMMENT ON COLUMN academic_term_config.subject IS '学科';
COMMENT ON COLUMN academic_term_config.grade IS '年级';
COMMENT ON COLUMN academic_term_config.textbook_version IS '教材版本';
COMMENT ON COLUMN academic_term_config.default_start_date IS '默认开课日期（YYYY-MM-DD）';
COMMENT ON COLUMN academic_term_config.default_end_date IS '默认结束日期（YYYY-MM-DD）';
COMMENT ON COLUMN academic_term_config.global_offset_days IS '全局偏移天数（允许负数）';
COMMENT ON COLUMN academic_term_config.is_enabled IS '是否启用（仅启用记录生效）';

ALTER TABLE academic_term_config
    ADD CONSTRAINT chk_atc_term CHECK (term IN ('上学期', '下学期')),
    ADD CONSTRAINT chk_atc_date CHECK (default_end_date >= default_start_date);

CREATE UNIQUE INDEX IF NOT EXISTS uq_academic_term_config_active
    ON academic_term_config (academic_year, term, subject, grade, textbook_version)
    WHERE is_enabled = TRUE;

CREATE INDEX IF NOT EXISTS idx_academic_term_config_year_term
    ON academic_term_config (academic_year, term);

-- 2. 学年/学期配置操作日志
CREATE TABLE IF NOT EXISTS academic_term_config_log (
    id BIGSERIAL PRIMARY KEY,
    config_id VARCHAR(50) NOT NULL,
    operation_type VARCHAR(32) NOT NULL,
    operator_id VARCHAR(50),
    operator_name VARCHAR(100),
    before_payload JSONB,
    after_payload JSONB,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE academic_term_config_log IS '学年/学期配置操作日志';
COMMENT ON COLUMN academic_term_config_log.operation_type IS '操作类型：CREATE/UPDATE/ENABLE/DISABLE';
COMMENT ON COLUMN academic_term_config_log.before_payload IS '变更前快照';
COMMENT ON COLUMN academic_term_config_log.after_payload IS '变更后快照';

ALTER TABLE academic_term_config_log
    ADD CONSTRAINT fk_atc_log_config
        FOREIGN KEY (config_id) REFERENCES academic_term_config (id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_academic_term_config_log_config
    ON academic_term_config_log (config_id);

CREATE INDEX IF NOT EXISTS idx_academic_term_config_log_created
    ON academic_term_config_log (created_time DESC);

