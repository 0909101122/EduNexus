-- 学生知识点掌握度表
CREATE TABLE IF NOT EXISTS student_knowledge_mastery (
    id VARCHAR(36) PRIMARY KEY,
    student_id VARCHAR(36) NOT NULL COMMENT '学生ID',
    knowledge_point_id VARCHAR(36) NOT NULL COMMENT '知识点ID（Neo4j节点ID）',
    knowledge_point_name VARCHAR(200) COMMENT '知识点名称（冗余字段，便于查询）',
    grade VARCHAR(50) COMMENT '年级',
    subject VARCHAR(50) COMMENT '学科',
    
    -- 掌握度相关
    mastery_level INT NOT NULL DEFAULT 0 COMMENT '掌握度 0-100',
    confidence_level INT COMMENT '置信度 0-100（练习次数越多越高）',
    
    -- 练习统计
    practice_count INT NOT NULL DEFAULT 0 COMMENT '练习次数',
    correct_count INT NOT NULL DEFAULT 0 COMMENT '正确次数',
    wrong_count INT NOT NULL DEFAULT 0 COMMENT '错误次数',
    
    -- 时间相关
    last_practice_time TIMESTAMP NULL COMMENT '最后练习时间',
    first_practice_time TIMESTAMP NULL COMMENT '首次练习时间',
    
    -- 标准字段
    created_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    -- 唯一索引：一个学生对一个知识点只有一条记录
    UNIQUE KEY uk_student_kp (student_id, knowledge_point_id),
    
    -- 查询索引
    INDEX idx_student (student_id),
    INDEX idx_kp (knowledge_point_id),
    INDEX idx_mastery (mastery_level),
    INDEX idx_last_practice (last_practice_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生知识点掌握度表';

