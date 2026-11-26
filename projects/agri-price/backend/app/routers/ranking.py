# -*- coding: utf-8 -*-
"""涨跌幅排行接口。"""

from __future__ import annotations

from datetime import date

from fastapi import APIRouter, Depends, Query
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import get_current_user
from backend.app.schemas.common import ApiResponse, RankingItem
from backend.app.services import queries

router = APIRouter()


@router.get("/ranking", response_model=ApiResponse[list[RankingItem]], summary="涨跌幅 TOP N")
def ranking(
    dt_param: date | None = Query(None, alias="date", description="业务日期，缺省取最新"),
    category: str | None = Query(None, description="品类，缺省为全部品类"),
    direction: str | None = Query(None, pattern="^(up|down)$", description="up 涨 / down 跌"),
    limit: int = Query(10, ge=1, le=50, description="每个品类取前 N 条"),
    conn: Connection = Depends(get_connection),
    _user: dict = Depends(get_current_user),
) -> ApiResponse[list[RankingItem]]:
    target = dt_param or queries.latest_date(conn)
    rows = queries.fetch_ranking(conn, target, category, direction, limit)
    return ApiResponse(data=[RankingItem(**row) for row in rows])
