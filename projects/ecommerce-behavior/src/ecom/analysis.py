# -*- coding: utf-8 -*-
"""探索性分析与可视化。

所有图表保存为 png，供报告与可视化系统共同使用。
"""
from __future__ import annotations

import json

import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
from matplotlib.ticker import FuncFormatter

from . import config

plt = config.setup_plot_style()
P = config.PALETTE


def _save(fig, name: str) -> str:
    path = config.FIG_DIR / name
    fig.savefig(path, facecolor="white")
    plt.close(fig)
    return str(path)


def _wan(x, _pos=None):
    return f"{x/10000:.0f}万" if abs(x) >= 10000 else f"{x:.0f}"


def monthly_trend(df: pd.DataFrame) -> dict:
    order = df.groupby("YearMonth").agg(amount=("Amount", "sum"),
                                        orders=("InvoiceNo", "nunique"),
                                        users=("CustomerID", "nunique"))
    order = order.reset_index()
    fig, ax1 = plt.subplots(figsize=(8.2, 3.9))
    colors = [P[0]] * len(order)
    if order["YearMonth"].iloc[-1].endswith("-12"):
        colors[-1] = "#B9C4D0"  # 末月数据不完整，用浅色区分
    bars = ax1.bar(order["YearMonth"], order["amount"], color=colors, width=0.62,
                   label="销售额", alpha=0.92, edgecolor="white")
    ax1.text(len(order) - 1, order["amount"].iloc[-1] * 1.02, "截至9日",
             ha="center", va="bottom", fontsize=8, color="#666666")
    ax1.set_ylabel("销售额（英镑）")
    ax1.set_ylim(0, order["amount"].max() * 1.16)
    ax1.yaxis.set_major_formatter(FuncFormatter(_wan))
    ax1.tick_params(axis="x", rotation=45)
    ax2 = ax1.twinx()
    ax2.plot(order["YearMonth"], order["orders"], color=P[1], marker="o",
             markersize=4, linewidth=1.6, label="订单数")
    ax2.set_ylabel("订单数")
    ax2.grid(False)
    ax1.set_title("月度销售额与订单量变化趋势")
    h1, l1 = ax1.get_legend_handles_labels()
    h2, l2 = ax2.get_legend_handles_labels()
    ax1.legend(h1 + h2, l1 + l2, loc="upper left", fontsize=9)
    _save(fig, "fig_01_monthly_trend.png")

    # 环比增长率
    order["mom"] = order["amount"].pct_change().round(4)
    return {"月度": order.to_dict(orient="records"),
            "峰值月份": order.loc[order["amount"].idxmax(), "YearMonth"],
            "峰值销售额": round(float(order["amount"].max()), 2),
            "月均销售额": round(float(order["amount"].mean()), 2)}


def weekday_hour_heatmap(df: pd.DataFrame) -> dict:
    pivot = (df.pivot_table(index="WeekdayName", columns="Hour", values="Amount",
                            aggfunc="sum")
               .reindex(["周一", "周二", "周三", "周四", "周五", "周六", "周日"]))
    fig, ax = plt.subplots(figsize=(8.0, 3.4))
    im = ax.imshow(pivot.values / 1000, aspect="auto", cmap="YlGnBu")
    ax.set_xticks(range(len(pivot.columns)))
    ax.set_xticklabels(pivot.columns)
    ax.set_yticks(range(len(pivot.index)))
    ax.set_yticklabels(pivot.index)
    ax.set_xlabel("下单小时")
    ax.set_title("下单时间的星期—小时分布（单位：千英镑）")
    ax.grid(False)
    cb = fig.colorbar(im, ax=ax, pad=0.015)
    cb.set_label("销售额（千英镑）")
    _save(fig, "fig_02_weekday_hour_heatmap.png")

    by_hour = df.groupby("Hour")["Amount"].sum()
    peak_hour = int(by_hour.idxmax())
    by_wd = df.groupby("WeekdayName")["Amount"].sum()
    return {"销售高峰时段": f"{peak_hour}:00",
            "高峰时段销售额": round(float(by_hour.max()), 2),
            "最活跃星期": str(by_wd.idxmax()),
            "周末销售占比": round(float(df[df["Weekday"] >= 5]["Amount"].sum() / df["Amount"].sum()), 4)}


def product_analysis(df: pd.DataFrame, topn: int = 10) -> dict:
    by_qty = (df.groupby("Description")["Quantity"].sum()
                .sort_values(ascending=False).head(topn))
    by_amt = (df.groupby("Description")["Amount"].sum()
                .sort_values(ascending=False).head(topn))

    fig, axes = plt.subplots(1, 2, figsize=(10.4, 4.0))
    for ax, data, color, title, unit in (
            (axes[0], by_qty, P[0], "销量前十商品", "件"),
            (axes[1], by_amt, P[3], "销售额前十商品", "英镑")):
        labels = [t[:26] + ("…" if len(t) > 26 else "") for t in data.index][::-1]
        ax.barh(labels, data.values[::-1], color=color, alpha=0.88, height=0.62)
        ax.set_title(title)
        ax.set_xlabel(f"{'销量' if unit=='件' else '销售额'}（{unit}）")
        ax.tick_params(axis="y", labelsize=8.5)
        ax.grid(axis="y", visible=False)
    fig.tight_layout()
    _save(fig, "fig_03_top_products.png")
    return {"销量冠军": str(by_qty.index[0]),
            "销量冠军件数": int(by_qty.iloc[0]),
            "销售额冠军": str(by_amt.index[0]),
            "销售额冠军金额": round(float(by_amt.iloc[0]), 2),
            "销量集中度CR10": round(float(by_qty.sum() / df["Quantity"].sum()), 4)}


def country_analysis(df: pd.DataFrame) -> dict:
    by_c = df.groupby("Country")["Amount"].sum().sort_values(ascending=False)
    uk = float(by_c.get("United Kingdom", 0))
    total = float(by_c.sum())
    top = by_c.iloc[1:9]
    fig, axes = plt.subplots(1, 2, figsize=(10.0, 3.8),
                             gridspec_kw={"width_ratios": [1, 1.5]})
    axes[0].pie([uk, total - uk], labels=["英国本土", "海外市场"],
                autopct="%1.1f%%", colors=[P[0], P[6]], startangle=90,
                wedgeprops={"edgecolor": "white", "linewidth": 1.2}, textprops={"fontsize": 9.5})
    axes[0].set_title("销售区域构成")
    axes[1].barh(top.index[::-1], (top.values / 1000)[::-1], color=P[2], alpha=0.9, height=0.6)
    axes[1].set_xlabel("销售额（千英镑）")
    axes[1].set_title("海外市场销售额前八名")
    axes[1].tick_params(axis="y", labelsize=9)
    axes[1].grid(axis="y", visible=False)
    fig.tight_layout()
    _save(fig, "fig_04_country.png")
    return {"英国销售占比": round(uk / total, 4),
            "海外销售额": round(total - uk, 2),
            "海外客户数": int(df[df["Country"] != "United Kingdom"]["CustomerID"].nunique())}


def amount_distribution(df: pd.DataFrame) -> dict:
    orders = df.groupby("InvoiceNo")["Amount"].sum()
    user_amt = df.groupby("CustomerID")["Amount"].sum()
    fig, axes = plt.subplots(1, 2, figsize=(10.0, 3.6))
    axes[0].hist(np.log10(orders[orders > 0]), bins=45, color=P[0], alpha=0.85, edgecolor="white")
    axes[0].set_xlabel("订单金额（log10 英镑）")
    axes[0].set_ylabel("订单数")
    axes[0].set_title("订单金额分布")
    axes[1].hist(np.log10(user_amt[user_amt > 0]), bins=45, color=P[4], alpha=0.85, edgecolor="white")
    axes[1].set_xlabel("用户累计消费（log10 英镑）")
    axes[1].set_ylabel("用户数")
    axes[1].set_title("用户消费金额分布")
    fig.tight_layout()
    _save(fig, "fig_05_amount_distribution.png")
    return {"订单金额中位数": round(float(orders.median()), 2),
            "订单金额均值": round(float(orders.mean()), 2),
            "订单金额P90": round(float(orders.quantile(0.9)), 2),
            "用户消费P90": round(float(user_amt.quantile(0.9)), 2),
            "头部10%用户消费占比": round(float(user_amt.nlargest(int(len(user_amt) * 0.1)).sum()
                                          / user_amt.sum()), 4)}


def conversion_funnel(df: pd.DataFrame) -> dict:
    """基于交易数据的复购阶梯：成交用户 -> 复购 -> 高频 -> 忠诚 -> 核心。"""
    g = df.groupby("CustomerID")["InvoiceNo"].nunique()
    total = len(g)
    stages = [
        ("成交用户（1次及以上）", total),
        ("复购用户（2次及以上）", int((g >= 2).sum())),
        ("高频用户（3次及以上）", int((g >= 3).sum())),
        ("忠诚用户（6次及以上）", int((g >= 6).sum())),
        ("核心用户（10次及以上）", int((g >= 10).sum())),
    ]
    names = [s[0] for s in stages]
    vals = [s[1] for s in stages]
    stage_convert = [1.0] + [round(vals[i] / vals[i - 1], 4) for i in range(1, len(vals))]
    overall = [round(v / vals[0], 4) for v in vals]

    fig, ax = plt.subplots(figsize=(7.6, 3.6))
    y = np.arange(len(names))[::-1]
    bars = ax.barh(y, vals, color=[P[0], P[2], P[4], P[6], P[3]], alpha=0.9, height=0.6)
    for b, v, c in zip(bars, vals, overall):
        ax.text(b.get_width() + max(vals) * 0.012, b.get_y() + b.get_height() / 2,
                f"{v:,}（{c:.1%}）", va="center", fontsize=8.8)
    ax.set_yticks(y)
    ax.set_yticklabels(names, fontsize=9)
    ax.set_xlabel("用户数")
    ax.set_xlim(0, max(vals) * 1.22)
    ax.set_title("用户复购阶梯")
    ax.grid(axis="y", visible=False)
    _save(fig, "fig_06_conversion_funnel.png")
    return {"漏斗各层": [{"阶段": n, "人数": v, "环节转化率": c, "整体转化率": o}
                       for (n, v), c, o in zip(stages, stage_convert, overall)],
            "复购转化率": stage_convert[1] if len(stage_convert) > 1 else None,
            "复购率": stage_convert[2] if len(stage_convert) > 2 else None}


def rfm_visual(rfm: pd.DataFrame) -> dict:
    seg = (rfm.groupby("segment", observed=False)
              .agg(用户数=("CustomerID", "count"),
                   平均R=("recency", "mean"),
                   平均F=("frequency", "mean"),
                   平均M=("monetary", "mean"),
                   总金额=("monetary", "sum")))
    seg["用户占比"] = (seg["用户数"] / seg["用户数"].sum()).round(4)
    seg["金额占比"] = (seg["总金额"] / seg["总金额"].sum()).round(4)
    seg = seg.round(2)

    fig, axes = plt.subplots(1, 2, figsize=(10.4, 3.8))
    x = np.arange(len(seg))
    axes[0].bar(x - 0.19, seg["用户占比"] * 100, width=0.36, color=P[0],
                label="用户占比", alpha=0.9)
    axes[0].bar(x + 0.19, seg["金额占比"] * 100, width=0.36, color=P[1],
                label="金额占比", alpha=0.9)
    for xi, (u, m) in enumerate(zip(seg["用户占比"] * 100, seg["金额占比"] * 100)):
        axes[0].text(xi - 0.19, u + 1.2, f"{u:.0f}", ha="center", fontsize=8)
        axes[0].text(xi + 0.19, m + 1.2, f"{m:.0f}", ha="center", fontsize=8)
    axes[0].set_xticks(x)
    axes[0].set_xticklabels(seg.index, rotation=16, fontsize=9)
    axes[0].set_ylim(0, max(seg["金额占比"].max(), seg["用户占比"].max()) * 118)
    axes[0].legend(fontsize=8.5, loc="upper right")
    axes[0].set_title("用户占比与金额占比（%）")
    axes[0].set_ylabel("占比（%）")
    axes[0].grid(axis="x", visible=False)

    axes[1].scatter(rfm["recency"], np.log10(rfm["monetary"].clip(lower=1)),
                    c=[P[i % len(P)] for i in rfm["segment"].cat.codes],
                    s=14, alpha=0.7, linewidths=0)
    for i, name in enumerate(rfm["segment"].cat.categories):
        axes[1].scatter([], [], c=P[i % len(P)], s=28, label=name)
    axes[1].set_xlabel("R：最近一次购买距今天数")
    axes[1].set_ylabel("M：累计消费（log10 英镑）")
    axes[1].set_title("客户分布的 R—M 视图")
    axes[1].legend(fontsize=8, markerscale=1.0, loc="upper right")
    fig.tight_layout()
    _save(fig, "fig_07_rfm_segments.png")
    return {"分层统计": seg.reset_index().to_dict(orient="records"),
            "高价值用户数": int(seg.loc["高价值客户", "用户数"]) if "高价值客户" in seg.index else 0,
            "高价值金额占比": float(seg.loc["高价值客户", "金额占比"]) if "高价值客户" in seg.index else 0.0}


def save_summary(summary: dict) -> None:
    (config.OUT_DIR / "eda_summary.json").write_text(
        json.dumps(summary, ensure_ascii=False, indent=2, default=str), encoding="utf-8")
