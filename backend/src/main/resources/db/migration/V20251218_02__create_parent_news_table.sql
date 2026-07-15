-- ==========================================
-- 家长端资讯表 parent_news
-- 版本: V20251218_02
-- 说明:
--   存储家长端首页及资讯列表展示的教育资讯内容
-- ==========================================

CREATE TABLE IF NOT EXISTS parent_news (
    id              VARCHAR(50) PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    sub_title       VARCHAR(255),
    keywords        VARCHAR(255),
    author          VARCHAR(100) NOT NULL,
    cover_image     VARCHAR(512),
    category        VARCHAR(50) NOT NULL,
    content         TEXT NOT NULL,
    is_top          BOOLEAN NOT NULL DEFAULT FALSE,
    publish_status  VARCHAR(20) NOT NULL,
    publish_time    TIMESTAMP WITHOUT TIME ZONE,
    view_count      INT NOT NULL DEFAULT 0,
    created_by      VARCHAR(50),
    created_time    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    updated_by      VARCHAR(50),
    updated_time    TIMESTAMP WITHOUT TIME ZONE NOT NULL DEFAULT NOW(),
    remark          TEXT,
    deleted         BOOLEAN NOT NULL DEFAULT FALSE
);

COMMENT ON TABLE parent_news IS '家长端资讯表';
COMMENT ON COLUMN parent_news.title IS '大标题';
COMMENT ON COLUMN parent_news.sub_title IS '小标题';
COMMENT ON COLUMN parent_news.keywords IS '关键词，逗号分隔';
COMMENT ON COLUMN parent_news.author IS '作者';
COMMENT ON COLUMN parent_news.cover_image IS '封面图片URL，如为空可用正文第一张图片';
COMMENT ON COLUMN parent_news.category IS '资讯类型：教育政策/身心成长/学习方法';
COMMENT ON COLUMN parent_news.is_top IS '是否置顶';
COMMENT ON COLUMN parent_news.publish_status IS '发布状态：DRAFT/PUBLISHED/OFFLINE';
COMMENT ON COLUMN parent_news.publish_time IS '发布时间';

-- 分类+状态索引
CREATE INDEX IF NOT EXISTS idx_parent_news_category_status
    ON parent_news (category, publish_status, deleted);

-- 发布时间索引
CREATE INDEX IF NOT EXISTS idx_parent_news_publish_time
    ON parent_news (publish_time, publish_status, deleted);


