# -*- coding: utf-8 -*-
"""DWS 汇总层：日宽表、月宽表、建模特征表。

日宽表按「品种 × 市场 × 日」汇总明细，月宽表在其上按「品类 × 省 × 月」再汇总，
特征表在日宽表基础上补滞后、均值、波动率与天气特征。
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

DAILY_COLUMNS = [
    "date", "product", "market", "category", "province",
    "price_avg", "price_low", "price_high", "volume", "arrival_volume", "turnover",
    "ma7", "ma30", "has_outlier",
]
MONTHLY_COLUMNS = [
    "month", "category", "province", "price_avg", "volume", "price_index", "mom", "yoy",
]
FEATURE_COLUMNS = [
    "date", "product", "market", "category", "province", "price_avg",
    "lag1", "lag7", "lag14", "lag30", "ma7", "ma30", "volatility_30",
    "weekday", "month", "is_weekend", "is_holiday", "temp", "rainfall", "humidity",
]


def build_daily(dwd: DataFrame) -> DataFrame:
    """日宽表：品种 × 市场 × 日，含 7/30 日移动均价。"""
    daily = dwd.groupBy("date", "product", "market", "category", "province").agg(
        F.round(F.avg("price_avg"), 2).alias("price_avg"),
        F.round(F.min("price_low"), 2).alias("price_low"),
        F.round(F.max("price_high"), 2).alias("price_high"),
        F.round(F.sum("volume"), 1).alias("volume"),
        F.round(F.sum("arrival_volume"), 1).alias("arrival_volume"),
        F.round(F.sum("turnover"), 2).alias("turnover"),
        F.max("is_outlier").alias("has_outlier"),
    )

    w7 = Window.partitionBy("product", "market").orderBy("date").rowsBetween(-6, 0)
    w30 = Window.partitionBy("product", "market").orderBy("date").rowsBetween(-29, 0)
    return (
        daily.withColumn("ma7", F.round(F.avg("price_avg").over(w7), 2))
        .withColumn("ma30", F.round(F.avg("price_avg").over(w30), 2))
        .select(*DAILY_COLUMNS)
    )


def build_monthly(daily: DataFrame) -> DataFrame:
    """月宽表：品类 × 省 × 月，含成交量加权均价、价格指数、环比与同比。"""
    monthly = daily.withColumn("month", F.date_format("date", "yyyy-MM")).groupBy(
        "month", "category", "province"
    ).agg(
        F.round(
            F.sum(F.col("price_avg") * F.col("volume")) / F.sum("volume"), 2
        ).alias("price_avg"),
        F.round(F.sum("volume"), 1).alias("volume"),
    )

    base_month = monthly.agg(F.min("month")).collect()[0][0]
    base = (
        monthly.filter(F.col("month") == base_month)
        .select("category", "province", F.col("price_avg").alias("_base_price"))
    )

    indexed = monthly.join(base, on=["category", "province"], how="left").withColumn(
        "price_index", F.round(F.col("price_avg") / F.col("_base_price") * 100, 2)
    )

    w = Window.partitionBy("category", "province").orderBy("month")
    prev1 = F.lag("price_index", 1).over(w)
    prev12 = F.lag("price_index", 12).over(w)
    return (
        indexed.withColumn("mom", F.round((F.col("price_index") - prev1) / prev1 * 100, 2))
        .withColumn("yoy", F.round((F.col("price_index") - prev12) / prev12 * 100, 2))
        .select(*MONTHLY_COLUMNS)
        .orderBy("month", "category", "province")
    )


def build_features(daily: DataFrame) -> DataFrame:
    """建模特征表：日宽表补滞后、波动率、时间与天气特征。"""
    w = Window.partitionBy("product", "market").orderBy("date")
    w30 = Window.partitionBy("product", "market").orderBy("date").rowsBetween(-29, 0)

    features = (
        daily.withColumn("lag1", F.lag("price_avg", 1).over(w))
        .withColumn("lag7", F.lag("price_avg", 7).over(w))
        .withColumn("lag14", F.lag("price_avg", 14).over(w))
        .withColumn("lag30", F.lag("price_avg", 30).over(w))
        .withColumn(
            "volatility_30",
            F.round(F.stddev("price_avg").over(w30) / F.avg("price_avg").over(w30) * 100, 2),
        )
        .withColumn("weekday", F.dayofweek("date"))
        .withColumn("month", F.month("date"))
        .withColumn("is_weekend", F.dayofweek("date").isin(1, 7).cast("int"))
    )
    return (
        features.withColumn("temp", F.round(F.col("_temp"), 1))
        .withColumn("rainfall", F.round(F.col("_rainfall"), 1))
        .withColumn("humidity", F.round(F.col("_humidity"), 1))
        .select(*FEATURE_COLUMNS)
    )


def attach_weather_context(dwd: DataFrame) -> tuple[DataFrame, DataFrame, DataFrame]:
    """从明细取「日期维度」与「市场 × 日期 天气」两张辅助表。"""
    dates = dwd.select("date", "is_holiday").distinct()
    weather = dwd.groupBy("date", "market").agg(
        F.avg("temp").alias("_temp"),
        F.avg("rainfall").alias("_rainfall"),
        F.avg("humidity").alias("_humidity"),
    )
    return dates, weather


def run(dwd_dir: Path | None = None, out_dir: Path | None = None) -> dict:
    log = get_logger("dws")
    started = time.perf_counter()

    dwd_dir = dwd_dir or layer_dir("dwd")
    out_dir = out_dir or layer_dir("dws")
    if not dwd_dir.exists():
        raise FileNotFoundError(f"DWD 数据不存在: {dwd_dir}，请先执行 python -m warehouse.dwd")

    spark = build_spark()
    dwd = spark.read.parquet(str(dwd_dir))
    dwd_rows = dwd.count()

    daily = build_daily(dwd)
    dates, weather = attach_weather_context(dwd)
    daily_with_ctx = (
        daily.join(dates, on="date", how="left")
        .join(weather, on=["date", "market"], how="left")
    )

    tables = {
        "dws_price_daily": daily.select(*DAILY_COLUMNS),
        "dws_price_monthly": build_monthly(daily),
        "dws_model_features": build_features(daily_with_ctx),
    }
    counts: dict[str, int] = {}
    for name, table in tables.items():
        target = out_dir / name
        table.write.mode("overwrite").parquet(str(target))
        counts[name] = spark.read.parquet(str(target)).count()

    if counts["dws_price_daily"] != dwd_rows:
        log.warning(
            "日宽表行数 %s 与 DWD 行数 %s 不一致，说明存在同键多行明细",
            counts["dws_price_daily"], dwd_rows,
        )

    summary = {
        "dwd_rows": dwd_rows,
        "rows": counts,
        "out_dir": str(out_dir),
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    log.info("DWS 完成: %s", counts)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="DWS 汇总层作业")
    parser.add_argument("--dwd", default=None, help="DWD 输入目录")
    parser.add_argument("--out", default=None, help="DWS 输出目录")
    args = parser.parse_args()

    summary = run(
        Path(args.dwd).resolve() if args.dwd else None,
        Path(args.out).resolve() if args.out else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
