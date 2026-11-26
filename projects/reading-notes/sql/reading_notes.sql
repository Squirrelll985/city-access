CREATE DATABASE IF NOT EXISTS reading_notes_course
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE reading_notes_course;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

SET FOREIGN_KEY_CHECKS = 1;

CREATE TABLE `user` (
    `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    `username`   VARCHAR(32)  NOT NULL COMMENT '登录名',
    `password`   VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码摘要',
    `nickname`   VARCHAR(32)  NOT NULL COMMENT '昵称',
    `avatar`     VARCHAR(500) NOT NULL DEFAULT '' COMMENT '头像地址',
    `bio`        VARCHAR(200) NOT NULL DEFAULT '' COMMENT '个性签名',
    `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE `note` (
    `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '笔记ID',
    `user_id`        BIGINT       NOT NULL COMMENT '作者ID',
    `title`          VARCHAR(100) NOT NULL COMMENT '笔记标题',
    `book_name`      VARCHAR(100) NOT NULL COMMENT '书名',
    `book_author`    VARCHAR(64)  NOT NULL DEFAULT '' COMMENT '书籍作者',
    `category`       VARCHAR(20)  NOT NULL DEFAULT '其他' COMMENT '分类',
    `cover`          VARCHAR(500) NOT NULL DEFAULT '' COMMENT '封面地址',
    `summary`        VARCHAR(300) NOT NULL DEFAULT '' COMMENT '摘要',
    `content`        TEXT         NOT NULL COMMENT '笔记正文',
    `rating`         TINYINT      NOT NULL DEFAULT 5 COMMENT '评分 0-5',
    `is_public`      TINYINT      NOT NULL DEFAULT 1 COMMENT '是否公开：1 是，0 否',
    `tags`           VARCHAR(100) NOT NULL DEFAULT '' COMMENT '标签，逗号分隔',
    `view_count`     INT          NOT NULL DEFAULT 0 COMMENT '浏览量',
    `like_count`     INT          NOT NULL DEFAULT 0 COMMENT '点赞数',
    `favorite_count` INT          NOT NULL DEFAULT 0 COMMENT '收藏数',
    `comment_count`  INT          NOT NULL DEFAULT 0 COMMENT '评论数',
    `created_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `updated_at`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_note_user` (`user_id`),
    KEY `idx_note_category` (`category`),
    KEY `idx_note_created` (`created_at`),
    KEY `idx_note_public_created` (`is_public`, `created_at`),
    CONSTRAINT `fk_note_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '读书笔记表';

CREATE TABLE `note_like` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `note_id`    BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_like_user_note` (`user_id`, `note_id`),
    KEY `idx_like_note` (`note_id`),
    CONSTRAINT `fk_like_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_like_note` FOREIGN KEY (`note_id`) REFERENCES `note` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '笔记点赞表';

CREATE TABLE `note_favorite` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `user_id`    BIGINT   NOT NULL,
    `note_id`    BIGINT   NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_favorite_user_note` (`user_id`, `note_id`),
    KEY `idx_favorite_note` (`note_id`),
    CONSTRAINT `fk_favorite_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_favorite_note` FOREIGN KEY (`note_id`) REFERENCES `note` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '笔记收藏表';

CREATE TABLE `comment` (
    `id`         BIGINT   NOT NULL AUTO_INCREMENT,
    `note_id`    BIGINT   NOT NULL,
    `user_id`    BIGINT   NOT NULL,
    `content`    VARCHAR(500) NOT NULL,
    `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (`id`),
    KEY `idx_comment_note` (`note_id`, `created_at`),
    KEY `idx_comment_user` (`user_id`),
    CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
    CONSTRAINT `fk_comment_note` FOREIGN KEY (`note_id`) REFERENCES `note` (`id`) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '笔记评论表';
