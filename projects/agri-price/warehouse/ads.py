# -*- coding: utf-8 -*-
"""ADS 应用层：把 DWS/DIM 加工成面向接口的结果表，供后端只读查询。

本期产出：
    fact_price_daily  日价格事实（品种 × 市场 × 日，含维表主键）
    price_index       月度价格指数（品类 × 省 × 月）
指标类结果（kpi_summary / rank_change）由 analysis 模块在 S6 写入。
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

from pyspark.sql import DataFrame
from pyspark.sql import functions as F

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402

FACT_COLUMNS = [
    "dt", "product_id", "market_id", "price_avg", "price_low", "price_high", "volume", "ma7",
]
INDEX_COLUMNS = [
    "month", "category", "province", "price_avg", "volume", "price_index", "mom", "yoy",
]


def build_fact_price_daily(daily: DataFrame, dim_product: DataFrame, dim_market: DataFrame) -> DataFrame:
    """日价格事实表：挂上品种与市场主键，去掉中文名，保持星型模型。"""
    fact = (
        daily.select(
            F.col("date").alias("dt"),
            "product", "market",
            "price_avg", "price_low", "price_high", "volume", "ma7",
        )
        .join(dim_product.select("product_id", "product"), on="product", how="left")
        .join(dim_market.select("market_id", "market"), on="market", how="left")
    )
    unmatched = fact.filter(F.col("product_id").isNull() | F.col("market_id").isNull()).count()
    if unmatched:
        raise RuntimeError(f"事实表有 {unmatched} 行未能匹配到维表主键")
    return fact.select(*FACT_COLUMNS)


def build_price_index(monthly: DataFrame) -> DataFrame:
    return monthly.select(*INDEX_COLUMNS)


def run(dws_dir: Path | None = None, dim_dir: Path | None = None,
        out_dir: Path | None = None) -> dict:
    log = get_logger("ads")
    started = time.perf_counter()

    dws_dir = dws_dir or layer_dir("dws")
    dim_dir = dim_dir or layer_dir("dim")
    out_dir = out_dir or layer_dir("ads")
    for path, hint in ((dws_dir, "python -m warehouse.dws"), (dim_dir, "python -m warehouse.dim")):
        if not path.exists():
            raise FileNotFoundError(f"输入层不存在: {path}，请先执行 {hint}")

    spark = build_spark()
    daily = spark.read.parquet(str(dws_dir / "dws_price_daily"))
    monthly = spark.read.parquet(str(dws_dir / "dws_price_monthly"))
    dim_product = spark.read.parquet(str(dim_dir / "dim_product"))
    dim_market = spark.read.parquet(str(dim_dir / "dim_market"))

    tables = {
        "fact_price_daily": build_fact_price_daily(daily, dim_product, dim_market),
        "price_index": build_price_index(monthly),
    }
    counts: dict[str, int] = {}
    for name, table in tables.items():
        target = out_dir / name
        table.write.mode("overwrite").parquet(str(target))
        counts[name] = spark.read.parquet(str(target)).count()

    daily_rows = daily.count()
    if counts["fact_price_daily"] != daily_rows:
        raise RuntimeError(
            f"事实表行数校验失败: daily={daily_rows} fact={counts['fact_price_daily']}"
        )

    summary = {
        "rows": counts,
        "daily_rows": daily_rows,
        "out_dir": str(out_dir),
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    log.info("ADS 完成: %s", counts)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="ADS 应用层作业")
    parser.add_argument("--dws", default=None, help="DWS 输入目录")
    parser.add_argument("--dim", default=None, help="DIM 输入目录")
    parser.add_argument("--out", default=None, help="ADS 输出目录")
    args = parser.parse_args()

    summary = run(
        Path(args.dws).resolve() if args.dws else None,
        Path(args.dim).resolve() if args.dim else None,
        Path(args.out).resolve() if args.out else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
