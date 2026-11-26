# -*- coding: utf-8 -*-
"""接口响应模型：统一 {code, data, msg} 结构。"""

from __future__ import annotations

from typing import Generic, TypeVar

from pydantic import BaseModel

T = TypeVar("T")


class ApiResponse(BaseModel, Generic[T]):
    code: int = 0
    msg: str = "ok"
    data: T | None = None


class KpiData(BaseModel):
    date: str
    scope_type: str
    scope_key: str
    avg_price: float | None = None
    mom: float | None = None
    yoy: float | None = None
    volume: float | None = None
    product_count: int | None = None
    market_count: int | None = None


class TrendPoint(BaseModel):
    dt: str
    price_avg: float


class TrendSeries(BaseModel):
    product: str
    points: list[TrendPoint]


class RankingItem(BaseModel):
    dt: str
    category: str
    product: str
    change_pct: float | None = None
    rank_no: int
    direction: str | None = None


class IndexPoint(BaseModel):
    month: str
    category: str
    province: str
    price_avg: float | None = None
    price_index: float | None = None
    mom: float | None = None
    yoy: float | None = None
