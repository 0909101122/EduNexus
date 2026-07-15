-- ========================================
-- 全真模拟模式 - 表结构扩展
-- 版本: V20251124_01
-- 说明: 新增模拟考试相关字段及报表/审计表
-- ========================================

-- 1. practice_session 增加模式/类型/限时字段
ALTER TABLE business.practice_session
    ADD COLUMN IF NOT EXISTS mode VARCHAR(32),
    ADD COLUMN IF NOT EXISTS simulation_type VARCHAR(32),
    ADD COLUMN IF NOT EXISTS limit_duration INTEGER DEFAULT 60;

COMMENT ON COLUMN business.practice_session.mode IS '会话模式：normal/midterm-simulation/final-simulation';
COMMENT ON COLUMN business.practice_session.simulation_type IS '模拟类型：midterm/final';
COMMENT ON COLUMN business.practice_session.limit_duration IS '限时时长（分钟）';

-- 2. student_answer_record 增加模拟标记、章节范围与补充题标记
ALTER TABLE business.student_answer_record
    ADD COLUMN IF NOT EXISTS is_simulation BOOLEAN DEFAULT FALSE,
    ADD COLUMN IF NOT EXISTS chapter_scope JSONB,
    ADD COLUMN IF NOT EXISTS is_supplement BOOLEAN DEFAULT FALSE;

COMMENT ON COLUMN business.student_answer_record.is_simulation IS '是否模拟考试答题';
COMMENT ON COLUMN business.student_answer_record.chapter_scope IS '题目对应章节范围（JSONB）';
COMMENT ON COLUMN business.student_answer_record.is_supplement IS '是否为补充题';

-- 3. 模拟成绩单表
CREATE TABLE IF NOT EXISTS business.simulation_report (
    id VARCHAR(64) PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64) NOT NULL,
    mode VARCHAR(32) NOT NULL,
    simulation_type VARCHAR(32),
    score INTEGER NOT NULL,
    duration_seconds INTEGER,
    accuracy_d2 NUMERIC(5,2),
    accuracy_d3 NUMERIC(5,2),
    accuracy_d4 NUMERIC(5,2),
    accuracy_d5 NUMERIC(5,2),
    submitted_at TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE business.simulation_report IS '模拟考试成绩单';

CREATE UNIQUE INDEX IF NOT EXISTS uk_simulation_report_session
    ON business.simulation_report (session_id);

CREATE INDEX IF NOT EXISTS idx_simulation_report_student_mode
    ON business.simulation_report (student_id, mode, submitted_at);

-- 4. 审计日志表
CREATE TABLE IF NOT EXISTS business.exam_audit_log (
    id BIGSERIAL PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    student_id VARCHAR(64),
    event_type VARCHAR(32) NOT NULL,
    payload JSONB,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE business.exam_audit_log IS '模拟考试抽题/交卷/判分审计日志';

CREATE INDEX IF NOT EXISTS idx_exam_audit_session ON business.exam_audit_log (session_id);
CREATE INDEX IF NOT EXISTS idx_exam_audit_student ON business.exam_audit_log (student_id);
CREATE INDEX IF NOT EXISTS idx_exam_audit_event ON business.exam_audit_log (event_type);

