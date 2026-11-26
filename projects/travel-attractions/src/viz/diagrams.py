"""Schematic figures: data pipeline, system architecture and an example route."""
from __future__ import annotations

import sys
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import FancyArrowPatch, FancyBboxPatch
import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import OUT_FIG  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["axes.unicode_minus"] = False
C = ["#2E86AB", "#F18F01", "#C73E1D", "#3B1F2B", "#6BAA75"]


def box(ax, x, y, w, h, text, color, fs=10):
    p = FancyBboxPatch((x, y), w, h, boxstyle="round,pad=0.02,rounding_size=0.08",
                       linewidth=0, facecolor=color, alpha=0.92)
    ax.add_patch(p)
    ax.text(x + w / 2, y + h / 2, text, ha="center", va="center", fontsize=fs,
            color="white", wrap=True)


def arrow(ax, x1, y1, x2, y2):
    ax.add_patch(FancyArrowPatch((x1, y1), (x2, y2), arrowstyle="-|>",
                                 mutation_scale=14, color="#555555", lw=1.4))


def pipeline():
    fig, ax = plt.subplots(figsize=(11, 3.2))
    ax.set_xlim(0, 11); ax.set_ylim(0, 3.2); ax.axis("off")
    stages = [
        ("五类开放数据\nWikivoyage / Wikidata\nQRank / World Bank\nOpen-Meteo", 0.2, C[0]),
        ("采集与解析\nSPARQL、模板解析\n历史气候、汇率", 2.4, C[1]),
        ("清洗与实体链接\nQID / 空间 60m\n名称+城市上下文", 4.6, C[2]),
        ("特征与图构建\n18 维表格 + 文本\n空间/类别/语义边", 6.8, C[3]),
        ("建模与应用\n5 类模型 + Agent\n报告 / 可视化", 9.0, C[4]),
    ]
    for text, x, col in stages:
        box(ax, x, 1.0, 1.75, 1.35, text, col, fs=8.5)
    for x in [1.95, 4.15, 6.35, 8.55]:
        arrow(ax, x, 1.67, x + 0.45, 1.67)
    ax.text(5.5, 0.35, "图 2-1  项目数据处理与建模流程", ha="center", fontsize=11)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_pipeline.png", dpi=220, bbox_inches="tight")
    plt.close()


def architecture():
    fig, ax = plt.subplots(figsize=(9.5, 5.6))
    ax.set_xlim(0, 10); ax.set_ylim(0, 6.2); ax.axis("off")
    layers = [
        ("应用层", ["行程规划 Agent", "Streamlit 可视化", "Markdown 行程单"], 0.35, C[4]),
        ("模型层", ["LightGBM 基线", "MLP / GCN / GraphSAGE", "GAT / Gated-GAT", "概率集成"], 1.85, C[3]),
        ("特征层", ["表格特征", "TF-IDF + SVD", "图结构", "城市上下文"], 3.35, C[2]),
        ("数据层", ["Wikivoyage 清单", "Wikidata / QRank", "World Bank", "Open-Meteo"], 4.85, C[0]),
    ]
    for name, items, y, col in layers:
        ax.add_patch(FancyBboxPatch((0.3, y), 9.4, 1.25, boxstyle="round,pad=0.03,rounding_size=0.1",
                                    facecolor=col, alpha=0.12, edgecolor=col, lw=1.2))
        ax.text(0.55, y + 0.95, name, fontsize=11, color=col, weight="bold")
        for i, it in enumerate(items):
            ax.text(1.7 + i * 2.05, y + 0.45, it, fontsize=9, ha="left", va="center")
    for y in [4.7, 3.2, 1.7]:
        arrow(ax, 5, y, 5, y - 0.2)
    ax.text(5, 0.05, "图 6-1  系统总体架构", ha="center", fontsize=11)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_architecture.png", dpi=220, bbox_inches="tight")
    plt.close()


def itinerary_map():
    from src.planner.agent import TravelAgent
    agent = TravelAgent()
    plan = agent.plan("Paris", 3, ["museum", "church", "landmark"], "适中", month=5)
    fig, ax = plt.subplots(figsize=(7.5, 6.2))
    colors = [C[0], C[1], C[2]]
    for day in plan["itinerary"]:
        pts = day["items"]
        if not pts:
            continue
        xs = [p["lon"] for p in pts]
        ys = [p["lat"] for p in pts]
        ax.plot(xs, ys, "-o", color=colors[day["day"] - 1], lw=1.6, ms=6,
                label=f"Day {day['day']}")
        for k, p in enumerate(pts, 1):
            ax.annotate(f"{k}", (p["lon"], p["lat"]), fontsize=7, color="white",
                        ha="center", va="center",
                        bbox=dict(boxstyle="circle,pad=0.15", fc=colors[day["day"] - 1], ec="none"))
            ax.annotate(p["name"][:22], (p["lon"], p["lat"]), fontsize=6.5,
                        xytext=(4, 4), textcoords="offset points", alpha=0.85)
    ax.set_title("巴黎 3 日行程空间组织（编号为当日游览顺序）")
    ax.set_xlabel("经度"); ax.set_ylabel("纬度")
    ax.legend(frameon=False)
    ax.set_aspect("equal", adjustable="datalim")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_itinerary.png", dpi=220, bbox_inches="tight")
    plt.close()
    return plan


if __name__ == "__main__":
    pipeline()
    architecture()
    plan = itinerary_map()
    print("itinerary stops", sum(len(d["items"]) for d in plan["itinerary"]), "cost", plan["cost"])
