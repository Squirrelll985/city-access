CREATE DATABASE lost_and_found_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE lost_and_found_course;

CREATE TABLE tb_user (
    user_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户id',
    username    VARCHAR(50)  NOT NULL COMMENT '用户名',
    password    VARCHAR(64)  NOT NULL COMMENT '密码（MD5加密）',
    real_name   VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    role        VARCHAR(20)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN管理员 USER普通用户',
    disabled    TINYINT      NOT NULL DEFAULT 0 COMMENT '是否禁用：0正常 1禁用',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE tb_lost_item (
    item_id       BIGINT       NOT NULL AUTO_INCREMENT COMMENT '失物id',
    user_id       BIGINT       NOT NULL COMMENT '发布用户id',
    title         VARCHAR(100) NOT NULL COMMENT '物品标题',
    category      VARCHAR(50)  DEFAULT NULL COMMENT '物品类别',
    lost_location VARCHAR(100) DEFAULT NULL COMMENT '丢失地点',
    lost_date     DATE         DEFAULT NULL COMMENT '丢失时间',
    description   TEXT COMMENT '物品描述',
    image         VARCHAR(255) DEFAULT NULL COMMENT '物品图片',
    status        VARCHAR(20)  NOT NULL DEFAULT '待认领' COMMENT '状态：待认领/已认领',
    create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (item_id),
    KEY idx_user (user_id),
    KEY idx_category (category),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '失物信息表';

CREATE TABLE tb_found_item (
    item_id        BIGINT       NOT NULL AUTO_INCREMENT COMMENT '招领id',
    user_id        BIGINT       NOT NULL COMMENT '发布用户id',
    title          VARCHAR(100) NOT NULL COMMENT '物品标题',
    category       VARCHAR(50)  DEFAULT NULL COMMENT '物品类别',
    found_location VARCHAR(100) DEFAULT NULL COMMENT '拾获地点',
    found_date     DATE         DEFAULT NULL COMMENT '拾获时间',
    description    TEXT COMMENT '物品描述',
    image          VARCHAR(255) DEFAULT NULL COMMENT '物品图片',
    status         VARCHAR(20)  NOT NULL DEFAULT '待认领' COMMENT '状态：待认领/已认领',
    create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (item_id),
    KEY idx_user (user_id),
    KEY idx_category (category),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '招领信息表';

CREATE TABLE tb_claim_record (
    record_id     BIGINT   NOT NULL AUTO_INCREMENT COMMENT '记录id',
    lost_item_id  BIGINT   DEFAULT NULL COMMENT '失物id',
    found_item_id BIGINT   DEFAULT NULL COMMENT '招领id',
    applicant_id  BIGINT   NOT NULL COMMENT '申请人id',
    claim_desc    VARCHAR(500) DEFAULT NULL COMMENT '认领说明',
    status        VARCHAR(20) NOT NULL DEFAULT '待审核' COMMENT '状态：待审核/已认领/已驳回',
    apply_time    DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '申请时间',
    audit_time    DATETIME DEFAULT NULL COMMENT '审核时间',
    PRIMARY KEY (record_id),
    KEY idx_lost (lost_item_id),
    KEY idx_found (found_item_id),
    KEY idx_applicant (applicant_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '认领记录表';

CREATE TABLE tb_message (
    message_id  BIGINT       NOT NULL AUTO_INCREMENT COMMENT '留言id',
    user_id     BIGINT       NOT NULL COMMENT '留言用户id',
    item_type   VARCHAR(20)  NOT NULL COMMENT '留言类型：lost失物/found招领',
    item_id     BIGINT       NOT NULL COMMENT '关联信息id',
    content     VARCHAR(500) NOT NULL COMMENT '留言内容',
    parent_id   BIGINT       DEFAULT 0 COMMENT '父留言id，0为直接留言',
    create_time DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '留言时间',
    PRIMARY KEY (message_id),
    KEY idx_item (item_type, item_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '留言评论表';

CREATE TABLE tb_notice (
    notice_id    BIGINT       NOT NULL AUTO_INCREMENT COMMENT '公告id',
    title        VARCHAR(100) NOT NULL COMMENT '公告标题',
    content      TEXT COMMENT '公告内容',
    publisher_id BIGINT       DEFAULT NULL COMMENT '发布人id',
    create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    PRIMARY KEY (notice_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告表';
