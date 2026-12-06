-- 衣物捐赠管理系统 - 数据库初始化
-- 推荐：MySQL 8.0+ 或 MariaDB 10.2+
-- 说明：MySQL 5.5 每张表只允许 1 个 TIMESTAMP 带 DEFAULT/ON UPDATE CURRENT_TIMESTAMP（错误 1293），
--       故 sys_setting.update_time 由库级 ON UPDATE 维护；若部署在低版本数据库，可改为 DATETIME 并由应用更新时写入。
--       若仍报 1067 等与时间默认值相关错误，请升级到 MySQL 5.6.5+ / 8.0 或 MariaDB 10.2+。

CREATE DATABASE IF NOT EXISTS clothing_donation DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE clothing_donation;

CREATE TABLE IF NOT EXISTS admin_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  real_name VARCHAR(64),
  phone VARCHAR(32),
  email VARCHAR(128),
  nickname VARCHAR(64),
  gender VARCHAR(8),
  avatar_url VARCHAR(512),
  status TINYINT NOT NULL DEFAULT 1,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  real_name VARCHAR(64),
  phone VARCHAR(32),
  email VARCHAR(128),
  nickname VARCHAR(64),
  gender VARCHAR(8),
  avatar_url VARCHAR(512),
  points_balance INT DEFAULT 0 COMMENT '公益积分余额',
  status TINYINT NOT NULL DEFAULT 1,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS recipient_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(64) NOT NULL UNIQUE,
  password_hash VARCHAR(255) NOT NULL,
  real_name VARCHAR(64),
  phone VARCHAR(32),
  email VARCHAR(128),
  org_name VARCHAR(128),
  nickname VARCHAR(64),
  gender VARCHAR(8),
  avatar_url VARCHAR(512),
  status TINYINT NOT NULL DEFAULT 1,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME DEFAULT NULL
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_point (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  address VARCHAR(255),
  description VARCHAR(512),
  open_time VARCHAR(255) COMMENT '开放时间说明',
  enabled TINYINT NOT NULL DEFAULT 1,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS clothing_donation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  donor_user_id BIGINT NOT NULL,
  point_id BIGINT NOT NULL,
  clothing_type VARCHAR(64) NOT NULL,
  quantity INT NOT NULL,
  item_condition VARCHAR(32) NOT NULL,
  remark VARCHAR(512),
  photo_urls TEXT,
  audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  audit_remark VARCHAR(512),
  auditor_id BIGINT,
  audit_time DATETIME,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_donor (donor_user_id),
  INDEX idx_audit (audit_status)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS recipient_demand (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  recipient_user_id BIGINT NOT NULL,
  clothing_type VARCHAR(64) NOT NULL,
  quantity INT NOT NULL,
  target_group VARCHAR(64) NOT NULL,
  receive_address VARCHAR(255) NOT NULL,
  remark VARCHAR(512),
  audit_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  audit_remark VARCHAR(512),
  auditor_id BIGINT,
  audit_time DATETIME,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_recipient (recipient_user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_match (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  donation_id BIGINT NOT NULL,
  demand_id BIGINT NOT NULL,
  match_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
  admin_id BIGINT,
  match_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  remark VARCHAR(512),
  UNIQUE KEY uk_donation (donation_id),
  INDEX idx_demand (demand_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS destination_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  donation_id BIGINT NOT NULL,
  stage VARCHAR(64) NOT NULL,
  location_info VARCHAR(255),
  description VARCHAR(512),
  record_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  operator_id BIGINT,
  INDEX idx_donation_dest (donation_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS notice (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  title VARCHAR(200) NOT NULL,
  content TEXT NOT NULL,
  notice_type VARCHAR(32) DEFAULT 'ACTIVITY',
  publisher_id BIGINT NOT NULL,
  publish_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_publish (publish_time)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS receipt_feedback (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  match_id BIGINT NOT NULL UNIQUE,
  actual_quantity INT NOT NULL,
  condition_feedback VARCHAR(512),
  recipient_user_id BIGINT NOT NULL,
  submit_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS donation_feedback (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  author_role VARCHAR(16) NOT NULL DEFAULT 'USER' COMMENT 'USER=捐赠用户 RECIPIENT=受赠机构',
  donation_id BIGINT,
  title VARCHAR(128),
  content TEXT NOT NULL,
  rating INT,
  admin_reply TEXT,
  admin_id BIGINT,
  reply_time DATETIME,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_df_user (user_id)
) ENGINE=InnoDB;

INSERT INTO donation_point (name, address, description, open_time, enabled) VALUES
('学生公寓A区收集点', '学生公寓A区大厅', '', '工作日 10:00-18:00', 1),
('图书馆一楼服务站', '图书馆一楼志愿者服务台', '', '周一至周五 9:00-17:00', 1);

-- 积分与兑换（表结构也可由 Hibernate ddl-auto 自动生成；以下为纯 SQL 库备用）
CREATE TABLE IF NOT EXISTS points_ledger (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  delta INT NOT NULL,
  reason VARCHAR(64) NOT NULL,
  ref_donation_id BIGINT,
  ref_item_id BIGINT,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_pl_user (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS points_grant_batch (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  ref_donation_id BIGINT,
  amount_remaining INT NOT NULL,
  expire_at DATETIME NOT NULL,
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_pgb_donation (ref_donation_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS redeem_item (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(128) NOT NULL,
  description VARCHAR(512),
  cost_points INT NOT NULL,
  stock INT,
  enabled TINYINT NOT NULL DEFAULT 1,
  sort_order INT DEFAULT 0,
  image_url VARCHAR(1024),
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS points_redeem_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL,
  points_spent INT NOT NULL,
  status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED',
  create_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_prr_user (user_id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sys_setting (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  setting_key VARCHAR(64) NOT NULL UNIQUE,
  setting_value TEXT,
  update_time TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;
