# -*- coding: utf-8 -*-
"""用户管理接口（仅管理员）。"""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import require_admin
from backend.app.schemas.auth import (
    PasswordResetRequest,
    UserListItem,
    UserUpdateRequest,
)
from backend.app.schemas.common import ApiResponse
from backend.app.services import users

router = APIRouter()


@router.get("/users", response_model=ApiResponse[list[UserListItem]], summary="用户列表")
def list_users(
    _admin: dict = Depends(require_admin),
    conn: Connection = Depends(get_connection),
) -> ApiResponse[list[UserListItem]]:
    return ApiResponse(data=[UserListItem(**row) for row in users.list_users(conn)])


@router.patch("/users/{user_id}", response_model=ApiResponse[dict], summary="修改角色或状态")
def update_user(
    user_id: int,
    payload: UserUpdateRequest,
    _admin: dict = Depends(require_admin),
    conn: Connection = Depends(get_connection),
) -> ApiResponse[dict]:
    try:
        result = users.update_user(conn, user_id, payload.role, payload.is_active)
    except LookupError as exc:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(exc)) from exc
    except ValueError as exc:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, str(exc)) from exc
    return ApiResponse(data=result, msg="已更新")


@router.post("/users/{user_id}/password", response_model=ApiResponse[dict], summary="重置密码")
def reset_password(
    user_id: int,
    payload: PasswordResetRequest,
    _admin: dict = Depends(require_admin),
    conn: Connection = Depends(get_connection),
) -> ApiResponse[dict]:
    try:
        result = users.reset_password(conn, user_id, payload.password)
    except LookupError as exc:
        raise HTTPException(status.HTTP_404_NOT_FOUND, str(exc)) from exc
    return ApiResponse(data=result, msg="密码已重置")
