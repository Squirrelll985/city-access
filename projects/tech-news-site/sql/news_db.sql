SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS `news_site` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE `news_site`;

CREATE TABLE `users` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username` VARCHAR(32) NOT NULL COMMENT '登录名',
  `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希',
  `real_name` VARCHAR(32) DEFAULT '' COMMENT '姓名',
  `email` VARCHAR(64) DEFAULT '' COMMENT '邮箱',
  `phone` VARCHAR(20) DEFAULT '' COMMENT '电话',
  `role` VARCHAR(16) NOT NULL DEFAULT 'user' COMMENT '角色',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1正常 0停用',
  `created_at` VARCHAR(19) NOT NULL COMMENT '注册时间',
  `last_login` VARCHAR(19) DEFAULT '' COMMENT '最后登录',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE `categories` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(32) NOT NULL COMMENT '栏目名称',
  `slug` VARCHAR(32) NOT NULL COMMENT '英文标识',
  `description` VARCHAR(200) DEFAULT '' COMMENT '栏目说明',
  `sort_order` INT NOT NULL DEFAULT 0 COMMENT '排序值',
  `created_at` VARCHAR(19) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  UNIQUE KEY `uk_slug` (`slug`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻类别表';

CREATE TABLE `news` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `title` VARCHAR(120) NOT NULL COMMENT '标题',
  `category_id` INT UNSIGNED NOT NULL COMMENT '所属栏目',
  `author_id` INT UNSIGNED DEFAULT NULL COMMENT '发布人',
  `summary` VARCHAR(300) DEFAULT '' COMMENT '摘要',
  `content` MEDIUMTEXT COMMENT '正文',
  `cover` VARCHAR(200) DEFAULT '' COMMENT '封面路径',
  `source` VARCHAR(60) DEFAULT '' COMMENT '来源',
  `views` INT NOT NULL DEFAULT 0 COMMENT '浏览量',
  `is_top` TINYINT NOT NULL DEFAULT 0 COMMENT '是否置顶',
  `is_recommend` TINYINT NOT NULL DEFAULT 0 COMMENT '是否推荐',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1发布 0草稿',
  `created_at` VARCHAR(19) NOT NULL,
  `updated_at` VARCHAR(19) DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category_id`, `status`),
  KEY `idx_created` (`created_at`),
  CONSTRAINT `fk_news_category` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`),
  CONSTRAINT `fk_news_author` FOREIGN KEY (`author_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='新闻表';

CREATE TABLE `messages` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `nickname` VARCHAR(32) NOT NULL,
  `email` VARCHAR(64) DEFAULT '',
  `content` VARCHAR(1000) NOT NULL,
  `reply` VARCHAR(1000) DEFAULT '',
  `status` TINYINT NOT NULL DEFAULT 0 COMMENT '0待审 1通过 2隐藏',
  `ip` VARCHAR(45) DEFAULT '',
  `created_at` VARCHAR(19) NOT NULL,
  `reply_at` VARCHAR(19) DEFAULT '',
  PRIMARY KEY (`id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='留言表';

CREATE TABLE `links` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(64) NOT NULL,
  `url` VARCHAR(200) NOT NULL,
  `description` VARCHAR(200) DEFAULT '',
  `sort_order` INT NOT NULL DEFAULT 0,
  `is_active` TINYINT NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='友情链接表';

CREATE TABLE `logs` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED DEFAULT NULL,
  `action` VARCHAR(200) NOT NULL,
  `created_at` VARCHAR(19) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';
