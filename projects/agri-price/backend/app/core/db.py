# -*- coding: utf-8 -*-
"""数据库连接：单例 SQLAlchemy Engine，接口以同步方式查询 MySQL serving 层。"""

from __future__ import annotations

from functools import lru_cache
from typing import Iterator

from sqlalchemy import create_engine, text
from sqlalchemy.engine import Connection, Engine

from shared.config import get_settings

USERS_DDL = """
CREATE TABLE IF NOT EXISTS `users` (
  `id` INT NOT NULL AUTO_INCREMENT,
  `username` VARCHAR(32) NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `role` VARCHAR(16) NOT NULL DEFAULT 'viewer',
  `is_active` TINYINT NOT NULL DEFAULT 1,
  `created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统用户'
"""


@lru_cache(maxsize=1)
def get_engine() -> Engine:
    return create_engine(
        get_settings().mysql.url,
        pool_pre_ping=True,
        pool_size=5,
        max_overflow=5,
        pool_recycle=3600,
    )


def get_connection() -> Iterator[Connection]:
    """FastAPI 依赖：每个请求一个只读连接，请求结束自动归还。"""
    with get_engine().connect() as conn:
        yield conn


def ensure_schema() -> None:
    """启动时补齐用户表与角色字段，并保证至少有一个管理员。"""
    with get_engine().begin() as conn:
        conn.execute(text(USERS_DDL))

        columns = {
            row[0]
            for row in conn.execute(
                text(
                    """
                    SELECT COLUMN_NAME FROM information_schema.COLUMNS
                    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users'
                    """
                )
            )
        }
        if "role" not in columns:
            conn.execute(
                text(
                    "ALTER TABLE `users` ADD COLUMN `role` VARCHAR(16) NOT NULL "
                    "DEFAULT 'viewer' AFTER `password_hash`"
                )
            )
        if "is_active" not in columns:
            conn.execute(
                text(
                    "ALTER TABLE `users` ADD COLUMN `is_active` TINYINT NOT NULL "
                    "DEFAULT 1 AFTER `role`"
                )
            )

        # 没有任何管理员时，把最早注册的账号提升为管理员，避免后台锁死
        admin_count = conn.execute(
            text("SELECT COUNT(*) FROM `users` WHERE `role` = 'admin'")
        ).scalar_one()
        if int(admin_count) == 0:
            first_id = conn.execute(text("SELECT `id` FROM `users` ORDER BY `id` LIMIT 1")).scalar()
            if first_id is not None:
                conn.execute(
                    text("UPDATE `users` SET `role` = 'admin' WHERE `id` = :id"),
                    {"id": int(first_id)},
                )
