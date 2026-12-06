"""探索性数据分析与论文级图表输出。"""
from __future__ import annotations

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns

import config as cfg
from features import engineer_features
from preprocessing import clean_data, load_raw

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "Noto Sans SC"]
plt.rcParams["axes.unicode_minus"] = False
plt.rcParams["figure.dpi"] = 160
plt.rcParams["savefig.dpi"] = 220
plt.rcParams["axes.titlesize"] = 13
plt.rcParams["axes.labelsize"] = 11
plt.rcParams["xtick.labelsize"] = 9
plt.rcParams["ytick.labelsize"] = 9

COLORS = ["#2B6CB0", "#DD6B20", "#38A169", "#C53030"]


def _save(fig: plt.Figure, name: str) -> None:
    path = cfg.FIGURE_DIR / name
    fig.savefig(path, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    print(f"[EDA] 已生成 {path.name}")


def plot_class_distribution(df: pd.DataFrame) -> None:
    counts = df[cfg.TARGET].value_counts().sort_index()
    labels = [cfg.CLASS_NAMES[i] for i in counts.index]
    ratios = counts / counts.sum() * 100
    fig, ax = plt.subplots(figsize=(7.2, 3.6))
    bars = ax.bar(labels, counts.values, color=COLORS, width=0.58, edgecolor="white")
    for bar, count, ratio in zip(bars, counts.values, ratios.values):
        ax.text(bar.get_x() + bar.get_width() / 2, bar.get_height() + counts.max() * 0.02,
                f"{count:,}\n({ratio:.1f}%)", ha="center", va="bottom", fontsize=9)
    ax.set_ylabel("样本数")
    ax.set_ylim(0, counts.max() * 1.22)
    ax.spines[["top", "right"]].set_visible(False)
    ax.grid(axis="y", linestyle="--", alpha=0.25)
    _save(fig, "fig3_1_class_distribution.png")


def plot_key_boxplots(df: pd.DataFrame) -> None:
    cols = ["vibration_x", "bearing_temp", "oil_particle", "motor_current"]
    titles = ["(a) 横向振动加速度", "(b) 轴承温度", "(c) 油液颗粒计数", "(d) 电机电流"]
    fig, axes = plt.subplots(2, 2, figsize=(11.2, 7.2))
    for ax, col, title in zip(axes.ravel(), cols, titles):
        data = [df.loc[df[cfg.TARGET] == k, col].dropna().values for k in range(4)]
        bp = ax.boxplot(data, patch_artist=True, widths=0.55, showfliers=False,
                        medianprops={"color": "#1A202C", "linewidth": 1.2})
        for patch, color in zip(bp["boxes"], COLORS):
            patch.set_facecolor(color)
            patch.set_alpha(0.72)
        ax.set_xticks(range(1, 5))
        ax.set_xticklabels(cfg.CLASS_NAMES, fontsize=9)
        ax.set_title(title, fontsize=11)
        ax.grid(axis="y", linestyle="--", alpha=0.25)
        ax.spines[["top", "right"]].set_visible(False)
    fig.tight_layout()
    _save(fig, "fig3_2_feature_boxplots.png")


def plot_correlation_heatmap(df: pd.DataFrame) -> None:
    eng = engineer_features(df)
    cols = [
        "load_pct", "speed_rpm", "torque_nm", "vibration_x", "vibration_y",
        "bearing_temp", "motor_current", "oil_pressure", "oil_particle",
        "acoustic_db", "run_hours", "vib_rms", "temp_rise", "mech_stress",
    ]
    corr = eng[cols].corr()
    fig, ax = plt.subplots(figsize=(9.6, 7.4))
    sns.heatmap(corr, cmap="RdBu_r", vmin=-1, vmax=1, annot=True, fmt=".2f",
                annot_kws={"size": 7}, square=True, linewidths=0.4,
                cbar_kws={"shrink": 0.72, "label": "Pearson相关系数"}, ax=ax)
    ax.tick_params(axis="x", rotation=45)
    fig.tight_layout()
    _save(fig, "fig3_3_correlation_heatmap.png")


def plot_feature_profile(df: pd.DataFrame) -> None:
    cols = ["vibration_x", "vibration_y", "vibration_z", "bearing_temp",
            "motor_current", "oil_pressure", "oil_particle", "acoustic_db"]
    z = (df[cols] - df[cols].mean()) / df[cols].std(ddof=0)
    profile = z.assign(state=df[cfg.TARGET]).groupby("state").mean()
    profile.index = cfg.CLASS_NAMES
    profile.columns = [cfg.FEATURE_CN[c] for c in cols]
    fig, ax = plt.subplots(figsize=(9.4, 4.8))
    sns.heatmap(profile, cmap="RdBu_r", center=0, annot=True, fmt=".2f",
                annot_kws={"size": 8}, linewidths=0.5,
                cbar_kws={"label": "标准化均值", "shrink": 0.8}, ax=ax)
    ax.set_xlabel("")
    ax.set_ylabel("")
    ax.tick_params(axis="x", rotation=28)
    fig.tight_layout()
    _save(fig, "fig3_4_feature_profile.png")


def save_tables(df: pd.DataFrame) -> None:
    desc_cols = ["load_pct", "vibration_x", "bearing_temp", "motor_current",
                 "oil_particle", "acoustic_db"]
    rows = []
    for k, name in enumerate(cfg.CLASS_NAMES):
        part = df[df[cfg.TARGET] == k]
        row = {"状态": name, "样本数": len(part)}
        for col in desc_cols:
            row[col] = round(float(part[col].mean()), 3)
        rows.append(row)
    pd.DataFrame(rows).to_csv(
        cfg.TABLE_DIR / "eda_class_means.csv", index=False, encoding="utf-8-sig"
    )

    missing = df[cfg.BASE_FEATURES].isna().sum().sort_values(ascending=False)
    missing = missing[missing > 0].reset_index()
    missing.columns = ["字段", "缺失数"]
    missing["缺失率"] = (missing["缺失数"] / len(df) * 100).round(3)
    missing.to_csv(cfg.TABLE_DIR / "eda_missing.csv", index=False, encoding="utf-8-sig")

    quality = {
        "rows": len(df),
        "duplicates": int(df.duplicated().sum()),
        "missing_cells": int(df[cfg.BASE_FEATURES].isna().sum().sum()),
        "missing_rate": round(float(df[cfg.BASE_FEATURES].isna().mean().mean() * 100), 3),
    }
    pd.DataFrame([quality]).to_csv(
        cfg.TABLE_DIR / "eda_quality.csv", index=False, encoding="utf-8-sig"
    )


def main() -> None:
    raw = load_raw()
    clean, _ = clean_data(raw)
    plot_class_distribution(clean)
    plot_key_boxplots(clean)
    plot_correlation_heatmap(clean)
    plot_feature_profile(clean)
    save_tables(clean)
    print(f"[EDA] 完成，共 {len(clean):,} 条有效记录")


if __name__ == "__main__":
    main()
