-- 农产品价格分析系统 serving 层建表脚本
-- 首次启动容器时由 /docker-entrypoint-initdb.d 自动执行

CREATE DATABASE IF NOT EXISTS `agri`
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE `agri`;

CREATE TABLE IF NOT EXISTS `users` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(32) NOT NULL COMMENT '登录名',
  `password_hash` VARCHAR(255) NOT NULL COMMENT 'pbkdf2_sha256 哈希',
  `role` VARCHAR(16) NOT NULL DEFAULT 'viewer' COMMENT 'admin / viewer',
  `is_active` TINYINT NOT NULL DEFAULT 1 COMMENT '1 启用 0 禁用',
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户';

CREATE TABLE IF NOT EXISTS `dim_product` (
  `product_id` INT NOT NULL COMMENT '品种主键',
  `product` VARCHAR(32) NOT NULL COMMENT '品种',
  `category` VARCHAR(16) NOT NULL COMMENT '品类',
  `variety` VARCHAR(32) NOT NULL COMMENT '细分品种',
  `spec` VARCHAR(16) NOT NULL COMMENT '规格',
  `origin` VARCHAR(16) NOT NULL COMMENT '产地',
  `packaging` VARCHAR(16) NOT NULL COMMENT '包装',
  PRIMARY KEY (`product_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '品种维度';

CREATE TABLE IF NOT EXISTS `dim_market` (
  `market_id` INT NOT NULL COMMENT '市场主键',
  `province` VARCHAR(16) NOT NULL COMMENT '省',
  `city` VARCHAR(16) NOT NULL COMMENT '市',
  `market` VARCHAR(64) NOT NULL COMMENT '批发市场',
  `market_type` VARCHAR(8) NOT NULL COMMENT '产地/销地/中转',
  `price_factor` DECIMAL(8, 4) DEFAULT NULL COMMENT '区域价格系数',
  PRIMARY KEY (`market_id`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '市场维度';

CREATE TABLE IF NOT EXISTS `dim_date` (
  `date_key` DATE NOT NULL COMMENT '日期',
  `year` SMALLINT DEFAULT NULL,
  `month` TINYINT DEFAULT NULL,
  `week` TINYINT DEFAULT NULL,
  `weekday` TINYINT DEFAULT NULL COMMENT '1=周日',
  `is_weekend` TINYINT DEFAULT NULL,
  `is_holiday` TINYINT DEFAULT NULL,
  PRIMARY KEY (`date_key`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日期维度';

CREATE TABLE IF NOT EXISTS `fact_price_daily` (
  `dt` DATE NOT NULL COMMENT '业务日期',
  `product_id` INT NOT NULL,
  `market_id` INT NOT NULL,
  `price_avg` DECIMAL(10, 2) DEFAULT NULL COMMENT '均价 元/公斤',
  `price_low` DECIMAL(10, 2) DEFAULT NULL,
  `price_high` DECIMAL(10, 2) DEFAULT NULL,
  `volume` DECIMAL(12, 1) DEFAULT NULL COMMENT '成交量 吨',
  `ma7` DECIMAL(10, 2) DEFAULT NULL COMMENT '7 日均价',
  PRIMARY KEY (`dt`, `product_id`, `market_id`),
  KEY `idx_product_dt` (`product_id`, `dt`),
  KEY `idx_market_dt` (`market_id`, `dt`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '日价格事实表';

CREATE TABLE IF NOT EXISTS `price_index` (
  `month` CHAR(7) NOT NULL COMMENT 'yyyy-MM',
  `category` VARCHAR(16) NOT NULL,
  `province` VARCHAR(16) NOT NULL,
  `price_avg` DECIMAL(10, 2) DEFAULT NULL,
  `volume` DECIMAL(14, 1) DEFAULT NULL,
  `price_index` DECIMAL(10, 2) DEFAULT NULL COMMENT '基期=100',
  `mom` DECIMAL(8, 2) DEFAULT NULL COMMENT '环比 %',
  `yoy` DECIMAL(8, 2) DEFAULT NULL COMMENT '同比 %',
  PRIMARY KEY (`month`, `category`, `province`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '月度价格指数';

CREATE TABLE IF NOT EXISTS `kpi_summary` (
  `dt` DATE NOT NULL,
  `scope_type` VARCHAR(16) NOT NULL COMMENT 'product/market/category/global',
  `scope_key` VARCHAR(32) NOT NULL,
  `metric_code` VARCHAR(32) NOT NULL,
  `metric_value` DECIMAL(14, 2) DEFAULT NULL,
  `unit` VARCHAR(16) DEFAULT NULL,
  PRIMARY KEY (`dt`, `scope_type`, `scope_key`, `metric_code`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '指标汇总';

CREATE TABLE IF NOT EXISTS `rank_change` (
  `dt` DATE NOT NULL,
  `category` VARCHAR(16) NOT NULL,
  `product_id` INT NOT NULL,
  `change_pct` DECIMAL(8, 2) DEFAULT NULL COMMENT '日涨跌幅 %',
  `rank_no` SMALLINT DEFAULT NULL,
  `direction` VARCHAR(4) DEFAULT NULL COMMENT 'up/down',
  PRIMARY KEY (`dt`, `category`, `product_id`),
  KEY `idx_dt_category` (`dt`, `category`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '涨跌幅排行';

CREATE TABLE IF NOT EXISTS `forecast_result` (
  `product_id` INT NOT NULL,
  `market_id` INT NOT NULL,
  `forecast_date` DATE NOT NULL,
  `pred_price` DECIMAL(10, 2) DEFAULT NULL,
  `lower_bound` DECIMAL(10, 2) DEFAULT NULL,
  `upper_bound` DECIMAL(10, 2) DEFAULT NULL,
  `model` VARCHAR(32) DEFAULT NULL,
  `mape` DECIMAL(8, 2) DEFAULT NULL,
  PRIMARY KEY (`product_id`, `market_id`, `forecast_date`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '预测结果';
