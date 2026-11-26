SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS weight_management_course DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

USE weight_management_course;

CREATE TABLE IF NOT EXISTS wm_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40) NOT NULL UNIQUE, password VARCHAR(100) NOT NULL,
  real_name VARCHAR(60), phone VARCHAR(30), role VARCHAR(20) NOT NULL DEFAULT 'USER', enabled INT NOT NULL DEFAULT 1,
  height DOUBLE, sex VARCHAR(10), age INT, target_weight DOUBLE, activity_factor DOUBLE DEFAULT 1.2, bmr DOUBLE,
  avatar_path VARCHAR(255), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS food_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL, calories DOUBLE DEFAULT 0, protein DOUBLE DEFAULT 0,
  carbs DOUBLE DEFAULT 0, fat DOUBLE DEFAULT 0, owner_username VARCHAR(40), category VARCHAR(40) DEFAULT '其他',
  INDEX idx_food_owner(owner_username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS exercise_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, name VARCHAR(100) NOT NULL, calories_per_minute DOUBLE DEFAULT 5,
  category VARCHAR(40) DEFAULT '有氧运动', description VARCHAR(255)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS weight_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40) NOT NULL, record_date DATE NOT NULL, weight DOUBLE NOT NULL,
  body_fat DOUBLE, note VARCHAR(255), UNIQUE KEY uk_weight_user_date(username,record_date), INDEX idx_weight_user_date(username,record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS meal_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40) NOT NULL, food_id BIGINT, food_name VARCHAR(100), meal_type VARCHAR(20),
  grams DOUBLE DEFAULT 100, calories DOUBLE DEFAULT 0, protein DOUBLE DEFAULT 0, carbs DOUBLE DEFAULT 0, fat DOUBLE DEFAULT 0,
  record_date DATE NOT NULL, created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_meal_user_date(username,record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS workout_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40) NOT NULL, exercise_id BIGINT, exercise_name VARCHAR(100), minutes INT DEFAULT 30,
  calories DOUBLE DEFAULT 0, record_date DATE NOT NULL, note VARCHAR(255), INDEX idx_workout_user_date(username,record_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS weight_plan (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40) NOT NULL, name VARCHAR(100), daily_calorie_target INT, target_weight DOUBLE,
  start_date DATE, end_date DATE, status VARCHAR(20) DEFAULT '进行中', note VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_plan_user(username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT, username VARCHAR(40), role VARCHAR(20), action VARCHAR(30), module VARCHAR(30), target VARCHAR(80),
  detail VARCHAR(500), created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_operation_created(created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
