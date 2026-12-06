-- 大学生资源信息分享平台 — MySQL 8
CREATE DATABASE IF NOT EXISTS college_resource_share
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;

USE college_resource_share;

DROP TABLE IF EXISTS comment;
DROP TABLE IF EXISTS post_like;
DROP TABLE IF EXISTS favorite_activity;
DROP TABLE IF EXISTS share_post;
DROP TABLE IF EXISTS marketing_activity;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    username      VARCHAR(64)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    nickname      VARCHAR(64)  NOT NULL,
    school        VARCHAR(128) DEFAULT NULL COMMENT '学校',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP
) COMMENT '用户';

CREATE TABLE marketing_activity (
    id            BIGINT PRIMARY KEY AUTO_INCREMENT,
    title         VARCHAR(200) NOT NULL,
    platform      VARCHAR(100) NOT NULL COMMENT '电商平台/品牌',
    activity_type VARCHAR(32)  NOT NULL COMMENT 'PRESALE/COUPON/FLASH_SALE/OTHER',
    description   TEXT,
    link_url      VARCHAR(512) DEFAULT NULL,
    start_time    DATETIME     DEFAULT NULL,
    end_time      DATETIME     DEFAULT NULL,
    heat_score    INT          NOT NULL DEFAULT 0 COMMENT '热度',
    creator_id    BIGINT       NOT NULL,
    status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1上架 0下架',
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_type_time (activity_type, start_time),
    INDEX idx_platform (platform),
    CONSTRAINT fk_activity_creator FOREIGN KEY (creator_id) REFERENCES sys_user (id)
) COMMENT '营销活动/优惠信息';

CREATE TABLE share_post (
    id          BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    activity_id BIGINT       DEFAULT NULL COMMENT '关联活动，可空',
    title       VARCHAR(200) NOT NULL,
    content     TEXT         NOT NULL COMMENT '薅羊毛经验/攻略',
    tags        VARCHAR(255) DEFAULT NULL COMMENT '逗号分隔标签',
    view_count  INT          NOT NULL DEFAULT 0,
    like_count  INT          NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_activity (activity_id),
    CONSTRAINT fk_post_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_post_activity FOREIGN KEY (activity_id) REFERENCES marketing_activity (id) ON DELETE SET NULL
) COMMENT '经验分享帖';

CREATE TABLE comment (
    id         BIGINT PRIMARY KEY AUTO_INCREMENT,
    post_id    BIGINT       NOT NULL,
    user_id    BIGINT       NOT NULL,
    content    VARCHAR(1000) NOT NULL,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_post (post_id),
    CONSTRAINT fk_comment_post FOREIGN KEY (post_id) REFERENCES share_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_comment_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) COMMENT '帖子评论';

CREATE TABLE post_like (
    post_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (post_id, user_id),
    CONSTRAINT fk_like_post FOREIGN KEY (post_id) REFERENCES share_post (id) ON DELETE CASCADE,
    CONSTRAINT fk_like_user FOREIGN KEY (user_id) REFERENCES sys_user (id)
) COMMENT '点赞';

CREATE TABLE favorite_activity (
    user_id     BIGINT NOT NULL,
    activity_id BIGINT NOT NULL,
    created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (user_id, activity_id),
    CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_fav_activity FOREIGN KEY (activity_id) REFERENCES marketing_activity (id) ON DELETE CASCADE
) COMMENT '收藏活动';

-- 演示账号密码均为 demo123（BCrypt 需在应用内注册或使用下方哈希）
-- INSERT INTO sys_user (username, password_hash, nickname, school) VALUES
-- ('demo', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '演示用户', '某某大学');
