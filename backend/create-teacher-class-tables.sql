-- 创建teacher_class表
CREATE TABLE IF NOT EXISTS teacher_class (
    id VARCHAR(36) PRIMARY KEY COMMENT '班级ID(UUID)',
    class_name VARCHAR(100) NOT NULL COMMENT '班级名称',
    grade VARCHAR(20) NOT NULL COMMENT '年级',
    class_number VARCHAR(20) NOT NULL COMMENT '班级编号',
    head_teacher_name VARCHAR(100) COMMENT '班主任姓名',
    school_year VARCHAR(20) COMMENT '学年(如2024-2025)',
    description TEXT COMMENT '班级描述',
    creator_id VARCHAR(36) NOT NULL COMMENT '创建人ID(教师)',
    student_count INT DEFAULT 0 COMMENT '学生人数',
    teacher_count INT DEFAULT 0 COMMENT '老师人数',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态(ACTIVE-正常)',
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BOOLEAN DEFAULT FALSE COMMENT '逻辑删除标识',
    INDEX idx_creator (creator_id),
    INDEX idx_grade_class (grade, class_number),
    INDEX idx_status (status),
    INDEX idx_deleted (deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='教师班级表';

-- 创建class_teacher关系表(班级-教师关联)
CREATE TABLE IF NOT EXISTS class_teacher (
    id VARCHAR(36) PRIMARY KEY COMMENT '关系ID(UUID)',
    class_id VARCHAR(36) NOT NULL COMMENT '班级ID',
    teacher_id VARCHAR(36) NOT NULL COMMENT '教师ID',
    subject VARCHAR(100) COMMENT '任教科目',
    is_head_teacher BOOLEAN DEFAULT FALSE COMMENT '是否班主任',
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BOOLEAN DEFAULT FALSE COMMENT '逻辑删除标识',
    UNIQUE KEY uk_class_teacher (class_id, teacher_id),
    INDEX idx_class (class_id),
    INDEX idx_teacher (teacher_id),
    INDEX idx_deleted (deleted),
    FOREIGN KEY (class_id) REFERENCES teacher_class(id) ON DELETE CASCADE,
    FOREIGN KEY (teacher_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班级教师关系表';

-- 创建class_student关系表(班级-学生关联)
CREATE TABLE IF NOT EXISTS class_student (
    id VARCHAR(36) PRIMARY KEY COMMENT '关系ID(UUID)',
    class_id VARCHAR(36) NOT NULL COMMENT '班级ID',
    student_id VARCHAR(36) NOT NULL COMMENT '学生ID',
    student_number VARCHAR(50) COMMENT '学号',
    join_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '加入时间',
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted BOOLEAN DEFAULT FALSE COMMENT '逻辑删除标识',
    UNIQUE KEY uk_class_student (class_id, student_id),
    INDEX idx_class (class_id),
    INDEX idx_student (student_id),
    INDEX idx_deleted (deleted),
    FOREIGN KEY (class_id) REFERENCES teacher_class(id) ON DELETE CASCADE,
    FOREIGN KEY (student_id) REFERENCES sys_user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='班级学生关系表';
