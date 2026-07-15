-- 创建练习会话表
CREATE TABLE IF NOT EXISTS practice_session (
    id VARCHAR(36) PRIMARY KEY,
    student_id VARCHAR(36) NOT NULL,
    subject_type VARCHAR(50) NOT NULL,
    start_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    end_time TIMESTAMP,
    total_questions INTEGER DEFAULT 0,
    correct_count INTEGER DEFAULT 0,
    start_ability DOUBLE PRECISION DEFAULT 50.0,
    end_ability DOUBLE PRECISION DEFAULT 50.0,
    ability_change DOUBLE PRECISION DEFAULT 0.0,
    status VARCHAR(20) DEFAULT 'IN_PROGRESS',
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    deleted BOOLEAN DEFAULT FALSE
);

COMMENT ON TABLE practice_session IS '练习会话记录表';
COMMENT ON COLUMN practice_session.id IS '会话ID';
COMMENT ON COLUMN practice_session.student_id IS '学生ID';
COMMENT ON COLUMN practice_session.subject_type IS '学科类型';
COMMENT ON COLUMN practice_session.start_time IS '开始时间';
COMMENT ON COLUMN practice_session.end_time IS '结束时间';
COMMENT ON COLUMN practice_session.total_questions IS '总题数';
COMMENT ON COLUMN practice_session.correct_count IS '正确题数';
COMMENT ON COLUMN practice_session.start_ability IS '开始能力值';
COMMENT ON COLUMN practice_session.end_ability IS '结束能力值';
COMMENT ON COLUMN practice_session.ability_change IS '能力值变化';
COMMENT ON COLUMN practice_session.status IS '状态：IN_PROGRESS进行中, COMPLETED已完成, ABANDONED放弃';

CREATE INDEX IF NOT EXISTS idx_practice_session_student ON practice_session(student_id);
CREATE INDEX IF NOT EXISTS idx_practice_session_time ON practice_session(start_time DESC);
CREATE INDEX IF NOT EXISTS idx_practice_session_status ON practice_session(status);

