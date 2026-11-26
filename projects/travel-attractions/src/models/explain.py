"""SHAP explanation of the LightGBM popularity model."""
from __future__ import annotations

import sys
from pathlib import Path

import joblib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import shap

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import OUT_FIG, OUT_MODEL, OUT_TAB  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["axes.unicode_minus"] = False

ZH = {
    "log_price": "门票价格(log)", "has_price": "是否有票价", "is_free": "是否免费",
    "log_desc": "介绍文本长度(log)", "hours_known": "是否有开放时间",
    "open_duration": "开放时长", "log_dist": "距市中心距离(log)",
    "log_dens300": "300m 内景点密度(log)", "log_dens1k": "1km 内景点密度(log)",
    "cat_rarity": "类型稀有度", "log_arrivals_pc": "人均入境游客(log)",
    "log_gdp": "人均 GDP(log)", "price_level": "城市价格水平",
    "log_homicide": "凶杀率(log)", "temp_annual": "年均温",
    "precip_annual": "年降水", "lat_rel": "纬度偏移", "lon_rel": "经度偏移",
}
CAT_ZH = {"museum": "博物馆", "church": "宗教建筑", "castle": "城堡/宫殿",
          "tower": "塔楼", "bridge": "桥梁", "park": "公园", "nature": "自然",
          "entertainment": "娱乐", "viewpoint": "观景", "square": "广场/街区",
          "monument": "纪念碑", "landmark": "地标"}


def zh_name(f: str) -> str:
    if f in ZH:
        return ZH[f]
    if f.startswith("text_svd_"):
        return "文本主题" + f.split("_")[-1]
    if f.startswith("category_"):
        return "类型=" + CAT_ZH.get(f.replace("category_", ""), f)
    if f.startswith("city_"):
        return "城市=" + f.replace("city_", "")
    return f


def main():
    art = joblib.load(OUT_MODEL / "preprocess.joblib")
    model, X, feats = art["lgb"], art["X"], art["feats"]
    rng = np.random.default_rng(42)
    idx = rng.choice(len(X), size=min(400, len(X)), replace=False)
    Xs = X[idx]
    explainer = shap.TreeExplainer(model)
    sv = explainer.shap_values(Xs)
    if isinstance(sv, list):
        sv2 = sv[2]
    else:
        arr = np.asarray(sv)
        sv2 = arr[:, :, 2] if arr.ndim == 3 else arr
    names = [zh_name(f) for f in feats]
    plt.figure(figsize=(8, 6))
    shap.summary_plot(sv2, Xs, feature_names=names, show=False, max_display=16)
    plt.title("LightGBM 的 SHAP 特征贡献（必去类）", fontsize=12)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_shap.png", dpi=200, bbox_inches="tight")
    plt.close()

    imp = pd.DataFrame({
        "feature": feats,
        "feature_zh": names,
        "mean_abs_shap": np.abs(sv2).mean(axis=0),
    }).sort_values("mean_abs_shap", ascending=False)
    imp.to_csv(OUT_TAB / "shap_importance.csv", index=False, encoding="utf-8-sig")
    print(imp.head(15).to_string(index=False))


if __name__ == "__main__":
    main()
