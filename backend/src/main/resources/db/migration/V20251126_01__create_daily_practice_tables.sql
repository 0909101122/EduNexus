-- ==========================================
-- 每日一练核心表：任务 / 提交记录 / 补做记录
-- 版本: V20251126_01
-- 说明:
--   1. daily_practice_task        - 存储每日任务与题目快照
--   2. daily_practice_record      - 存储学生提交结果与用时
--   3. daily_practice_makeup      - 记录补做/解锁情况
-- ==========================================

CREATE TABLE IF NOT EXISTS daily_practice_task (
    id VARCHAR(50) PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL,
    subject VARCHAR(50) NOT NULL,
    grade VARCHAR(50) NOT NULL,
    term VARCHAR(10) NOT NULL,
    textbook_version VARCHAR(100) NOT NULL,
    task_date DATE NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    has_level5 BOOLEAN NOT NULL DEFAULT FALSE,
    makeup_allowed BOOLEAN NOT NULL DEFAULT FALSE,
    is_makeup BOOLEAN NOT NULL DEFAULT FALSE,
    question_snapshot JSONB,
    chapter_scope JSONB,
    difficulty_fallback_reason VARCHAR(64),
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE daily_practice_task IS '每日一练任务（题目快照 + 任务状态）';
COMMENT ON COLUMN daily_practice_task.student_id IS '学生ID';
COMMENT ON COLUMN daily_practice_task.term IS '学期：上学期/下学期';
COMMENT ON COLUMN daily_practice_task.task_date IS '任务日期（YYYY-MM-DD）';
COMMENT ON COLUMN daily_practice_task.status IS '任务状态：PENDING/DOING/DONE/MAKEUP_PENDING/MAKEUP_DONE';
COMMENT ON COLUMN daily_practice_task.question_snapshot IS '题目快照（JSONB，含题目及元数据）';
COMMENT ON COLUMN daily_practice_task.chapter_scope IS '题目关联章节范围快照';
COMMENT ON COLUMN daily_practice_task.difficulty_fallback_reason IS '难度兜底原因（如LEVEL5_SHORTAGE）';

ALTER TABLE daily_practice_task
    ADD CONSTRAINT chk_dpt_term CHECK (term IN ('上学期', '下学期'));

CREATE UNIQUE INDEX IF NOT EXISTS uq_dpt_student_date_subject
    ON daily_practice_task (student_id, task_date, subject);

CREATE INDEX IF NOT EXISTS idx_dpt_status
    ON daily_practice_task (status, task_date);


CREATE TABLE IF NOT EXISTS daily_practice_record (
    id VARCHAR(50) PRIMARY KEY,
    task_id VARCHAR(50) NOT NULL,
    submit_at TIMESTAMP WITHOUT TIME ZONE,
    correct_count INTEGER NOT NULL DEFAULT 0,
    total_questions INTEGER NOT NULL DEFAULT 0,
    total_time_sec INTEGER NOT NULL DEFAULT 0,
    streak_after_submit INTEGER NOT NULL DEFAULT 0,
    detail JSONB,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE daily_practice_record IS '每日一练提交记录';
COMMENT ON COLUMN daily_practice_record.detail IS '提交明细（JSONB，记录每题耗时/对错）';

ALTER TABLE daily_practice_record
    ADD CONSTRAINT fk_dpr_task FOREIGN KEY (task_id)
        REFERENCES daily_practice_task (id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_dpr_task
    ON daily_practice_record (task_id);


CREATE TABLE IF NOT EXISTS daily_practice_makeup (
    id VARCHAR(50) PRIMARY KEY,
    task_id VARCHAR(50) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'UNLOCKED',
    cost_points INTEGER NOT NULL DEFAULT 0,
    unlocked_at TIMESTAMP WITHOUT TIME ZONE,
    unlock_channel VARCHAR(32),
    operator_id VARCHAR(50),
    operator_name VARCHAR(100),
    remark TEXT,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE daily_practice_makeup IS '每日一练补做/解锁记录';
COMMENT ON COLUMN daily_practice_makeup.status IS '状态：UNLOCKED/CONSUMED/CANCELLED';
COMMENT ON COLUMN daily_practice_makeup.unlock_channel IS '解锁渠道：student/parent/teacher/system';

ALTER TABLE daily_practice_makeup
    ADD CONSTRAINT fk_dpm_task FOREIGN KEY (task_id)
        REFERENCES daily_practice_task (id) ON DELETE CASCADE;

CREATE INDEX IF NOT EXISTS idx_dpm_task
    ON daily_practice_makeup (task_id);

