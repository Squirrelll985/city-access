CREATE DATABASE IF NOT EXISTS pesticide_knowledge CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE pesticide_knowledge;

CREATE TABLE IF NOT EXISTS pesticide (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  name VARCHAR(120) NOT NULL COMMENT '农药商品名称',
  active_ingredient VARCHAR(160) NOT NULL COMMENT '农药有效成分',
  category ENUM('杀虫剂','杀菌剂','除草剂','植物生长调节剂','其他') NOT NULL COMMENT '农药类别',
  form VARCHAR(60) NOT NULL COMMENT '产品剂型',
  crops VARCHAR(240) NOT NULL COMMENT '登记适用作物',
  target_pests VARCHAR(300) NOT NULL COMMENT '登记防治对象',
  toxicity ENUM('低毒','微毒','中等毒','高毒') NOT NULL COMMENT '产品毒性等级',
  dosage VARCHAR(180) NOT NULL COMMENT '推荐用量说明',
  safety_interval VARCHAR(80) NOT NULL DEFAULT '' COMMENT '安全间隔期',
  registration_no VARCHAR(100) NOT NULL DEFAULT '' COMMENT '农药登记证号',
  manufacturer VARCHAR(180) NOT NULL DEFAULT '' COMMENT '生产企业名称',
  source VARCHAR(180) NOT NULL DEFAULT '课程演示样例' COMMENT '信息来源',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  INDEX idx_pesticide_category (category),
  INDEX idx_pesticide_name (name)
) ENGINE=InnoDB COMMENT='农药产品档案主数据';

CREATE TABLE IF NOT EXISTS pest_knowledge (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  title VARCHAR(180) NOT NULL COMMENT '标题或问题主题',
  category ENUM('虫害','病害','草害','其他') NOT NULL COMMENT '知识类别',
  crop VARCHAR(100) NOT NULL COMMENT '作物名称',
  symptoms TEXT NOT NULL COMMENT '典型症状描述',
  identification TEXT NOT NULL COMMENT '田间识别方法',
  prevention TEXT NOT NULL COMMENT '预防措施',
  treatment TEXT NOT NULL COMMENT '治理建议',
  season VARCHAR(100) NOT NULL DEFAULT '' COMMENT '常见发生季节',
  source VARCHAR(180) NOT NULL DEFAULT '课程演示样例' COMMENT '信息来源',
  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '记录更新时间',
  INDEX idx_knowledge_category (category),
  INDEX idx_knowledge_crop (crop)
) ENGINE=InnoDB COMMENT='病虫害知识与防治内容';

CREATE TABLE IF NOT EXISTS alert (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  level ENUM('高','中','低') NOT NULL COMMENT '预警风险等级',
  title VARCHAR(200) NOT NULL COMMENT '标题或问题主题',
  content TEXT NOT NULL COMMENT '预警内容说明',
  region VARCHAR(160) NOT NULL COMMENT '涉及区域',
  issued_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '预警发布时间',
  is_read BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否已读',
  INDEX idx_alert_issued (issued_at)
) ENGINE=InnoDB COMMENT='区域病虫害风险预警';

CREATE TABLE IF NOT EXISTS expert (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  name VARCHAR(100) NOT NULL COMMENT '专家姓名',
  specialty VARCHAR(180) NOT NULL COMMENT '专家专业方向',
  organization VARCHAR(180) NOT NULL DEFAULT '' COMMENT '所属机构',
  available BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否在线可答疑'
) ENGINE=InnoDB COMMENT='可提供专业咨询的专家';

CREATE TABLE IF NOT EXISTS question (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  title VARCHAR(200) NOT NULL COMMENT '标题或问题主题',
  category VARCHAR(100) NOT NULL COMMENT '问题所属分类',
  body TEXT NOT NULL COMMENT '问题正文',
  author VARCHAR(100) NOT NULL COMMENT '提问人名称',
  status ENUM('待解答','已解答') NOT NULL DEFAULT '待解答' COMMENT '问答处理状态',
  answer TEXT NULL COMMENT '专家答复内容',
  expert_id BIGINT UNSIGNED NULL COMMENT '关联专家编号',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录创建时间',
  answered_at DATETIME NULL COMMENT '问题答复时间',
  CONSTRAINT fk_question_expert FOREIGN KEY (expert_id) REFERENCES expert(id) ON DELETE SET NULL,
  INDEX idx_question_status (status),
  INDEX idx_question_created (created_at)
) ENGINE=InnoDB COMMENT='用户问题和专家答复';

CREATE TABLE IF NOT EXISTS news (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  title VARCHAR(240) NOT NULL COMMENT '标题或问题主题',
  summary TEXT NOT NULL COMMENT '动态摘要',
  source VARCHAR(180) NOT NULL DEFAULT '' COMMENT '信息来源',
  published_at DATE NOT NULL COMMENT '发布日期'
) ENGINE=InnoDB COMMENT='农业植保行业资讯';

CREATE TABLE IF NOT EXISTS usage_record (
  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT PRIMARY KEY COMMENT '主键，自增记录编号',
  pesticide_id BIGINT UNSIGNED NOT NULL COMMENT '关联农药档案编号',
  crop VARCHAR(100) NOT NULL COMMENT '作物名称',
  region VARCHAR(160) NOT NULL COMMENT '涉及区域',
  used_on DATE NOT NULL COMMENT '实际用药日期',
  dosage VARCHAR(180) NOT NULL DEFAULT '' COMMENT '实际使用剂量',
  operator_name VARCHAR(100) NOT NULL DEFAULT '' COMMENT '用药记录操作人',
  note VARCHAR(500) NOT NULL DEFAULT '' COMMENT '备注信息',
  CONSTRAINT fk_usage_pesticide FOREIGN KEY (pesticide_id) REFERENCES pesticide(id) ON DELETE RESTRICT,
  INDEX idx_usage_date (used_on)
) ENGINE=InnoDB COMMENT='农药实际使用追溯台账';
