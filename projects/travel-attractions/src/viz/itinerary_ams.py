"""Amsterdam case figure for the report/PPT."""
from __future__ import annotations

import sys
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import OUT_FIG  # noqa: E402
from src.planner.agent import TravelAgent  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["axes.unicode_minus"] = False
C = ["#2E86AB", "#F18F01", "#C73E1D"]


def main():
    agent = TravelAgent()
    plan = agent.plan("Amsterdam", 3, ["museum", "landmark", "experience", "food"],
                      "适中", month=5, budget=900)
    fig, ax = plt.subplots(figsize=(7.0, 5.6))
    styles = [("o", "-"), ("s", "--"), ("^", ":")]
    for day in plan["itinerary"]:
        pts = day["items"]
        if not pts:
            continue
        col = C[(day["day"] - 1) % len(C)]
        marker, ls = styles[(day["day"] - 1) % len(styles)]
        ax.scatter([p["lon"] for p in pts], [p["lat"] for p in pts], marker=marker,
                   s=55, color=col, edgecolor="white", linewidth=0.8,
                   label=f"第{day['day']}天", zorder=2)
        for k, p in enumerate(pts, 1):
            ax.annotate(str(k), (p["lon"], p["lat"]), fontsize=7, color="white",
                        ha="center", va="center", zorder=3,
                        bbox=dict(boxstyle="circle,pad=0.14", fc=col, ec="none"))
    ax.set_title("阿姆斯特丹 3 日行程（数字为当日顺序）")
    ax.set_xlabel("经度"); ax.set_ylabel("纬度")
    ax.legend(frameon=False, fontsize=8)
    ax.set_aspect("equal", adjustable="datalim")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_itinerary_ams.png", dpi=220)
    plt.close()
    print("stops", sum(len(d["items"]) for d in plan["itinerary"]), "cost", plan["cost"])


if __name__ == "__main__":
    main()
