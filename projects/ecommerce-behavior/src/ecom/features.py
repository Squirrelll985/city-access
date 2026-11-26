# -*- coding: utf-8 -*-
"""用户级特征构建与 RFM 价值分层。

所有特征都基于交易明细聚合得到，按观测窗口切分，避免使用标签期信息，
保证购买预测、流失预测在时间上不存在信息泄漏。
"""
from __future__ import annotations

import numpy as np
import pandas as pd

from . import config


def _window(df: pd.DataFrame, start: str, end: str) -> pd.DataFrame:
    m = (df["InvoiceDate"] >= pd.Timestamp(start)) & (df["InvoiceDate"] <= pd.Timestamp(end))
    return df.loc[m]


def user_features(df: pd.DataFrame, ref_date: str | pd.Timestamp) -> pd.DataFrame:
    """按用户聚合行为特征，ref_date 为观测窗口截止日，用于计算 R。"""
    ref = pd.Timestamp(ref_date)
    g = df.groupby("CustomerID")
    f = pd.DataFrame({
        "recency": (ref - g["InvoiceDate"].max()).dt.days,
        "first_gap": (ref - g["InvoiceDate"].min()).dt.days,
        "frequency": g["InvoiceNo"].nunique(),
        "monetary": g["Amount"].sum(),
        "n_products": g["StockCode"].nunique(),
        "n_lines": g["StockCode"].size(),
        "total_items": g["Quantity"].sum(),
        "n_days": g["Date"].nunique(),
        "n_months": g["YearMonth"].nunique(),
    })
    f["avg_order_value"] = (f["monetary"] / f["frequency"]).round(2)
    f["items_per_order"] = f["total_items"] / f["frequency"]
    f["repurchase_rate"] = (f["frequency"] - 1) / f["frequency"]
    f["avg_basket_lines"] = f["n_lines"] / f["frequency"]
    f["active_ratio"] = f["n_days"] / f["first_gap"].clip(lower=1)
    f["avg_interval"] = f["first_gap"] / f["frequency"].clip(lower=1)
    f["recency_ratio"] = f["recency"] / f["avg_interval"].clip(lower=1)
    f["monthly_orders"] = f["frequency"] / f["n_months"].clip(lower=1)
    f["avg_item_price"] = f["monetary"] / f["total_items"].clip(lower=1)
    f["country"] = g["Country"].agg(lambda s: s.mode().iat[0])
    f["is_uk"] = (f["country"] == "United Kingdom").astype(int)
    f["last_month"] = g["YearMonth"].max()

    # 近期活跃度：最近 30/60/90 天的下单次数与金额，用于刻画购买节奏的变化
    for w in (30, 60, 90):
        sub = df[df["InvoiceDate"] > ref - pd.Timedelta(days=w)]
        gg = sub.groupby("CustomerID")
        f[f"orders_{w}d"] = gg["InvoiceNo"].nunique()
        f[f"amount_{w}d"] = gg["Amount"].sum()
    for c in ["orders_30d", "orders_60d", "orders_90d", "amount_30d", "amount_60d", "amount_90d"]:
        f[c] = f[c].fillna(0.0)
    f["orders_trend"] = f["orders_30d"] / (f["orders_90d"] / 3 + 0.5)
    f["amount_share_90d"] = f["amount_90d"] / f["monetary"].clip(lower=1)
    f["silent_ratio"] = f["recency"] / f["first_gap"].clip(lower=1)
    return f.reset_index()


def rfm_table(df: pd.DataFrame, ref_date: str | pd.Timestamp) -> pd.DataFrame:
    """RFM 五分位打分与客户类型划分。"""
    ref = pd.Timestamp(ref_date)
    g = df.groupby("CustomerID")
    rfm = pd.DataFrame({
        "recency": (ref - g["InvoiceDate"].max()).dt.days,
        "frequency": g["InvoiceNo"].nunique(),
        "monetary": g["Amount"].sum().round(2),
    }).reset_index()

    rfm["R_score"] = pd.qcut(rfm["recency"].rank(method="first"), 5, labels=[5, 4, 3, 2, 1]).astype(int)
    # 频次与金额分布高度右偏，用秩切分避免极端值干扰分箱
    rfm["F_score"] = pd.qcut(rfm["frequency"].rank(method="first"), 5, labels=[1, 2, 3, 4, 5]).astype(int)
    rfm["M_score"] = pd.qcut(rfm["monetary"].rank(method="first"), 5, labels=[1, 2, 3, 4, 5]).astype(int)
    rfm["RFM_score"] = rfm[["R_score", "F_score", "M_score"]].sum(axis=1)

    def segment(row) -> str:
        r, f, m = row["R_score"], row["F_score"], row["M_score"]
        if r >= 4 and f >= 4 and m >= 4:
            return "高价值客户"
        if r >= 4 and (f >= 3 or m >= 3):
            return "潜力客户"
        if r == 3 and f >= 2:
            return "一般客户"
        if r <= 2 and f >= 3:
            return "沉睡客户"
        if r <= 2 and f <= 2:
            return "流失风险客户"
        return "一般客户"

    rfm["segment"] = rfm.apply(segment, axis=1)
    order = ["高价值客户", "潜力客户", "一般客户", "沉睡客户", "流失风险客户"]
    rfm["segment"] = pd.Categorical(rfm["segment"], categories=order, ordered=True)
    return rfm.sort_values(["RFM_score"], ascending=False)


def build_buy_dataset(df: pd.DataFrame) -> tuple[pd.DataFrame, pd.Series, dict]:
    """构造购买预测数据集：观测期特征 -> 标签期是否购买。"""
    obs = _window(df, config.BUY_OBS_START, config.BUY_OBS_END)
    lab = _window(df, config.BUY_LABEL_START, config.BUY_LABEL_END)
    feats = user_features(obs, config.BUY_OBS_END)
    buyers = set(lab["CustomerID"].unique())
    y = feats["CustomerID"].isin(buyers).astype(int)
    meta = {
        "观测期": f"{config.BUY_OBS_START} 至 {config.BUY_OBS_END[:10]}",
        "标签期": f"{config.BUY_LABEL_START} 至 {config.BUY_LABEL_END[:10]}",
        "样本数": int(len(feats)),
        "正样本数": int(y.sum()),
        "正样本占比": round(float(y.mean()), 4),
    }
    return feats, y, meta


def build_churn_dataset(df: pd.DataFrame) -> tuple[pd.DataFrame, pd.Series, dict]:
    """构造流失预测数据集：标签期内无购买记为流失（1）。

    只保留观测期内购买次数不少于两次的复购客户，一次性客户缺乏行为基线，
    不属于流失预警的干预对象。
    """
    obs = _window(df, config.CHURN_OBS_START, config.CHURN_OBS_END)
    lab = _window(df, config.CHURN_LABEL_START, config.CHURN_LABEL_END)
    feats = user_features(obs, config.CHURN_OBS_END)
    feats = feats[feats["frequency"] >= 2].reset_index(drop=True)
    active = set(lab["CustomerID"].unique())
    y = (~feats["CustomerID"].isin(active)).astype(int)
    meta = {
        "观测期": f"{config.CHURN_OBS_START} 至 {config.CHURN_OBS_END[:10]}",
        "标签期": f"{config.CHURN_LABEL_START} 至 {config.CHURN_LABEL_END[:10]}",
        "样本口径": "观测期内购买次数不少于2次的复购客户",
        "样本数": int(len(feats)),
        "流失样本数": int(y.sum()),
        "流失率": round(float(y.mean()), 4),
    }
    return feats, y, meta


FEATURE_COLUMNS = [
    "recency", "first_gap", "frequency", "monetary", "n_products", "n_lines",
    "total_items", "n_days", "n_months", "avg_order_value", "items_per_order",
    "repurchase_rate", "avg_basket_lines", "active_ratio", "avg_interval",
    "recency_ratio", "monthly_orders", "avg_item_price", "is_uk",
    "orders_30d", "orders_60d", "orders_90d", "orders_trend",
    "amount_share_90d", "silent_ratio",
]

FEATURE_CN = {
    "recency": "最近一次购买距今天数",
    "first_gap": "首次购买距今天数",
    "frequency": "购买次数",
    "monetary": "累计消费金额",
    "n_products": "购买商品种类数",
    "n_lines": "订单明细行数",
    "total_items": "购买商品件数",
    "n_days": "活跃天数",
    "n_months": "活跃月份数",
    "avg_order_value": "平均订单金额",
    "items_per_order": "平均每单件数",
    "repurchase_rate": "复购率",
    "avg_basket_lines": "平均每单品类数",
    "active_ratio": "活跃天数占比",
    "avg_interval": "平均购买间隔",
    "recency_ratio": "沉寂度",
    "monthly_orders": "月均下单次数",
    "avg_item_price": "平均商品单价",
    "is_uk": "是否英国客户",
    "orders_30d": "近30天下单次数",
    "orders_60d": "近60天下单次数",
    "orders_90d": "近90天下单次数",
    "orders_trend": "近期下单加速比",
    "amount_share_90d": "近90天消费占比",
    "silent_ratio": "沉寂时长占生命周期比",
}


def prepare_xy(feats: pd.DataFrame, y: pd.Series):
    x = feats[FEATURE_COLUMNS].copy()
    x = x.replace([np.inf, -np.inf], np.nan).fillna(0)
    return x, y.astype(int)
