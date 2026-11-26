CREATE TABLE sys_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(32) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname VARCHAR(40) NOT NULL,
    role_code VARCHAR(16) NOT NULL,
    avatar VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'ACTIVE',
    failed_attempts INT NOT NULL DEFAULT 0,
    locked_until TIMESTAMP,
    last_login_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_sys_user_username UNIQUE (username)
);

CREATE TABLE doc_category (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    parent_id BIGINT NOT NULL DEFAULT 0,
    name VARCHAR(40) NOT NULL,
    code VARCHAR(40) NOT NULL,
    icon VARCHAR(40),
    cover_url VARCHAR(255),
    sort_no INT NOT NULL DEFAULT 0,
    enabled TINYINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_category_parent_name UNIQUE (parent_id, name)
);

CREATE TABLE doc_document (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    title VARCHAR(160) NOT NULL,
    summary VARCHAR(600),
    content_text CLOB NOT NULL,
    cover_url VARCHAR(255),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    view_count INT NOT NULL DEFAULT 0,
    created_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE rag_chunk (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id BIGINT NOT NULL,
    chunk_index INT NOT NULL,
    section_title VARCHAR(160),
    content_text CLOB NOT NULL,
    vector_id VARCHAR(80) NOT NULL,
    char_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_rag_chunk_doc_index UNIQUE (doc_id, chunk_index),
    CONSTRAINT uk_rag_chunk_vector UNIQUE (vector_id)
);

CREATE TABLE rag_embedding_task (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    doc_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    chunk_count INT NOT NULL DEFAULT 0,
    error_message VARCHAR(1200),
    duration_ms BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    finished_at TIMESTAMP
);

CREATE TABLE chat_session (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    last_message VARCHAR(300),
    message_count INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE chat_message (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    session_id BIGINT NOT NULL,
    role_code VARCHAR(16) NOT NULL,
    content_text CLOB NOT NULL,
    model_name VARCHAR(80),
    latency_ms BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE chat_message_source (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_id BIGINT NOT NULL,
    source_type VARCHAR(16) NOT NULL DEFAULT 'DOC',
    doc_id BIGINT,
    chunk_id BIGINT,
    doc_title VARCHAR(160),
    section_title VARCHAR(160),
    snippet VARCHAR(700),
    score DECIMAL(6,4),
    url VARCHAR(500)
);

CREATE TABLE qa_feedback (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    message_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    rating VARCHAR(16) NOT NULL,
    reason VARCHAR(120),
    comment_text VARCHAR(500),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_feedback_message_user UNIQUE (message_id, user_id)
);

CREATE INDEX idx_doc_category ON doc_document (category_id);

CREATE INDEX idx_doc_status ON doc_document (status);

CREATE INDEX idx_doc_updated ON doc_document (updated_at);

CREATE INDEX idx_chunk_doc ON rag_chunk (doc_id);

CREATE INDEX idx_task_doc ON rag_embedding_task (doc_id);

CREATE INDEX idx_session_user ON chat_session (user_id, updated_at);

CREATE INDEX idx_message_session ON chat_message (session_id, id);

CREATE INDEX idx_message_created ON chat_message (created_at);

CREATE INDEX idx_source_message ON chat_message_source (message_id);

CREATE INDEX idx_feedback_message ON qa_feedback (message_id);
