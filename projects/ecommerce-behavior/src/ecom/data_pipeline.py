# -*- coding: utf-8 -*-
"""数据读取与清洗。

原始数据为 UCI Machine Learning Repository 公开数据集 Online Retail，
字段包括发票号、商品编码、商品名称、数量、单价、开票时间、客户编号、国家。
清洗流程：去重 -> 剔除缺失客户编号 -> 剔除取消/退货单 -> 剔除异常数量与单价
-> 生成金额字段与时间特征。
"""
from __future__ import annotations

import json
import re
from pathlib import Path

import numpy as np
import pandas as pd

from . import config

COLUMNS = ["InvoiceNo", "StockCode", "Description", "Quantity",
           "InvoiceDate", "UnitPrice", "CustomerID", "Country"]


def locate_raw_file() -> Path:
    for p in config.RAW_FILE_CANDIDATES:
        if p.exists():
            return p
    raise FileNotFoundError(
        "未在 data/raw 下找到原始数据，请将 Online Retail.xlsx 放入 data/raw 目录。"
    )


def read_raw(path: Path | None = None) -> pd.DataFrame:
    path = path or locate_raw_file()
    if path.suffix.lower() in (".xlsx", ".xls"):
        df = pd.read_excel(path)
    else:
        df = pd.read_csv(path, encoding="utf-8")
    df.columns = [str(c).strip() for c in df.columns]
    return df[COLUMNS].copy()


def _clean_description(s: pd.Series) -> pd.Series:
    s = s.astype("string").str.strip()
    s = s.str.replace(r"\s+", " ", regex=True)
    return s.str.upper()


def clean(df: pd.DataFrame) -> tuple[pd.DataFrame, dict]:
    """执行清洗并返回清洗后数据与清洗统计量。"""
    stats: dict[str, int] = {}
    n0 = len(df)
    stats["原始记录数"] = n0

    df = df.drop_duplicates(subset=["InvoiceNo", "StockCode", "Quantity",
                                    "InvoiceDate", "UnitPrice", "CustomerID"],
                            keep="first")
    stats["重复记录"] = n0 - len(df)
    n1 = len(df)

    df = df.dropna(subset=["CustomerID"])
    stats["客户编号缺失"] = n1 - len(df)
    n2 = len(df)

    df["CustomerID"] = df["CustomerID"].astype(float).astype(np.int64).astype(str)
    df["InvoiceNo"] = df["InvoiceNo"].astype(str).str.strip().str.upper()
    df["StockCode"] = df["StockCode"].astype(str).str.strip().str.upper()
    df["Description"] = _clean_description(df["Description"])
    df["Country"] = df["Country"].astype("string").str.strip()

    is_cancel = df["InvoiceNo"].str.startswith("C")
    stats["取消/退货单"] = int(is_cancel.sum())
    df = df[~is_cancel]
    n3 = len(df)

    bad_qty = df["Quantity"] <= 0
    bad_price = df["UnitPrice"] <= 0
    stats["非正数量"] = int(bad_qty.sum())
    stats["非正单价"] = int((~bad_qty & bad_price).sum())
    df = df[~(bad_qty | bad_price)]
    n4 = len(df)

    # 非商品类流水（邮费、手续费、折扣等）以字母编码为主，予以剔除
    service_mask = df["StockCode"].str.match(r"^(POST|D|M|BANK CHARGES|PAD|CRUK|SP1002|AMAZONFEE)")
    stats["邮费/手续费等非商品流水"] = int(service_mask.sum())
    df = df[~service_mask]
    n5 = len(df)

    # 单价极端值：同一商品编码的高价单多为手工补录，用分位数做温和截断
    q999 = df["UnitPrice"].quantile(0.999)
    stats["单价极端值"] = int((df["UnitPrice"] > q999).sum())
    df = df[df["UnitPrice"] <= q999]

    df["Quantity"] = df["Quantity"].astype(np.int64)
    df["UnitPrice"] = df["UnitPrice"].astype(float).round(2)
    df["Amount"] = (df["Quantity"] * df["UnitPrice"]).round(2)
    df["InvoiceDate"] = pd.to_datetime(df["InvoiceDate"])
    if df["InvoiceDate"].dt.tz is not None:
        df["InvoiceDate"] = df["InvoiceDate"].dt.tz_localize(None)

    df["Year"] = df["InvoiceDate"].dt.year
    df["Month"] = df["InvoiceDate"].dt.month
    df["YearMonth"] = df["InvoiceDate"].dt.to_period("M").astype(str)
    df["Weekday"] = df["InvoiceDate"].dt.dayofweek
    df["WeekdayName"] = df["Weekday"].map(
        {0: "周一", 1: "周二", 2: "周三", 3: "周四", 4: "周五", 5: "周六", 6: "周日"})
    df["Hour"] = df["InvoiceDate"].dt.hour
    df["Date"] = df["InvoiceDate"].dt.normalize()

    df = df.reset_index(drop=True)
    stats["清洗后记录数"] = len(df)
    stats["剔除比例"] = round(1 - len(df) / n0, 4)
    del n2, n3, n4, n5
    return df, stats


def validate(df: pd.DataFrame) -> pd.DataFrame:
    """构造订单级汇总表，便于后续按用户、按时间聚合。"""
    orders = (df.groupby(["InvoiceNo", "CustomerID", "InvoiceDate", "Country"],
                         as_index=False)
                .agg(amount=("Amount", "sum"),
                     items=("Quantity", "sum"),
                     lines=("StockCode", "nunique")))
    orders["Date"] = orders["InvoiceDate"].dt.normalize()
    return orders


def describe_dataset(df: pd.DataFrame) -> dict:
    orders = validate(df)
    info = {
        "记录数": int(len(df)),
        "订单数": int(orders["InvoiceNo"].nunique()),
        "客户数": int(df["CustomerID"].nunique()),
        "商品数": int(df["StockCode"].nunique()),
        "国家/地区数": int(df["Country"].nunique()),
        "起始日期": str(df["InvoiceDate"].min().date()),
        "结束日期": str(df["InvoiceDate"].max().date()),
        "销售总额": round(float(df["Amount"].sum()), 2),
        "客单价均值": round(float(orders["amount"].mean()), 2),
        "客单价中位数": round(float(orders["amount"].median()), 2),
        "人均消费额": round(float(df.groupby("CustomerID")["Amount"].sum().mean()), 2),
        "复购客户占比": round(float((df.groupby("CustomerID")["InvoiceNo"].nunique() > 1).mean()), 4),
    }
    return info


def run(save: bool = True) -> tuple[pd.DataFrame, dict]:
    raw = read_raw()
    df, stats = clean(raw)
    info = describe_dataset(df)
    if save:
        df.to_csv(config.PROCESSED_DIR / "orders_clean.csv", index=False, encoding="utf-8-sig")
        df.sample(min(3000, len(df)), random_state=config.RANDOM_STATE).to_csv(
            config.PROCESSED_DIR / "orders_clean_sample.csv", index=False, encoding="utf-8-sig")
        (config.OUT_DIR / "data_profile.json").write_text(
            json.dumps({"清洗统计": stats, "数据概况": info}, ensure_ascii=False, indent=2),
            encoding="utf-8")
    return df, {"清洗统计": stats, "数据概况": info}


if __name__ == "__main__":
    d, meta = run()
    print(json.dumps(meta, ensure_ascii=False, indent=2))
    print(d.head())
