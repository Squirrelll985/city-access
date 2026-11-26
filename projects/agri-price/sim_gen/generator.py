# -*- coding: utf-8 -*-
"""农产品价格模拟数据生成器。

按「品种 × 市场 × 日」生成日度价格与交易数据，字段覆盖主体、商品、价格、
供需、成本、渠道、天气、环境与质量九组，共 33 列；并按比例注入 10 类脏数据，
供后续 ODS / DWD 清洗与数仓分层演示使用。

用法：
    python sim_gen/generator.py
    python sim_gen/generator.py --sample-rows 50000 --out data/raw/_sample/agri_price_sample.csv
    python sim_gen/generator.py --seed 7 --dirty-rate 0.05 --n-products 30 --n-markets 20
"""

from __future__ import annotations

import argparse
import json
import sys
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.config import get_config, get_settings  # noqa: E402

OUT_COLUMNS = [
    "date", "province", "city", "market", "market_type",
    "category", "product", "variety", "spec", "grade", "origin", "packaging",
    "unit", "price_low", "price_high", "price_avg", "price_retail", "price_ref",
    "volume", "arrival_volume", "stock", "turnover", "freight", "channel",
    "temp", "humidity", "rainfall", "wind_level", "weather_type",
    "holiday", "is_promotion", "quality_score", "reject_rate",
]


@dataclass(frozen=True)
class Product:
    name: str
    category: str
    variety: str
    spec: str
    origin: str
    packaging: str
    base_price: float
    amplitude: float
    base_volume: float
    leafy: bool


@dataclass(frozen=True)
class Market:
    province: str
    city: str
    name: str
    market_type: str
    price_factor: float
    distance_km: float


PRODUCTS: list[Product] = [
    Product("大白菜", "蔬菜", "秋宝", "一级", "山东", "散装", 2.40, 0.30, 320.0, True),
    Product("土豆", "蔬菜", "荷兰十五", "中等", "甘肃", "袋装", 3.20, 0.10, 260.0, False),
    Product("白萝卜", "蔬菜", "白玉春", "一级", "河北", "散装", 2.20, 0.25, 210.0, False),
    Product("胡萝卜", "蔬菜", "新黑田五寸", "一级", "山东", "袋装", 2.80, 0.15, 180.0, False),
    Product("西红柿", "蔬菜", "粉果", "一级", "山东", "箱装", 5.60, 0.22, 240.0, False),
    Product("黄瓜", "蔬菜", "津优35", "一级", "山东", "箱装", 5.20, 0.28, 220.0, True),
    Product("茄子", "蔬菜", "紫长茄", "一级", "河北", "箱装", 5.40, 0.22, 150.0, False),
    Product("青椒", "蔬菜", "螺丝椒", "一级", "海南", "箱装", 6.20, 0.26, 140.0, False),
    Product("大葱", "蔬菜", "章丘大葱", "一级", "山东", "散装", 6.00, 0.25, 160.0, True),
    Product("生姜", "蔬菜", "小黄姜", "一级", "云南", "袋装", 10.50, 0.20, 60.0, False),
    Product("大蒜", "蔬菜", "金乡白蒜", "一级", "山东", "袋装", 9.00, 0.22, 70.0, False),
    Product("菠菜", "蔬菜", "尖叶菠菜", "一级", "河北", "散装", 6.80, 0.35, 90.0, True),
    Product("生菜", "蔬菜", "奶油生菜", "一级", "云南", "散装", 6.20, 0.32, 85.0, True),
    Product("苹果", "水果", "红富士", "一级", "陕西", "箱装", 7.20, 0.12, 320.0, False),
    Product("香蕉", "水果", "巴西蕉", "一级", "广西", "箱装", 5.60, 0.08, 260.0, False),
    Product("梨", "水果", "砀山酥梨", "一级", "安徽", "箱装", 6.00, 0.12, 180.0, False),
    Product("柑橘", "水果", "砂糖橘", "一级", "广西", "箱装", 5.80, 0.18, 200.0, False),
    Product("西瓜", "水果", "麒麟瓜", "一级", "海南", "散装", 4.50, 0.35, 400.0, False),
    Product("葡萄", "水果", "阳光玫瑰", "一级", "云南", "箱装", 9.50, 0.30, 120.0, False),
    Product("桃", "水果", "水蜜桃", "一级", "山东", "箱装", 7.00, 0.28, 90.0, False),
    Product("草莓", "水果", "红颜", "一级", "辽宁", "箱装", 16.00, 0.35, 45.0, False),
    Product("大米", "粮油", "粳米", "散装", "黑龙江", "袋装", 5.20, 0.03, 600.0, False),
    Product("面粉", "粮油", "中筋粉", "散装", "河南", "袋装", 4.60, 0.03, 420.0, False),
    Product("大豆油", "粮油", "一级大豆油", "5L", "黑龙江", "箱装", 12.50, 0.05, 150.0, False),
    Product("花生油", "粮油", "压榨一级", "5L", "山东", "箱装", 21.00, 0.04, 60.0, False),
    Product("猪肉", "畜禽", "白条猪", "白条", "河南", "散装", 24.00, 0.18, 500.0, False),
    Product("鸡蛋", "畜禽", "褐壳蛋", "散装", "河北", "箱装", 9.80, 0.16, 260.0, False),
    Product("白条鸡", "畜禽", "三黄鸡", "白条", "山东", "散装", 18.50, 0.12, 150.0, False),
    Product("草鱼", "水产", "大草鱼", "活鱼", "湖北", "散装", 16.00, 0.10, 100.0, False),
    Product("鲤鱼", "水产", "黄河鲤", "活鱼", "河南", "散装", 14.00, 0.10, 80.0, False),
]

MARKETS: list[Market] = [
    Market("北京", "北京", "新发地批发市场", "销地", 1.12, 600.0),
    Market("北京", "北京", "大洋路批发市场", "销地", 1.08, 620.0),
    Market("上海", "上海", "江桥批发市场", "销地", 1.15, 900.0),
    Market("上海", "上海", "沪淮批发市场", "销地", 1.10, 910.0),
    Market("广东", "广州", "江南果菜批发市场", "销地", 1.12, 1500.0),
    Market("广东", "深圳", "布吉农产品批发市场", "销地", 1.14, 1550.0),
    Market("山东", "济南", "匡山农产品批发市场", "产地", 0.94, 120.0),
    Market("山东", "青岛", "城阳蔬菜批发市场", "产地", 0.96, 160.0),
    Market("山东", "寿光", "寿光农产品物流园", "产地", 0.90, 90.0),
    Market("河南", "郑州", "万邦农产品批发市场", "中转", 0.95, 300.0),
    Market("河南", "洛阳", "宏进农副产品批发市场", "中转", 0.93, 360.0),
    Market("河北", "石家庄", "桥西蔬菜批发市场", "销地", 0.97, 280.0),
    Market("江苏", "南京", "众彩农副产品批发市场", "销地", 1.05, 700.0),
    Market("浙江", "杭州", "良渚蔬菜批发市场", "销地", 1.06, 820.0),
    Market("湖北", "武汉", "白沙洲农副产品大市场", "中转", 1.00, 700.0),
    Market("湖南", "长沙", "红星农副产品大市场", "中转", 1.01, 900.0),
    Market("四川", "成都", "濛阳农副产品批发市场", "销地", 0.98, 1400.0),
    Market("陕西", "西安", "欣桥农产品物流中心", "中转", 0.99, 1000.0),
    Market("辽宁", "沈阳", "盛发蔬菜批发市场", "销地", 1.02, 1100.0),
    Market("云南", "昆明", "王旗营蔬菜批发市场", "产地", 0.92, 500.0),
]

# 产品别名，用于制造「繁简/英文混排」脏数据
PRODUCT_ALIASES: dict[str, tuple[str, ...]] = {
    "西红柿": ("番茄", "Tomato"),
    "土豆": ("马铃薯", "Potato"),
    "大白菜": ("白菜", "Chinese Cabbage"),
    "苹果": ("富士苹果", "Apple"),
    "猪肉": ("鲜猪肉", "Pork"),
    "鸡蛋": ("鲜鸡蛋", "Egg"),
    "黄瓜": ("青瓜", "Cucumber"),
    "大蒜": ("蒜头", "Garlic"),
}

HOLIDAY_RANGES: list[tuple[str, str, str]] = [
    ("元旦", "2021-01-01", "2021-01-03"),
    ("春节", "2021-02-11", "2021-02-17"),
    ("清明", "2021-04-03", "2021-04-05"),
    ("劳动节", "2021-05-01", "2021-05-05"),
    ("端午", "2021-06-12", "2021-06-14"),
    ("中秋", "2021-09-19", "2021-09-21"),
    ("国庆", "2021-10-01", "2021-10-07"),
    ("元旦", "2022-01-01", "2022-01-03"),
    ("春节", "2022-01-31", "2022-02-06"),
    ("清明", "2022-04-03", "2022-04-05"),
    ("劳动节", "2022-04-30", "2022-05-04"),
    ("端午", "2022-06-03", "2022-06-05"),
    ("中秋", "2022-09-10", "2022-09-12"),
    ("国庆", "2022-10-01", "2022-10-07"),
    ("元旦", "2023-01-01", "2023-01-03"),
    ("春节", "2023-01-21", "2023-01-27"),
    ("清明", "2023-04-05", "2023-04-05"),
    ("劳动节", "2023-04-29", "2023-05-03"),
    ("端午", "2023-06-22", "2023-06-24"),
    ("国庆", "2023-09-29", "2023-10-06"),
    ("元旦", "2024-01-01", "2024-01-01"),
    ("春节", "2024-02-10", "2024-02-16"),
    ("清明", "2024-04-04", "2024-04-06"),
    ("劳动节", "2024-05-01", "2024-05-05"),
    ("端午", "2024-06-08", "2024-06-10"),
    ("中秋", "2024-09-15", "2024-09-17"),
    ("国庆", "2024-10-01", "2024-10-07"),
    ("元旦", "2025-01-01", "2025-01-01"),
    ("春节", "2025-01-28", "2025-02-03"),
    ("清明", "2025-04-04", "2025-04-06"),
    ("劳动节", "2025-05-01", "2025-05-05"),
    ("端午", "2025-05-31", "2025-06-02"),
    ("国庆", "2025-10-01", "2025-10-08"),
]

HOLIDAY_MULT: dict[str, dict[str, float]] = {
    "元旦": {"蔬菜": 1.10, "水果": 1.10, "粮油": 1.02, "畜禽": 1.08, "水产": 1.08},
    "春节": {"蔬菜": 1.35, "水果": 1.30, "粮油": 1.05, "畜禽": 1.25, "水产": 1.20},
    "清明": {"蔬菜": 1.06, "水果": 1.06, "粮油": 1.00, "畜禽": 1.05, "水产": 1.06},
    "劳动节": {"蔬菜": 1.10, "水果": 1.10, "粮油": 1.02, "畜禽": 1.08, "水产": 1.10},
    "端午": {"蔬菜": 1.08, "水果": 1.06, "粮油": 1.00, "畜禽": 1.05, "水产": 1.05},
    "中秋": {"蔬菜": 1.10, "水果": 1.12, "粮油": 1.02, "畜禽": 1.10, "水产": 1.08},
    "国庆": {"蔬菜": 1.15, "水果": 1.15, "粮油": 1.03, "畜禽": 1.12, "水产": 1.15},
}

CATEGORY_PHASE = {"蔬菜": 0.0, "水果": 2.1, "粮油": 0.8, "畜禽": 1.5, "水产": 3.0}

MONTH_TEMP = {1: 2.0, 2: 5.0, 3: 11.0, 4: 17.0, 5: 23.0, 6: 27.0,
              7: 30.0, 8: 29.0, 9: 24.0, 10: 18.0, 11: 10.0, 12: 4.0}
MONTH_RAIN_PROB = {1: 0.08, 2: 0.10, 3: 0.16, 4: 0.22, 5: 0.28, 6: 0.36,
                   7: 0.45, 8: 0.44, 9: 0.30, 10: 0.18, 11: 0.12, 12: 0.08}

GRADE_MULT = np.array([1.00, 0.88, 0.80])
CHANNEL_MULT = np.array([1.00, 1.06, 1.04])


def build_calendar(dates: pd.DatetimeIndex) -> tuple[np.ndarray, dict[str, np.ndarray]]:
    """构建节假日名称数组与各类别的节假日价格系数。"""
    names = np.empty(len(dates), dtype=object)
    names[:] = ""
    factors = {cat: np.ones(len(dates), dtype=np.float64) for cat in CATEGORY_PHASE}
    pos = {d: i for i, d in enumerate(dates)}

    for name, start, end in HOLIDAY_RANGES:
        days = pd.date_range(start, end)
        for day in days:
            if day not in pos:
                continue
            i = pos[day]
            names[i] = name
            for cat, mult in HOLIDAY_MULT[name].items():
                factors[cat][i] *= mult
        pre_start = days[0] - pd.Timedelta(days=2)
        for k in range(2):
            d = pre_start + pd.Timedelta(days=k)
            if d in pos:
                for cat, mult in HOLIDAY_MULT[name].items():
                    factors[cat][pos[d]] *= 1 + (mult - 1) * 0.5

    return names, factors


def build_weather(dates: pd.DatetimeIndex, n_markets: int, rng: np.random.Generator) -> list[dict[str, np.ndarray]]:
    """为每个市场生成天气序列（气温、湿度、降水、风力、天气类型）。"""
    months = dates.month.to_numpy()
    base_temp = np.array([MONTH_TEMP[m] for m in months], dtype=np.float64)
    rain_prob = np.array([MONTH_RAIN_PROB[m] for m in months], dtype=np.float64)
    wind_choices = np.array([1, 2, 3, 4, 5, 6])
    wind_p = np.array([0.05, 0.20, 0.30, 0.25, 0.15, 0.05])

    weather: list[dict[str, np.ndarray]] = []
    for m_idx in range(n_markets):
        factor = MARKETS[m_idx].price_factor
        temp = base_temp + (factor - 1.0) * 10.0 + rng.normal(0, 2.5, len(dates))
        rainy = rng.random(len(dates)) < rain_prob
        rainfall = np.where(rainy, rng.gamma(shape=2.0, scale=6.0, size=len(dates)), 0.0)
        rain_roll = pd.Series(rainfall).rolling(3, min_periods=1).mean().to_numpy()
        humidity = np.clip(
            52 + rain_prob * 30 + rainfall * 0.8 + rng.normal(0, 6, len(dates)), 30, 100
        )
        wind_level = rng.choice(wind_choices, size=len(dates), p=wind_p)

        weather_type = np.where(rainfall <= 0.1, "晴", "雨")
        weather_type = np.where((rainfall > 0.1) & (temp <= 0), "雪", weather_type)
        weather_type = np.where((rainfall <= 0.1) & (humidity >= 80), "阴", weather_type)

        weather.append({
            "temp": np.round(temp, 1),
            "humidity": np.round(humidity, 1),
            "rainfall": np.round(rainfall, 1),
            "wind_level": wind_level,
            "weather_type": weather_type,
            "rain_roll": rain_roll,
        })
    return weather


def generate_series(
    product: Product,
    market: Market,
    weather: dict[str, np.ndarray],
    holiday_factors: dict[str, np.ndarray],
    dates: pd.DatetimeIndex,
    rng: np.random.Generator,
) -> dict[str, np.ndarray]:
    """生成单个（品种, 市场）的日序列：价格、成交量、到货、库存、成交额、参考价。"""
    n = len(dates)
    t = np.arange(n, dtype=np.float64)
    phase = CATEGORY_PHASE[product.category]

    if product.leafy:
        season = product.amplitude * (
            0.7 * np.sin(2 * np.pi * t / 365.0 + phase)
            + 0.3 * np.sin(4 * np.pi * t / 365.0 + phase + np.pi / 2)
        )
    else:
        season = product.amplitude * np.sin(2 * np.pi * t / 365.0 + phase)

    eps = rng.normal(0, 0.018, n)
    noise = np.empty(n, dtype=np.float64)
    noise[0] = eps[0]
    for i in range(1, n):
        noise[i] = 0.92 * noise[i - 1] + eps[i]
    noise = np.clip(noise, -0.25, 0.25)

    inflation = np.power(1.02, t / 365.0)
    rain_effect = 1 + (0.0006 if product.leafy else 0.0002) * weather["rain_roll"]

    price = (
        product.base_price * market.price_factor * np.exp(season) * inflation
        * holiday_factors[product.category] * (1 + noise) * rain_effect
    )
    price = np.maximum(price, 0.5)

    spread = rng.uniform(0.03, 0.08, n)
    price_low = np.round(price * (1 - spread), 2)
    price_high = np.round(price * (1 + spread), 2)
    price_avg = np.round(price, 2)

    lag = 365
    price_ref = np.empty(n, dtype=np.float64)
    price_ref[:lag] = price_avg[:lag] / 1.02
    price_ref[lag:] = price_avg[:-lag] / 1.02
    price_ref = np.round(price_ref, 2)

    weekday = dates.day_of_week.to_numpy()
    weekday_factor = np.where(weekday >= 5, 1.12, 1.0)
    holiday_factor = np.where(holiday_factors[product.category] > 1.02, 1.25, 1.0)
    volume = (
        product.base_volume * np.power(market.price_factor, 1.5)
        * np.power(product.base_price / price, 0.35)
        * weekday_factor * holiday_factor
        * rng.lognormal(mean=0.0, sigma=0.15, size=n)
    )
    volume = np.round(volume, 1)

    arrival = np.round(volume * rng.uniform(0.9, 1.4, n), 1)
    stock = np.round(
        pd.Series(arrival).rolling(7, min_periods=1).mean().to_numpy()
        * rng.uniform(0.6, 1.4, n),
        1,
    )
    turnover = np.round(volume * price_avg * 0.1, 2)  # 吨 × 元/公斤 × 1000 / 10000 = 万元

    return {
        "price_low": price_low,
        "price_high": price_high,
        "price_avg": price_avg,
        "price_ref": price_ref,
        "volume": volume,
        "arrival_volume": arrival,
        "stock": stock,
        "turnover": turnover,
    }


def inject_dirty(
    df: pd.DataFrame, rng: np.random.Generator, rate: float
) -> tuple[pd.DataFrame, dict[str, int]]:
    """注入 10 类脏数据，返回处理后的数据与各类计数。"""
    n = len(df)
    dirty_n = int(n * rate)
    idx = rng.choice(n, size=dirty_n, replace=False)

    props = [0.18, 0.12, 0.12, 0.10, 0.10, 0.10, 0.08, 0.08, 0.07, 0.05]
    edges = (np.concatenate([[0.0], np.cumsum(props)]) * dirty_n).astype(int)
    seg = {name: idx[edges[i]:edges[i + 1]] for i, name in enumerate([
        "missing_price", "unit_jin", "negative_price", "outlier_price", "bad_date",
        "market_space", "duplicated", "alias_mix", "price_symbol", "weather_missing",
    ])}

    df.loc[seg["missing_price"], "price_avg"] = np.nan

    for col in ("price_low", "price_high", "price_avg", "price_ref", "price_retail"):
        df.loc[seg["unit_jin"], col] = (df.loc[seg["unit_jin"], col] / 2).round(2)
    df.loc[seg["unit_jin"], "unit"] = "元/斤"

    df.loc[seg["negative_price"], "price_avg"] = -df.loc[seg["negative_price"], "price_avg"]

    mult = rng.uniform(8.0, 12.0, len(seg["outlier_price"]))
    df.loc[seg["outlier_price"], "price_avg"] = np.round(
        df.loc[seg["outlier_price"], "price_avg"].to_numpy() * mult, 2
    )

    formats = ["%Y/%m/%d", "%Y.%m.%d", "%Y年%m月%d日"]
    bad_dates = pd.to_datetime(df.loc[seg["bad_date"], "date"])
    fmt_no = rng.integers(0, len(formats), len(seg["bad_date"]))
    df.loc[seg["bad_date"], "date"] = [
        d.strftime(formats[f]) for d, f in zip(bad_dates, fmt_no)
    ]

    df.loc[seg["market_space"], "market"] = df.loc[seg["market_space"], "market"].map(
        lambda s: f" {s[:2]} {s[2:]}" if len(s) > 2 else f" {s}"
    )

    df["price_retail"] = df["price_retail"].astype(object)
    retail = df.loc[seg["price_symbol"], "price_retail"].astype(float).to_numpy()
    symbol_mask = rng.random(len(retail)) < 0.5
    df.loc[seg["price_symbol"], "price_retail"] = [
        f"¥{v:.2f}" if m else f"{v:.2f}元" for v, m in zip(retail, symbol_mask)
    ]

    df["humidity"] = df["humidity"].astype(object)
    weather_idx = seg["weather_missing"]
    if len(weather_idx):
        current = df.loc[weather_idx, "humidity"].astype(float).to_numpy()
        values = np.empty(len(weather_idx), dtype=object)
        mask = rng.random(len(weather_idx)) < 0.5
        values[mask] = np.nan
        values[~mask] = [f"{v}%" for v in current[~mask]]
        df.loc[weather_idx, "humidity"] = values

    alias_idx = seg["alias_mix"]
    eligible = np.flatnonzero(df["product"].isin(PRODUCT_ALIASES.keys()).to_numpy())
    if len(alias_idx) and len(eligible):
        alias_idx = rng.choice(eligible, size=len(alias_idx), replace=False)
        seg["alias_mix"] = alias_idx
    for i in alias_idx:
        aliases = PRODUCT_ALIASES[df.at[i, "product"]]
        df.at[i, "product"] = aliases[rng.integers(0, len(aliases))]

    dup = df.loc[seg["duplicated"]].copy()
    df = pd.concat([df, dup], ignore_index=True)

    report = {
        "dirty_rows": int(dirty_n),
        "dirty_rate": rate,
        **{name: int(len(rows)) for name, rows in seg.items()},
    }
    return df, report


def build_frame(
    dates: pd.DatetimeIndex,
    n_products: int,
    n_markets: int,
    rng: np.random.Generator,
) -> pd.DataFrame:
    """生成全部干净数据行。"""
    holiday_names, holiday_factors = build_calendar(dates)
    weather = build_weather(dates, n_markets, rng)
    n_days = len(dates)

    chunks: dict[str, list[np.ndarray]] = {col: [] for col in OUT_COLUMNS}

    for product in PRODUCTS[:n_products]:
        for m_idx, market in enumerate(MARKETS[:n_markets]):
            series = generate_series(product, market, weather[m_idx], holiday_factors, dates, rng)
            chunks["date"].append(np.array(dates.strftime("%Y-%m-%d")))
            chunks["province"].append(np.full(n_days, market.province, dtype=object))
            chunks["city"].append(np.full(n_days, market.city, dtype=object))
            chunks["market"].append(np.full(n_days, market.name, dtype=object))
            chunks["market_type"].append(np.full(n_days, market.market_type, dtype=object))
            chunks["category"].append(np.full(n_days, product.category, dtype=object))
            chunks["product"].append(np.full(n_days, product.name, dtype=object))
            chunks["variety"].append(np.full(n_days, product.variety, dtype=object))
            chunks["spec"].append(np.full(n_days, product.spec, dtype=object))
            chunks["origin"].append(np.full(n_days, product.origin, dtype=object))
            chunks["packaging"].append(np.full(n_days, product.packaging, dtype=object))
            chunks["unit"].append(np.full(n_days, "元/公斤", dtype=object))
            chunks["holiday"].append(holiday_names.copy())
            chunks["weather_type"].append(weather[m_idx]["weather_type"])
            for col in ("price_low", "price_high", "price_avg", "price_ref", "volume",
                        "arrival_volume", "stock", "turnover"):
                chunks[col].append(series[col])
            for col in ("temp", "humidity", "rainfall", "wind_level"):
                chunks[col].append(weather[m_idx][col])

    data = {col: np.concatenate(chunks[col]) for col in OUT_COLUMNS if chunks[col]}
    df = pd.DataFrame(data)
    n = len(df)

    # 行级维度：等级、渠道、促销
    weekday = pd.to_datetime(df["date"]).dt.day_of_week.to_numpy()
    holiday_mask = df["holiday"].to_numpy() != ""
    grade_idx = rng.choice(3, size=n, p=[0.65, 0.25, 0.10])
    channel_idx = rng.choice(3, size=n, p=[0.70, 0.20, 0.10])
    promo_p = np.where(holiday_mask, 0.45, np.where(weekday >= 5, 0.15, 0.05))
    is_promotion = (rng.random(n) < promo_p).astype(int)

    price_mult = GRADE_MULT[grade_idx] * CHANNEL_MULT[channel_idx]
    price_mult = np.where(is_promotion == 1, price_mult * 0.97, price_mult)
    for col in ("price_low", "price_high", "price_avg", "price_ref"):
        df[col] = np.round(df[col].to_numpy() * price_mult, 2)

    df["grade"] = np.array(["一级", "二级", "统货"], dtype=object)[grade_idx]
    df["channel"] = np.array(["批发", "商超", "电商"], dtype=object)[channel_idx]
    df["is_promotion"] = is_promotion

    df["price_retail"] = np.round(
        df["price_avg"].to_numpy() * rng.uniform(1.20, 1.45, n)
        * np.array([1.0, 1.12, 1.08])[channel_idx], 2
    )
    distance_map = {m.name: m.distance_km for m in MARKETS[:n_markets]}
    distance = df["market"].map(distance_map).to_numpy(dtype=np.float64)
    df["freight"] = np.round(distance * 0.22 * rng.uniform(0.85, 1.15, n), 2)

    quality_base = np.array([92.0, 84.0, 76.0])[grade_idx]
    quality = np.clip(quality_base + rng.normal(0, 3.0, n), 60, 100)
    df["quality_score"] = np.round(quality, 1)
    df["reject_rate"] = np.round(np.clip((100 - quality) * 0.35 + rng.normal(0, 0.6, n), 0.2, 12.0), 2)

    return df[OUT_COLUMNS]


def main() -> None:
    cfg = get_config().get("gen", {})

    parser = argparse.ArgumentParser(description="农产品价格模拟数据生成器")
    parser.add_argument("--seed", type=int, default=int(cfg.get("seed", 42)))
    parser.add_argument("--start-date", default=str(cfg.get("start_date", "2021-01-01")))
    parser.add_argument("--end-date", default=str(cfg.get("end_date", "2025-12-31")))
    parser.add_argument("--n-products", type=int, default=int(cfg.get("n_products", 30)))
    parser.add_argument("--n-markets", type=int, default=int(cfg.get("n_markets", 20)))
    parser.add_argument("--dirty-rate", type=float, default=float(cfg.get("dirty_rate", 0.05)))
    parser.add_argument("--sample-rows", type=int, default=int(cfg.get("sample_rows", 0)))
    parser.add_argument("--out", default=None, help="输出 CSV 路径")
    parser.add_argument("--no-dirty", action="store_true", help="不注入脏数据")
    args = parser.parse_args()

    if not 1 <= args.n_products <= len(PRODUCTS):
        parser.error(f"--n-products 必须在 1~{len(PRODUCTS)} 之间")
    if not 1 <= args.n_markets <= len(MARKETS):
        parser.error(f"--n-markets 必须在 1~{len(MARKETS)} 之间")

    started = time.perf_counter()
    rng = np.random.default_rng(args.seed)
    dates = pd.date_range(args.start_date, args.end_date, freq="D")

    out_path = Path(args.out) if args.out else get_settings().data_root / "raw" / "agri_price.csv"
    if not out_path.is_absolute():
        out_path = (Path.cwd() / out_path).resolve()
    out_path.parent.mkdir(parents=True, exist_ok=True)

    df = build_frame(dates, args.n_products, args.n_markets, rng)
    df = df.sort_values(["date", "market", "product"], kind="stable").reset_index(drop=True)

    rows_clean = len(df)
    if args.sample_rows and args.sample_rows < rows_clean:
        df = df.sample(n=args.sample_rows, random_state=args.seed).reset_index(drop=True)
        df = df.sort_values(["date", "market", "product"], kind="stable").reset_index(drop=True)
    rows_sampled = len(df)

    if args.no_dirty:
        dirty_report = {"dirty_rows": 0, "dirty_rate": 0.0}
    else:
        df, dirty_report = inject_dirty(df, rng, args.dirty_rate)

    df.to_csv(out_path, index=False, encoding="utf-8-sig")

    meta = {
        "seed": args.seed,
        "date_range": [str(dates[0].date()), str(dates[-1].date())],
        "n_products": args.n_products,
        "n_markets": args.n_markets,
        "n_columns": len(OUT_COLUMNS),
        "columns": OUT_COLUMNS,
        "rows_clean": rows_clean,
        "rows_sampled": rows_sampled,
        "rows_final": int(len(df)),
        "dirty": dirty_report,
        "file": str(out_path),
        "size_mb": round(out_path.stat().st_size / 1024 / 1024, 2),
        "elapsed_sec": round(time.perf_counter() - started, 1),
    }
    meta_path = out_path.parent / "gen_meta.json"
    meta_path.write_text(json.dumps(meta, ensure_ascii=False, indent=2), encoding="utf-8")

    print(json.dumps(meta, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
