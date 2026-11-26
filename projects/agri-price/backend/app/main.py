# -*- coding: utf-8 -*-
"""FastAPI 应用入口：认证接口、四个只读指标接口与健康检查。"""

from __future__ import annotations

from contextlib import asynccontextmanager

from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware

from backend.app.core.config import get_api_settings
from backend.app.core.db import ensure_schema
from backend.app.routers import auth, kpi, price_index, ranking, trend, users
from backend.app.schemas.common import ApiResponse

settings = get_api_settings()


@asynccontextmanager
async def lifespan(_: FastAPI):
    ensure_schema()
    yield


app = FastAPI(title=settings.title, version=settings.version, lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=list(settings.cors_origins),
    allow_credentials=True,
    allow_methods=["*"],
    allow_headers=["*"],
)

for module in (auth, users, kpi, trend, ranking, price_index):
    app.include_router(module.router, prefix="/api")


@app.get("/api/health", response_model=ApiResponse[dict], summary="健康检查")
def health() -> ApiResponse[dict]:
    return ApiResponse(data={"status": "ok"})
