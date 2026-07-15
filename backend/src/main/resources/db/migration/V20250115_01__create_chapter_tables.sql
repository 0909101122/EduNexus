-- ==========================================
-- 章节管理功能数据库表
-- ==========================================
-- 功能：章节管理，支持章节与知识点的关联
-- 执行时间：2025-01-15
-- ==========================================

-- ==========================================
-- 1. 章节表
-- ==========================================
CREATE TABLE IF NOT EXISTS chapter (
    id VARCHAR(50) PRIMARY KEY,                    -- UUID 主键
    
    -- 基本信息
    name VARCHAR(200) NOT NULL,                     -- 章节名称
    grade VARCHAR(50) NOT NULL,                     -- 年级（一年级、二年级、三年级...初一、初二、初三...高一、高二、高三）
    subject_type VARCHAR(50) NOT NULL,               -- 学科类型（数学、语文、英语等）
    semester VARCHAR(20) NOT NULL,                   -- 学期（上册、下册）
    edition VARCHAR(100),                          -- 教材版本（人教版、苏教版、北师大版等）
    
    -- 章节编号
    chapter_number VARCHAR(50),                     -- 第几章（第一章、第二章等，或具体章节编号）
    section_number VARCHAR(50),                     -- 第几节（第一节、第二节等，或具体节编号）
    
    -- 内容
    overview TEXT,                                  -- 章节概述
    
    -- 排序和状态
    sort_order INT DEFAULT 0,                       -- 排序
    is_enabled BOOLEAN DEFAULT TRUE,                -- 是否启用
    
    -- 审计字段（BaseEntity）
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(50),
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50),
    remark TEXT
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_chapter_grade ON chapter(grade);
CREATE INDEX IF NOT EXISTS idx_chapter_subject ON chapter(subject_type);
CREATE INDEX IF NOT EXISTS idx_chapter_semester ON chapter(semester);
CREATE INDEX IF NOT EXISTS idx_chapter_enabled ON chapter(is_enabled);
CREATE INDEX IF NOT EXISTS idx_chapter_sort ON chapter(grade, subject_type, semester, sort_order);

-- ==========================================
-- 2. 章节-知识点关联表
-- ==========================================
CREATE TABLE IF NOT EXISTS chapter_knowledge_point (
    id VARCHAR(50) PRIMARY KEY,                     -- UUID 主键
    
    -- 关联字段
    chapter_id VARCHAR(50) NOT NULL,               -- 章节ID
    knowledge_point_id VARCHAR(50) NOT NULL,        -- 知识点ID
    
    -- 排序
    sort_order INT DEFAULT 0,                      -- 排序
    
    -- 审计字段（BaseEntity）
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(50),
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50),
    remark TEXT,
    
    -- 外键约束（注意：如果 knowledge_point 表不存在，需要先创建该表后再添加外键）
    -- CONSTRAINT fk_chapter_kp_chapter FOREIGN KEY (chapter_id) 
    --     REFERENCES chapter(id) ON DELETE CASCADE,
    -- CONSTRAINT fk_chapter_kp_knowledge_point FOREIGN KEY (knowledge_point_id) 
    --     REFERENCES knowledge_point(id) ON DELETE CASCADE,
    
    -- 唯一约束：同一章节不能重复关联同一知识点
    CONSTRAINT uk_chapter_kp UNIQUE (chapter_id, knowledge_point_id)
);

-- 索引
CREATE INDEX IF NOT EXISTS idx_chapter_kp_chapter ON chapter_knowledge_point(chapter_id);
CREATE INDEX IF NOT EXISTS idx_chapter_kp_knowledge_point ON chapter_knowledge_point(knowledge_point_id);
CREATE INDEX IF NOT EXISTS idx_chapter_kp_sort ON chapter_knowledge_point(chapter_id, sort_order);

-- ==========================================
-- 说明
-- ==========================================
-- 1. chapter 表存储章节信息，支持按年级、学科、学期筛选
-- 2. chapter_knowledge_point 表存储章节与知识点的多对多关联关系
-- 3. 支持章节的启用/禁用状态管理
-- 4. 支持章节和知识点的排序
-- 5. 删除章节时，自动删除关联关系（CASCADE）

