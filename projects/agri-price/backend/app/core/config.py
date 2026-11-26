# -*- coding: utf-8 -*-
"""后端配置：复用 shared.config 的 .env 配置，补充接口层参数。"""

from __future__ import annotations

from dataclasses import dataclass

from shared.config import get_settings


@dataclass(frozen=True)
class ApiSettings:
    title: str = "农产品价格分析 API"
    version: str = "1.0.0"
    host: str = ""
    port: int = 0
    cors_origins: tuple[str, ...] = (
        "http://localhost:5173",
        "http://127.0.0.1:5173",
    )


def get_api_settings() -> ApiSettings:
    settings = get_settings()
    return ApiSettings(host=settings.api_host, port=settings.api_port)
