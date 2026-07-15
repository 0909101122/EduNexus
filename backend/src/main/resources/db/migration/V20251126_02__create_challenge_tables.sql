-- ==========================================
-- 闯关模式核心表
-- 版本: V20251126_02
-- ==========================================

-- 1. 地图信息（按年级/学期/章节组织）
CREATE TABLE IF NOT EXISTS challenge_map (
    id              VARCHAR(50) PRIMARY KEY,
    title           VARCHAR(100) NOT NULL,
    grade           VARCHAR(50) NOT NULL,
    term            VARCHAR(20) NOT NULL,
    textbook_version VARCHAR(100) NOT NULL,
    chapter_id      VARCHAR(50),
    difficulty_min  INTEGER DEFAULT 1,
    difficulty_max  INTEGER DEFAULT 5,
    cover_url       VARCHAR(255),
    sort_order      INTEGER DEFAULT 0,
    created_time    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_time    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE challenge_map IS '闯关地图（年级/学期/章节）';
COMMENT ON COLUMN challenge_map.term IS '学期：上学期/下学期';

CREATE INDEX IF NOT EXISTS idx_challenge_map_grade_term
    ON challenge_map (grade, term, textbook_version);

-- 2. 关卡表
CREATE TABLE IF NOT EXISTS challenge_stage (
    id               VARCHAR(50) PRIMARY KEY,
    map_id           VARCHAR(50) NOT NULL,
    knowledge_point_id VARCHAR(50),
    title            VARCHAR(100) NOT NULL,
    description      TEXT,
    difficulty_level INTEGER NOT NULL DEFAULT 3,
    stage_type       VARCHAR(20) NOT NULL DEFAULT 'NORMAL', -- NORMAL / ELITE / BOSS
    reward_points    INTEGER NOT NULL DEFAULT 5,
    sort_order       INTEGER NOT NULL DEFAULT 0,
    prev_stage_id    VARCHAR(50),
    created_time     TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_time     TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_challenge_stage_map FOREIGN KEY (map_id) REFERENCES challenge_map (id) ON DELETE CASCADE
);

COMMENT ON TABLE challenge_stage IS '闯关关卡';
COMMENT ON COLUMN challenge_stage.stage_type IS '关卡类型：NORMAL/ELITE/BOSS';

CREATE INDEX IF NOT EXISTS idx_challenge_stage_map
    ON challenge_stage (map_id, sort_order);

-- 3. 奖励配置（首期仅积分）
CREATE TABLE IF NOT EXISTS challenge_reward (
    id           VARCHAR(50) PRIMARY KEY,
    reward_type  VARCHAR(20) NOT NULL DEFAULT 'POINTS', -- POINTS
    amount       INTEGER NOT NULL DEFAULT 0,
    description  VARCHAR(200),
    created_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE challenge_reward IS '闯关奖励配置';

-- 4. 闯关进度
CREATE TABLE IF NOT EXISTS challenge_progress (
    id             VARCHAR(50) PRIMARY KEY,
    student_id     VARCHAR(50) NOT NULL,
    stage_id       VARCHAR(50) NOT NULL,
    status         VARCHAR(20) NOT NULL DEFAULT 'LOCKED', -- LOCKED / PENDING / COMPLETED
    stars          INTEGER NOT NULL DEFAULT 0,
    best_score     INTEGER,
    mode           VARCHAR(20) NOT NULL DEFAULT 'NORMAL', -- NORMAL / ELITE
    best_time_sec  INTEGER,
    last_pass_time TIMESTAMP WITHOUT TIME ZONE,
    updated_time   TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_challenge_progress_stage FOREIGN KEY (stage_id) REFERENCES challenge_stage (id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_challenge_progress
    ON challenge_progress (student_id, stage_id);

-- 5. 学生奖励库存（积分等）
CREATE TABLE IF NOT EXISTS challenge_inventory (
    id           VARCHAR(50) PRIMARY KEY,
    student_id   VARCHAR(50) NOT NULL,
    reward_type  VARCHAR(20) NOT NULL DEFAULT 'POINTS',
    total_amount INTEGER NOT NULL DEFAULT 0,
    updated_time TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_challenge_inventory
    ON challenge_inventory (student_id, reward_type);

