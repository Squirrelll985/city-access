# -*- coding: utf-8 -*-
"""DWD 清洗规则集：每条规则只做转换，并把处理痕迹写成 _flag_* 标记列。

标记列（由 dwd.py 统一聚合成清洗报告，规则内部不调用 count()）：
    _flag_name    名称被规范化或别名映射
    _flag_unit    单位由元/斤换算为元/公斤
    _flag_fill    均价被插补
    _flag_neg     负价
    _flag_extreme 超倍数离群
    _flag_iqr     分组 IQR 越界
"""

from __future__ import annotations

from pyspark.sql import DataFrame, Window
from pyspark.sql import functions as F

NUMERIC_COLUMNS = (
    "price_low", "price_high", "price_avg", "price_retail", "price_ref",
    "volume", "arrival_volume", "stock", "turnover", "freight",
    "temp", "rainfall", "quality_score", "reject_rate",
)

# 品种别名 → 标准名（覆盖繁简混写与英文混写）
PRODUCT_ALIAS_MAP: dict[str, str] = {
    "番茄": "西红柿",
    "Tomato": "西红柿",
    "马铃薯": "土豆",
    "Potato": "土豆",
    "白菜": "大白菜",
    "Chinese Cabbage": "大白菜",
    "富士苹果": "苹果",
    "Apple": "苹果",
    "鲜猪肉": "猪肉",
    "Pork": "猪肉",
    "鲜鸡蛋": "鸡蛋",
    "Egg": "鸡蛋",
    "青瓜": "黄瓜",
    "Cucumber": "黄瓜",
    "蒜头": "大蒜",
    "Garlic": "大蒜",
}

_CURRENCY_PATTERN = r"[¥￥元,，\s]"


def cast_numeric(df: DataFrame) -> DataFrame:
    """把贴源的字符串字段转成数值；带货币符号或百分号的字符串先清洗再转换。"""
    out = df
    for column in NUMERIC_COLUMNS:
        cleaned = F.regexp_replace(F.col(column).cast("string"), _CURRENCY_PATTERN, "")
        out = out.withColumn(column, cleaned.cast("double"))
    out = out.withColumn(
        "humidity",
        F.regexp_replace(F.col("humidity").cast("string"), "%", "").cast("double"),
    )
    out = out.withColumn("wind_level", F.col("wind_level").cast("int"))
    out = out.withColumn("is_promotion", F.col("is_promotion").cast("int"))
    return out


def normalize_dates(df: DataFrame) -> DataFrame:
    """剔除无法解析日期的记录（剔除条数由 dwd.py 的出口聚合体现）。"""
    return df.filter(F.col("business_date").isNotNull())


def _norm_name(column: str):
    return F.regexp_replace(F.trim(F.col(column)), r"\s+", "")


def normalize_names(df: DataFrame) -> DataFrame:
    """去首尾与内部空格，并把品种别名映射为标准名。"""
    pairs: list = []
    for alias, standard in PRODUCT_ALIAS_MAP.items():
        # 名称已先去掉空格，别名键也要去掉空格才能命中（如 Chinese Cabbage）
        pairs.extend([F.lit(alias.replace(" ", "")), F.lit(standard)])
    alias_map = F.create_map(*pairs)

    tmp = (
        df.withColumn("_market_norm", _norm_name("market"))
        .withColumn("_category_norm", _norm_name("category"))
        .withColumn("_product_norm", _norm_name("product"))
    )
    tmp = tmp.withColumn(
        "_product_norm",
        F.coalesce(alias_map[F.col("_product_norm")], F.col("_product_norm")),
    )
    tmp = tmp.withColumn(
        "_flag_name",
        (
            (F.col("_market_norm") != F.col("market"))
            | (F.col("_product_norm") != F.col("product"))
            | (F.col("_category_norm") != F.col("category"))
        ).cast("int"),
    )
    return (
        tmp.withColumn("market", F.col("_market_norm"))
        .withColumn("category", F.col("_category_norm"))
        .withColumn("product", F.col("_product_norm"))
        .drop("_market_norm", "_category_norm", "_product_norm")
    )


def unify_unit(df: DataFrame) -> DataFrame:
    """把「元/斤」的价格换算为「元/公斤」（×2），并把单位统一。"""
    is_jin = F.col("unit").isin("元/斤", "元／斤")
    out = df
    for column in ("price_low", "price_high", "price_avg", "price_retail", "price_ref"):
        out = out.withColumn(
            column,
            F.when(is_jin, F.round(F.col(column) * 2, 2)).otherwise(F.col(column)),
        )
    return out.withColumn("_flag_unit", is_jin.cast("int")).withColumn(
        "unit", F.lit("元/公斤")
    )


def dedup(df: DataFrame) -> DataFrame:
    """按（日期、市场、品种）去重，保留采集时间最早的一条。"""
    window = Window.partitionBy("business_date", "market", "product").orderBy("ingest_time")
    return df.withColumn("_rn", F.row_number().over(window)).filter(
        F.col("_rn") == 1
    ).drop("_rn")


def _median_over(window: Window):
    values = F.sort_array(F.collect_list("price_avg").over(window))
    return F.element_at(values, F.floor((F.size(values) + 1) / 2).cast("int"))


def fill_missing(df: DataFrame, window_days: int = 7) -> DataFrame:
    """缺失插补：同市场同品种前后 N 天中位数；仍缺则用该品种当日跨市场中位数。"""
    near = (
        Window.partitionBy("market", "product")
        .orderBy(F.col("business_date").cast("long"))
        .rangeBetween(-window_days * 86400, window_days * 86400)
    )
    same_day = Window.partitionBy("product", "business_date")

    out = df.withColumn("_flag_fill", F.col("price_avg").isNull().cast("int"))
    out = out.withColumn("_median_near", _median_over(near))
    out = out.withColumn(
        "price_avg", F.coalesce(F.col("price_avg"), F.col("_median_near"))
    ).drop("_median_near")
    out = out.withColumn("_median_day", _median_over(same_day))
    return out.withColumn(
        "price_avg", F.coalesce(F.col("price_avg"), F.col("_median_day"))
    ).drop("_median_day")


def derive_fields(df: DataFrame) -> DataFrame:
    """派生时间字段与节假日标记。"""
    date = F.col("business_date")
    return (
        df.withColumn("year", F.year(date))
        .withColumn("month", F.month(date))
        .withColumn("week", F.weekofyear(date))
        .withColumn("weekday", F.dayofweek(date))
        .withColumn("is_weekend", F.dayofweek(date).isin(1, 7).cast("int"))
        .withColumn(
            "is_holiday",
            (F.col("holiday").isNotNull() & (F.trim(F.col("holiday")) != "")).cast("int"),
        )
    )


def mark_outliers(
    df: DataFrame, iqr_factor: float = 1.5, multiplier: float = 10.0
) -> DataFrame:
    """异常打标：负价、超倍数离群、分组 IQR 越界，全部只打标不删除。"""
    stats = (
        df.filter(F.col("price_avg") > 0)
        .groupBy("market", "product")
        .agg(
            F.percentile_approx("price_avg", 0.25).alias("_q1"),
            F.percentile_approx("price_avg", 0.75).alias("_q3"),
            F.percentile_approx("price_avg", 0.5).alias("_med"),
        )
    )
    joined = df.join(stats, on=["market", "product"], how="left")
    iqr = F.col("_q3") - F.col("_q1")

    negative = F.col("price_avg") < 0
    extreme = F.col("price_avg") > F.col("_med") * multiplier
    iqr_out = (F.col("price_avg") < F.col("_q1") - iqr_factor * iqr) | (
        F.col("price_avg") > F.col("_q3") + iqr_factor * iqr
    )

    return (
        joined.withColumn("_flag_neg", negative.cast("int"))
        .withColumn("_flag_extreme", extreme.cast("int"))
        .withColumn("_flag_iqr", iqr_out.cast("int"))
        .withColumn("is_outlier", (negative | extreme | iqr_out).cast("int"))
        .drop("_q1", "_q3", "_med")
    )
