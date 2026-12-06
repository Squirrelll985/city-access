-- ============================================================
-- 校园智能食堂推荐系统 - MySQL 建表脚本
-- 数据库：campus_canteen
-- 用法：
--   mysql -u root -p123456 < sql/schema.sql
--   或在 MySQL Workbench / Navicat 中直接执行本文件
-- ============================================================

CREATE DATABASE IF NOT EXISTS `campus_canteen`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `campus_canteen`;

-- ------------------------------------------------------------
-- 1. 系统用户表（管理员 / 学生 / 食堂管理员）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `sys_users` (
  `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
  `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '登录账号（学号或管理员名）',
  `password_hash` VARCHAR(255) NOT NULL COMMENT '密码哈希',
  `role` ENUM('admin', 'student', 'canteen_manager') NOT NULL COMMENT '角色',
  `display_name` VARCHAR(100) NOT NULL COMMENT '显示名称',
  `linked_user_id` VARCHAR(20) DEFAULT NULL COMMENT '关联推荐用户ID，如 U0001',
  `canteen` VARCHAR(50) DEFAULT NULL COMMENT '食堂管理员管辖食堂',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=正常 0=禁用',
  `created_at` TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统登录用户';

-- ------------------------------------------------------------
-- 2. 学生偏好档案表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `student_profiles` (
  `user_id` VARCHAR(20) PRIMARY KEY COMMENT '推荐用户ID，如 U0001',
  `department` VARCHAR(100) DEFAULT NULL COMMENT '院系',
  `prefer_taste` VARCHAR(20) DEFAULT NULL COMMENT '口味偏好',
  `prefer_category` VARCHAR(50) DEFAULT NULL COMMENT '品类偏好',
  `budget` DECIMAL(10, 2) DEFAULT NULL COMMENT '预算',
  `health_goal` VARCHAR(20) DEFAULT NULL COMMENT '健康目标'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生偏好档案';

-- ------------------------------------------------------------
-- 3. 菜品表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `dishes` (
  `dish_id` VARCHAR(20) PRIMARY KEY COMMENT '菜品编号，如 D001',
  `name` VARCHAR(100) NOT NULL COMMENT '菜名',
  `canteen` VARCHAR(50) NOT NULL COMMENT '所属食堂',
  `category` VARCHAR(50) NOT NULL COMMENT '品类',
  `price` DECIMAL(10, 2) NOT NULL COMMENT '价格',
  `calorie` INT DEFAULT 0 COMMENT '热量(kcal)',
  `protein` INT DEFAULT 0 COMMENT '蛋白质(g)',
  `taste` VARCHAR(20) DEFAULT NULL COMMENT '口味',
  `nutrition` VARCHAR(20) DEFAULT NULL COMMENT '营养标签',
  `avg_score` DECIMAL(4, 2) DEFAULT 0 COMMENT '平均评分',
  `month_sales` INT DEFAULT 0 COMMENT '月销量',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '1=在售 0=下架'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜品信息';

-- ------------------------------------------------------------
-- 4. 评分表
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `ratings` (
  `id` INT AUTO_INCREMENT PRIMARY KEY COMMENT '主键',
  `user_id` VARCHAR(20) NOT NULL COMMENT '用户ID',
  `dish_id` VARCHAR(20) NOT NULL COMMENT '菜品ID',
  `score` DECIMAL(4, 2) NOT NULL COMMENT '评分',
  `ts` BIGINT DEFAULT NULL COMMENT '时间戳',
  UNIQUE KEY `uk_user_dish` (`user_id`, `dish_id`),
  KEY `idx_dish` (`dish_id`),
  KEY `idx_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户评分记录';
