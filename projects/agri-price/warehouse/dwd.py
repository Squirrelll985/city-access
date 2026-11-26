# -*- coding: utf-8 -*-
"""DWD 明细层作业：把 ODS 贴源数据按规则链清洗成标准化明细，并输出清洗报告。

规则实现在 warehouse/dwd_rules.py（8 条规则，只做转换并写 _flag_* 标记列），
本文件负责：
    1. 串起规则链（transform）
    2. 入口一次聚合 + 出口一次聚合算出所有计数，避免每条规则单独 count()
    3. 写出按 dt 月分区的 Parquet，并与期望行数对账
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

from shared.config import PROJECT_ROOT, get_config  # noqa: E402
from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402
from warehouse import dwd_rules  # noqa: E402

FINAL_COLUMNS = [
    "date", "province", "city", "market", "market_type",
    "category", "product", "variety", "spec", "grade", "origin", "packaging",
    "unit", "price_low", "price_high", "price_avg", "price_retail", "price_ref",
    "volume", "arrival_volume", "stock", "turnover", "freight", "channel",
    "temp", "humidity", "rainfall", "wind_level", "weather_type",
    "holiday", "is_promotion", "quality_score", "reject_rate",
    "year", "month", "week", "weekday", "is_weekend", "is_holiday",
    "is_outlier", "ingest_time",
]


def transform(df: DataFrame, cfg: dict) -> DataFrame:
    """执行清洗规则链，返回带标记列与 dt 分区列的 DWD 宽表。"""
    out = dwd_rules.cast_numeric(df)
    out = dwd_rules.normalize_dates(out)
    out = dwd_rules.normalize_names(out)
    out = dwd_rules.unify_unit(out)
    out = dwd_rules.dedup(out)
    out = dwd_rules.derive_fields(out)
    out = dwd_rules.fill_missing(out, window_days=int(cfg.get("fill_window_days", 7)))
    out = dwd_rules.mark_outliers(
        out,
        iqr_factor=float(cfg.get("iqr_factor", 1.5)),
        multiplier=float(cfg.get("outlier_multiplier", 10.0)),
    )
    return out.withColumn("date", F.col("business_date")).withColumn(
        "dt", F.date_format("business_date", "yyyy-MM")
    )


def _pre_metrics(source: DataFrame) -> dict[str, int]:
    """一次聚合拿到入口行数、非法日期、缺失均价、重复行。"""
    row = source.agg(
        F.count("*").alias("rows_in"),
        F.sum(F.when(F.col("business_date").isNull(), 1).otherwise(0)).alias("bad_date"),
        F.sum(F.when(F.col("price_avg").isNull(), 1).otherwise(0)).alias("missing_before"),
        (F.count("*") - F.countDistinct("business_date", "market", "product")).alias("duplicates"),
    ).collect()[0]
    return {key: int(row[key] or 0) for key in row.__fields__}


def _post_metrics(dwd: DataFrame) -> dict[str, int]:
    """一次聚合拿到所有规则的处理条数。"""
    row = dwd.agg(
        F.sum("_flag_name").alias("names_fixed"),
        F.sum("_flag_unit").alias("unit_converted"),
        F.sum("_flag_fill").alias("missing_filled"),
        F.sum("_flag_neg").alias("outlier_negative"),
        F.sum("_flag_extreme").alias("outlier_extreme"),
        F.sum("_flag_iqr").alias("outlier_iqr"),
        F.sum("is_outlier").alias("outlier_total"),
        F.sum(F.when(F.col("price_avg").isNull(), 1).otherwise(0)).alias("missing_remaining"),
        F.count("*").alias("rows_out"),
    ).collect()[0]
    return {key: int(row[key] or 0) for key in row.__fields__}


def run(ods_dir: Path | None = None, out_dir: Path | None = None,
        report_path: Path | None = None) -> dict:
    log = get_logger("dwd")
    started = time.perf_counter()

    ods_dir = ods_dir or layer_dir("ods")
    out_dir = out_dir or layer_dir("dwd")
    report_path = report_path or (PROJECT_ROOT / "logs" / "dwd_report.json")
    if not ods_dir.exists():
        raise FileNotFoundError(f"ODS 数据不存在: {ods_dir}，请先执行 python -m warehouse.ods")

    cfg = get_config().get("dwd", {})
    spark = build_spark()

    source = spark.read.parquet(str(ods_dir))
    pre = _pre_metrics(source)

    dwd = transform(source, cfg)
    post = _post_metrics(dwd)

    dwd.select(*FINAL_COLUMNS, "dt").write.mode("overwrite").partitionBy("dt").parquet(
        str(out_dir)
    )
    rows_out = spark.read.parquet(str(out_dir)).count()

    expected = pre["rows_in"] - pre["bad_date"] - pre["duplicates"]
    summary = {
        "rows_in": pre["rows_in"],
        "rows_out": rows_out,
        "rows_expected": expected,
        "rules": {
            "date_normalize": {"dropped": pre["bad_date"]},
            "name_normalize": {"fixed": post["names_fixed"]},
            "unit_unify": {"converted": post["unit_converted"]},
            "dedup": {"removed": pre["duplicates"]},
            "missing_fill": {
                "before": pre["missing_before"],
                "filled": post["missing_filled"],
                "remaining": post["missing_remaining"],
            },
            "outlier_flag": {
                "negative": post["outlier_negative"],
                "extreme": post["outlier_extreme"],
                "iqr": post["outlier_iqr"],
                "total": post["outlier_total"],
            },
        },
        "out_dir": str(out_dir),
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }

    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")

    if rows_out != expected:
        raise RuntimeError(f"DWD 行数校验失败: expected={expected} actual={rows_out}")
    log.info("DWD 完成: %s 行, 报告 %s", rows_out, report_path)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="DWD 清洗作业")
    parser.add_argument("--ods", default=None, help="ODS 输入目录")
    parser.add_argument("--out", default=None, help="DWD 输出目录")
    parser.add_argument("--report", default=None, help="清洗报告路径")
    args = parser.parse_args()

    summary = run(
        Path(args.ods).resolve() if args.ods else None,
        Path(args.out).resolve() if args.out else None,
        Path(args.report).resolve() if args.report else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
