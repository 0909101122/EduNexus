-- ==========================================
-- 章节日历配置表
-- 版本: V20251128_01
-- 说明: 创建 chapter_schedule 表，用于可视化配置章节的学习日期
-- ==========================================

-- 章节日历配置表
CREATE TABLE IF NOT EXISTS chapter_schedule (
    id VARCHAR(50) PRIMARY KEY,
    
    -- 关联字段
    chapter_id VARCHAR(50) NOT NULL,                    -- 章节ID（章或节的ID，支持指向节）
    academic_term_config_id VARCHAR(50),              -- 关联的学期日程ID（可选，用于快速查询）
    
    -- 筛选维度（冗余字段，方便查询）
    grade VARCHAR(50) NOT NULL,                        -- 年级
    subject_type VARCHAR(50) NOT NULL,                 -- 学科类型
    semester VARCHAR(20) NOT NULL,                    -- 学期（上册、下册）
    edition VARCHAR(100),                             -- 教材版本
    academic_year VARCHAR(20),                        -- 学年（如：2025-2026）
    
    -- 日期配置
    start_date DATE NOT NULL,                          -- 章节开始学习日期
    end_date DATE NOT NULL,                            -- 章节结束学习日期（自动从学期日程获取）
    
    -- 数据来源
    schedule_source VARCHAR(20) DEFAULT '手动配置',   -- 数据来源：手动配置 / 自动生成
    
    -- 审计字段
    remark TEXT,                                       -- 备注
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    created_by VARCHAR(50),
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_by VARCHAR(50),
    
    -- 外键约束
    CONSTRAINT fk_chapter_schedule_chapter 
        FOREIGN KEY (chapter_id) REFERENCES chapter(id) ON DELETE CASCADE,
    CONSTRAINT fk_chapter_schedule_term_config 
        FOREIGN KEY (academic_term_config_id) REFERENCES academic_term_config(id) ON DELETE SET NULL
);

COMMENT ON TABLE chapter_schedule IS '章节日历配置表';
COMMENT ON COLUMN chapter_schedule.chapter_id IS '章节ID（章或节的ID，支持指向节）';
COMMENT ON COLUMN chapter_schedule.academic_term_config_id IS '关联的学期日程ID（可选，用于快速查询）';
COMMENT ON COLUMN chapter_schedule.grade IS '年级（冗余字段，方便查询）';
COMMENT ON COLUMN chapter_schedule.subject_type IS '学科类型（冗余字段，方便查询）';
COMMENT ON COLUMN chapter_schedule.semester IS '学期（上册、下册，冗余字段）';
COMMENT ON COLUMN chapter_schedule.edition IS '教材版本（冗余字段）';
COMMENT ON COLUMN chapter_schedule.academic_year IS '学年（如：2025-2026，冗余字段）';
COMMENT ON COLUMN chapter_schedule.start_date IS '章节开始学习日期';
COMMENT ON COLUMN chapter_schedule.end_date IS '章节结束学习日期（自动从学期日程获取）';
COMMENT ON COLUMN chapter_schedule.schedule_source IS '数据来源：手动配置 / 自动生成';

-- 唯一约束：同一个章节在同一学年仅有一条有效配置
CREATE UNIQUE INDEX IF NOT EXISTS uq_chapter_schedule_unique
    ON chapter_schedule (chapter_id, academic_year)
    WHERE academic_year IS NOT NULL;

-- 索引：优化筛选查询
CREATE INDEX IF NOT EXISTS idx_chapter_schedule_filter
    ON chapter_schedule (grade, subject_type, semester, edition, academic_year);

-- 索引：优化日期范围查询
CREATE INDEX IF NOT EXISTS idx_chapter_schedule_date
    ON chapter_schedule (start_date, end_date);

-- 索引：优化章节查询
CREATE INDEX IF NOT EXISTS idx_chapter_schedule_chapter
    ON chapter_schedule (chapter_id);

-- 索引：优化学期日程关联查询
CREATE INDEX IF NOT EXISTS idx_chapter_schedule_term_config
    ON chapter_schedule (academic_term_config_id);

-- 日期校验约束
ALTER TABLE chapter_schedule
    ADD CONSTRAINT chk_chapter_schedule_date 
        CHECK (end_date >= start_date);

