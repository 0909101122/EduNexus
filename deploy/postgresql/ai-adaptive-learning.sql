-- AI 自适应答题系统数据库表
-- 创建时间: 2025-10-17

-- 1. 题目表
CREATE TABLE IF NOT EXISTS question (
    id BIGSERIAL PRIMARY KEY,
    subject_type VARCHAR(50) NOT NULL,          -- 学科类型（数学、语文、英语等）
    knowledge_point VARCHAR(100) NOT NULL,      -- 知识点
    difficulty_level INTEGER NOT NULL CHECK (difficulty_level BETWEEN 1 AND 5),
    question_type VARCHAR(20) NOT NULL,         -- 题型（选择题、填空题、解答题）
    question_content TEXT NOT NULL,             -- 题目内容
    options TEXT,                                -- 选项（选择题专用，JSON字符串）
    correct_answer TEXT NOT NULL,               -- 正确答案
    answer_analysis TEXT,                       -- 答案解析
    is_ai_generated BOOLEAN DEFAULT FALSE,      -- 是否 AI 生成
    ai_prompt TEXT,                             -- AI 生成时的提示词
    is_template BOOLEAN DEFAULT FALSE,          -- 是否模板题（供AI学习）
    source VARCHAR(100),                        -- 来源（人工录入、中考真题等）
    use_count INTEGER DEFAULT 0,                -- 使用次数
    correct_rate DECIMAL(5,2),                  -- 正确率
    is_active BOOLEAN DEFAULT TRUE,             -- 是否激活
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 创建时间
    created_by VARCHAR(50),                     -- 创建人
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,  -- 更新时间
    updated_by VARCHAR(50),                     -- 更新人
    deleted BOOLEAN DEFAULT FALSE,              -- 逻辑删除
    remark TEXT                                 -- 备注
);

CREATE INDEX idx_question_subject_difficulty ON question(subject_type, difficulty_level);
CREATE INDEX idx_question_knowledge ON question(knowledge_point);
CREATE INDEX idx_question_ai_generated ON question(is_ai_generated);

COMMENT ON TABLE question IS '题目表';
COMMENT ON COLUMN question.difficulty_level IS '难度等级: 1-简单, 2-较易, 3-中等, 4-较难, 5-困难';
COMMENT ON COLUMN question.question_type IS '题型: 选择题/填空题/判断题/解答题';

-- 2. 答题记录表
CREATE TABLE IF NOT EXISTS answer_record (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,                 -- 学生 ID
    session_id VARCHAR(50) NOT NULL,            -- 答题会话 ID
    question_id BIGINT NOT NULL,                -- 题目 ID
    student_answer TEXT,                        -- 学生答案
    is_correct BOOLEAN NOT NULL,                -- 是否正确
    time_spent INTEGER,                         -- 答题用时（秒）
    difficulty_level INTEGER NOT NULL,          -- 题目难度
    knowledge_point VARCHAR(100),               -- 知识点
    hint_used BOOLEAN DEFAULT FALSE,            -- 是否使用提示
    ai_analysis_viewed BOOLEAN DEFAULT FALSE,   -- 是否查看 AI 解析
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(50),
    updated_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_by VARCHAR(50),
    deleted BOOLEAN DEFAULT FALSE,
    remark TEXT,
    
    CONSTRAINT fk_answer_question FOREIGN KEY (question_id) REFERENCES question(id)
);

CREATE INDEX idx_answer_student_session ON answer_record(student_id, session_id);
CREATE INDEX idx_answer_question ON answer_record(question_id);
CREATE INDEX idx_answer_student_time ON answer_record(student_id, created_time DESC);
CREATE INDEX idx_answer_session ON answer_record(session_id);

COMMENT ON TABLE answer_record IS '答题记录表';
COMMENT ON COLUMN answer_record.time_spent IS '答题用时，单位：秒';

-- 3. 答题会话表
CREATE TABLE IF NOT EXISTS practice_session (
    id VARCHAR(50) PRIMARY KEY,                 -- 会话 ID（UUID）
    student_id BIGINT NOT NULL,                 -- 学生 ID
    subject_type VARCHAR(50) NOT NULL,          -- 学科类型
    start_difficulty INTEGER DEFAULT 3 CHECK (start_difficulty BETWEEN 1 AND 5),
    current_difficulty INTEGER NOT NULL CHECK (current_difficulty BETWEEN 1 AND 5),
    total_questions INTEGER DEFAULT 0,          -- 总题数
    correct_count INTEGER DEFAULT 0,            -- 答对数
    accuracy_rate DECIMAL(5,2),                 -- 正确率
    average_time DECIMAL(8,2),                  -- 平均用时
    status VARCHAR(20) DEFAULT 'active',        -- 状态（active/completed）
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    ai_evaluation TEXT,                         -- AI 学情评估
    
    CONSTRAINT chk_session_status CHECK (status IN ('active', 'paused', 'completed', 'abandoned'))
);

CREATE INDEX idx_session_student ON practice_session(student_id, started_at DESC);
CREATE INDEX idx_session_status ON practice_session(status);

COMMENT ON TABLE practice_session IS '答题会话表';
COMMENT ON COLUMN practice_session.status IS '状态: active-进行中, paused-暂停, completed-已完成, abandoned-已放弃';

-- 4. 学生能力画像表
CREATE TABLE IF NOT EXISTS student_ability_profile (
    id BIGSERIAL PRIMARY KEY,
    student_id BIGINT NOT NULL,                 -- 学生 ID
    subject_type VARCHAR(50) NOT NULL,          -- 学科类型
    overall_level INTEGER DEFAULT 3 CHECK (overall_level BETWEEN 1 AND 5),
    knowledge_points JSONB,                     -- 知识点掌握情况
    weak_points JSONB,                          -- 薄弱点
    strong_points JSONB,                        -- 优势点
    total_practice_count INTEGER DEFAULT 0,     -- 总练习次数
    total_correct_count INTEGER DEFAULT 0,      -- 总答对次数
    last_practice_at TIMESTAMP,                 -- 最后练习时间
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT uk_student_subject UNIQUE (student_id, subject_type)
);

CREATE INDEX idx_ability_student ON student_ability_profile(student_id);
CREATE INDEX idx_ability_subject ON student_ability_profile(subject_type);

COMMENT ON TABLE student_ability_profile IS '学生能力画像表';
COMMENT ON COLUMN student_ability_profile.knowledge_points IS 'JSON格式: {"代数": {"level": 4, "accuracy": 0.85}}';

-- 5. AI 生成题目缓存表
CREATE TABLE IF NOT EXISTS ai_question_cache (
    id BIGSERIAL PRIMARY KEY,
    subject_type VARCHAR(50) NOT NULL,
    knowledge_point VARCHAR(100) NOT NULL,
    difficulty_level INTEGER NOT NULL CHECK (difficulty_level BETWEEN 1 AND 5),
    question_content TEXT NOT NULL,
    options JSONB,
    correct_answer TEXT NOT NULL,
    answer_analysis TEXT,
    ai_model VARCHAR(50),                       -- 使用的 AI 模型
    generation_prompt TEXT,                     -- 生成提示词
    is_used BOOLEAN DEFAULT FALSE,              -- 是否已使用
    quality_score DECIMAL(3,2),                 -- 质量评分（0-1）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    expires_at TIMESTAMP,                       -- 过期时间（默认 7 天）
    
    CONSTRAINT chk_quality_score CHECK (quality_score BETWEEN 0 AND 1)
);

CREATE INDEX idx_cache_subject_difficulty ON ai_question_cache(subject_type, difficulty_level, is_used);
CREATE INDEX idx_cache_expires ON ai_question_cache(expires_at);

COMMENT ON TABLE ai_question_cache IS 'AI生成题目缓存表（减少AI调用成本）';
COMMENT ON COLUMN ai_question_cache.quality_score IS '质量评分，由AI或人工评定';

-- 6. 知识点字典表
CREATE TABLE IF NOT EXISTS knowledge_point_dict (
    id BIGSERIAL PRIMARY KEY,
    subject_type VARCHAR(50) NOT NULL,          -- 学科类型
    parent_id BIGINT,                           -- 父知识点 ID（树形结构）
    name VARCHAR(100) NOT NULL,                 -- 知识点名称
    code VARCHAR(50) NOT NULL,                  -- 知识点编码
    level INTEGER NOT NULL,                     -- 层级（1-一级, 2-二级...）
    description TEXT,                           -- 描述
    difficulty_range VARCHAR(10),               -- 难度范围（如 "2-4"）
    sort_order INTEGER DEFAULT 0,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    CONSTRAINT uk_knowledge_code UNIQUE (subject_type, code),
    CONSTRAINT fk_knowledge_parent FOREIGN KEY (parent_id) REFERENCES knowledge_point_dict(id)
);

CREATE INDEX idx_knowledge_subject ON knowledge_point_dict(subject_type);
CREATE INDEX idx_knowledge_parent ON knowledge_point_dict(parent_id);

COMMENT ON TABLE knowledge_point_dict IS '知识点字典表（树形结构）';

-- 示例数据：数学知识点
INSERT INTO knowledge_point_dict (subject_type, parent_id, name, code, level, description, difficulty_range) VALUES
('数学', NULL, '代数', 'MATH_ALGEBRA', 1, '代数相关知识', '1-5'),
('数学', 1, '一元一次方程', 'MATH_ALG_LINEAR_EQ', 2, '一元一次方程的解法', '2-3'),
('数学', 1, '一元二次方程', 'MATH_ALG_QUADRATIC_EQ', 2, '一元二次方程的解法', '3-4'),
('数学', 1, '函数', 'MATH_ALG_FUNCTION', 2, '函数的概念和性质', '3-5'),
('数学', NULL, '几何', 'MATH_GEOMETRY', 1, '几何相关知识', '1-5'),
('数学', 5, '平面几何', 'MATH_GEO_PLANE', 2, '平面几何基础', '2-4'),
('数学', 5, '立体几何', 'MATH_GEO_SOLID', 2, '立体几何基础', '4-5');

-- 示例数据：数学题目
INSERT INTO question (subject_type, knowledge_point, difficulty_level, question_type, question_content, options, correct_answer, answer_analysis, is_ai_generated) VALUES
-- 简单题
('数学', '一元一次方程', 1, '选择题', 
 '方程 2x + 3 = 7 的解是多少？',
 '["A. x = 1", "B. x = 2", "C. x = 3", "D. x = 4"]'::jsonb,
 'B',
 '解题思路：\n1. 移项：2x = 7 - 3\n2. 化简：2x = 4\n3. 系数化为1：x = 2\n关键知识点：移项、合并同类项',
 FALSE),

-- 中等题
('数学', '一元二次方程', 3, '选择题',
 '方程 x² - 5x + 6 = 0 的两个根之和是多少？',
 '["A. 3", "B. 4", "C. 5", "D. 6"]'::jsonb,
 'C',
 '解题思路：\n根据韦达定理，对于方程 ax² + bx + c = 0，\n两根之和 = -b/a = -(-5)/1 = 5\n也可以解方程验证：(x-2)(x-3)=0，x₁=2, x₂=3，和为5',
 FALSE),

-- 较难题
('数学', '函数', 4, '选择题',
 '函数 f(x) = 2x + 1 的反函数是？',
 '["A. f⁻¹(x) = (x-1)/2", "B. f⁻¹(x) = (x+1)/2", "C. f⁻¹(x) = 2x-1", "D. f⁻¹(x) = x/2+1"]'::jsonb,
 'A',
 '解题思路：\n1. 设 y = 2x + 1\n2. 用 x 表示 y：2x = y - 1\n3. 解出 x：x = (y - 1) / 2\n4. 交换 x 和 y：f⁻¹(x) = (x - 1) / 2\n关键：反函数就是原函数的逆运算',
 FALSE);

-- 更新题目使用统计的触发器
CREATE OR REPLACE FUNCTION update_question_stats()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE question 
    SET 
        use_count = use_count + 1,
        correct_rate = (
            SELECT ROUND(
                (COUNT(*) FILTER (WHERE is_correct = TRUE)::DECIMAL / COUNT(*)) * 100,
                2
            )
            FROM answer_record 
            WHERE question_id = NEW.question_id
        ),
        updated_time = CURRENT_TIMESTAMP
    WHERE id = NEW.question_id;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_question_stats
AFTER INSERT ON answer_record
FOR EACH ROW
EXECUTE FUNCTION update_question_stats();

-- 更新会话统计的触发器
CREATE OR REPLACE FUNCTION update_session_stats()
RETURNS TRIGGER AS $$
BEGIN
    UPDATE practice_session 
    SET 
        total_questions = (
            SELECT COUNT(*) 
            FROM answer_record 
            WHERE session_id = NEW.session_id
        ),
        correct_count = (
            SELECT COUNT(*) 
            FROM answer_record 
            WHERE session_id = NEW.session_id AND is_correct = TRUE
        ),
        accuracy_rate = (
            SELECT ROUND(
                (COUNT(*) FILTER (WHERE is_correct = TRUE)::DECIMAL / COUNT(*)) * 100,
                2
            )
            FROM answer_record 
            WHERE session_id = NEW.session_id
        ),
        average_time = (
            SELECT ROUND(AVG(time_spent), 2)
            FROM answer_record 
            WHERE session_id = NEW.session_id AND time_spent IS NOT NULL
        )
    WHERE id = NEW.session_id;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_session_stats
AFTER INSERT ON answer_record
FOR EACH ROW
EXECUTE FUNCTION update_session_stats();

-- 更新学生能力画像的触发器
CREATE OR REPLACE FUNCTION update_student_profile()
RETURNS TRIGGER AS $$
DECLARE
    v_student_id BIGINT;
    v_subject_type VARCHAR(50);
BEGIN
    -- 从会话中获取学生 ID 和学科类型
    SELECT student_id, subject_type 
    INTO v_student_id, v_subject_type
    FROM practice_session 
    WHERE id = NEW.session_id;
    
    -- 更新或插入学生能力画像
    INSERT INTO student_ability_profile (student_id, subject_type, total_practice_count, total_correct_count, last_practice_at)
    VALUES (
        v_student_id,
        v_subject_type,
        1,
        CASE WHEN NEW.is_correct THEN 1 ELSE 0 END,
        CURRENT_TIMESTAMP
    )
    ON CONFLICT (student_id, subject_type) 
    DO UPDATE SET
        total_practice_count = student_ability_profile.total_practice_count + 1,
        total_correct_count = student_ability_profile.total_correct_count + CASE WHEN NEW.is_correct THEN 1 ELSE 0 END,
        last_practice_at = CURRENT_TIMESTAMP;
    
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_update_student_profile
AFTER INSERT ON answer_record
FOR EACH ROW
EXECUTE FUNCTION update_student_profile();

-- 自动清理过期缓存的函数
CREATE OR REPLACE FUNCTION clean_expired_cache()
RETURNS INTEGER AS $$
DECLARE
    deleted_count INTEGER;
BEGIN
    DELETE FROM ai_question_cache 
    WHERE expires_at < CURRENT_TIMESTAMP;
    
    GET DIAGNOSTICS deleted_count = ROW_COUNT;
    RETURN deleted_count;
END;
$$ LANGUAGE plpgsql;

-- 定期清理过期缓存（需要配合定时任务）
COMMENT ON FUNCTION clean_expired_cache() IS '清理过期的AI题目缓存，返回删除的记录数';

-- 查询学生最近练习情况的视图
CREATE OR REPLACE VIEW v_student_recent_practice AS
SELECT 
    ps.student_id,
    ps.subject_type,
    ps.id AS session_id,
    ps.started_at,
    ps.completed_at,
    ps.total_questions,
    ps.correct_count,
    ps.accuracy_rate,
    ps.average_time,
    ps.status,
    COUNT(ar.id) AS answered_count,
    AVG(ar.difficulty_level) AS avg_difficulty
FROM practice_session ps
LEFT JOIN answer_record ar ON ps.id = ar.session_id
GROUP BY ps.id
ORDER BY ps.started_at DESC;

COMMENT ON VIEW v_student_recent_practice IS '学生最近练习情况视图';

-- 插入测试数据
DO $$
BEGIN
    -- 注意：实际使用时，student_id 应该关联到真实的学生表
    -- 这里使用测试数据
    
    -- 插入测试会话
    INSERT INTO practice_session (id, student_id, subject_type, start_difficulty, current_difficulty, status)
    VALUES ('test-session-001', 1001, '数学', 3, 3, 'active');
    
    RAISE NOTICE '✅ AI 自适应答题系统数据库表创建完成！';
    RAISE NOTICE '📊 已创建 6 张表：question, answer_record, practice_session, student_ability_profile, ai_question_cache, knowledge_point_dict';
    RAISE NOTICE '🔧 已创建 3 个触发器：自动更新题目统计、会话统计、学生画像';
    RAISE NOTICE '📝 已插入示例数据：7 个知识点 + 3 道数学题';
END $$;

-- ========================================
-- 8. 学生掌握度快照表（用于趋势分析）
-- 创建时间: 2025-11-10
-- 用途：记录学生知识点掌握度的历史快照，支持趋势分析
-- ========================================

CREATE TABLE IF NOT EXISTS student_mastery_snapshot (
    id VARCHAR(50) PRIMARY KEY,                      -- 快照ID（UUID）
    student_id VARCHAR(50) NOT NULL,                 -- 学生ID
    knowledge_point_id VARCHAR(50) NOT NULL,         -- 知识点ID（Neo4j节点ID）
    knowledge_point_name VARCHAR(200),               -- 知识点名称（冗余字段）
    grade VARCHAR(20),                               -- 年级
    subject VARCHAR(50),                             -- 学科
    mastery_level INTEGER NOT NULL,                  -- 掌握度 0-100
    confidence_level INTEGER NOT NULL,               -- 置信度 0-100
    practice_count INTEGER DEFAULT 0,                -- 练习次数
    correct_count INTEGER DEFAULT 0,                 -- 正确次数
    wrong_count INTEGER DEFAULT 0,                   -- 错误次数
    snapshot_date DATE NOT NULL,                     -- 快照日期
    created_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP -- 创建时间
);

CREATE INDEX idx_mastery_snapshot_student ON student_mastery_snapshot(student_id, snapshot_date);
CREATE INDEX idx_mastery_snapshot_kp ON student_mastery_snapshot(knowledge_point_id, snapshot_date);
CREATE INDEX idx_mastery_snapshot_subject ON student_mastery_snapshot(student_id, subject, snapshot_date);
CREATE UNIQUE INDEX idx_mastery_snapshot_unique ON student_mastery_snapshot(student_id, knowledge_point_id, snapshot_date);

COMMENT ON TABLE student_mastery_snapshot IS '学生知识点掌握度快照表（用于趋势分析）';
COMMENT ON COLUMN student_mastery_snapshot.snapshot_date IS '快照日期（每周一凌晨2点记录）';
COMMENT ON COLUMN student_mastery_snapshot.mastery_level IS '掌握度：0-100，>=75已掌握，45-75学习中，<45薄弱';
COMMENT ON COLUMN student_mastery_snapshot.confidence_level IS '置信度：基于练习次数，越多越可信';

-- ⭐ 定时任务说明：
-- 后端 Spring Boot 定时任务每周一凌晨2点自动执行快照记录
-- 代码位置：backend/src/main/java/com/business/integration/scheduler/MasterySnapshotScheduler.java
-- Cron 表达式：0 0 2 * * MON（每周一凌晨2点）


