-- 基于 Three.js 的人体肌肉运动可视化模拟系统 - MySQL 8.x
-- 字符集与排序规则：与论文/毕设常用配置一致

CREATE DATABASE IF NOT EXISTS `muscle_viz`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `muscle_viz`;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 用户表
-- ----------------------------
DROP TABLE IF EXISTS `operation_logs`;
DROP TABLE IF EXISTS `scene_configs`;
DROP TABLE IF EXISTS `muscle_parameters`;
DROP TABLE IF EXISTS `motion_sequences`;
DROP TABLE IF EXISTS `muscle_models`;
DROP TABLE IF EXISTS `users`;

CREATE TABLE `users` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(64) NOT NULL COMMENT '登录名',
  `password` VARCHAR(255) NOT NULL COMMENT 'bcrypt 哈希',
  `role` VARCHAR(32) NOT NULL DEFAULT 'user' COMMENT 'user | admin',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_users_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户信息';

-- ----------------------------
-- 三维模型资源表
-- ----------------------------
CREATE TABLE `muscle_models` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(128) NOT NULL COMMENT '模型名称',
  `model_path` VARCHAR(512) NOT NULL COMMENT 'glb/gltf 相对或绝对 URL',
  `type` VARCHAR(32) NOT NULL DEFAULT 'full_body' COMMENT 'full_body | skeleton | muscle_only 等',
  `description` TEXT NULL COMMENT '说明',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_muscle_models_type` (`type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='运动/解剖模型库';

-- ----------------------------
-- 动作序列（关键帧 JSON）
-- ----------------------------
CREATE TABLE `motion_sequences` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `name` VARCHAR(128) NOT NULL COMMENT '动作名称',
  `action_type` VARCHAR(64) NOT NULL COMMENT 'flex_elbow | extend_elbow | shoulder_abduction | squat | gait 等',
  `json_data` JSON NOT NULL COMMENT '关键帧、骨骼姿态、时间戳等',
  `duration` DECIMAL(10,3) NOT NULL DEFAULT 0 COMMENT '总时长（秒）',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_motion_sequences_action_type` (`action_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='动作序列库';

-- ----------------------------
-- 动作关联肌肉参数（可按帧或汇总存储，此处为汇总/配置型）
-- ----------------------------
CREATE TABLE `muscle_parameters` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `motion_id` INT UNSIGNED NOT NULL,
  `muscle_name` VARCHAR(128) NOT NULL COMMENT '肌肉名称或标识',
  `contraction_ratio` DECIMAL(6,4) NULL COMMENT '收缩比例 0~1',
  `tension` DECIMAL(12,4) NULL COMMENT '张力',
  `activation_level` DECIMAL(6,4) NULL COMMENT '激活程度 0~1',
  PRIMARY KEY (`id`),
  KEY `idx_muscle_parameters_motion` (`motion_id`),
  CONSTRAINT `fk_muscle_parameters_motion`
    FOREIGN KEY (`motion_id`) REFERENCES `motion_sequences` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='动作-肌肉参数';

-- ----------------------------
-- 用户场景配置（相机、图层、选中肌肉、面板参数）
-- ----------------------------
CREATE TABLE `scene_configs` (
  `id` INT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NOT NULL,
  `config_name` VARCHAR(128) NOT NULL COMMENT '配置名称',
  `camera_state` JSON NULL COMMENT '位置、目标、FOV 等',
  `visible_layers` JSON NULL COMMENT 'skin/skeleton/muscle 等布尔',
  `selected_muscles` JSON NULL COMMENT '高亮肌肉名列表',
  `params_json` JSON NULL COMMENT '滑块、速度、映射方式等',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_scene_configs_user` (`user_id`),
  CONSTRAINT `fk_scene_configs_user`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='场景与参数配置';

-- ----------------------------
-- 操作日志
-- ----------------------------
CREATE TABLE `operation_logs` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  `user_id` INT UNSIGNED NULL COMMENT '未登录可为空',
  `action_type` VARCHAR(64) NOT NULL COMMENT 'login | export | save_config | play_motion 等',
  `action_detail` JSON NULL COMMENT '详情',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_operation_logs_user` (`user_id`),
  KEY `idx_operation_logs_created` (`created_at`),
  CONSTRAINT `fk_operation_logs_user`
    FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
    ON DELETE SET NULL ON UPDATE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志';

SET FOREIGN_KEY_CHECKS = 1;
