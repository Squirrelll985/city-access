# -*- coding: utf-8 -*-
"""认证：JWT 签发与解析、当前用户依赖。密码哈希见 core/passwords.py。"""

from __future__ import annotations

from datetime import datetime, timedelta, timezone

import jwt
from fastapi import Depends, HTTPException, status
from fastapi.security import HTTPAuthorizationCredentials, HTTPBearer
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.services.users import get_user
from shared.config import get_settings

_ALGORITHM = "HS256"
bearer = HTTPBearer(auto_error=False)


def create_token(username: str) -> str:
    settings = get_settings()
    now = datetime.now(timezone.utc)
    payload = {
        "sub": username,
        "iat": now,
        "exp": now + timedelta(minutes=settings.jwt_expire_minutes),
    }
    return jwt.encode(payload, settings.jwt_secret, algorithm=_ALGORITHM)


def decode_token(token: str) -> str | None:
    try:
        payload = jwt.decode(token, get_settings().jwt_secret, algorithms=[_ALGORITHM])
    except jwt.PyJWTError:
        return None
    subject = payload.get("sub")
    return subject if isinstance(subject, str) else None


def get_current_user(
    credentials: HTTPAuthorizationCredentials | None = Depends(bearer),
    conn: Connection = Depends(get_connection),
) -> dict:
    """校验 Bearer Token，返回当前用户信息。"""
    if credentials is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "未登录")
    username = decode_token(credentials.credentials)
    if username is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "登录已过期，请重新登录")
    user = get_user(conn, username)
    if user is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "用户不存在")
    if not int(user["is_active"]):
        raise HTTPException(status.HTTP_403_FORBIDDEN, "账号已被禁用")
    return user


def require_admin(user: dict = Depends(get_current_user)) -> dict:
    """管理员专用依赖。"""
    if user.get("role") != "admin":
        raise HTTPException(status.HTTP_403_FORBIDDEN, "需要管理员权限")
    return user
