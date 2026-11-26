"""Descriptive analytics and practical travel insights.

Produces the tables and figures used in the report:
city profiles, climate comfort, daily cost, hidden gems, possible tourist
traps, and neighbourhood recommendations for accommodation.
"""
from __future__ import annotations

import sys
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_PROC, DATA_RAW, OUT_FIG, OUT_TAB  # noqa: E402
from src.features.build_dataset import parse_price  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False
sns.set_theme(style="whitegrid", font="Microsoft YaHei")
PALETTE = ["#2E86AB", "#F18F01", "#C73E1D", "#3B1F2B", "#6BAA75"]
TIER_NAMES = ["普通", "值得去", "必去"]


def load():
    df = pd.read_csv(DATA_PROC / "attractions.csv")
    df["cat_rarity"] = 1 - df.groupby("city").category.transform(
        lambda s: s.map(s.value_counts(normalize=True)))
    raw = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    fx_df = pd.read_csv(DATA_RAW / "fx_rates_usd.csv")
    fx = dict(zip(fx_df.currency, fx_df.per_usd))
    raw["price_eur"] = [parse_price(p, c, fx)[0] for p, c in zip(raw.price_raw, raw.city)]
    weather = pd.read_csv(DATA_RAW / "weather_monthly.csv")
    return df, raw, weather


def city_summary(df: pd.DataFrame) -> pd.DataFrame:
    rows = []
    for city, g in df.groupby("city"):
        top = g.category.value_counts().head(2).index.tolist()
        rows.append({
            "城市": city, "景点数": len(g),
            "热度中位数": g["pop"].median(),
            "免费景点占比": round(float((g.price_eur == 0).mean()), 3),
            "门票中位数(EUR)": g.price_eur.median(),
            "有开放时间占比": round(float(g.hours_known.mean()), 3),
            "主要类型": " / ".join(top),
        })
    out = pd.DataFrame(rows).sort_values("景点数", ascending=False)
    out.to_csv(OUT_TAB / "city_summary.csv", index=False, encoding="utf-8-sig")
    return out


def climate(weather: pd.DataFrame) -> pd.DataFrame:
    w = weather.copy()
    w["comfort"] = (20 - 0.35 * (w.temp_mean - 22).abs() - 0.06 * w.precip_mm
                    - 0.45 * w.rainy_days + 0.12 * w.sun_hours_day)
    best = w.loc[w.groupby("city").comfort.idxmax()].copy()
    best = best[["city", "month", "temp_mean", "precip_mm", "rainy_days", "sun_hours_day", "comfort"]]
    best.columns = ["城市", "最佳月份", "均温(℃)", "月降水(mm)", "雨天", "日照(h/天)", "舒适度"]
    best.to_csv(OUT_TAB / "best_months.csv", index=False, encoding="utf-8-sig")

    fig, ax = plt.subplots(figsize=(10, 5))
    pivot = w.pivot(index="city", columns="month", values="comfort")
    sns.heatmap(pivot, cmap="YlGnBu", annot=False, ax=ax, cbar_kws={"label": "气候舒适度"})
    ax.set_xlabel("月份")
    ax.set_ylabel("")
    ax.set_title("各城市逐月气候舒适度（2019–2025 历史均值）")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_climate.png", dpi=200)
    plt.close()
    return w


def cost_table(df: pd.DataFrame, raw: pd.DataFrame) -> pd.DataFrame:
    rows = []
    for city, g in df.groupby("city"):
        sleep = raw[(raw.city == city) & (raw.type == "sleep")].price_eur
        eat = raw[(raw.city == city) & (raw.type == "eat")].price_eur
        hotel = sleep.median()
        meal = eat.median()
        if pd.isna(hotel) or sleep.notna().sum() < 10:
            hotel = 100 * g.price_level.median()
        if pd.isna(meal) or eat.notna().sum() < 20:
            meal = 15 * g.price_level.median()
        ticket = g.price_eur.fillna(0).clip(0, 60).nlargest(3).mean()
        rows.append({
            "城市": city, "住宿(欧元/晚)": round(float(hotel), 1),
            "餐饮(欧元/天)": round(float(meal * 3), 1),
            "市内交通(欧元/天)": 8.0,
            "门票(欧元/天)": round(float(ticket), 1),
            "日均可控花费(欧元)": round(float(hotel + meal * 3 + 8 + ticket), 1),
            "价格水平指数": round(float(g.price_level.median()), 2),
        })
    out = pd.DataFrame(rows).sort_values("日均可控花费(欧元)")
    out.to_csv(OUT_TAB / "cost_estimate.csv", index=False, encoding="utf-8-sig")

    fig, ax = plt.subplots(figsize=(9, 4.5))
    plot = out.set_index("城市")[["住宿(欧元/晚)", "餐饮(欧元/天)", "市内交通(欧元/天)", "门票(欧元/天)"]]
    plot.plot(kind="bar", stacked=True, ax=ax, color=PALETTE[:4], width=0.7)
    ax.set_ylabel("欧元 / 人 / 天")
    ax.set_title("十二座城市中等预算日均花费估算")
    ax.legend(ncol=4, fontsize=8, frameon=False)
    plt.xticks(rotation=30, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_cost.png", dpi=200)
    plt.close()
    return out


def hidden_gems(df: pd.DataFrame) -> pd.DataFrame:
    out = []
    for city, g in df.groupby("city"):
        g = g.copy()
        if len(g) < 15:
            continue
        g["pop_pct"] = g["pop"].rank(pct=True)
        g["desc_pct"] = g.desc_len.rank(pct=True)
        g["rarity_pct"] = g.cat_rarity.rank(pct=True)
        g["dist_pct"] = g.dist_center_km.rank(pct=True)
        g["quality"] = 0.5 * g.desc_pct + 0.25 * g.hours_known + 0.25 * g.rarity_pct
        g["gem_score"] = (0.55 * g.quality + 0.25 * g.dist_pct - 0.65 * g.pop_pct
                          + 0.10 * g.price_free.fillna(0))
        cand = g[(g.tier <= 1) & (g.desc_len >= 80)].sort_values("gem_score", ascending=False).head(5)
        out.append(cand)
    cols = ["city", "name", "category", "tier", "pop", "price_eur", "desc_len",
            "dist_center_km", "gem_score"]
    res = pd.concat(out)[cols].sort_values(["city", "gem_score"], ascending=[True, False])
    res.to_csv(OUT_TAB / "hidden_gems.csv", index=False, encoding="utf-8-sig")

    fig, ax = plt.subplots(figsize=(7, 4.6))
    ax.scatter(df["pop"], df.desc_len, s=12, c="#B8C4CE", alpha=0.5, label="全部景点")
    top = res.head(15)
    ax.scatter(top["pop"], top["desc_len"], s=45, c=PALETTE[1], edgecolor="k", label="推荐宝藏")
    for _, r in top.head(6).iterrows():
        ax.annotate(r["name"][:18], (r["pop"], r["desc_len"]), fontsize=7,
                    xytext=(4, 4), textcoords="offset points")
    ax.set_xlabel("热度 log(1+QRank/sitelinks)")
    ax.set_ylabel("介绍文本长度（字符）")
    ax.set_title("小众宝藏：内容质量高、热度相对低的景点")
    ax.legend(frameon=False)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_gems.png", dpi=200)
    plt.close()
    return res


TRAP_WORDS = ("avoid", "crowded", "tourist trap", "overpriced", "expensive", "queue",
              "scam", "pickpocket", "not worth", "skip", "disappoint", "closed")


def traps(df: pd.DataFrame) -> pd.DataFrame:
    out = []
    for city, g in df.groupby("city"):
        g = g.copy()
        price = g.price_eur
        med = price.median()
        mad = (price - med).abs().median()
        g["price_z"] = (price - med) / (1.4826 * mad + 1e-6)
        g["warning"] = g.desc.fillna("").str.lower().apply(
            lambda s: int(any(w in s for w in TRAP_WORDS)))
        g["pop_pct"] = g["pop"].rank(pct=True)
        g["trap_score"] = (0.55 * g.price_z.clip(lower=0) + 0.25 * (1 - g.pop_pct)
                           + 0.20 * g.warning)
        out.append(g[(g.price_eur > 12) & (g.trap_score > 0)].sort_values(
            "trap_score", ascending=False).head(5))
    cols = ["city", "name", "category", "price_eur", "price_raw", "pop", "warning", "trap_score"]
    res = pd.concat(out)[cols].sort_values("trap_score", ascending=False)
    res.to_csv(OUT_TAB / "possible_traps.csv", index=False, encoding="utf-8-sig")

    fig, ax = plt.subplots(figsize=(7, 4.6))
    ax.scatter(df["pop"], df.price_eur.clip(0, 120), s=12, c="#B8C4CE", alpha=0.5)
    top = res.head(10)
    ax.scatter(top["pop"], top.price_eur.clip(0, 120), s=45, c=PALETTE[2], edgecolor="k")
    for _, r in top.head(5).iterrows():
        ax.annotate(r["name"][:18], (r["pop"], min(r.price_eur, 120)), fontsize=7,
                    xytext=(4, 4), textcoords="offset points")
    ax.set_xlabel("热度")
    ax.set_ylabel("门票价格（欧元，上限 120）")
    ax.set_title("价格相对同城偏高的景点（“避坑”候选）")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_traps.png", dpi=200)
    plt.close()
    return res


def districts(df: pd.DataFrame, raw: pd.DataFrame) -> pd.DataFrame:
    sleep = raw[raw.type == "sleep"].copy()
    sleep["lat"] = pd.to_numeric(sleep.lat, errors="coerce")
    sleep["lon"] = pd.to_numeric(sleep.lon, errors="coerce")
    sleep = sleep.dropna(subset=["lat", "lon", "district"])
    rows = []
    for city, g in df.groupby("city"):
        s = sleep[sleep.city == city]
        if len(s) < 5:
            continue
        grp = s.groupby("district").agg(n=("name", "size"), hotel=("price_eur", "median"),
                                        lat=("lat", "mean"), lon=("lon", "mean"))
        grp = grp[grp.n >= 2]
        for dist, r in grp.iterrows():
            d = np.hypot((g.lat - r.lat) * 110.57,
                         (g.lon - r.lon) * 111.32 * np.cos(np.radians(r.lat)))
            density = int((d <= 1.0).sum())
            rows.append({"city": city, "district": dist, "hotels": int(r.n),
                         "hotel_price": r.hotel, "attractions_1km": density})
    out = pd.DataFrame(rows)
    if out.empty:
        return out
    out["price_rank"] = out.groupby("city").hotel_price.rank(pct=True)
    out["density_rank"] = out.groupby("city").attractions_1km.rank(pct=True)
    out["score"] = 0.45 * (1 - out.price_rank) + 0.55 * out.density_rank
    out = out.sort_values(["city", "score"], ascending=[True, False])
    out.to_csv(OUT_TAB / "districts.csv", index=False, encoding="utf-8-sig")
    return out


def figures(df: pd.DataFrame):
    order = df.groupby("city").size().sort_values(ascending=False).index.tolist()
    fig, ax = plt.subplots(figsize=(8, 3.8))
    sns.countplot(data=df, y="city", order=order, color=PALETTE[0], ax=ax)
    ax.set_xlabel("景点数量")
    ax.set_ylabel("")
    ax.set_title("各城市可用景点样本量")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_city_counts.png", dpi=200)
    plt.close()

    mix = df.groupby(["city", "category"]).size().unstack(fill_value=0)
    mix = mix.div(mix.sum(1), axis=0).loc[order]
    fig, ax = plt.subplots(figsize=(9, 4.2))
    mix.plot(kind="bar", stacked=True, ax=ax, colormap="tab20", width=0.75)
    ax.set_ylabel("占比")
    ax.set_xlabel("")
    ax.set_title("景点类型构成")
    ax.legend(ncol=5, fontsize=7, frameon=False, bbox_to_anchor=(1.0, 1.0))
    plt.xticks(rotation=30, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_category_mix.png", dpi=200)
    plt.close()

    fig, ax = plt.subplots(figsize=(9, 4))
    sns.boxplot(data=df, x="city", y="pop", order=order, ax=ax, color=PALETTE[0])
    ax.set_xlabel("")
    ax.set_ylabel("log(1+热度)")
    ax.set_title("景点热度分布")
    plt.xticks(rotation=30, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_pop_dist.png", dpi=200)
    plt.close()

    cities = order[:6]
    fig, axes = plt.subplots(2, 3, figsize=(11, 7))
    for ax, city in zip(axes.ravel(), cities):
        g = df[df.city == city]
        for t, c in zip([0, 1, 2], ["#B8C4CE", PALETTE[1], PALETTE[2]]):
            s = g[g.tier == t]
            ax.scatter(s.lon, s.lat, s=12, c=c, label=TIER_NAMES[t], alpha=0.85)
        ax.set_title(f"{city}（n={len(g)}）")
        ax.set_xticks([]); ax.set_yticks([])
        ax.set_aspect("equal", adjustable="datalim")
    axes[0, 0].legend(frameon=False, fontsize=8)
    plt.suptitle("景点空间分布与热度层级（示意图，非真实底图）", fontsize=12)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_map.png", dpi=200)
    plt.close()


def main():
    df, raw, weather = load()
    print("rows", len(df), "cities", df.city.nunique())
    cs = city_summary(df)
    print(cs.to_string(index=False))
    w = climate(weather)
    cost = cost_table(df, raw)
    print(cost.to_string(index=False))
    gems = hidden_gems(df)
    print("gems", len(gems))
    tr = traps(df)
    print("traps", len(tr))
    dist = districts(df, raw)
    print("districts", len(dist))
    figures(df)


if __name__ == "__main__":
    main()
