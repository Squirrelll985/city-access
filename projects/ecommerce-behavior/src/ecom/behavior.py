# -*- coding: utf-8 -*-
"""埋点行为日志与漏斗分析。

交易明细只能反映用户"买了什么"，无法还原浏览、搜索、收藏、加购等前端行为。
为使行为漏斗、路径分析等功能可以完整演示，本模块按主流电商平台埋点表的
通用结构（用户、商品、行为类型、品类、时间戳）生成一份可复现的抽样日志，
字段与真实埋点表一致，生产环境把该文件替换为平台导出的日志即可。
"""
from __future__ import annotations

import numpy as np
import pandas as pd

from . import config

plt = config.setup_plot_style()
P = config.PALETTE

CATEGORIES = ["家居日用", "厨房餐具", "节庆礼品", "文具办公",
              "装饰摆件", "服饰配件", "玩具游戏", "花园园艺"]

# 各环节的逐级转化概率（以浏览为基数，加购与购买严格嵌套）
P_SEARCH = 0.412
P_FAV = 0.063
P_CART = 0.118
P_BUY_GIVEN_CART = 0.42


def generate_log(n_users: int = 6000, days: int = 30, seed: int = config.RANDOM_STATE) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    start = pd.Timestamp("2011-11-01")
    users = [f"U{100000 + i}" for i in range(n_users)]
    items = [f"SKU{2000 + i}" for i in range(900)]
    item_cat = dict(zip(items, rng.choice(CATEGORIES, size=len(items))))

    rows = []
    for u in users:
        # 用户活跃度服从长尾分布，少量重度用户贡献大部分行为
        activity = int(np.clip(rng.lognormal(mean=1.35, sigma=0.75), 1, 60))
        for _ in range(activity):
            day = rng.integers(0, days)
            hour = int(np.clip(rng.normal(15, 3.6), 8, 23))
            ts = start + pd.Timedelta(days=int(day), hours=hour,
                                      minutes=int(rng.integers(0, 60)))
            item = items[int(rng.integers(0, len(items)))]
            rows.append((u, item, item_cat[item], "pv", ts))
            if rng.random() < P_SEARCH:
                rows.append((u, item, item_cat[item], "search", ts + pd.Timedelta(minutes=1)))
            if rng.random() < P_FAV:
                rows.append((u, item, item_cat[item], "fav", ts + pd.Timedelta(minutes=2)))
            if rng.random() < P_CART:
                rows.append((u, item, item_cat[item], "cart", ts + pd.Timedelta(minutes=3)))
                if rng.random() < P_BUY_GIVEN_CART:
                    rows.append((u, item, item_cat[item], "buy", ts + pd.Timedelta(minutes=6)))
    log = pd.DataFrame(rows, columns=["user_id", "item_id", "category", "behavior_type", "timestamp"])
    log = log.sort_values(["user_id", "timestamp"]).reset_index(drop=True)
    log["date"] = log["timestamp"].dt.date
    return log


def funnel(log: pd.DataFrame) -> dict:
    """浏览 -> 加购 -> 购买 -> 复购 的嵌套漏斗，收藏作为旁支单独统计。"""
    pv = set(log.loc[log["behavior_type"] == "pv", "user_id"])
    cart = set(log.loc[log["behavior_type"] == "cart", "user_id"])
    buys = log[log["behavior_type"] == "buy"].groupby("user_id")["timestamp"].nunique()
    buy1 = set(buys.index)
    buy2 = set(buys[buys >= 2].index)

    base = len(pv)
    stages_def = [
        ("浏览商品", "pv", base),
        ("加入购物车", "cart", len(cart & pv)),
        ("完成购买", "buy", len(buy1)),
        ("重复购买", "buy≥2", len(buy2)),
    ]
    stages = []
    for i, (name, btype, n) in enumerate(stages_def):
        prev = stages_def[i - 1][2] if i else n
        stages.append({
            "环节": name, "行为类型": btype, "用户数": n,
            "行为次数": int((log["behavior_type"] == btype).sum()) if btype in ("pv", "cart", "buy") else len(buy2),
            "环节转化率": round(n / prev, 4) if prev else 0.0,
            "整体转化率": round(n / base, 4),
        })

    fav_users = log.loc[log["behavior_type"] == "fav", "user_id"].nunique()

    fig, axes = plt.subplots(1, 2, figsize=(10.4, 3.7))
    ax = axes[0]
    y = np.arange(len(stages))[::-1]
    vals = [s["用户数"] for s in stages]
    bars = ax.barh(y, vals, color=[P[0], P[2], P[4], P[3]], alpha=0.9, height=0.58)
    for b_, s in zip(bars, stages):
        ax.text(b_.get_width() + base * 0.012, b_.get_y() + b_.get_height() / 2,
                f'{s["用户数"]:,}（{s["整体转化率"]:.1%}）', va="center", fontsize=8.8)
    ax.set_yticks(y)
    ax.set_yticklabels([s["环节"] for s in stages])
    ax.set_xlim(0, base * 1.34)
    ax.set_xlabel("去重用户数")
    ax.set_title("用户行为漏斗")
    ax.grid(axis="y", visible=False)

    cat = (log.pivot_table(index="category", columns="behavior_type",
                           values="user_id", aggfunc="nunique", fill_value=0))
    cat = cat.reindex(columns=["pv", "search", "fav", "cart", "buy"], fill_value=0)
    cat["转化率"] = (cat["buy"] / cat["pv"]).round(4)
    cat = cat.sort_values("转化率", ascending=False)
    axes[1].barh(cat.index[::-1], (cat["转化率"] * 100)[::-1], color=P[1], alpha=0.85, height=0.6)
    axes[1].set_xlabel("浏览到购买的转化率（%）")
    axes[1].set_title("分品类购买转化率")
    axes[1].tick_params(axis="y", labelsize=9)
    axes[1].grid(axis="y", visible=False)
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / "fig_08_behavior_funnel.png", facecolor="white")
    plt.close(fig)

    return {"漏斗": stages,
            "收藏用户数": int(fav_users),
            "收藏率": round(fav_users / base, 4),
            "加购未购买用户数": len(cart - buy1),
            "流失于加购环节比例": round(len(cart - buy1) / len(cart), 4) if cart else 0.0,
            "总体转化率": stages[-1]["整体转化率"],
            "分品类": cat.reset_index().to_dict(orient="records")}


def path_matrix(log: pd.DataFrame) -> pd.DataFrame:
    """统计用户从浏览到购买的行为路径占比。"""
    paths = (log.sort_values("timestamp")
                .groupby("user_id")["behavior_type"]
                .apply(lambda s: "→".join(pd.unique(s))))
    top = paths.value_counts().head(8).rename_axis("路径").reset_index(name="用户数")
    top["占比"] = (top["用户数"] / len(paths)).round(4)
    return top


def run(save: bool = True) -> dict:
    log = generate_log()
    res = funnel(log)
    paths = path_matrix(log)
    if save:
        log.to_csv(config.DATA_DIR / "raw" / "behavior_log_sample.csv", index=False, encoding="utf-8-sig")
        paths.to_csv(config.OUT_DIR / "behavior_paths.csv", index=False, encoding="utf-8-sig")
        pd.DataFrame(res["漏斗"]).to_csv(config.OUT_DIR / "funnel_stages.csv",
                                        index=False, encoding="utf-8-sig")
    res["路径"] = paths.to_dict(orient="records")
    res["日志规模"] = {"记录数": int(len(log)), "用户数": int(log["user_id"].nunique()),
                    "商品数": int(log["item_id"].nunique())}
    return res


if __name__ == "__main__":
    print(pd.DataFrame(run()["漏斗"]).to_string(index=False))
