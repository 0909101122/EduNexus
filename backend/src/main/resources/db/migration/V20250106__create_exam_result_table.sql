-- 创建考试结果表
CREATE TABLE IF NOT EXISTS exam_result (
    id VARCHAR(50) PRIMARY KEY DEFAULT gen_random_uuid()::text,
    student_id VARCHAR(50) NOT NULL COMMENT '学生ID',
    exam_type VARCHAR(20) NOT NULL COMMENT '考试类型：weekly, monthly, midterm, final',
    subject VARCHAR(20) NOT NULL COMMENT '学科',
    edition VARCHAR(50) COMMENT '教材版本',
    score INT NOT NULL COMMENT '分数（百分制）',
    correct_count INT NOT NULL COMMENT '正确题数',
    total_questions INT NOT NULL COMMENT '总题数',
    duration_minutes INT COMMENT '考试用时（分钟）',
    completed_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '完成时间',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,

    FOREIGN KEY (student_id) REFERENCES sys_user(id) ON DELETE CASCADE,
    INDEX idx_student_exam_type (student_id, exam_type),
    INDEX idx_completed_at (completed_at)
) COMMENT '考试结果表';
