# -*- coding: utf-8 -*-
"""价格趋势接口。"""

from __future__ import annotations

from fastapi import APIRouter, Depends, Query
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import get_current_user
from backend.app.schemas.common import ApiResponse, TrendSeries
from backend.app.services import queries

router = APIRouter()


@router.get("/trend", response_model=ApiResponse[list[TrendSeries]], summary="多品种价格走势")
def trend(
    products: str = Query("大白菜,土豆,西红柿", description="逗号分隔的品种名"),
    market: str | None = Query(None, description="市场，缺省为全市场均价"),
    days: int = Query(30, ge=7, le=365, description="回看天数"),
    conn: Connection = Depends(get_connection),
    _user: dict = Depends(get_current_user),
) -> ApiResponse[list[TrendSeries]]:
    names = [name.strip() for name in products.split(",") if name.strip()]
    series = queries.fetch_trend(conn, names, market, days)
    return ApiResponse(data=[TrendSeries(**item) for item in series])
