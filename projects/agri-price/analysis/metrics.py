# -*- coding: utf-8 -*-
"""十个分析指标的计算与落表。

指标口径（与设计文档第 7 节一致）：
    1 平均价格       AVG(price_avg)                     → fact_price_daily / kpi_summary
    2 价格环比       (本期 − 上期) / 上期 × 100%          → kpi_summary
    3 价格同比       与去年同日对比                       → kpi_summary
    4 价格波动率     近 30 日标准差 / 均值 × 100%         → kpi_summary
    5 价格指数       基期 = 100，成交量加权                → price_index（DWS 已产出）
    6 成交量         SUM(volume)                         → fact_price_daily / kpi_summary
    7 量价相关系数   近 30 日价格与成交量 Pearson r        → kpi_summary
    8 市场价差率     (最高市场均价 − 最低) / 均价 × 100%   → kpi_summary
    9 涨跌幅 TOP10   品类内按日涨跌幅绝对值取前 10         → rank_change
   10 预测准确率     MAPE                                → forecast_result（S7 产出）
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from functools import reduce
from pathlib import Path

from pyspark.sql import DataFrame, Window
from pyspark.sql import functions as F

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402

KPI_COLUMNS = ["dt", "scope_type", "scope_key", "metric_code", "metric_value", "unit"]
RANK_COLUMNS = ["dt", "category", "product_id", "change_pct", "rank_no", "direction"]


def _weighted_price(price: str = "price_avg", volume: str = "volume"):
    return F.round(F.sum(F.col(price) * F.col(volume)) / F.sum(F.col(volume)), 2)


def build_product_daily(daily: DataFrame) -> DataFrame:
    """品种 × 日：跨市场聚合，供环比、同比、波动率、相关、排行使用。"""
    return daily.groupBy("date", "product", "category").agg(
        _weighted_price().alias("price_avg"),
        F.round(F.sum("volume"), 1).alias("volume"),
        F.countDistinct("market").alias("market_count"),
    )


def build_global_daily(daily: DataFrame) -> DataFrame:
    """全局 × 日：KPI 卡用的汇总口径。"""
    return daily.groupBy("date").agg(
        _weighted_price().alias("price_avg"),
        F.round(F.sum("volume"), 1).alias("volume"),
        F.countDistinct("product").alias("product_count"),
        F.countDistinct("market").alias("market_count"),
    )


def build_market_daily(daily: DataFrame) -> DataFrame:
    """市场 × 日：跨品种聚合，供市场维度的 KPI 使用。"""
    return daily.groupBy("date", "market").agg(
        _weighted_price().alias("price_avg"),
        F.round(F.sum("volume"), 1).alias("volume"),
    )


def build_category_daily(daily: DataFrame) -> DataFrame:
    """品类 × 日：跨市场聚合。"""
    return daily.groupBy("date", "category").agg(
        _weighted_price().alias("price_avg"),
        F.round(F.sum("volume"), 1).alias("volume"),
    )


def add_mom_yoy(df: DataFrame, partition: list[str]) -> DataFrame:
    """环比（前一日）与同比（365 天前）。序列按日连续，因此可用行偏移。"""
    w = Window.partitionBy(*partition).orderBy("date") if partition else Window.orderBy("date")
    prev1 = F.lag("price_avg", 1).over(w)
    prev365 = F.lag("price_avg", 365).over(w)
    return df.withColumn(
        "mom", F.round((F.col("price_avg") - prev1) / prev1 * 100, 2)
    ).withColumn("yoy", F.round((F.col("price_avg") - prev365) / prev365 * 100, 2))


def add_rolling_metrics(df: DataFrame, partition: list[str]) -> DataFrame:
    """30 日波动率与量价相关系数（用求和公式手算 Pearson，窗口函数不支持 corr）。"""
    w = Window.partitionBy(*partition).orderBy("date").rowsBetween(-29, 0)
    n = F.count("price_avg").over(w)
    sx = F.sum("price_avg").over(w)
    sy = F.sum("volume").over(w)
    sxy = F.sum(F.col("price_avg") * F.col("volume")).over(w)
    sx2 = F.sum(F.col("price_avg") * F.col("price_avg")).over(w)
    sy2 = F.sum(F.col("volume") * F.col("volume")).over(w)

    numerator = n * sxy - sx * sy
    denominator = F.sqrt((n * sx2 - sx * sx) * (n * sy2 - sy * sy))
    corr = F.when(denominator > 0, F.round(numerator / denominator, 4))

    volatility = F.when(
        F.avg("price_avg").over(w) > 0,
        F.round(
            F.stddev("price_avg").over(w) / F.avg("price_avg").over(w) * 100, 2
        ),
    )
    return df.withColumn("volatility_30", volatility).withColumn("corr_30", corr)


def build_spread(daily: DataFrame) -> DataFrame:
    """市场价差率：品种 × 日，各市场均价的最大最小差除以全市场均价。"""
    spread = daily.groupBy("date", "product").agg(
        F.max("price_avg").alias("_hi"),
        F.min("price_avg").alias("_lo"),
        F.avg("price_avg").alias("_mid"),
    )
    return spread.withColumn(
        "spread_rate",
        F.when(F.col("_mid") > 0, F.round((F.col("_hi") - F.col("_lo")) / F.col("_mid") * 100, 2)),
    ).drop("_hi", "_lo", "_mid")


def _kpi(
    df: DataFrame, scope_type: str, key_col: str, code: str, value_col: str, unit: str
) -> DataFrame:
    key = F.lit("ALL") if key_col == "ALL" else F.col(key_col).cast("string")
    return df.select(
        F.col("date").alias("dt"),
        F.lit(scope_type).alias("scope_type"),
        key.alias("scope_key"),
        F.lit(code).alias("metric_code"),
        F.round(F.col(value_col), 2).cast("decimal(14,2)").alias("metric_value"),
        F.lit(unit).alias("unit"),
    ).filter(F.col("metric_value").isNotNull())


def build_kpi_summary(
    global_daily: DataFrame,
    category_daily: DataFrame,
    product_daily: DataFrame,
    market_daily: DataFrame,
) -> DataFrame:
    """长表落地：metric_code 编码指标，scope 编码统计对象。"""
    frames = [
        _kpi(global_daily, "global", "ALL", "AVG_PRICE", "price_avg", "元/公斤"),
        _kpi(global_daily, "global", "ALL", "MOM", "mom", "%"),
        _kpi(global_daily, "global", "ALL", "YOY", "yoy", "%"),
        _kpi(global_daily, "global", "ALL", "VOLUME", "volume", "吨"),
        _kpi(global_daily, "global", "ALL", "PRODUCT_COUNT", "product_count", "个"),
        _kpi(global_daily, "global", "ALL", "MARKET_COUNT", "market_count", "个"),
        _kpi(category_daily, "category", "category", "AVG_PRICE", "price_avg", "元/公斤"),
        _kpi(category_daily, "category", "category", "MOM", "mom", "%"),
        _kpi(category_daily, "category", "category", "YOY", "yoy", "%"),
        _kpi(category_daily, "category", "category", "VOLUME", "volume", "吨"),
        _kpi(market_daily, "market", "market", "AVG_PRICE", "price_avg", "元/公斤"),
        _kpi(market_daily, "market", "market", "MOM", "mom", "%"),
        _kpi(market_daily, "market", "market", "YOY", "yoy", "%"),
        _kpi(market_daily, "market", "market", "VOLUME", "volume", "吨"),
        _kpi(product_daily, "product", "product", "AVG_PRICE", "price_avg", "元/公斤"),
        _kpi(product_daily, "product", "product", "MOM", "mom", "%"),
        _kpi(product_daily, "product", "product", "YOY", "yoy", "%"),
        _kpi(product_daily, "product", "product", "VOLATILITY", "volatility_30", "%"),
        _kpi(product_daily, "product", "product", "CORR", "corr_30", "r"),
        _kpi(product_daily, "product", "product", "VOLUME", "volume", "吨"),
        _kpi(product_daily, "product", "product", "SPREAD", "spread_rate", "%"),
    ]
    return reduce(lambda left, right: left.unionByName(right), frames).select(*KPI_COLUMNS)


def build_rank_change(product_daily: DataFrame, dim_product: DataFrame) -> DataFrame:
    """涨跌幅 TOP10：品类内按日涨跌幅绝对值排序。"""
    w_lag = Window.partitionBy("product").orderBy("date")
    change = product_daily.withColumn(
        "change_pct",
        F.round(
            (F.col("price_avg") - F.lag("price_avg", 1).over(w_lag))
            / F.lag("price_avg", 1).over(w_lag)
            * 100,
            2,
        ),
    ).filter(F.col("change_pct").isNotNull())

    w_rank = Window.partitionBy("date", "category").orderBy(F.desc(F.abs("change_pct")))
    ranked = (
        change.withColumn("rank_no", F.row_number().over(w_rank))
        .filter(F.col("rank_no") <= 10)
        .join(dim_product.select("product_id", "product"), on="product", how="left")
        .withColumn("direction", F.when(F.col("change_pct") >= 0, "up").otherwise("down"))
    )
    return ranked.select(
        F.col("date").alias("dt"), "category", "product_id", "change_pct", "rank_no", "direction"
    )


def run(dws_dir: Path | None = None, dim_dir: Path | None = None,
        out_dir: Path | None = None) -> dict:
    log = get_logger("metrics")
    started = time.perf_counter()

    dws_dir = dws_dir or layer_dir("dws")
    dim_dir = dim_dir or layer_dir("dim")
    out_dir = out_dir or layer_dir("ads")
    if not dws_dir.exists():
        raise FileNotFoundError(f"DWS 数据不存在: {dws_dir}，请先执行 python -m warehouse.dws")

    spark = build_spark()
    daily = spark.read.parquet(str(dws_dir / "dws_price_daily"))
    dim_product = spark.read.parquet(str(dim_dir / "dim_product"))

    # 指标口径：剔除负价与已打标异常行，避免离群值污染均值、环比与价差率
    # （DWD/DWS 仍保留原值供明细查询与预警使用）
    daily = daily.filter((F.col("price_avg") > 0) & (F.col("has_outlier") == 0))

    product_daily = add_rolling_metrics(
        add_mom_yoy(build_product_daily(daily), ["product"]), ["product"]
    ).join(build_spread(daily), on=["date", "product"], how="left")
    global_daily = add_mom_yoy(build_global_daily(daily), [])
    category_daily = add_mom_yoy(build_category_daily(daily), ["category"])
    market_daily = add_mom_yoy(build_market_daily(daily), ["market"])

    tables = {
        "kpi_summary": build_kpi_summary(global_daily, category_daily, product_daily, market_daily),
        "rank_change": build_rank_change(product_daily, dim_product),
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
    log.info("指标完成: %s", counts)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="十个分析指标计算")
    parser.add_argument("--dws", default=None)
    parser.add_argument("--dim", default=None)
    parser.add_argument("--out", default=None)
    args = parser.parse_args()

    summary = run(
        Path(args.dws).resolve() if args.dws else None,
        Path(args.dim).resolve() if args.dim else None,
        Path(args.out).resolve() if args.out else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
