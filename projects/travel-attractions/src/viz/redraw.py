"""Redraw report figures from saved tables with Chinese labels."""
from __future__ import annotations

import sys
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import pandas as pd
import seaborn as sns

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITY_BY_NAME, OUT_FIG, OUT_TAB  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["axes.unicode_minus"] = False
sns.set_theme(style="whitegrid", font="Microsoft YaHei")
PALETTE = ["#2E86AB", "#F18F01", "#C73E1D"]
NAME = {"GatedGAT": "Gated-GAT", "GAT_no_edges": "GAT（无图边）",
        "GAT_no_text": "GAT（无文本）", "Ensemble": "集成"}
METRIC = {"accuracy": "准确率", "macro_f1": "Macro-F1", "weighted_f1": "加权 F1"}


def main():
    met = pd.read_csv(OUT_TAB / "model_metrics.csv")
    met["model"] = met.model.replace(NAME)
    plot = met.melt(id_vars="model", value_vars=["accuracy", "macro_f1", "weighted_f1"],
                    var_name="指标", value_name="分数")
    plot["指标"] = plot["指标"].map(METRIC)
    fig, ax = plt.subplots(figsize=(9.5, 4.2))
    sns.barplot(data=plot, x="model", y="分数", hue="指标", ax=ax, palette=PALETTE)
    ax.set_ylim(0.3, 0.75)
    ax.set_xlabel("")
    ax.set_ylabel("分数")
    ax.set_title("各模型在测试集上的表现")
    ax.legend(title="", ncol=3, loc="upper right", frameon=False)
    plt.xticks(rotation=18, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_model_comparison.png", dpi=220)
    plt.close()

    pc = pd.read_csv(OUT_TAB / "per_city_f1.csv")
    pc["city"] = pc.city.map(lambda x: CITY_BY_NAME.get(x, {}).get("zh", x))
    pc = pc.set_index("city")[["lgb", "gat"]].rename(columns={"lgb": "LightGBM", "gat": "GAT"})
    fig, ax = plt.subplots(figsize=(9, 3.8))
    pc.plot(kind="bar", ax=ax, color=PALETTE[:2])
    ax.set_ylabel("Macro-F1")
    ax.set_xlabel("")
    ax.set_title("分城市测试集表现")
    ax.legend(frameon=False)
    plt.xticks(rotation=25, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_per_city.png", dpi=220)
    plt.close()


if __name__ == "__main__":
    main()
