# -*- coding: utf-8 -*-
"""认证与用户管理相关的请求与响应模型。"""

from __future__ import annotations

from pydantic import BaseModel, Field


class CredentialsRequest(BaseModel):
    username: str = Field(min_length=3, max_length=32, description="3~32 位用户名")
    password: str = Field(min_length=6, max_length=64, description="6~64 位密码")


class UserInfo(BaseModel):
    username: str
    role: str = "viewer"


class TokenData(BaseModel):
    token: str
    username: str
    role: str
    expires_in: int


class UserListItem(BaseModel):
    id: int
    username: str
    role: str
    is_active: int
    created_at: str


class UserUpdateRequest(BaseModel):
    role: str | None = Field(None, pattern="^(admin|viewer)$", description="admin 或 viewer")
    is_active: bool | None = Field(None, description="是否启用")


class PasswordResetRequest(BaseModel):
    password: str = Field(min_length=6, max_length=64, description="6~64 位新密码")
