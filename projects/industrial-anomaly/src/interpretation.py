"""最优模型评估、混淆结构分析与排列重要性解释。"""
from __future__ import annotations

import json

import joblib
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns
from sklearn.decomposition import PCA
from sklearn.inspection import permutation_importance
from sklearn.metrics import f1_score, roc_auc_score, roc_curve
from sklearn.preprocessing import StandardScaler

import config as cfg
from features import load_bundle

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "Noto Sans SC"]
plt.rcParams["axes.unicode_minus"] = False
plt.rcParams["figure.dpi"] = 160
plt.rcParams["savefig.dpi"] = 220
COLORS = ["#2B6CB0", "#DD6B20", "#38A169", "#C53030"]
CN_MODEL = {
    "LogisticRegression": "逻辑回归",
    "DecisionTree": "决策树",
    "RandomForest": "随机森林",
    "HistGradientBoosting": "梯度提升树",
    "TunedHistGradientBoosting": "调参后梯度提升树",
}


def _save(fig: plt.Figure, name: str) -> None:
    fig.savefig(cfg.FIGURE_DIR / name, bbox_inches="tight", facecolor="white")
    plt.close(fig)
    print(f"[解释] 已生成 {name}")


def plot_model_comparison() -> None:
    df = pd.read_csv(cfg.TABLE_DIR / "model_comparison.csv")
    df["label"] = df["model"].map(CN_MODEL)
    df = df.sort_values("test_f1_macro", ascending=True)
    y = np.arange(len(df))
    fig, ax = plt.subplots(figsize=(8.2, 4.8))
    height = 0.36
    ax.barh(y + height / 2, df["cv_f1_macro"], height=height,
            color="#A7C4E4", label="5折交叉验证 macro-F1")
    ax.barh(y - height / 2, df["test_f1_macro"], height=height,
            color="#2B6CB0", label="测试集 macro-F1")
    for yi, (cv, test) in enumerate(zip(df["cv_f1_macro"], df["test_f1_macro"])):
        ax.text(cv + 0.003, yi + height / 2, f"{cv:.3f}", va="center", fontsize=8)
        ax.text(test + 0.003, yi - height / 2, f"{test:.3f}", va="center", fontsize=8)
    ax.set_yticks(y)
    ax.set_yticklabels(df["label"])
    ax.set_xlim(0.70, 1.02)
    ax.set_xlabel("macro-F1")
    ax.legend(frameon=False, loc="upper center", bbox_to_anchor=(0.5, -0.14),
              ncol=2, fontsize=9)
    ax.grid(axis="x", linestyle="--", alpha=0.25)
    ax.spines[["top", "right"]].set_visible(False)
    fig.tight_layout()
    _save(fig, "fig5_1_model_comparison.png")


def plot_confusion(cm: np.ndarray) -> None:
    norm = cm / cm.sum(axis=1, keepdims=True)
    annot = np.array([[f"{cm[i, j]:,}\n({norm[i, j] * 100:.1f}%)"
                       for j in range(4)] for i in range(4)])
    fig, ax = plt.subplots(figsize=(8.0, 5.8))
    sns.heatmap(norm, annot=annot, fmt="", cmap="Blues", vmin=0, vmax=1,
                xticklabels=cfg.CLASS_NAMES, yticklabels=cfg.CLASS_NAMES,
                cbar_kws={"label": "行归一化比例", "shrink": 0.85, "pad": 0.06},
                linewidths=0.6, ax=ax)
    ax.set_xlabel("预测状态")
    ax.set_ylabel("真实状态")
    fig.tight_layout()
    _save(fig, "fig5_2_confusion_matrix.png")


def plot_roc(y_test: np.ndarray, proba: np.ndarray) -> pd.DataFrame:
    fig, ax = plt.subplots(figsize=(6.4, 5.6))
    rows = []
    for k, name in enumerate(cfg.CLASS_NAMES):
        fpr, tpr, _ = roc_curve((y_test == k).astype(int), proba[:, k])
        auc = roc_auc_score((y_test == k).astype(int), proba[:, k])
        rows.append({"class": name, "auc": auc})
        ax.plot(fpr, tpr, color=COLORS[k], linewidth=1.7,
                label=f"{name}（AUC={auc:.3f}）")
    ax.plot([0, 1], [0, 1], linestyle="--", color="#718096", linewidth=1)
    ax.set_xlabel("假正率 FPR")
    ax.set_ylabel("真正率 TPR")
    ax.legend(frameon=False, loc="lower right", fontsize=9)
    ax.grid(linestyle="--", alpha=0.22)
    ax.spines[["top", "right"]].set_visible(False)
    fig.tight_layout()
    _save(fig, "fig5_3_roc_curves.png")
    table = pd.DataFrame(rows)
    table.to_csv(cfg.TABLE_DIR / "roc_auc_by_class.csv", index=False, encoding="utf-8-sig")
    return table


def plot_permutation_importance(model, X_test, y_test, feature_names: list[str]) -> pd.DataFrame:
    result = permutation_importance(
        model, X_test, y_test, scoring="f1_macro", n_repeats=8,
        random_state=cfg.RANDOM_STATE, n_jobs=-1,
    )
    table = pd.DataFrame({
        "feature": feature_names,
        "importance_mean": result.importances_mean,
        "importance_std": result.importances_std,
    }).sort_values("importance_mean", ascending=False)
    table.to_csv(cfg.TABLE_DIR / "permutation_importance.csv", index=False, encoding="utf-8-sig")

    top = table.head(12).sort_values("importance_mean")
    labels = top["feature"].map(cfg.FEATURE_CN)
    fig, ax = plt.subplots(figsize=(8.2, 5.2))
    ax.barh(labels, top["importance_mean"], xerr=top["importance_std"],
            color="#2B6CB0", alpha=0.85, error_kw={"elinewidth": 0.8, "capsize": 2})
    ax.set_xlabel("macro-F1 下降幅度")
    ax.grid(axis="x", linestyle="--", alpha=0.25)
    ax.spines[["top", "right"]].set_visible(False)
    fig.tight_layout()
    _save(fig, "fig5_4_permutation_importance.png")
    return table


def plot_pca(X_test: pd.DataFrame, y_test: np.ndarray) -> None:
    sample_idx = (
        pd.DataFrame({"y": y_test}).groupby("y", group_keys=False)
        .apply(lambda g: g.sample(min(len(g), 1500), random_state=cfg.RANDOM_STATE))
        .index.to_numpy()
    )
    X_sample = X_test.iloc[sample_idx]
    y_sample = y_test[sample_idx]
    Z = StandardScaler().fit_transform(X_sample)
    pcs = PCA(n_components=2, random_state=cfg.RANDOM_STATE).fit_transform(Z)
    fig, ax = plt.subplots(figsize=(7.4, 5.4))
    for k, name in enumerate(cfg.CLASS_NAMES):
        mask = y_sample == k
        ax.scatter(pcs[mask, 0], pcs[mask, 1], s=10, alpha=0.42,
                   color=COLORS[k], label=name, linewidths=0)
    ax.set_xlabel("第一主成分")
    ax.set_ylabel("第二主成分")
    ax.legend(markerscale=2.2, frameon=False, fontsize=9)
    ax.grid(linestyle="--", alpha=0.2)
    ax.spines[["top", "right"]].set_visible(False)
    fig.tight_layout()
    _save(fig, "fig5_5_pca_projection.png")


def error_analysis(pred_df: pd.DataFrame) -> None:
    pred_df["load_band"] = pd.cut(
        pred_df["load_pct"], bins=[0, 50, 75, 101],
        labels=["低负载(<50%)", "中负载(50%—75%)", "高负载(>75%)"],
    )
    rows = []
    for band, part in pred_df.groupby("load_band", observed=True):
        rows.append({
            "load_band": str(band),
            "samples": len(part),
            "accuracy": float((part["correct"]).mean()),
            "f1_macro": float(f1_score(part[cfg.TARGET], part["predicted"],
                                       average="macro", zero_division=0)),
        })
    pd.DataFrame(rows).to_csv(cfg.TABLE_DIR / "error_by_load_band.csv",
                              index=False, encoding="utf-8-sig")

    machine = pred_df.groupby("machine_id").agg(
        samples=("correct", "size"), accuracy=("correct", "mean")
    ).reset_index().sort_values("accuracy")
    machine.to_csv(cfg.TABLE_DIR / "error_by_machine.csv", index=False, encoding="utf-8-sig")

    wrong = pred_df[pred_df["correct"] == 0].copy()
    wrong["true_name"] = wrong[cfg.TARGET].map(dict(enumerate(cfg.CLASS_NAMES)))
    wrong["pred_name"] = wrong["predicted"].map(dict(enumerate(cfg.CLASS_NAMES)))
    confusion_pairs = (
        wrong.groupby(["true_name", "pred_name"]).size()
        .sort_values(ascending=False).reset_index(name="count")
    )
    confusion_pairs.to_csv(cfg.TABLE_DIR / "error_pairs.csv", index=False, encoding="utf-8-sig")


def main() -> None:
    with open(cfg.METRICS_PATH, encoding="utf-8") as f:
        metrics = json.load(f)
    bundle = load_bundle()
    model = joblib.load(cfg.MODEL_PATH)
    pred_df = pd.read_csv(cfg.TABLE_DIR / "test_predictions.csv", encoding="utf-8-sig")
    y_test = pred_df[cfg.TARGET].to_numpy()
    proba = pred_df[[f"proba_{k}" for k in range(4)]].to_numpy()

    plot_model_comparison()
    plot_confusion(np.asarray(metrics["confusion_matrix"]))
    roc_table = plot_roc(y_test, proba)
    importance = plot_permutation_importance(
        model, bundle.X_test, bundle.y_test, bundle.feature_names
    )
    plot_pca(bundle.X_test, bundle.y_test)
    error_analysis(pred_df)

    metrics["roc_auc_by_class"] = roc_table.to_dict(orient="records")
    metrics["top_features"] = importance.head(12).to_dict(orient="records")
    with open(cfg.METRICS_PATH, "w", encoding="utf-8") as f:
        json.dump(metrics, f, ensure_ascii=False, indent=2)
    print(f"[解释] 完成，错误样本 {int((pred_df['correct'] == 0).sum()):,} 条")


if __name__ == "__main__":
    main()
