# -*- coding: utf-8 -*-
"""价格预测建模：全局 GBT 回归 + 7 天递归预测。

策略：
    训练   用 dws_model_features 全量序列合并训练单一全局模型，品种/市场/品类做类别编码；
    切分   按时间前 80% 训练、后 20% 测试，不打乱；
    评估   MAE / RMSE / MAPE / 误差≤5% 命中率，线性回归作基线对比；
    预测   用每个序列最近 30 天做递归外推 7 天，区间取测试集残差的 10%/90% 分位。
"""

from __future__ import annotations

import argparse
import datetime
import json
import math
import sys
import time
from pathlib import Path

import numpy as np
import pandas as pd
from pyspark import StorageLevel
from pyspark.sql import DataFrame, SparkSession, Window
from pyspark.sql import functions as F
from pyspark.ml import Pipeline, PipelineModel
from pyspark.ml.feature import StringIndexer, VectorAssembler
from pyspark.ml.regression import GBTRegressor, LinearRegression

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.config import PROJECT_ROOT, get_config  # noqa: E402
from shared.logger import get_logger  # noqa: E402
from shared.paths import layer_dir  # noqa: E402
from shared.spark import build_spark  # noqa: E402

FEATURE_COLS = [
    "lag1", "lag7", "lag14", "lag30", "ma7", "ma30", "volatility_30",
    "weekday", "month", "is_weekend", "is_holiday", "temp", "rainfall", "humidity",
]
CATEGORY_COLS = ["product", "market", "category"]
LABEL = "price_avg"
FORECAST_DAYS = 7
HISTORY_DAYS = 30


def prepare_features(features: DataFrame) -> DataFrame:
    """补齐天气空值，并过滤掉滞后特征不完整的开头窗口。"""
    return (
        features.na.fill(0.0, subset=["temp", "rainfall", "humidity"])
        .na.drop(subset=["lag30", "ma30", "volatility_30"])
    )


def build_pipeline(model_type: str, max_iter: int = 30, max_depth: int = 5) -> Pipeline:
    indexers = [
        StringIndexer(inputCol=column, outputCol=f"{column}_idx", handleInvalid="keep")
        for column in CATEGORY_COLS
    ]
    assembler = VectorAssembler(
        inputCols=FEATURE_COLS + [f"{column}_idx" for column in CATEGORY_COLS],
        outputCol="features",
    )
    if model_type == "gbt":
        estimator = GBTRegressor(
            featuresCol="features", labelCol=LABEL,
            maxIter=max_iter, maxDepth=max_depth, stepSize=0.1, seed=42,
        )
    else:
        estimator = LinearRegression(featuresCol="features", labelCol=LABEL, maxIter=20)
    return Pipeline(stages=[*indexers, assembler, estimator])


def evaluate(predictions: DataFrame) -> dict:
    error = F.abs(F.col("prediction") - F.col(LABEL))
    stats = predictions.select(
        error.alias("ae"),
        F.pow(F.col("prediction") - F.col(LABEL), 2).alias("se"),
        F.when(F.col(LABEL) > 0, error / F.col(LABEL)).alias("ape"),
        F.when(F.col(LABEL) > 0, (error / F.col(LABEL) <= 0.05).cast("int")).alias("hit"),
    ).agg(
        F.avg("ae").alias("mae"),
        F.avg("se").alias("mse"),
        F.avg("ape").alias("mape"),
        F.avg("hit").alias("hit_rate"),
    ).collect()[0]
    return {
        "mae": round(float(stats["mae"]), 4),
        "rmse": round(math.sqrt(float(stats["mse"])), 4),
        "mape": round(float(stats["mape"]) * 100, 2),
        "hit_rate_5pct": round(float(stats["hit_rate"]) * 100, 2),
    }


def _values_frame(spark: SparkSession, rows: list[dict], columns: list[str]) -> DataFrame:
    """把 driver 端的小批量记录拼成 SQL VALUES，避免 PythonRDD 的启动开销。"""
    def literal(value) -> str:
        if value is None:
            return "CAST(NULL AS DOUBLE)"
        if isinstance(value, (int, float, np.floating, np.integer)):
            return repr(float(value))
        text = str(value).replace("'", "''")
        return f"'{text}'"

    values = ", ".join(
        "(" + ", ".join(literal(row[column]) for column in columns) + ")" for row in rows
    )
    projection = ", ".join(
        f"CAST(col{i + 1} AS {'STRING' if column in CATEGORY_COLS else 'DOUBLE'}) AS {column}"
        for i, column in enumerate(columns)
    )
    return spark.sql(f"SELECT {projection} FROM VALUES {values}")


def forecast_future(
    spark: SparkSession, model: PipelineModel, features: DataFrame, holiday_rate: dict[str, float]
) -> pd.DataFrame:
    """用最近 30 天历史递归外推未来 7 天。"""
    window = Window.partitionBy("product", "market").orderBy(F.desc("date"))
    history = (
        features.withColumn("_rn", F.row_number().over(window))
        .filter(F.col("_rn") <= HISTORY_DAYS)
        .drop("_rn")
        .toPandas()
    )

    series: dict[tuple[str, str], dict] = {}
    for (product, market), group in history.groupby(["product", "market"]):
        ordered = group.sort_values("date")
        series[(product, market)] = {
            "category": ordered["category"].iloc[-1],
            "prices": ordered["price_avg"].tolist(),
            "temp": float(ordered["temp"].tail(7).mean()),
            "rainfall": float(ordered["rainfall"].tail(7).mean()),
            "humidity": float(ordered["humidity"].tail(7).mean()),
            "last_date": pd.Timestamp(ordered["date"].max()),
        }

    columns = ["product", "market", "category", *FEATURE_COLS]
    output: list[dict] = []

    for step in range(1, FORECAST_DAYS + 1):
        rows: list[dict] = []
        for (product, market), context in series.items():
            prices = context["prices"]
            target = context["last_date"] + pd.Timedelta(days=step)
            rows.append({
                "product": product,
                "market": market,
                "category": context["category"],
                "lag1": prices[-1],
                "lag7": prices[-7],
                "lag14": prices[-14],
                "lag30": prices[-30],
                "ma7": float(np.mean(prices[-7:])),
                "ma30": float(np.mean(prices[-30:])),
                "volatility_30": float(np.std(prices[-30:], ddof=1) / np.mean(prices[-30:]) * 100),
                "weekday": ((target.weekday() + 1) % 7) + 1,
                "month": target.month,
                "is_weekend": 1 if target.weekday() >= 5 else 0,
                "is_holiday": holiday_rate.get(target.strftime("%m-%d"), 0),
                "temp": context["temp"],
                "rainfall": context["rainfall"],
                "humidity": context["humidity"],
                "_date": target.date(),
            })

        batch = _values_frame(spark, rows, columns)
        predictions = [
            float(row["prediction"])
            for row in model.transform(batch).select("prediction").collect()
        ]

        for row, predicted in zip(rows, predictions):
            price = max(predicted, 0.1)
            series[(row["product"], row["market"])]["prices"].append(price)
            output.append({
                "product": row["product"],
                "market": row["market"],
                "forecast_date": row["_date"],
                "pred_price": round(price, 2),
            })

    return pd.DataFrame(output)


def _forecast_values_frame(spark: SparkSession, pdf: pd.DataFrame) -> DataFrame:
    """把预测结果直接拼成 SQL VALUES，避免 createDataFrame 走 PythonRDD 的固定开销。"""
    def literal(value) -> str:
        if isinstance(value, (pd.Timestamp, datetime.date, datetime.datetime)):
            return f"DATE '{value.strftime('%Y-%m-%d')}'"
        if isinstance(value, (int, float, np.floating, np.integer)):
            return repr(float(value))
        return "'" + str(value).replace("'", "''") + "'"

    values = ", ".join(
        "(" + ", ".join(literal(item) for item in row) + ")"
        for row in pdf[["product", "market", "forecast_date", "pred_price"]].itertuples(index=False)
    )
    return spark.sql(f"SELECT * FROM VALUES {values} AS t(product, market, forecast_date, pred_price)")


def run(features_dir: Path | None = None, dim_dir: Path | None = None,
        out_dir: Path | None = None) -> dict:
    log = get_logger("forecast")
    started = time.perf_counter()
    mark = started

    def lap(label: str) -> None:
        nonlocal mark
        now = time.perf_counter()
        log.info("%s 耗时 %.1fs", label, now - mark)
        mark = now

    features_dir = features_dir or layer_dir("dws")
    dim_dir = dim_dir or layer_dir("dim")
    out_dir = out_dir or layer_dir("ads")
    features_path = features_dir / "dws_model_features"
    if not features_path.exists():
        raise FileNotFoundError(f"特征表不存在: {features_path}，请先执行 python -m warehouse.dws")

    model_cfg = get_config().get("model", {})
    max_iter = int(model_cfg.get("gbt_max_iter", 30))
    max_depth = int(model_cfg.get("gbt_max_depth", 5))
    train_ratio = float(model_cfg.get("train_ratio", 0.8))

    spark = build_spark()
    features = prepare_features(spark.read.parquet(str(features_path)))

    dates = features.select("date").distinct().orderBy("date")
    n_dates = dates.count()
    split_date = dates.limit(int(n_dates * train_ratio) + 1).collect()[-1]["date"]
    train = features.filter(F.col("date") < F.lit(split_date))
    test = features.filter(F.col("date") >= F.lit(split_date))
    # 只缓存训练/测试集：GBT 每轮迭代复用训练集，避免 30 轮重复读盘；
    # 整表缓存会挤压 shuffle 内存，反而引发块驱逐失败
    train.persist(StorageLevel.MEMORY_AND_DISK)
    test.persist(StorageLevel.MEMORY_AND_DISK)
    train_rows = train.count()
    test_rows = test.count()
    if test_rows == 0:
        raise RuntimeError("测试集为空，请检查特征表日期范围")
    log.info("训练/测试切分日期: %s（训练 %s 行，测试 %s 行）", split_date, train_rows, test_rows)
    lap("准备特征与切分")

    results: dict[str, dict] = {}
    models: dict[str, PipelineModel] = {}
    for model_type in ("lr", "gbt"):
        pipeline = build_pipeline(model_type, max_iter=max_iter, max_depth=max_depth)
        trained = pipeline.fit(train)
        models[model_type] = trained
        results[model_type] = evaluate(trained.transform(test))
        log.info("%s 评估: %s", model_type, results[model_type])
        lap(f"{model_type} 训练与评估")

    # 按测试集 MAPE 选优：设计文档允许 GBT 效果不佳时回退线性回归基线
    best_type = min(results, key=lambda name: results[name]["mape"])
    main_model = models[best_type]
    log.info("选用模型: %s（MAPE %.2f%%）", best_type, results[best_type]["mape"])

    residual = (
        main_model.transform(test)
        .withColumn("ratio", (F.col("prediction") - F.col(LABEL)) / F.col(LABEL))
    )
    q10, q90 = residual.approxQuantile("ratio", [0.1, 0.9], 0.01)

    dim_date = spark.read.parquet(str(dim_dir / "dim_date"))
    holiday_rate = {
        row["md"]: float(row["rate"])
        for row in dim_date.withColumn("md", F.date_format("date_key", "MM-dd"))
        .groupBy("md")
        .agg(F.avg("is_holiday").alias("rate"))
        .collect()
    }

    forecast_pdf = forecast_future(spark, main_model, features, holiday_rate)
    lap("递归预测 7 天")

    forecast = _forecast_values_frame(spark, forecast_pdf)
    dim_product = spark.read.parquet(str(dim_dir / "dim_product"))
    dim_market = spark.read.parquet(str(dim_dir / "dim_market"))

    mape = results[best_type]["mape"]
    result = (
        forecast.join(dim_product.select("product_id", "product"), on="product", how="left")
        .join(dim_market.select("market_id", "market"), on="market", how="left")
        .withColumn("lower_bound", F.round(F.col("pred_price") * (1 + float(q10)), 2))
        .withColumn("upper_bound", F.round(F.col("pred_price") * (1 + float(q90)), 2))
        .withColumn("model", F.lit(best_type))
        .withColumn("mape", F.lit(mape).cast("decimal(8,2)"))
        .select(
            "product_id", "market_id",
            F.col("forecast_date").cast("date").alias("forecast_date"),
            F.col("pred_price").cast("decimal(10,2)").alias("pred_price"),
            F.col("lower_bound").cast("decimal(10,2)").alias("lower_bound"),
            F.col("upper_bound").cast("decimal(10,2)").alias("upper_bound"),
            "model", "mape",
        )
    )

    target = out_dir / "forecast_result"
    result.write.mode("overwrite").parquet(str(target))
    rows = spark.read.parquet(str(target)).count()
    lap("写入 forecast_result")
    train.unpersist()
    test.unpersist()

    summary = {
        "split_date": str(split_date),
        "train_rows": train_rows,
        "test_rows": test_rows,
        "params": {"gbt_max_iter": max_iter, "gbt_max_depth": max_depth, "train_ratio": train_ratio},
        "selected_model": best_type,
        "metrics": results,
        "forecast_rows": rows,
        "interval": {"q10": round(float(q10), 4), "q90": round(float(q90), 4)},
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    report = PROJECT_ROOT / "logs" / "forecast_metrics.json"
    report.parent.mkdir(parents=True, exist_ok=True)
    report.write_text(json.dumps(summary, ensure_ascii=False, indent=2), encoding="utf-8")
    log.info("预测完成: %s 行", rows)
    return summary


def main() -> None:
    parser = argparse.ArgumentParser(description="价格预测建模")
    parser.add_argument("--features", default=None)
    parser.add_argument("--dim", default=None)
    parser.add_argument("--out", default=None)
    args = parser.parse_args()

    summary = run(
        Path(args.features).resolve() if args.features else None,
        Path(args.dim).resolve() if args.dim else None,
        Path(args.out).resolve() if args.out else None,
    )
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
