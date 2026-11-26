CREATE DATABASE IF NOT EXISTS yunxuan_mall_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE yunxuan_mall_course;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `sys_user` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username`    VARCHAR(50)  NOT NULL COMMENT '登录账号',
  `password`    VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
  `nickname`    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
  `avatar`      VARCHAR(255) DEFAULT NULL COMMENT '头像URL',
  `phone`       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `email`       VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `role`        TINYINT      NOT NULL DEFAULT 0 COMMENT '角色 0-消费者 1-商家 2-管理员',
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态 0-禁用 1-正常',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '注册时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE `pms_category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
  `parent_id`   BIGINT      NOT NULL DEFAULT 0 COMMENT '父分类ID，0为一级分类',
  `icon`        VARCHAR(50) DEFAULT NULL COMMENT '图标名（Element Plus 图标）',
  `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
  `status`      TINYINT     NOT NULL DEFAULT 1 COMMENT '状态 0-隐藏 1-显示',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_parent` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品分类表';

CREATE TABLE `pms_product` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(200)  NOT NULL COMMENT '商品名称',
  `category_id` BIGINT        NOT NULL COMMENT '分类ID',
  `price`       DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '销售价',
  `market_price` DECIMAL(10,2) DEFAULT NULL COMMENT '市场价/划线价',
  `stock`       INT           NOT NULL DEFAULT 0 COMMENT '库存',
  `main_image`  VARCHAR(255)  DEFAULT NULL COMMENT '主图',
  `images`      TEXT          COMMENT '详情图，逗号分隔',
  `detail`      TEXT          COMMENT '商品详情',
  `status`      TINYINT       NOT NULL DEFAULT 0 COMMENT '0-下架 1-上架',
  `sales`       INT           NOT NULL DEFAULT 0 COMMENT '累计销量',
  `create_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `update_time` DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_category` (`category_id`),
  KEY `idx_status` (`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

CREATE TABLE `cart_item` (
  `id`          BIGINT   NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT   NOT NULL,
  `product_id`  BIGINT   NOT NULL,
  `quantity`    INT      NOT NULL DEFAULT 1,
  `checked`     TINYINT  NOT NULL DEFAULT 1 COMMENT '是否选中 0-否 1-是',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_product` (`user_id`,`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='购物车表';

CREATE TABLE `sys_address` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`     BIGINT       NOT NULL,
  `receiver`    VARCHAR(50)  NOT NULL COMMENT '收货人',
  `phone`       VARCHAR(20)  NOT NULL COMMENT '联系电话',
  `region`      VARCHAR(100) DEFAULT NULL COMMENT '省市区',
  `detail`      VARCHAR(200) DEFAULT NULL COMMENT '详细地址',
  `is_default`  TINYINT      NOT NULL DEFAULT 0 COMMENT '0-否 1-默认',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收货地址表';

CREATE TABLE `oms_order` (
  `id`              BIGINT        NOT NULL AUTO_INCREMENT,
  `order_no`        VARCHAR(32)   NOT NULL COMMENT '订单编号',
  `user_id`         BIGINT        NOT NULL,
  `total_amount`    DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '商品总额',
  `discount_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠金额',
  `pay_amount`      DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '实付金额',
  `status`          TINYINT       NOT NULL DEFAULT 0 COMMENT '0-待支付 1-待发货 2-已发货 3-已完成 4-已取消',
  `receiver`        VARCHAR(50)   DEFAULT NULL,
  `phone`           VARCHAR(20)   DEFAULT NULL,
  `address`         VARCHAR(500)  DEFAULT NULL COMMENT '收货地址快照',
  `remark`          VARCHAR(255)  DEFAULT NULL,
  `tracking_no`     VARCHAR(50)   DEFAULT NULL COMMENT '物流单号',
  `user_coupon_id`  BIGINT        DEFAULT NULL COMMENT '使用的用户优惠券ID',
  `create_time`     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `pay_time`        DATETIME      DEFAULT NULL,
  `ship_time`       DATETIME      DEFAULT NULL,
  `finish_time`     DATETIME      DEFAULT NULL,
  `cancel_time`     DATETIME      DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_user` (`user_id`),
  KEY `idx_status` (`status`),
  KEY `idx_pay_time` (`pay_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单表';

CREATE TABLE `oms_order_item` (
  `id`            BIGINT        NOT NULL AUTO_INCREMENT,
  `order_id`      BIGINT        NOT NULL,
  `product_id`    BIGINT        NOT NULL,
  `product_name`  VARCHAR(200)  DEFAULT NULL COMMENT '商品名称快照',
  `product_image` VARCHAR(255)  DEFAULT NULL,
  `price`         DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '成交单价',
  `quantity`      INT           NOT NULL DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_order` (`order_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单明细表';

CREATE TABLE `sys_coupon` (
  `id`               BIGINT        NOT NULL AUTO_INCREMENT,
  `name`             VARCHAR(100)  NOT NULL COMMENT '券名称',
  `threshold_amount` DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '使用门槛（满X元）',
  `discount_amount`  DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '优惠金额',
  `total`            INT           NOT NULL DEFAULT 0 COMMENT '发放总量',
  `received`         INT           NOT NULL DEFAULT 0 COMMENT '已领取数量',
  `start_time`       DATETIME      NOT NULL,
  `end_time`         DATETIME      NOT NULL,
  `status`           TINYINT       NOT NULL DEFAULT 1 COMMENT '0-停用 1-启用',
  `create_time`      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='优惠券表';

CREATE TABLE `sys_user_coupon` (
  `id`           BIGINT   NOT NULL AUTO_INCREMENT,
  `coupon_id`    BIGINT   NOT NULL,
  `user_id`      BIGINT   NOT NULL,
  `status`       TINYINT  NOT NULL DEFAULT 0 COMMENT '0-未使用 1-已使用 2-已过期',
  `order_id`     BIGINT   DEFAULT NULL,
  `receive_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `use_time`     DATETIME DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_coupon` (`user_id`,`coupon_id`),
  KEY `idx_coupon` (`coupon_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户优惠券表';

CREATE TABLE `sys_banner` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `title`       VARCHAR(100) DEFAULT NULL,
  `image`       VARCHAR(255) NOT NULL,
  `link`        VARCHAR(255) DEFAULT NULL,
  `sort`        INT          NOT NULL DEFAULT 0,
  `status`      TINYINT      NOT NULL DEFAULT 1,
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='首页轮播图表';

CREATE TABLE `sys_notice` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `title`       VARCHAR(100) NOT NULL,
  `content`     TEXT,
  `status`      TINYINT      NOT NULL DEFAULT 1 COMMENT '0-隐藏 1-显示',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统公告表';

SET FOREIGN_KEY_CHECKS = 1;
