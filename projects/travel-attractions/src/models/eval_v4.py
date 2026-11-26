"""Evaluate the v4 XGBoost model and update metrics/figures/tables."""
from __future__ import annotations

import json
import sys
from pathlib import Path

import joblib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns
from sklearn.metrics import (accuracy_score, classification_report, confusion_matrix,
                             f1_score, roc_auc_score)
from sklearn.model_selection import StratifiedKFold, train_test_split
from xgboost import XGBClassifier

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import OUT_FIG, OUT_MODEL, OUT_TAB, RANDOM_STATE  # noqa: E402
from src.features.features_v4 import build_v4  # noqa: E402
from src.models.train import load_data  # noqa: E402

PARAMS = dict(n_estimators=800, learning_rate=0.015, max_depth=4, subsample=0.95,
              colsample_bytree=0.7, reg_lambda=3.0, min_child_weight=3)
TOPK = 100


def fit_model(X, y, tr, seed=42):
    sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    m = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                      random_state=seed, n_jobs=-1, eval_metric="mlogloss", **PARAMS)
    m.fit(X[tr], y[tr], sample_weight=sw)
    return m


def main():
    df, X, feats, _ = build_v4(load_data())
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    selector = fit_model(X, y, tr)
    keep = np.argsort(selector.feature_importances_)[::-1][:TOPK]
    model = fit_model(X[:, keep], y, tr)
    prob = model.predict_proba(X[te][:, keep])
    pred = prob.argmax(1)

    res = {
        "accuracy": accuracy_score(y[te], pred),
        "macro_f1": f1_score(y[te], pred, average="macro"),
        "weighted_f1": f1_score(y[te], pred, average="weighted"),
        "auc_ovr": roc_auc_score(y[te], prob, multi_class="ovr", average="macro"),
    }
    print("test", res)

    # 5-fold CV with per-fold feature selection
    cv = StratifiedKFold(5, shuffle=True, random_state=RANDOM_STATE)
    cv_scores = []
    for a, b in cv.split(X, y):
        sel = fit_model(X, y, a)
        k = np.argsort(sel.feature_importances_)[::-1][:TOPK]
        mm = fit_model(X[:, k], y, a)
        cv_scores.append(f1_score(y[b], mm.predict(X[b][:, k]), average="macro"))
    print("cv", cv_scores)

    # bootstrap CI on the test macro-F1
    rng = np.random.default_rng(RANDOM_STATE)
    boots = []
    for _ in range(2000):
        ii = rng.integers(0, len(te), len(te))
        boots.append(f1_score(y[te][ii], pred[ii], average="macro"))
    ci = (float(np.percentile(boots, 2.5)), float(np.percentile(boots, 97.5)))

    # per-city F1
    test_df = df.iloc[te].copy()
    test_df["pred"] = pred
    per_city = (test_df.groupby("city")
                .apply(lambda g: f1_score(g.tier, g.pred, average="macro"))
                .rename("xgb").reset_index())
    old_pc = pd.read_csv(OUT_TAB / "per_city_f1.csv")
    old_pc["xgb"] = old_pc.city.map(per_city.set_index("city").xgb)
    old_pc.to_csv(OUT_TAB / "per_city_f1.csv", index=False, encoding="utf-8-sig")

    # metrics table
    met = pd.read_csv(OUT_TAB / "model_metrics.csv")
    met = met[met.model != "XGB_v4"]
    met = pd.concat([met, pd.DataFrame([{"model": "XGB_v4", **res}])], ignore_index=True)
    met.to_csv(OUT_TAB / "model_metrics.csv", index=False, encoding="utf-8-sig")

    # predictions
    tp = pd.read_csv(OUT_TAB / "test_predictions.csv")
    tp["xgb"] = pred
    tp.to_csv(OUT_TAB / "test_predictions.csv", index=False, encoding="utf-8-sig")
    tw = pd.read_csv(OUT_TAB / "test_with_predictions.csv")
    tw["pred_xgb"] = pred
    tw["prob_must_xgb"] = prob[:, 2]
    tw.to_csv(OUT_TAB / "test_with_predictions.csv", index=False, encoding="utf-8-sig")

    # CV + report + model artifact
    pd.DataFrame({"macro_f1": cv_scores}).to_csv(OUT_TAB / "xgb_v4_cv.csv", index=False,
                                                 encoding="utf-8-sig")
    pd.DataFrame(classification_report(y[te], pred, target_names=["普通", "值得去", "必去"],
                                       output_dict=True, zero_division=0)).T.to_csv(
        OUT_TAB / "xgb_v4_report.csv", encoding="utf-8-sig")
    joblib.dump({"model": model, "keep": keep, "features": feats, "params": PARAMS},
                OUT_MODEL / "xgb_v4.joblib")
    with open(OUT_TAB / "xgb_v4_meta.json", "w", encoding="utf-8") as f:
        json.dump({"accuracy": float(res["accuracy"]), "macro_f1": float(res["macro_f1"]),
                   "cv_mean": float(np.mean(cv_scores)), "cv_std": float(np.std(cv_scores)),
                   "ci95": ci, "topk": TOPK,
                   "top_features": [feats[i] for i in keep[:20]],
                   "params": PARAMS}, f, ensure_ascii=False, indent=2)

    # figures
    sns.set_theme(style="whitegrid", font="Microsoft YaHei")
    fig, ax = plt.subplots(figsize=(8.4, 4.2))
    plot_df = met.melt(id_vars="model", value_vars=["accuracy", "macro_f1", "weighted_f1"],
                       var_name="metric", value_name="score")
    sns.barplot(data=plot_df, x="model", y="score", hue="metric", ax=ax,
                palette=["#2E86AB", "#F18F01", "#C73E1D"])
    ax.set_ylim(0.3, 1.0)
    ax.set_xlabel("")
    ax.set_ylabel("分数")
    ax.set_title("各模型在测试集上的表现")
    ax.legend(title="", ncol=3, loc="lower right")
    plt.xticks(rotation=20, ha="right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_model_comparison.png", dpi=200)
    plt.close()

    fig, axes = plt.subplots(1, 2, figsize=(9, 4))
    for ax, p, name in [(axes[0], tp["lgb"].values, "LightGBM"),
                        (axes[1], pred, "XGBoost v4")]:
        cm = confusion_matrix(y[te], p)
        sns.heatmap(cm, annot=True, fmt="d", cmap="Blues", ax=ax,
                    xticklabels=["普通", "值得去", "必去"],
                    yticklabels=["普通", "值得去", "必去"], cbar=False)
        ax.set_title(name)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_confusion.png", dpi=200)
    plt.close()

    imp = pd.DataFrame({"feature": [feats[i] for i in keep],
                        "gain": model.feature_importances_}) if len(model.feature_importances_) == len(keep) else None
    # build importance for all selected features from a full model
    full = fit_model(X, y, tr)
    imp_all = pd.DataFrame({"feature": feats, "gain": full.feature_importances_}).sort_values(
        "gain", ascending=False).head(20)
    fig, ax = plt.subplots(figsize=(8, 6))
    sns.barplot(data=imp_all, x="gain", y="feature", ax=ax, color="#2E86AB")
    ax.set_title("XGBoost v4 特征重要性（Top 20）")
    ax.set_xlabel("gain")
    ax.set_ylabel("")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_feature_importance_v4.png", dpi=200)
    plt.close()

    print("cv", round(float(np.mean(cv_scores)), 4), "+-", round(float(np.std(cv_scores)), 4))
    print("ci", ci)


if __name__ == "__main__":
    main()
