-- ========================================
-- 练习会话与推荐系统表结构
-- 版本: V1.3
-- 创建时间: 2025-10-27
-- ========================================

-- 1. 练习会话表
CREATE TABLE IF NOT EXISTS practice_session (
    id VARCHAR(64) PRIMARY KEY COMMENT '会话ID',
    student_id VARCHAR(64) NOT NULL COMMENT '学生ID',
    grade VARCHAR(20) COMMENT '年级',
    subject VARCHAR(20) COMMENT '学科',
    
    -- 会话统计
    start_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '开始时间',
    end_time TIMESTAMP COMMENT '结束时间',
    total_questions INT DEFAULT 0 COMMENT '总答题数',
    correct_count INT DEFAULT 0 COMMENT '正确数',
    total_duration INT DEFAULT 0 COMMENT '总用时(秒)',
    
    -- 会话状态
    status VARCHAR(20) DEFAULT 'ONGOING' COMMENT '状态: ONGOING/COMPLETED',
    
    -- 时间戳
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    
    -- 索引
    INDEX idx_student (student_id),
    INDEX idx_status (status),
    INDEX idx_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='练习会话表';

-- 2. 推荐记录表
CREATE TABLE IF NOT EXISTS recommendation_record (
    id VARCHAR(64) PRIMARY KEY COMMENT '记录ID',
    session_id VARCHAR(64) COMMENT '关联练习会话',
    student_id VARCHAR(64) NOT NULL COMMENT '学生ID',
    question_id VARCHAR(64) NOT NULL COMMENT '题目ID',
    knowledge_point_id VARCHAR(64) COMMENT '知识点ID',
    knowledge_point_name VARCHAR(100) COMMENT '知识点名称',
    
    -- 推荐时的状态
    recommend_type VARCHAR(20) COMMENT '推荐类型: WEAK/CONSOLIDATE/REVIEW/COMPREHENSIVE',
    mastery_before INT COMMENT '推荐时的掌握度',
    difficulty_level INT COMMENT '题目难度',
    estimated_duration INT COMMENT '预估时长(秒)',
    
    -- 答题结果
    is_answered BOOLEAN DEFAULT FALSE COMMENT '是否已答题',
    is_correct BOOLEAN COMMENT '是否正确',
    mastery_after INT COMMENT '答题后的掌握度',
    answer_time TIMESTAMP COMMENT '答题时间',
    answer_duration INT COMMENT '实际答题时长(秒)',
    time_efficiency DECIMAL(5,2) COMMENT '时间效率(实际/标准)',
    
    -- 时间戳
    recommend_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '推荐时间',
    
    -- 索引
    INDEX idx_session (session_id),
    INDEX idx_student (student_id),
    INDEX idx_student_kp (student_id, knowledge_point_id),
    INDEX idx_recommend_time (recommend_time),
    INDEX idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='推荐记录表';

-- 3. 知识点练习进度表
CREATE TABLE IF NOT EXISTS knowledge_point_progress (
    id VARCHAR(64) PRIMARY KEY COMMENT '进度ID',
    session_id VARCHAR(64) COMMENT '关联练习会话',
    student_id VARCHAR(64) NOT NULL COMMENT '学生ID',
    knowledge_point_id VARCHAR(64) NOT NULL COMMENT '知识点ID',
    knowledge_point_name VARCHAR(100) COMMENT '知识点名称',
    
    -- 掌握度进度
    start_mastery INT COMMENT '本次练习开始时的掌握度',
    current_mastery INT COMMENT '当前掌握度',
    mastery_increase INT DEFAULT 0 COMMENT '已提升分数',
    
    -- 答题统计
    question_count INT DEFAULT 0 COMMENT '本次练习该知识点答题数',
    correct_count INT DEFAULT 0 COMMENT '正确数',
    total_duration INT DEFAULT 0 COMMENT '总用时(秒)',
    
    -- 推荐控制
    should_stop BOOLEAN DEFAULT FALSE COMMENT '是否应该停止推荐',
    stop_reason VARCHAR(50) COMMENT '停止原因: MASTERY_LIMIT/COOLDOWN/CONSECUTIVE_FAILURE',
    cooldown_until TIMESTAMP COMMENT '冷却期结束时间',
    
    -- 时间戳
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    
    -- 索引
    UNIQUE KEY uk_session_kp (session_id, knowledge_point_id),
    INDEX idx_student_kp (student_id, knowledge_point_id),
    INDEX idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识点练习进度表';

-- 4. 修改 question 表（添加时长相关字段）
ALTER TABLE question 
ADD COLUMN IF NOT EXISTS estimated_duration INT COMMENT 'AI预估时长(秒)',
ADD COLUMN IF NOT EXISTS actual_duration INT COMMENT '实际标准时长(秒) - 基于统计',
ADD COLUMN IF NOT EXISTS duration_sample_count INT DEFAULT 0 COMMENT '答题样本数量',
ADD COLUMN IF NOT EXISTS duration_sum BIGINT DEFAULT 0 COMMENT '总用时(用于计算平均)',
ADD COLUMN IF NOT EXISTS duration_median INT COMMENT '中位数用时',
ADD COLUMN IF NOT EXISTS last_duration_update TIMESTAMP COMMENT '最后更新时间';

-- 5. 修改 student_answer 表（添加时长相关字段）
ALTER TABLE student_answer
ADD COLUMN IF NOT EXISTS answer_duration INT COMMENT '答题时长(秒)',
ADD COLUMN IF NOT EXISTS standard_duration INT COMMENT '标准时长(秒)',
ADD COLUMN IF NOT EXISTS is_timeout BOOLEAN DEFAULT FALSE COMMENT '是否超时',
ADD COLUMN IF NOT EXISTS is_invalid BOOLEAN DEFAULT FALSE COMMENT '是否无效答题(乱猜)';

-- 6. 创建索引（优化查询性能）
CREATE INDEX IF NOT EXISTS idx_question_duration ON question(actual_duration);
CREATE INDEX IF NOT EXISTS idx_answer_duration ON student_answer(answer_duration);
CREATE INDEX IF NOT EXISTS idx_answer_student_kp ON student_answer(student_id, knowledge_point_id, created_time);

