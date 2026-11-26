# -*- coding: utf-8 -*-
"""把 DIM / ADS 的 Parquet 结果装载进 MySQL serving 层。

装载策略：先转 CSV，再用 LOAD DATA LOCAL INFILE 批量导入，最后 TRUNCATE + 单事务提交。
相比逐行 INSERT（pandas to_sql），文本协议跳过 SQL 解析，百万行量级通常快 10 倍以上。
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

import pandas as pd
import pyarrow.parquet as pq
import pymysql

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.config import PROJECT_ROOT, get_settings  # noqa: E402
from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402

DATE_COLUMNS = {
    "dim_date": ("date_key",),
    "fact_price_daily": ("dt",),
    "kpi_summary": ("dt",),
    "rank_change": ("dt",),
    "forecast_result": ("forecast_date",),
}
PRIMARY_KEYS = {
    "dim_product": ["product_id"],
    "dim_market": ["market_id"],
    "dim_date": ["date_key"],
    "price_index": ["month", "category", "province"],
    "fact_price_daily": ["dt", "product_id", "market_id"],
    "kpi_summary": ["dt", "scope_type", "scope_key", "metric_code"],
    "rank_change": ["dt", "category", "product_id"],
    "forecast_result": ["product_id", "market_id", "forecast_date"],
}
CSV_DIR = PROJECT_ROOT / "tmp" / "load"


def table_plan() -> list[tuple[str, Path]]:
    dim_dir = layer_dir("dim")
    ads_dir = layer_dir("ads")
    return [
        ("dim_product", dim_dir / "dim_product"),
        ("dim_market", dim_dir / "dim_market"),
        ("dim_date", dim_dir / "dim_date"),
        ("price_index", ads_dir / "price_index"),
        ("fact_price_daily", ads_dir / "fact_price_daily"),
        ("kpi_summary", ads_dir / "kpi_summary"),
        ("rank_change", ads_dir / "rank_change"),
        ("forecast_result", ads_dir / "forecast_result"),
    ]


def _to_csv(table: str, parquet_path: Path) -> Path:
    if not parquet_path.exists():
        raise FileNotFoundError(f"{table} 的 Parquet 不存在: {parquet_path}")
    frame = pq.read_table(parquet_path).to_pandas()
    for column in DATE_COLUMNS.get(table, ()):
        frame[column] = pd.to_datetime(frame[column]).dt.strftime("%Y-%m-%d")

    # 按主键排序后再导入，InnoDB 聚簇索引顺序写入，显著减少页分裂
    keys = PRIMARY_KEYS.get(table)
    if keys:
        frame = frame.sort_values(keys, kind="stable")

    CSV_DIR.mkdir(parents=True, exist_ok=True)
    csv_path = CSV_DIR / f"{table}.csv"
    frame.to_csv(csv_path, index=False, na_rep="\\N", encoding="utf-8", lineterminator="\n")
    return csv_path


def _load(cursor, table: str, csv_path: Path) -> None:
    cursor.execute(f"TRUNCATE TABLE `{table}`")
    cursor.execute(
        f"""
        LOAD DATA LOCAL INFILE %s
        INTO TABLE `{table}`
        CHARACTER SET utf8mb4
        FIELDS TERMINATED BY ',' OPTIONALLY ENCLOSED BY '"'
        LINES TERMINATED BY '\\n'
        IGNORE 1 LINES
        """,
        (str(csv_path).replace("\\", "/"),),
    )


def run() -> dict:
    log = get_logger("load_mysql")
    started = time.perf_counter()
    cfg = get_settings().mysql

    try:
        conn = pymysql.connect(
            host=cfg.host,
            port=cfg.port,
            user=cfg.user,
            password=cfg.password,
            database=cfg.database,
            charset="utf8mb4",
            local_infile=True,
            autocommit=False,
        )
    except pymysql.MySQLError as exc:
        raise RuntimeError(f"MySQL 连接失败: {exc}") from exc

    loaded: dict[str, int] = {}
    try:
        with conn.cursor() as cur:
            cur.execute("SELECT @@local_infile")
            if int(cur.fetchone()[0]) != 1:
                raise RuntimeError("MySQL 服务端未开启 local_infile，请在容器启动参数加 --local-infile=1")

            for table, parquet_path in table_plan():
                fetch_started = time.perf_counter()
                csv_path = _to_csv(table, parquet_path)
                rows = sum(1 for _ in csv_path.open(encoding="utf-8")) - 1
                _load(cur, table, csv_path)
                conn.commit()
                loaded[table] = rows
                log.info(
                    "%s 导入 %s 行，耗时 %.1fs",
                    table, rows, time.perf_counter() - fetch_started,
                )

        with conn.cursor() as cur:
            verified = {}
            for table in loaded:
                cur.execute(f"SELECT COUNT(*) FROM `{table}`")
                verified[table] = int(cur.fetchone()[0])
    finally:
        conn.close()

    mismatched = {t: (loaded[t], verified[t]) for t in loaded if loaded[t] != verified[t]}
    if mismatched:
        raise RuntimeError(f"入库行数校验失败: {mismatched}")

    return {
        "rows": loaded,
        "verified": verified,
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }


def main() -> None:
    parser = argparse.ArgumentParser(description="DIM/ADS 结果入库 MySQL")
    parser.parse_args()
    print(json.dumps(run(), ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
