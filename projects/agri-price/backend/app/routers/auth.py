# -*- coding: utf-8 -*-
"""用户注册、登录与当前用户信息。"""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import create_token, get_current_user
from backend.app.schemas.auth import CredentialsRequest, TokenData, UserInfo
from backend.app.schemas.common import ApiResponse
from backend.app.services import users
from shared.config import get_settings

router = APIRouter()


@router.post("/auth/register", response_model=ApiResponse[UserInfo], summary="注册")
def register(
    payload: CredentialsRequest, conn: Connection = Depends(get_connection)
) -> ApiResponse[UserInfo]:
    try:
        user = users.create_user(conn, payload.username, payload.password)
    except ValueError as exc:
        raise HTTPException(status.HTTP_400_BAD_REQUEST, str(exc)) from exc
    return ApiResponse(
        data=UserInfo(username=user["username"], role=user["role"]), msg="注册成功"
    )


@router.post("/auth/login", response_model=ApiResponse[TokenData], summary="登录")
def login(
    payload: CredentialsRequest, conn: Connection = Depends(get_connection)
) -> ApiResponse[TokenData]:
    try:
        user = users.authenticate(conn, payload.username, payload.password)
    except PermissionError as exc:
        raise HTTPException(status.HTTP_403_FORBIDDEN, str(exc)) from exc
    if user is None:
        raise HTTPException(status.HTTP_401_UNAUTHORIZED, "用户名或密码错误")
    settings = get_settings()
    return ApiResponse(
        data=TokenData(
            token=create_token(user["username"]),
            username=user["username"],
            role=user["role"],
            expires_in=settings.jwt_expire_minutes * 60,
        )
    )


@router.get("/auth/me", response_model=ApiResponse[UserInfo], summary="当前用户")
def me(user: dict = Depends(get_current_user)) -> ApiResponse[UserInfo]:
    return ApiResponse(data=UserInfo(username=user["username"], role=user["role"]))
