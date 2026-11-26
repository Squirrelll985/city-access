CREATE DATABASE IF NOT EXISTS lab_safety_qa_course
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;

USE lab_safety_qa_course;

SET NAMES utf8mb4;

SET FOREIGN_KEY_CHECKS = 0;

CREATE TABLE sys_user (
  id BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键',
  username VARCHAR(32) NOT NULL COMMENT '登录账号',
  password_hash VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码散列',
  nickname VARCHAR(40) NOT NULL COMMENT '昵称',
  role_code VARCHAR(16) NOT NULL COMMENT 'ADMIN/USER',
  avatar VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
  status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/DISABLED',
  failed_attempts INT NOT NULL DEFAULT 0 COMMENT '连续失败次数',
  locked_until DATETIME DEFAULT NULL COMMENT '锁定截止时间',
  last_login_at DATETIME DEFAULT NULL COMMENT '最近登录',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_sys_user_username (username),
  KEY idx_sys_user_role (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

CREATE TABLE doc_category (
  id BIGINT NOT NULL AUTO_INCREMENT,
  parent_id BIGINT NOT NULL DEFAULT 0 COMMENT '0 表示一级分类',
  name VARCHAR(40) NOT NULL,
  code VARCHAR(40) NOT NULL,
  icon VARCHAR(40) DEFAULT NULL COMMENT '前端图标标识',
  cover_url VARCHAR(255) DEFAULT NULL COMMENT '默认封面',
  sort_no INT NOT NULL DEFAULT 0,
  enabled TINYINT NOT NULL DEFAULT 1,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_category_parent_name (parent_id, name),
  KEY idx_category_sort (sort_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档分类';

CREATE TABLE doc_document (
  id BIGINT NOT NULL AUTO_INCREMENT,
  category_id BIGINT NOT NULL,
  title VARCHAR(160) NOT NULL,
  summary VARCHAR(600) DEFAULT NULL,
  content_text LONGTEXT NOT NULL COMMENT '纯文本正文',
  cover_url VARCHAR(255) DEFAULT NULL,
  status VARCHAR(16) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ONLINE/OFFLINE/FAILED/DELETED',
  view_count INT NOT NULL DEFAULT 0,
  created_by BIGINT DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_doc_category (category_id),
  KEY idx_doc_status (status),
  KEY idx_doc_updated (updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文档';

CREATE TABLE rag_chunk (
  id BIGINT NOT NULL AUTO_INCREMENT,
  doc_id BIGINT NOT NULL,
  chunk_index INT NOT NULL,
  section_title VARCHAR(160) DEFAULT NULL,
  content_text LONGTEXT NOT NULL COMMENT '切片纯文本，不存向量',
  vector_id VARCHAR(80) NOT NULL COMMENT 'Lucene 索引中的向量主键',
  char_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_rag_chunk_doc_index (doc_id, chunk_index),
  UNIQUE KEY uk_rag_chunk_vector (vector_id),
  KEY idx_chunk_doc (doc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='RAG 切片元数据；embedding 不落库';

CREATE TABLE rag_embedding_task (
  id BIGINT NOT NULL AUTO_INCREMENT,
  doc_id BIGINT NOT NULL,
  status VARCHAR(16) NOT NULL COMMENT 'RUNNING/SUCCESS/FAILED',
  chunk_count INT NOT NULL DEFAULT 0,
  error_message VARCHAR(1200) DEFAULT NULL,
  duration_ms BIGINT DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  finished_at DATETIME DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_task_doc (doc_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='索引同步任务';

CREATE TABLE chat_session (
  id BIGINT NOT NULL AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(120) NOT NULL,
  last_message VARCHAR(300) DEFAULT NULL,
  message_count INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_session_user (user_id, updated_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='问答会话';

CREATE TABLE chat_message (
  id BIGINT NOT NULL AUTO_INCREMENT,
  session_id BIGINT NOT NULL,
  role_code VARCHAR(16) NOT NULL COMMENT 'USER/ASSISTANT',
  content_text LONGTEXT NOT NULL,
  model_name VARCHAR(80) DEFAULT NULL,
  latency_ms BIGINT DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY idx_message_session (session_id, id),
  KEY idx_message_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会话消息';

CREATE TABLE chat_message_source (
  id BIGINT NOT NULL AUTO_INCREMENT,
  message_id BIGINT NOT NULL,
  source_type VARCHAR(16) NOT NULL DEFAULT 'DOC' COMMENT 'DOC/WEB',
  doc_id BIGINT DEFAULT NULL,
  chunk_id BIGINT DEFAULT NULL,
  doc_title VARCHAR(160) DEFAULT NULL,
  section_title VARCHAR(160) DEFAULT NULL,
  snippet VARCHAR(700) DEFAULT NULL,
  score DECIMAL(6,4) DEFAULT NULL,
  url VARCHAR(500) DEFAULT NULL,
  PRIMARY KEY (id),
  KEY idx_source_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='回答引用来源';

CREATE TABLE qa_feedback (
  id BIGINT NOT NULL AUTO_INCREMENT,
  message_id BIGINT NOT NULL,
  user_id BIGINT NOT NULL,
  rating VARCHAR(16) NOT NULL COMMENT 'UP/DOWN',
  reason VARCHAR(120) DEFAULT NULL,
  comment_text VARCHAR(500) DEFAULT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_feedback_message_user (message_id, user_id),
  KEY idx_feedback_message (message_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='回答反馈';

SET FOREIGN_KEY_CHECKS = 1;
