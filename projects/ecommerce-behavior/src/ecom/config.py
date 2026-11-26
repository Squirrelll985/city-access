# -*- coding: utf-8 -*-
"""全局配置：路径、时间窗口、绘图风格与随机种子。"""
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parents[2]
DATA_DIR = BASE_DIR / "data"
RAW_DIR = DATA_DIR / "raw"
PROCESSED_DIR = DATA_DIR / "processed"
FIG_DIR = BASE_DIR / "figs"
OUT_DIR = BASE_DIR / "out"

for _d in (RAW_DIR, PROCESSED_DIR, FIG_DIR, OUT_DIR):
    _d.mkdir(parents=True, exist_ok=True)

RANDOM_STATE = 42

# 原始数据文件（支持 UCI Online Retail 的 xlsx 或 csv）
RAW_FILE_CANDIDATES = [
    RAW_DIR / "Online Retail.xlsx",
    RAW_DIR / "Online Retail.csv",
    RAW_DIR / "online_retail_II.xlsx",
]

# 购买预测：观测期 / 标签期
BUY_OBS_START = "2011-01-01"
BUY_OBS_END = "2011-06-30 23:59:59"
BUY_LABEL_START = "2011-07-01"
BUY_LABEL_END = "2011-09-30 23:59:59"

# 流失预测：观测期 / 标签期（标签期内无任何购买即视为流失）
CHURN_OBS_START = "2010-12-01"
CHURN_OBS_END = "2011-09-30 23:59:59"
CHURN_LABEL_START = "2011-10-01"
CHURN_LABEL_END = "2011-12-09 23:59:59"

# 聚类分析使用的用户特征
CLUSTER_FEATURES = [
    "recency",
    "frequency",
    "monetary",
    "n_products",
    "avg_order_value",
    "repurchase_rate",
    "n_months",
]

# 图表统一配色（正文中仅图片允许彩色）
PALETTE = [
    "#2F5D8C", "#C0504D", "#4F81BD", "#9BBB59", "#8064A2",
    "#4BACC6", "#F79646", "#7F7F7F", "#1F497D", "#B2A2C7",
]


def setup_plot_style():
    """统一 matplotlib 字体与坐标轴外观，保证图中中文正常显示。"""
    import matplotlib
    matplotlib.use("Agg")
    import matplotlib.pyplot as plt
    from matplotlib import font_manager

    installed = {f.name for f in font_manager.fontManager.ttflist}
    for name in ("SimSun", "Songti SC", "SimHei", "Microsoft YaHei"):
        if name in installed:
            plt.rcParams["font.sans-serif"] = [name, "DejaVu Sans"]
            break
    plt.rcParams.update({
        "font.family": "sans-serif",
        "axes.unicode_minus": False,
        "axes.edgecolor": "#333333",
        "axes.labelcolor": "#222222",
        "axes.titlesize": 13,
        "axes.labelsize": 11,
        "xtick.labelsize": 10,
        "ytick.labelsize": 10,
        "figure.dpi": 160,
        "savefig.dpi": 160,
        "savefig.bbox": "tight",
        "legend.frameon": False,
        "axes.grid": True,
        "grid.alpha": 0.25,
        "grid.linestyle": "--",
        "grid.linewidth": 0.6,
    })
    return plt
