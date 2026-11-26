# -*- coding: utf-8 -*-
"""只读查询服务：四个接口的 SQL 全部集中在这里，路由层只做参数校验与响应包装。"""

from __future__ import annotations

from datetime import date, timedelta

from sqlalchemy import bindparam, text
from sqlalchemy.engine import Connection


def latest_date(conn: Connection) -> date:
    """数据里的最新业务日期，作为缺省日期。"""
    value = conn.execute(text("SELECT MAX(dt) FROM fact_price_daily")).scalar_one()
    if value is None:
        raise RuntimeError("fact_price_daily 为空，请先跑完数仓与指标作业")
    return value


def _as_float(value) -> float | None:
    return None if value is None else float(value)


def fetch_kpi(
    conn: Connection, dt: date, category: str | None = None, market: str | None = None
) -> dict:
    """KPI：市场 > 品类 > 全局，优先取更细口径。"""
    if market:
        scope_type, scope_key = "market", market
    elif category:
        scope_type, scope_key = "category", category
    else:
        scope_type, scope_key = "global", "ALL"

    rows = conn.execute(
        text(
            """
            SELECT metric_code, metric_value FROM kpi_summary
            WHERE dt = :dt AND scope_type = :scope_type AND scope_key = :scope_key
            """
        ),
        {"dt": dt, "scope_type": scope_type, "scope_key": scope_key},
    ).all()
    metrics = {code: _as_float(value) for code, value in rows}

    counts = {
        "PRODUCT_COUNT": metrics.get("PRODUCT_COUNT"),
        "MARKET_COUNT": metrics.get("MARKET_COUNT"),
    }
    if scope_type != "global":
        global_rows = conn.execute(
            text(
                """
                SELECT metric_code, metric_value FROM kpi_summary
                WHERE dt = :dt AND scope_type = 'global'
                  AND metric_code IN ('PRODUCT_COUNT', 'MARKET_COUNT')
                """
            ),
            {"dt": dt},
        ).all()
        counts.update({code: _as_float(value) for code, value in global_rows})

    return {
        "date": dt.isoformat(),
        "scope_type": scope_type,
        "scope_key": scope_key,
        "avg_price": metrics.get("AVG_PRICE"),
        "mom": metrics.get("MOM"),
        "yoy": metrics.get("YOY"),
        "volume": metrics.get("VOLUME"),
        "product_count": int(counts["PRODUCT_COUNT"]) if counts["PRODUCT_COUNT"] else None,
        "market_count": int(counts["MARKET_COUNT"]) if counts["MARKET_COUNT"] else None,
    }


def fetch_trend(
    conn: Connection, products: list[str], market: str | None, days: int
) -> list[dict]:
    """趋势：指定品种最近 N 天均价序列；指定市场时只看该市场。"""
    end = latest_date(conn)
    start = end - timedelta(days=days - 1)

    statement = text(
        """
        SELECT p.product AS product, f.dt AS dt, ROUND(AVG(f.price_avg), 2) AS price_avg
        FROM fact_price_daily f
        JOIN dim_product p ON p.product_id = f.product_id
        LEFT JOIN dim_market m ON m.market_id = f.market_id
        WHERE f.dt BETWEEN :start AND :end
          AND p.product IN :products
          AND (:market IS NULL OR m.market = :market)
        GROUP BY p.product, f.dt
        ORDER BY p.product, f.dt
        """
    ).bindparams(bindparam("products", expanding=True))
    rows = conn.execute(
        statement,
        {"start": start, "end": end, "market": market, "products": list(products)},
    ).mappings()

    series: dict[str, dict] = {}
    for row in rows:
        item = series.setdefault(row["product"], {"product": row["product"], "points": []})
        item["points"].append({"dt": row["dt"].isoformat(), "price_avg": float(row["price_avg"])})
    return list(series.values())


def fetch_ranking(
    conn: Connection,
    dt: date,
    category: str | None = None,
    direction: str | None = None,
    limit: int = 10,
) -> list[dict]:
    """涨跌幅排行：品类内 TOP N，可按涨/跌方向过滤。"""
    rows = conn.execute(
        text(
            """
            SELECT r.dt, r.category, p.product, r.change_pct, r.rank_no, r.direction
            FROM rank_change r
            JOIN dim_product p ON p.product_id = r.product_id
            WHERE r.dt = :dt
              AND (:category IS NULL OR r.category = :category)
              AND (:direction IS NULL OR r.direction = :direction)
              AND r.rank_no <= :limit_no
            ORDER BY r.category, r.rank_no
            """
        ),
        {"dt": dt, "category": category, "direction": direction, "limit_no": limit},
    ).mappings()

    return [
        {
            "dt": row["dt"].isoformat(),
            "category": row["category"],
            "product": row["product"],
            "change_pct": _as_float(row["change_pct"]),
            "rank_no": int(row["rank_no"]),
            "direction": row["direction"],
        }
        for row in rows
    ]


def fetch_price_index(
    conn: Connection, category: str, province: str, months: int
) -> list[dict]:
    """价格指数：按品类与省取最近 N 个月，返回按时间升序。"""
    rows = conn.execute(
        text(
            """
            SELECT month, category, province, price_avg, price_index, mom, yoy
            FROM price_index
            WHERE category = :category AND province = :province
            ORDER BY month DESC
            LIMIT :months
            """
        ),
        {"category": category, "province": province, "months": months},
    ).mappings()

    data = [
        {
            "month": row["month"],
            "category": row["category"],
            "province": row["province"],
            "price_avg": _as_float(row["price_avg"]),
            "price_index": _as_float(row["price_index"]),
            "mom": _as_float(row["mom"]),
            "yoy": _as_float(row["yoy"]),
        }
        for row in rows
    ]
    return list(reversed(data))
