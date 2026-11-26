CREATE DATABASE lab_booking_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

USE lab_booking_course;

CREATE TABLE `sys_user` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`     VARCHAR(50)  NOT NULL COMMENT '登录账号',
  `password`     VARCHAR(100) NOT NULL COMMENT '密码（BCrypt）',
  `real_name`    VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
  `student_no`   VARCHAR(30)  DEFAULT NULL COMMENT '学号/工号',
  `phone`        VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `email`        VARCHAR(100) DEFAULT NULL COMMENT '邮箱',
  `avatar`       VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
  `role`         VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT '角色：STUDENT/ADMIN',
  `credit_score` INT          NOT NULL DEFAULT 100 COMMENT '信用分',
  `status`       TINYINT      NOT NULL DEFAULT 1 COMMENT '状态：1正常 0禁用',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE `device_category` (
  `id`          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(50) NOT NULL COMMENT '分类名称',
  `sort`        INT         NOT NULL DEFAULT 0 COMMENT '排序号',
  `create_time` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_category_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备分类表';

CREATE TABLE `device` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `code`         VARCHAR(50)  NOT NULL COMMENT '设备编号',
  `name`         VARCHAR(100) NOT NULL COMMENT '设备名称',
  `category_id`  BIGINT       NOT NULL COMMENT '分类ID',
  `location`     VARCHAR(100) DEFAULT NULL COMMENT '存放地点',
  `image`        VARCHAR(255) DEFAULT NULL COMMENT '设备图片',
  `description`  VARCHAR(500) DEFAULT NULL COMMENT '设备说明',
  `status`       VARCHAR(20)  NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：AVAILABLE可预约/MAINTENANCE维修中/DISABLED停用',
  `need_approve` TINYINT      NOT NULL DEFAULT 1 COMMENT '是否需要审批：1是 0否',
  `max_hours`    INT          NOT NULL DEFAULT 4 COMMENT '单次最长预约时长（小时）',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_device_code` (`code`),
  KEY `idx_device_category` (`category_id`),
  KEY `idx_device_status` (`status`),
  CONSTRAINT `fk_device_category` FOREIGN KEY (`category_id`) REFERENCES `device_category` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';

CREATE TABLE `reservation` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `order_no`      VARCHAR(32)  NOT NULL COMMENT '预约单号',
  `user_id`       BIGINT       NOT NULL COMMENT '预约人ID',
  `device_id`     BIGINT       NOT NULL COMMENT '设备ID',
  `reserve_date`  DATE         NOT NULL COMMENT '预约日期',
  `start_time`    TIME         NOT NULL COMMENT '开始时间',
  `end_time`      TIME         NOT NULL COMMENT '结束时间',
  `purpose`       VARCHAR(255) DEFAULT NULL COMMENT '用途说明',
  `attachment`    VARCHAR(255) DEFAULT NULL COMMENT '附件/图片',
  `status`        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待审批/APPROVED已通过/REJECTED已驳回/CANCELLED已取消/USING使用中/RETURNED已归还/OVERDUE已逾期',
  `reject_reason` VARCHAR(255) DEFAULT NULL COMMENT '驳回/取消原因',
  `approve_by`    BIGINT       DEFAULT NULL COMMENT '审批人ID',
  `approve_time`  DATETIME     DEFAULT NULL COMMENT '审批时间',
  `checkin_time`  DATETIME     DEFAULT NULL COMMENT '签到时间',
  `return_time`   DATETIME     DEFAULT NULL COMMENT '归还时间',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_res_user` (`user_id`),
  KEY `idx_res_device_date` (`device_id`, `reserve_date`, `status`),
  CONSTRAINT `fk_res_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`),
  CONSTRAINT `fk_res_device` FOREIGN KEY (`device_id`) REFERENCES `device` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备预约表';

CREATE TABLE `consumable` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name`        VARCHAR(100) NOT NULL COMMENT '耗材名称',
  `spec`        VARCHAR(100) DEFAULT NULL COMMENT '规格型号',
  `unit`        VARCHAR(20)  DEFAULT NULL COMMENT '计量单位',
  `stock`       INT          NOT NULL DEFAULT 0 COMMENT '库存数量',
  `warn_stock`  INT          NOT NULL DEFAULT 5 COMMENT '库存预警值',
  `image`       VARCHAR(255) DEFAULT NULL COMMENT '图片',
  `remark`      VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_consumable_name` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材表';

CREATE TABLE `consumable_record` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `consumable_id` BIGINT       NOT NULL COMMENT '耗材ID',
  `user_id`       BIGINT       NOT NULL COMMENT '申请人/操作人ID',
  `quantity`      INT          NOT NULL COMMENT '数量',
  `type`          VARCHAR(10)  NOT NULL COMMENT '类型：IN入库/OUT出库',
  `status`        VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT '状态：PENDING待审批/APPROVED已通过/REJECTED已驳回',
  `remark`        VARCHAR(255) DEFAULT NULL COMMENT '备注',
  `audit_remark`  VARCHAR(255) DEFAULT NULL COMMENT '审批意见',
  `approve_by`    BIGINT       DEFAULT NULL COMMENT '审批人ID',
  `approve_time`  DATETIME     DEFAULT NULL COMMENT '审批时间',
  `create_time`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_record_user` (`user_id`),
  KEY `idx_record_consumable` (`consumable_id`),
  CONSTRAINT `fk_record_consumable` FOREIGN KEY (`consumable_id`) REFERENCES `consumable` (`id`),
  CONSTRAINT `fk_record_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='耗材出入库记录表';

CREATE TABLE `notice` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`     BIGINT       NOT NULL COMMENT '接收人ID',
  `title`       VARCHAR(100) NOT NULL COMMENT '标题',
  `content`     VARCHAR(500) DEFAULT NULL COMMENT '内容',
  `type`        VARCHAR(20)  NOT NULL DEFAULT 'SYSTEM' COMMENT '类型：SYSTEM系统/AUDIT审批/REMIND提醒',
  `is_read`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否已读：1是 0否',
  `create_time` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_notice_user` (`user_id`, `is_read`),
  CONSTRAINT `fk_notice_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知表';

CREATE TABLE `credit_log` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `user_id`      BIGINT       NOT NULL COMMENT '用户ID',
  `change_value` INT          NOT NULL COMMENT '变动分值（正加负减）',
  `biz_type`     VARCHAR(20)  DEFAULT NULL COMMENT '业务类型：RESERVE/CANCEL/OVERDUE/RETURN',
  `reason`       VARCHAR(200) DEFAULT NULL COMMENT '变动原因',
  `create_time`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  KEY `idx_credit_user` (`user_id`),
  CONSTRAINT `fk_credit_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='信用分流水表';
