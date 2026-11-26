# -*- coding: utf-8 -*-
"""DIM 公共维度层：品种、市场、日期三张一致性维度表。

维度表从 DWD 去重生成，主键用稳定排序后的行号，保证重复执行结果一致。
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

from pyspark.sql import DataFrame, Window
from pyspark.sql import functions as F

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402

PRODUCT_COLUMNS = ["product_id", "product", "category", "variety", "spec", "origin", "packaging"]
MARKET_COLUMNS = ["market_id", "province", "city", "market", "market_type", "price_factor"]
DATE_COLUMNS = ["date_key", "year", "month", "week", "weekday", "is_weekend", "is_holiday"]


def _with_id(df: DataFrame, key: str, id_column: str) -> DataFrame:
    """按自然键排序生成从 1 开始的主键。"""
    return df.withColumn(
        id_column, F.row_number().over(Window.orderBy(key)).cast("int")
    )


def build_dim_product(dwd: DataFrame) -> DataFrame:
    """品种维度：品种 × 品类 × 细分品种 × 规格 × 产地 × 包装。"""
    base = dwd.select("product", "category", "variety", "spec", "origin", "packaging").distinct()
    return _with_id(base, "product", "product_id").select(*PRODUCT_COLUMNS)


def build_dim_market(dwd: DataFrame) -> DataFrame:
    """市场维度：省、市、市场、市场类型与由实际均价推出的区域价格系数。"""
    level = dwd.groupBy("province", "city", "market", "market_type").agg(
        F.avg("price_avg").alias("_avg_price")
    )
    overall = level.agg(F.round(F.avg("_avg_price"), 4).alias("_all_avg"))
    scaled = level.crossJoin(overall).withColumn(
        "price_factor", F.round(F.col("_avg_price") / F.col("_all_avg"), 4)
    )
    return _with_id(scaled, "market", "market_id").select(*MARKET_COLUMNS)


def build_dim_date(dwd: DataFrame) -> DataFrame:
    """日期维度：年、月、周、星期、周末与节假日标记。"""
    base = (
        dwd.select(
            F.col("date").alias("date_key"),
            "year", "month", "week", "weekday", "is_weekend", "is_holiday",
        )
        .distinct()
    )
    return base.select(*DATE_COLUMNS).orderBy("date_key")


def run(dwd_dir: Path | None = None, out_dir: Path | None = None) -> dict:
    log = get_logger("dim")
    started = time.perf_counter()

    dwd_dir = dwd_dir or layer_dir("dwd")
    out_dir = out_dir or layer_dir("dim")
    if not dwd_dir.exists():
        raise FileNotFoundError(f"DWD 数据不存在: {dwd_dir}，请先执行 python -m warehouse.dwd")

    spark = build_spark()
    dwd = spark.read.parquet(str(dwd_dir))

    tables = {
        "dim_product": build_dim_product(dwd),
        "dim_market": build_dim_market(dwd),
        "dim_date": build_dim_date(dwd),
    }
    counts: dict[str, int] = {}
    for name, table in tables.items():
        target = out_dir / name
        table.write.mode("overwrite").parquet(str(target))
        counts[name] = spark.read.parquet(str(target)).count()

    summary = {
        "rows": counts,
        "out_dir": str(out_dir),
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    log.info("DIM 完成: %s", counts)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="DIM 维度层作业")
    parser.add_argument("--dwd", default=None, help="DWD 输入目录")
    parser.add_argument("--out", default=None, help="DIM 输出目录")
    args = parser.parse_args()

    summary = run(
        Path(args.dwd).resolve() if args.dwd else None,
        Path(args.out).resolve() if args.out else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
