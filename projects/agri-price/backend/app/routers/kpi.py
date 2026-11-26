# -*- coding: utf-8 -*-
"""KPI 概览接口。"""

from __future__ import annotations

from datetime import date

from fastapi import APIRouter, Depends, Query
from sqlalchemy.engine import Connection

from backend.app.core.db import get_connection
from backend.app.core.security import get_current_user
from backend.app.schemas.common import ApiResponse, KpiData
from backend.app.services import queries

router = APIRouter()


@router.get("/kpi", response_model=ApiResponse[KpiData], summary="KPI 概览")
def kpi(
    dt_param: date | None = Query(None, alias="date", description="业务日期，缺省取最新"),
    category: str | None = Query(None, description="品类，缺省为全局"),
    market: str | None = Query(None, description="市场，优先级高于品类"),
    conn: Connection = Depends(get_connection),
    _user: dict = Depends(get_current_user),
) -> ApiResponse[KpiData]:
    target = dt_param or queries.latest_date(conn)
    return ApiResponse(data=KpiData(**queries.fetch_kpi(conn, target, category, market)))
