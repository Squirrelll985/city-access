# -*- coding: utf-8 -*-
"""月度价格指数接口。"""

from __future__ import annotations

from fastapi import APIRouter, Depends, Query
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import get_current_user
from backend.app.schemas.common import ApiResponse, IndexPoint
from backend.app.services import queries

router = APIRouter()


@router.get("/index", response_model=ApiResponse[list[IndexPoint]], summary="价格指数走势")
def price_index(
    category: str = Query("蔬菜", description="品类"),
    province: str = Query("北京", description="省"),
    months: int = Query(12, ge=1, le=60, description="回看月数"),
    conn: Connection = Depends(get_connection),
    _user: dict = Depends(get_current_user),
) -> ApiResponse[list[IndexPoint]]:
    rows = queries.fetch_price_index(conn, category, province, months)
    return ApiResponse(data=[IndexPoint(**row) for row in rows])
