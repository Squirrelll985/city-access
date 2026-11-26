# -*- coding: utf-8 -*-
"""配置读取：.env 提供连接信息，config/config.yaml 提供业务参数。"""

from __future__ import annotations

import os
from dataclasses import dataclass
from functools import lru_cache
from pathlib import Path
from typing import Any

import yaml
from dotenv import load_dotenv

PROJECT_ROOT = Path(__file__).resolve().parents[1]
ENV_FILE = PROJECT_ROOT / ".env"
CONFIG_FILE = PROJECT_ROOT / "config" / "config.yaml"


@dataclass(frozen=True)
class MySQLSettings:
    host: str
    port: int
    database: str
    user: str
    password: str

    @property
    def url(self) -> str:
        return (
            f"mysql+pymysql://{self.user}:{self.password}"
            f"@{self.host}:{self.port}/{self.database}?charset=utf8mb4"
        )


@dataclass(frozen=True)
class Settings:
    env: str
    data_root: Path
    mysql: MySQLSettings
    api_host: str
    api_port: int
    jwt_secret: str
    jwt_expire_minutes: int


def _env(key: str, default: str | None = None) -> str:
    value = os.getenv(key, default)
    if value is None or value == "":
        raise RuntimeError(f"缺少环境变量 {key}，请检查 .env")
    return value


@lru_cache(maxsize=1)
def get_settings() -> Settings:
    load_dotenv(ENV_FILE, override=False)
    data_root = Path(_env("DATA_ROOT", "./data"))
    if not data_root.is_absolute():
        data_root = (PROJECT_ROOT / data_root).resolve()
    return Settings(
        env=_env("APP_ENV", "local"),
        data_root=data_root,
        mysql=MySQLSettings(
            host=_env("MYSQL_HOST", "127.0.0.1"),
            port=int(_env("MYSQL_PORT", "3307")),
            database=_env("MYSQL_DATABASE", "agri"),
            user=_env("MYSQL_USER", "agri"),
            password=_env("MYSQL_PASSWORD", "agri123456"),
        ),
        api_host=_env("API_HOST", "127.0.0.1"),
        api_port=int(_env("API_PORT", "8000")),
        jwt_secret=_env("JWT_SECRET", "agri-price-dev-secret-change-me"),
        jwt_expire_minutes=int(_env("JWT_EXPIRE_MINUTES", "720")),
    )


@lru_cache(maxsize=1)
def get_config() -> dict[str, Any]:
    if not CONFIG_FILE.exists():
        raise FileNotFoundError(f"配置文件不存在: {CONFIG_FILE}")
    with CONFIG_FILE.open(encoding="utf-8") as f:
        data = yaml.safe_load(f)
    if not isinstance(data, dict):
        raise ValueError("config.yaml 必须是映射结构")
    return data
