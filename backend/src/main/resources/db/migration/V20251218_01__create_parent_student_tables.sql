-- ==========================================
-- 家长-学生关联 & 学生绑定码表
-- 版本: V20251218_01
-- 说明:
--   1. parent_student_relation  - 家长与学生的绑定关系
--   2. student_bind_code        - 学生生成的绑定码（含二维码），用于家长绑定
-- ==========================================

-- 家长-学生关联表
CREATE TABLE IF NOT EXISTS parent_student_relation (
    id VARCHAR(50) PRIMARY KEY,
    parent_id VARCHAR(50) NOT NULL,
    student_id VARCHAR(50) NOT NULL,
    relation_type VARCHAR(20) NOT NULL,
    bind_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    deleted BOOLEAN NOT NULL DEFAULT FALSE
);

COMMENT ON TABLE parent_student_relation IS '家长-学生关联表';
COMMENT ON COLUMN parent_student_relation.parent_id IS '家长用户ID（sys_user.id）';
COMMENT ON COLUMN parent_student_relation.student_id IS '学生用户ID（sys_user.id）';
COMMENT ON COLUMN parent_student_relation.relation_type IS '关系类型：FATHER-父亲，MOTHER-母亲';
COMMENT ON COLUMN parent_student_relation.bind_time IS '绑定时间';
COMMENT ON COLUMN parent_student_relation.deleted IS '逻辑删除标记';

-- 一个家长与一个学生只能绑定一次
CREATE UNIQUE INDEX IF NOT EXISTS uk_parent_student
    ON parent_student_relation (parent_id, student_id)
    WHERE deleted = FALSE;

-- 按家长/学生查询的索引
CREATE INDEX IF NOT EXISTS idx_parent_student_parent
    ON parent_student_relation (parent_id)
    WHERE deleted = FALSE;

CREATE INDEX IF NOT EXISTS idx_parent_student_student
    ON parent_student_relation (student_id)
    WHERE deleted = FALSE;


-- 学生绑定码表
CREATE TABLE IF NOT EXISTS student_bind_code (
    id VARCHAR(50) PRIMARY KEY,
    student_id VARCHAR(50) NOT NULL,
    bind_code VARCHAR(20) NOT NULL,
    qr_code_content TEXT,
    expire_time TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    is_used BOOLEAN NOT NULL DEFAULT FALSE,
    used_time TIMESTAMP WITHOUT TIME ZONE,
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE student_bind_code IS '学生绑定码表（包含文本绑定码和二维码内容）';
COMMENT ON COLUMN student_bind_code.student_id IS '学生用户ID（sys_user.id）';
COMMENT ON COLUMN student_bind_code.bind_code IS '绑定码（6位数字或字母数字组合）';
COMMENT ON COLUMN student_bind_code.qr_code_content IS '二维码内容（JSON字符串，包含绑定码等信息）';
COMMENT ON COLUMN student_bind_code.expire_time IS '绑定码过期时间';
COMMENT ON COLUMN student_bind_code.is_used IS '是否已使用';
COMMENT ON COLUMN student_bind_code.used_time IS '绑定码使用时间';

-- 绑定码在任意时刻必须全局唯一
CREATE UNIQUE INDEX IF NOT EXISTS uk_student_bind_code_code
    ON student_bind_code (bind_code);

-- 查询某学生当前有效绑定码
CREATE INDEX IF NOT EXISTS idx_student_bind_code_student
    ON student_bind_code (student_id, is_used, expire_time);

-- 按过期时间与使用状态清理
CREATE INDEX IF NOT EXISTS idx_student_bind_code_expire_time
    ON student_bind_code (expire_time, is_used);


