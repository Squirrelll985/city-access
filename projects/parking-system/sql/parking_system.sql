CREATE DATABASE IF NOT EXISTS parking_db_course
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE parking_db_course;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE `sys_user` (
  `user_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  `username` varchar(50) NOT NULL COMMENT '登录名',
  `password` varchar(64) NOT NULL COMMENT 'MD5+盐后的密码',
  `salt` varchar(32) NOT NULL COMMENT '密码盐',
  `real_name` varchar(50) DEFAULT NULL COMMENT '姓名',
  `role` enum('ADMIN','OPERATOR') NOT NULL DEFAULT 'OPERATOR' COMMENT '角色：ADMIN-管理员，OPERATOR-操作员',
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '状态：1-正常，0-禁用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_sys_user_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

CREATE TABLE `parking_lot` (
  `lot_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '停车场ID',
  `lot_name` varchar(100) NOT NULL COMMENT '停车场名称',
  `address` varchar(200) DEFAULT NULL COMMENT '地址',
  `total_spaces` int unsigned NOT NULL DEFAULT '0' COMMENT '车位总数',
  `hourly_rate` decimal(8,2) unsigned NOT NULL DEFAULT '5.00' COMMENT '每小时收费（元）',
  `status` tinyint unsigned NOT NULL DEFAULT '1' COMMENT '状态：1-营业，0-停用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`lot_id`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='停车场表';

CREATE TABLE `parking_space` (
  `space_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '车位ID',
  `lot_id` bigint unsigned NOT NULL COMMENT '所属停车场ID',
  `space_no` varchar(20) NOT NULL COMMENT '车位编号',
  `floor_no` varchar(10) DEFAULT NULL COMMENT '楼层',
  `space_type` enum('NORMAL','CHARGING','DISABLED') NOT NULL DEFAULT 'NORMAL' COMMENT '类型：NORMAL-普通，CHARGING-充电，DISABLED-无障碍',
  `status` enum('FREE','OCCUPIED','DISABLED') NOT NULL DEFAULT 'FREE' COMMENT '状态：FREE-空闲，OCCUPIED-占用，DISABLED-停用',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`space_id`),
  UNIQUE KEY `uk_space_no` (`lot_id`, `space_no`),
  KEY `idx_space_status` (`status`),
  CONSTRAINT `fk_space_lot` FOREIGN KEY (`lot_id`) REFERENCES `parking_lot` (`lot_id`)
) ENGINE=InnoDB AUTO_INCREMENT=13 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='车位表';

CREATE TABLE `parking_record` (
  `record_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '停车记录ID',
  `space_id` bigint unsigned NOT NULL COMMENT '车位ID',
  `plate_no` varchar(20) NOT NULL COMMENT '车牌号',
  `owner_name` varchar(50) DEFAULT NULL COMMENT '车主姓名',
  `entry_time` datetime NOT NULL COMMENT '入场时间',
  `exit_time` datetime DEFAULT NULL COMMENT '出场时间',
  `duration_minutes` int unsigned DEFAULT NULL COMMENT '停车时长（分钟）',
  `fee_amount` decimal(10,2) unsigned NOT NULL DEFAULT '0.00' COMMENT '停车费（元）',
  `status` enum('PARKING','COMPLETED') NOT NULL DEFAULT 'PARKING' COMMENT '状态：PARKING-停车中，COMPLETED-已完成',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`record_id`),
  KEY `idx_record_plate` (`plate_no`),
  KEY `idx_record_status` (`status`),
  KEY `idx_record_entry` (`entry_time`),
  CONSTRAINT `fk_record_space` FOREIGN KEY (`space_id`) REFERENCES `parking_space` (`space_id`)
) ENGINE=InnoDB AUTO_INCREMENT=11 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='停车记录表';

CREATE TABLE `sys_log` (
  `log_id` bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` bigint unsigned DEFAULT NULL COMMENT '用户ID',
  `username` varchar(50) DEFAULT NULL COMMENT '用户名',
  `log_type` enum('VISIT','OPERATION') NOT NULL DEFAULT 'VISIT' COMMENT '日志类型：VISIT-访问，OPERATION-操作',
  `module` varchar(50) DEFAULT NULL COMMENT '模块',
  `operation` varchar(100) DEFAULT NULL COMMENT '操作描述',
  `method` varchar(255) DEFAULT NULL COMMENT '请求方法/URI',
  `params` varchar(1000) DEFAULT NULL COMMENT '请求参数',
  `ip` varchar(64) DEFAULT NULL COMMENT '客户端IP',
  `result` varchar(20) DEFAULT NULL COMMENT '结果：SUCCESS/FAIL',
  `duration` int DEFAULT NULL COMMENT '耗时（毫秒）',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`log_id`),
  KEY `idx_log_user` (`username`),
  KEY `idx_log_type` (`log_type`),
  KEY `idx_log_time` (`create_time`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='访问/操作日志表';

SET FOREIGN_KEY_CHECKS = 1;
