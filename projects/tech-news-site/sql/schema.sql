CREATE TABLE users (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    username      VARCHAR(32)  NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    real_name     VARCHAR(32)  DEFAULT '',
    email         VARCHAR(64)  DEFAULT '',
    phone         VARCHAR(20)  DEFAULT '',
    role          VARCHAR(16)  NOT NULL DEFAULT 'user',
    status        INTEGER      NOT NULL DEFAULT 1,
    created_at    VARCHAR(19)  NOT NULL,
    last_login    VARCHAR(19)  DEFAULT ''
);

CREATE TABLE categories (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        VARCHAR(32) NOT NULL UNIQUE,
    slug        VARCHAR(32) NOT NULL UNIQUE,
    description VARCHAR(200) DEFAULT '',
    sort_order  INTEGER      DEFAULT 0,
    created_at  VARCHAR(19)  NOT NULL
);

CREATE TABLE news (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    title        VARCHAR(120) NOT NULL,
    category_id  INTEGER      NOT NULL,
    author_id    INTEGER,
    summary      VARCHAR(300) DEFAULT '',
    content      TEXT,
    cover        VARCHAR(200) DEFAULT '',
    source       VARCHAR(60)  DEFAULT '',
    views        INTEGER      DEFAULT 0,
    is_top       INTEGER      DEFAULT 0,
    is_recommend INTEGER      DEFAULT 0,
    status       INTEGER      DEFAULT 1,
    created_at   VARCHAR(19)  NOT NULL,
    updated_at   VARCHAR(19)  DEFAULT '',
    FOREIGN KEY (category_id) REFERENCES categories (id),
    FOREIGN KEY (author_id) REFERENCES users (id)
);

CREATE TABLE messages (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    nickname   VARCHAR(32)  NOT NULL,
    email      VARCHAR(64)  DEFAULT '',
    content    VARCHAR(1000) NOT NULL,
    reply      VARCHAR(1000) DEFAULT '',
    status     INTEGER      DEFAULT 0,
    ip         VARCHAR(45)  DEFAULT '',
    created_at VARCHAR(19)  NOT NULL,
    reply_at   VARCHAR(19)  DEFAULT ''
);

CREATE TABLE links (
    id          INTEGER PRIMARY KEY AUTOINCREMENT,
    name        VARCHAR(64) NOT NULL,
    url         VARCHAR(200) NOT NULL,
    description VARCHAR(200) DEFAULT '',
    sort_order  INTEGER      DEFAULT 0,
    is_active   INTEGER      DEFAULT 1
);

CREATE TABLE logs (
    id         INTEGER PRIMARY KEY AUTOINCREMENT,
    user_id    INTEGER,
    action     VARCHAR(200) NOT NULL,
    created_at VARCHAR(19)  NOT NULL
);

CREATE INDEX idx_news_category ON news (category_id, status);

CREATE INDEX idx_news_created ON news (created_at);

CREATE INDEX idx_messages_status ON messages (status);
