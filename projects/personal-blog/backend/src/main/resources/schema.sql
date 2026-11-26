CREATE DATABASE IF NOT EXISTS blog_ms_course
    DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE blog_ms_course;

CREATE TABLE IF NOT EXISTS t_user (
    user_id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username        VARCHAR(50)  NOT NULL COMMENT '登录名',
    password        VARCHAR(100) NOT NULL COMMENT 'BCrypt 密文',
    nickname        VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    email           VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
    avatar          VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
    role            TINYINT      NOT NULL DEFAULT 1 COMMENT '0 访客, 1 注册用户, 2 管理员',
    status          TINYINT      NOT NULL DEFAULT 1 COMMENT '0 禁用, 1 正常, 2 锁定',
    last_login_time DATETIME     DEFAULT NULL COMMENT '最近登录时间',
    create_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS t_category (
    category_id BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50)  NOT NULL COMMENT '分类名称',
    description VARCHAR(200) DEFAULT NULL COMMENT '分类描述',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (category_id),
    UNIQUE KEY uk_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '分类表';

CREATE TABLE IF NOT EXISTS t_tag (
    tag_id      BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(50) NOT NULL COMMENT '标签名称',
    create_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (tag_id),
    UNIQUE KEY uk_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '标签表';

CREATE TABLE IF NOT EXISTS t_article (
    article_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    title         VARCHAR(200) NOT NULL COMMENT '标题',
    summary       VARCHAR(500) DEFAULT NULL COMMENT '摘要',
    content       LONGTEXT     NOT NULL COMMENT '正文 HTML',
    cover_image   VARCHAR(255) DEFAULT NULL COMMENT '封面图',
    category_id   BIGINT       NOT NULL COMMENT '分类',
    author_id     BIGINT       NOT NULL COMMENT '作者',
    status        TINYINT      NOT NULL DEFAULT 0 COMMENT '0 草稿, 1 待审, 2 发布, 3 下架',
    is_top        TINYINT      NOT NULL DEFAULT 0 COMMENT '是否置顶',
    view_count    INT          NOT NULL DEFAULT 0 COMMENT '阅读量',
    like_count    INT          NOT NULL DEFAULT 0 COMMENT '点赞数',
    comment_count INT          NOT NULL DEFAULT 0 COMMENT '评论数',
    publish_time  DATETIME     DEFAULT NULL COMMENT '发布时间',
    create_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    is_deleted    TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (article_id),
    KEY idx_status_publish (status, publish_time),
    KEY idx_category (category_id),
    KEY idx_author (author_id),
    FULLTEXT KEY ft_title_content (title, content) WITH PARSER ngram
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章表';

CREATE TABLE IF NOT EXISTS t_article_tag (
    article_id  BIGINT   NOT NULL COMMENT '文章',
    tag_id      BIGINT   NOT NULL COMMENT '标签',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '关联时间',
    PRIMARY KEY (article_id, tag_id),
    KEY idx_tag (tag_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '文章标签关联表';

CREATE TABLE IF NOT EXISTS t_comment (
    comment_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id  BIGINT       NOT NULL COMMENT '文章',
    user_id     BIGINT       NOT NULL COMMENT '评论人',
    parent_id   BIGINT       NOT NULL DEFAULT 0 COMMENT '父评论',
    content     VARCHAR(500) NOT NULL COMMENT '内容',
    status      TINYINT      NOT NULL DEFAULT 0 COMMENT '0 待审, 1 通过, 2 拒绝',
    ip          VARCHAR(45)  DEFAULT NULL COMMENT '评论者 IP',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    is_deleted  TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (comment_id),
    KEY idx_article_status (article_id, status),
    KEY idx_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '评论表';

CREATE TABLE IF NOT EXISTS t_visit_log (
    log_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    article_id BIGINT       NOT NULL COMMENT '文章',
    user_id    BIGINT       DEFAULT NULL COMMENT '登录用户',
    ip         VARCHAR(45)  DEFAULT NULL COMMENT '访问者 IP',
    referer    VARCHAR(255) DEFAULT NULL COMMENT '来源页面',
    user_agent VARCHAR(255) DEFAULT NULL COMMENT '浏览器标识',
    visit_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '访问时间',
    PRIMARY KEY (log_id),
    KEY idx_article_time (article_id, visit_time),
    KEY idx_visit_time (visit_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '访问日志表';
