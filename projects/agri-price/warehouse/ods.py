# -*- coding: utf-8 -*-
"""ODS 贴源层：原始 CSV 原样转 Parquet，按业务月份分区，追加采集时间。

贴源原则：不改写任何业务字段，不做清洗，全部字段先按字符串落地；
仅新增 business_date（可解析时）、dt（分区列）与 ingest_time（采集时间）。
无法解析日期的记录归入 dt=unknown，保证行数不丢。
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

from pyspark.sql import DataFrame, SparkSession
from pyspark.sql import functions as F

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402

DATE_FORMATS = ("yyyy-MM-dd", "yyyy/M/d", "yyyy.M.d", "yyyy年M月d日")


def read_raw(spark: SparkSession, raw_path: Path) -> DataFrame:
    """读取原始 CSV，全部字段保持字符串，并清理表头 BOM。"""
    df = (
        spark.read.option("header", True)
        .option("inferSchema", False)
        .option("encoding", "UTF-8")
        .csv(str(raw_path))
    )
    renamed = [c.replace("\ufeff", "").strip() for c in df.columns]
    return df.toDF(*renamed)


def add_ods_columns(df: DataFrame) -> DataFrame:
    """补业务日期、月分区与采集时间。"""
    parsed = F.lit(None).cast("date")
    for fmt in DATE_FORMATS:
        parsed = F.coalesce(
            parsed,
            F.try_to_timestamp(F.trim(F.col("date")), F.lit(fmt)).cast("date"),
        )
    return (
        df.withColumn("business_date", parsed)
        .withColumn("dt", F.coalesce(F.date_format("business_date", "yyyy-MM"), F.lit("unknown")))
        .withColumn("ingest_time", F.current_timestamp())
    )


def run(raw_path: Path | None = None, out_dir: Path | None = None) -> dict:
    log = get_logger("ods")
    started = time.perf_counter()

    raw_path = raw_path or (layer_dir("raw") / "agri_price.csv")
    out_dir = out_dir or layer_dir("ods")
    if not raw_path.exists():
        raise FileNotFoundError(f"原始数据不存在: {raw_path}，请先执行 sim_gen/generator.py")

    spark = build_spark()
    raw = read_raw(spark, raw_path)
    ods = add_ods_columns(raw)

    ods.write.mode("overwrite").partitionBy("dt").parquet(str(out_dir))
    log.info("ODS 写出完成: %s", out_dir)

    in_path = str(out_dir).replace("\\", "/")
    written = spark.read.parquet(in_path)
    rows_in = raw.count()
    rows_out = written.count()
    partitions = sorted(p.name.replace("dt=", "") for p in out_dir.glob("dt=*"))

    summary = {
        "raw_file": str(raw_path),
        "out_dir": str(out_dir),
        "columns": written.columns,
        "rows_in": rows_in,
        "rows_out": rows_out,
        "n_partitions": len(partitions),
        "partitions": partitions,
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    if rows_in != rows_out:
        raise RuntimeError(f"ODS 行数不一致: raw={rows_in} ods={rows_out}")

    log.info("ODS 校验通过: %s 行, %s 个分区", rows_out, len(partitions))
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="ODS 贴源层作业")
    parser.add_argument("--raw", default=None, help="原始 CSV 路径")
    parser.add_argument("--out", default=None, help="ODS 输出目录")
    args = parser.parse_args()

    raw = Path(args.raw).resolve() if args.raw else None
    out = Path(args.out).resolve() if args.out else None
    summary = run(raw, out)
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
