# -*- coding: utf-8 -*-
"""用户群体划分：K-Means 为主，层次聚类、DBSCAN 作为对照。"""
from __future__ import annotations

import json

import numpy as np
import pandas as pd
from sklearn.cluster import AgglomerativeClustering, DBSCAN, KMeans
from sklearn.decomposition import PCA
from sklearn.metrics import calinski_harabasz_score, davies_bouldin_score, silhouette_score
from sklearn.preprocessing import StandardScaler

from . import config

plt = config.setup_plot_style()
P = config.PALETTE


def _prepare(feats: pd.DataFrame):
    cols = config.CLUSTER_FEATURES
    x = feats[cols].copy().astype(float)
    x["monetary"] = np.log1p(x["monetary"])
    x["avg_order_value"] = np.log1p(x["avg_order_value"])
    x["frequency"] = np.log1p(x["frequency"])
    x["n_products"] = np.log1p(x["n_products"])
    scaler = StandardScaler()
    return scaler.fit_transform(x), scaler, cols


def choose_k(xs: np.ndarray, k_range=range(2, 9)) -> pd.DataFrame:
    rows = []
    for k in k_range:
        km = KMeans(n_clusters=k, n_init=10, random_state=config.RANDOM_STATE)
        labels = km.fit_predict(xs)
        rows.append({"k": k, "inertia": round(float(km.inertia_), 2),
                     "silhouette": round(float(silhouette_score(xs, labels)), 4),
                     "CH": round(float(calinski_harabasz_score(xs, labels)), 1),
                     "DB": round(float(davies_bouldin_score(xs, labels)), 3)})
    df = pd.DataFrame(rows)

    fig, axes = plt.subplots(1, 2, figsize=(9.6, 3.5))
    axes[0].plot(df["k"], df["inertia"], marker="o", color=P[0], linewidth=1.8)
    axes[0].set_xlabel("聚类数 k")
    axes[0].set_ylabel("簇内平方和")
    axes[0].set_title("肘部法则")
    axes[1].plot(df["k"], df["silhouette"], marker="s", color=P[1], linewidth=1.8)
    best_k = int(df.loc[df["silhouette"].idxmax(), "k"])
    axes[1].axvline(best_k, color="#666666", linestyle="--", linewidth=1)
    axes[1].set_xlabel("聚类数 k")
    axes[1].set_ylabel("轮廓系数")
    axes[1].set_title("轮廓系数随 k 的变化")
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / "fig_09_cluster_k.png", facecolor="white")
    plt.close(fig)
    return df, best_k


def run(feats: pd.DataFrame, ref_date: str, k: int | None = None) -> dict:
    xs, scaler, cols = _prepare(feats)
    k_df, best_k = choose_k(xs)
    k = k or best_k

    km = KMeans(n_clusters=k, n_init=20, random_state=config.RANDOM_STATE)
    labels = km.fit_predict(xs)
    feats = feats.copy()
    feats["cluster"] = labels
    sil = float(silhouette_score(xs, labels))

    # 按簇均值从高到低命名，便于报告叙述
    prof = feats.groupby("cluster").agg(
        用户数=("CustomerID", "count"),
        平均R=("recency", "mean"),
        平均F=("frequency", "mean"),
        平均M=("monetary", "mean"),
        平均品类数=("n_products", "mean"),
        平均客单价=("avg_order_value", "mean"),
        复购率=("repurchase_rate", "mean"),
        活跃月数=("n_months", "mean"),
    ).round(2)
    prof["用户占比"] = (prof["用户数"] / prof["用户数"].sum()).round(4)
    prof["金额占比"] = (feats.groupby("cluster")["monetary"].sum()
                    / feats["monetary"].sum()).round(4)
    prof = prof.sort_values("平均M", ascending=False)

    # 依据簇均值与用户整体分位数给出业务可读的群体名称
    q_m = feats["monetary"].quantile(0.75)
    q_aov = feats["avg_order_value"].quantile(0.75)
    q_r = feats["recency"].quantile(0.35)

    def _name(row) -> str:
        if row["平均M"] >= q_m and row["平均R"] <= q_r and row["平均F"] >= 3:
            return "核心高价值群"
        if row["平均F"] >= 3 and row["平均R"] <= 120:
            return "稳定复购群"
        if row["平均客单价"] >= q_aov and row["平均F"] <= 2.5:
            return "高客单低频群"
        if row["平均R"] >= 180:
            return "沉睡流失群"
        return "长尾尝鲜群"

    tag_map, used = {}, {}
    for cid in prof.index:
        nm = _name(prof.loc[cid])
        used[nm] = used.get(nm, 0) + 1
        if used[nm] > 1:
            nm = f"{nm}{used[nm]}"
        tag_map[cid] = nm
    feats["cluster_name"] = feats["cluster"].map(tag_map)
    prof["群体命名"] = [tag_map[c] for c in prof.index]

    # PCA 二维投影 + 群体画像雷达图
    pca = PCA(n_components=2, random_state=config.RANDOM_STATE)
    xy = pca.fit_transform(xs)
    exp = pca.explained_variance_ratio_
    fig = plt.figure(figsize=(10.6, 4.3))
    ax = fig.add_subplot(1, 2, 1)
    for i, cid in enumerate(sorted(feats["cluster"].unique())):
        m = feats["cluster"] == cid
        ax.scatter(xy[m, 0], xy[m, 1], s=8, alpha=0.55, linewidths=0,
                   color=P[i % len(P)], label=f"{tag_map[cid]}（{int(m.sum())}人）")
    ax.set_xlabel(f"第一主成分（{exp[0]:.1%}）")
    ax.set_ylabel(f"第二主成分（{exp[1]:.1%}）")
    ax.set_title(f"K-Means 聚类结果（k={k}）")
    ax.legend(fontsize=7.4, markerscale=1.6, loc="upper left")

    radar_cols = ["recency", "frequency", "monetary", "n_products", "avg_order_value", "repurchase_rate"]
    radar_cn = ["R 最近购买", "F 购买频次", "M 消费金额", "商品广度", "客单价", "复购率"]
    raw = feats[radar_cols].copy()
    raw["recency"] = raw["recency"].max() - raw["recency"]  # R 越小越好，翻转后各维度方向一致
    z = raw.rank(pct=True)  # 用百分位秩消除右偏与极端值影响
    angles = np.linspace(0, 2 * np.pi, len(radar_cols), endpoint=False).tolist()
    angles += angles[:1]
    ax2 = fig.add_subplot(1, 2, 2, polar=True)
    for i, cid in enumerate(sorted(feats["cluster"].unique())):
        vals = z[feats["cluster"] == cid].mean().tolist()
        vals += vals[:1]
        ax2.plot(angles, vals, linewidth=1.6, color=P[i % len(P)], label=tag_map[cid])
        ax2.fill(angles, vals, alpha=0.07, color=P[i % len(P)])
    ax2.set_xticks(angles[:-1])
    ax2.set_xticklabels(radar_cn, fontsize=8.6)
    ax2.set_ylim(0, 1.0)
    ax2.set_yticks([0.25, 0.5, 0.75])
    ax2.set_yticklabels(["0.25", "0.50", "0.75"], fontsize=7.2)
    ax2.set_title("各用户群体特征画像（百分位）", pad=18)
    fig.subplots_adjust(wspace=0.32)
    fig.savefig(config.FIG_DIR / "fig_10_cluster_profile.png", facecolor="white", bbox_inches="tight")
    plt.close(fig)

    # 算法对照
    compare = [{"算法": "K-Means", "簇数": k, "轮廓系数": round(sil, 4),
                "噪声占比": 0.0, "CH指数": round(float(calinski_harabasz_score(xs, labels)), 1),
                "DB指数": round(float(davies_bouldin_score(xs, labels)), 3)}]
    agg = AgglomerativeClustering(n_clusters=k, linkage="ward")
    la = agg.fit_predict(xs)
    compare.append({"算法": "层次聚类", "簇数": k,
                    "轮廓系数": round(float(silhouette_score(xs, la)), 4), "噪声占比": 0.0,
                    "CH指数": round(float(calinski_harabasz_score(xs, la)), 1),
                    "DB指数": round(float(davies_bouldin_score(xs, la)), 3)})
    db = DBSCAN(eps=0.55, min_samples=12)
    ld = db.fit_predict(xs)
    mask = ld != -1
    n_clusters = len(set(ld[mask]))
    sil_db = round(float(silhouette_score(xs[mask], ld[mask])), 4) if n_clusters > 1 else 0.0
    compare.append({"算法": "DBSCAN", "簇数": n_clusters, "轮廓系数": sil_db,
                    "噪声占比": round(float((~mask).mean()), 4),
                    "CH指数": round(float(calinski_harabasz_score(xs[mask], ld[mask])), 1) if n_clusters > 1 else 0,
                    "DB指数": round(float(davies_bouldin_score(xs[mask], ld[mask])), 3) if n_clusters > 1 else 0})
    compare = pd.DataFrame(compare)

    feats[["CustomerID", "cluster", "cluster_name", "recency", "frequency", "monetary",
           "n_products", "avg_order_value", "repurchase_rate"]].to_csv(
        config.OUT_DIR / "cluster_labels.csv", index=False, encoding="utf-8-sig")
    prof.reset_index().to_csv(config.OUT_DIR / "cluster_profile.csv", index=False, encoding="utf-8-sig")
    compare.to_csv(config.OUT_DIR / "cluster_compare.csv", index=False, encoding="utf-8-sig")
    k_df.to_csv(config.OUT_DIR / "cluster_k_search.csv", index=False, encoding="utf-8-sig")

    return {"k": k, "k搜索": k_df, "轮廓系数": round(sil, 4), "画像": prof.reset_index(),
            "算法对比": compare, "命名": {int(c): tag_map[c] for c in prof.index}}


if __name__ == "__main__":
    from . import data_pipeline, features
    df, _ = data_pipeline.run(save=False)
    feats = features.user_features(df, "2011-12-10")
    print(run(feats, "2011-12-10")["画像"])
