# -*- coding: utf-8 -*-
"""用户数据访问：注册、认证、列表与状态维护。"""

from __future__ import annotations

from sqlalchemy import text
from sqlalchemy.engine import Connection

from backend.app.core.passwords import hash_password, verify_password

USER_COLUMNS = "id, username, password_hash, role, is_active, created_at"


def get_user(conn: Connection, username: str) -> dict | None:
    row = conn.execute(
        text(f"SELECT {USER_COLUMNS} FROM users WHERE username = :username"),
        {"username": username},
    ).mappings().first()
    return dict(row) if row else None


def get_user_by_id(conn: Connection, user_id: int) -> dict | None:
    row = conn.execute(
        text(f"SELECT {USER_COLUMNS} FROM users WHERE id = :user_id"),
        {"user_id": user_id},
    ).mappings().first()
    return dict(row) if row else None


def create_user(conn: Connection, username: str, password: str) -> dict:
    if get_user(conn, username):
        raise ValueError("用户名已存在")

    # 系统里还没有管理员时，第一个注册的账号自动成为管理员
    has_admin = int(
        conn.execute(text("SELECT COUNT(*) FROM users WHERE role = 'admin'")).scalar_one()
    ) > 0
    role = "viewer" if has_admin else "admin"

    conn.execute(
        text(
            "INSERT INTO users (username, password_hash, role, is_active) "
            "VALUES (:username, :password_hash, :role, 1)"
        ),
        {"username": username, "password_hash": hash_password(password), "role": role},
    )
    conn.commit()
    return {"username": username, "role": role}


def authenticate(conn: Connection, username: str, password: str) -> dict | None:
    user = get_user(conn, username)
    if user is None or not verify_password(password, user["password_hash"]):
        return None
    if not int(user["is_active"]):
        raise PermissionError("账号已被禁用，请联系管理员")
    return {"username": user["username"], "role": user["role"]}


def list_users(conn: Connection) -> list[dict]:
    rows = conn.execute(
        text(
            "SELECT id, username, role, is_active, created_at "
            "FROM users ORDER BY id"
        )
    ).mappings()
    return [
        {
            "id": row["id"],
            "username": row["username"],
            "role": row["role"],
            "is_active": int(row["is_active"]),
            "created_at": row["created_at"].strftime("%Y-%m-%d %H:%M:%S"),
        }
        for row in rows
    ]


def update_user(
    conn: Connection,
    user_id: int,
    role: str | None = None,
    is_active: bool | None = None,
) -> dict:
    target = get_user_by_id(conn, user_id)
    if target is None:
        raise LookupError("用户不存在")

    new_role = role if role is not None else target["role"]
    new_active = int(is_active) if is_active is not None else int(target["is_active"])

    # 防止把最后一个可用管理员降级或禁用
    if int(target["role"] == "admin" and target["is_active"]):
        admins = int(
            conn.execute(
                text("SELECT COUNT(*) FROM users WHERE role = 'admin' AND is_active = 1")
            ).scalar_one()
        )
        losing_admin = new_role != "admin" or new_active == 0
        if admins <= 1 and losing_admin:
            raise ValueError("系统至少保留一个启用的管理员")

    conn.execute(
        text("UPDATE users SET role = :role, is_active = :is_active WHERE id = :id"),
        {"role": new_role, "is_active": new_active, "id": user_id},
    )
    conn.commit()
    return {"id": user_id, "username": target["username"], "role": new_role, "is_active": new_active}


def reset_password(conn: Connection, user_id: int, password: str) -> dict:
    target = get_user_by_id(conn, user_id)
    if target is None:
        raise LookupError("用户不存在")
    conn.execute(
        text("UPDATE users SET password_hash = :password_hash WHERE id = :id"),
        {"password_hash": hash_password(password), "id": user_id},
    )
    conn.commit()
    return {"id": user_id, "username": target["username"]}
