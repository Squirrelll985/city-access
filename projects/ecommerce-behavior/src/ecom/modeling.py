# -*- coding: utf-8 -*-
"""分类模型训练、调参、评价与不平衡处理对比。

同一套流程同时服务用户购买预测与用户流失预测，仅传入不同的特征与标签。
"""
from __future__ import annotations

import json
import time
import warnings

import joblib
import numpy as np
import pandas as pd
from imblearn.over_sampling import SMOTE, RandomOverSampler
from imblearn.pipeline import Pipeline as ImbPipeline
from imblearn.under_sampling import RandomUnderSampler
from sklearn.base import clone
from sklearn.ensemble import AdaBoostClassifier, RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (accuracy_score, average_precision_score, confusion_matrix,
                             f1_score, precision_recall_curve, precision_score,
                             recall_score, roc_auc_score, roc_curve)
from sklearn.model_selection import GridSearchCV, StratifiedKFold, cross_val_predict, train_test_split
from sklearn.naive_bayes import GaussianNB
from sklearn.neighbors import KNeighborsClassifier
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.svm import SVC
from sklearn.tree import DecisionTreeClassifier
from xgboost import XGBClassifier

from . import config

plt = config.setup_plot_style()
P = config.PALETTE
warnings.filterwarnings("ignore")


def _models() -> dict:
    rs = config.RANDOM_STATE
    scaled = lambda est: Pipeline([("scaler", StandardScaler()), ("clf", est)])
    return {
        "逻辑回归": scaled(LogisticRegression(max_iter=2000, class_weight="balanced",
                                          random_state=rs)),
        "决策树": DecisionTreeClassifier(max_depth=8, min_samples_leaf=8,
                                     class_weight="balanced", random_state=rs),
        "K近邻": scaled(KNeighborsClassifier(n_neighbors=15, weights="distance")),
        "随机森林": RandomForestClassifier(n_estimators=300, max_depth=12,
                                      min_samples_leaf=3, class_weight="balanced",
                                      n_jobs=-1, random_state=rs),
        "XGBoost": XGBClassifier(n_estimators=300, max_depth=4, learning_rate=0.08,
                                 subsample=0.9, colsample_bytree=0.9,
                                 reg_lambda=1.0, n_jobs=-1, eval_metric="logloss",
                                 random_state=rs),
        "AdaBoost": AdaBoostClassifier(n_estimators=250, learning_rate=0.05,
                                       random_state=rs),
        "支持向量机": scaled(SVC(C=2.0, gamma="scale", probability=True,
                            class_weight="balanced", random_state=rs)),
        "朴素贝叶斯": scaled(GaussianNB()),
    }


def _metrics(y_true, y_pred, y_prob) -> dict:
    return {
        "Accuracy": accuracy_score(y_true, y_pred),
        "Precision": precision_score(y_true, y_pred, zero_division=0),
        "Recall": recall_score(y_true, y_pred, zero_division=0),
        "F1": f1_score(y_true, y_pred, zero_division=0),
        "AUC": roc_auc_score(y_true, y_prob),
        "AP": average_precision_score(y_true, y_prob),
    }


def _best_threshold(y_true, prob) -> float:
    """在验证集概率上取 F1 最大的阈值。

    搜索范围限制在 0.30—0.70，避免弱模型把阈值压到 0 附近、
    以牺牲精确率为代价刷高 F1 的退化情形。
    """
    grid = np.linspace(0.30, 0.70, 81)
    best_thr, best_f1 = 0.5, -1.0
    for t in grid:
        f1 = f1_score(y_true, (prob >= t).astype(int), zero_division=0)
        if f1 > best_f1:
            best_f1, best_thr = f1, float(t)
    return round(best_thr, 3)


def evaluate(x: pd.DataFrame, y: pd.Series, prefix: str, task: str) -> dict:
    """训练全部模型，输出指标表、ROC、混淆矩阵、特征重要性等图表。

    阈值不在测试集上搜索：先用五折交叉验证在训练集上得到袋外概率，
    由此确定每个模型的判定阈值，再应用到留出测试集，避免阈值层面的信息泄漏。
    """
    x_tr, x_te, y_tr, y_te = train_test_split(
        x, y, test_size=0.25, stratify=y, random_state=config.RANDOM_STATE)
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=config.RANDOM_STATE)

    records, proba, fitted = [], {}, {}
    for name, model in _models().items():
        t0 = time.perf_counter()
        model.fit(x_tr, y_tr)
        cost = time.perf_counter() - t0
        p = model.predict_proba(x_te)[:, 1]
        oof = cross_val_predict(model, x_tr, y_tr, cv=skf,
                                method="predict_proba", n_jobs=-1)[:, 1]
        cv_auc = roc_auc_score(y_tr, oof)
        thr = _best_threshold(y_tr, oof)
        m = _metrics(y_te, (p >= thr).astype(int), p)
        records.append({"模型": name, "阈值": round(thr, 3),
                        **{k: round(v, 4) for k, v in m.items()},
                        "CV_AUC": round(float(cv_auc), 4),
                        "训练耗时(s)": round(cost, 2)})
        proba[name] = p
        fitted[name] = model

    metrics = pd.DataFrame(records).sort_values("AUC", ascending=False).reset_index(drop=True)
    best_name = metrics.loc[0, "模型"]
    best = fitted[best_name]
    best_thr = float(metrics.loc[0, "阈值"])

    metrics_best = dict(metrics[metrics["模型"] == best_name].iloc[0])
    default = _metrics(y_te, (proba[best_name] >= 0.5).astype(int), proba[best_name])
    metrics_best["默认阈值0.5的F1"] = round(default["F1"], 4)
    metrics_best["默认阈值0.5的Recall"] = round(default["Recall"], 4)

    _plot_model_comparison(metrics, f"fig_{prefix}_model_comparison.png", task)
    _plot_roc(proba, y_te, f"fig_{prefix}_roc.png", task)
    _plot_confusion_pr(best_name, proba[best_name], y_te, best_thr,
                       f"fig_{prefix}_confusion_pr.png", task)
    importance = _feature_importance(best, x.columns, best_name, f"fig_{prefix}_importance.png",
                                     task, x_te, y_te)
    _plot_threshold(proba[best_name], y_te, best_thr, f"fig_{prefix}_threshold.png", f"{task}阈值选择")

    metrics.to_csv(config.OUT_DIR / f"{prefix}_metrics.csv", index=False, encoding="utf-8-sig")
    pd.DataFrame({"特征": x.columns,
                  "重要性": importance}).to_csv(config.OUT_DIR / f"{prefix}_importance.csv",
                                              index=False, encoding="utf-8-sig")
    joblib.dump({"model": best, "features": list(x.columns), "threshold": best_thr},
                config.OUT_DIR / f"{prefix}_model.joblib")

    return {"指标表": metrics, "最优模型": best_name, "最优模型指标": metrics_best,
            "特征重要性": importance, "测试集": (x_te, y_te, proba[best_name]),
            "模型字典": fitted, "probabilities": proba}


def _plot_model_comparison(metrics: pd.DataFrame, fname: str, task: str) -> None:
    cols = ["Accuracy", "Precision", "Recall", "F1", "AUC"]
    fig, ax = plt.subplots(figsize=(9.4, 3.9))
    x = np.arange(len(metrics))
    w = 0.15
    for i, c in enumerate(cols):
        ax.bar(x + (i - 2) * w, metrics[c], width=w, label=c, color=P[i], alpha=0.9)
    ax.set_xticks(x)
    ax.set_xticklabels(metrics["模型"], rotation=15, fontsize=9)
    ax.set_ylim(0, 1.02)
    ax.set_ylabel("指标取值")
    ax.set_title(f"{task}各模型性能对比")
    ax.legend(ncol=5, fontsize=8.5, loc="upper center", bbox_to_anchor=(0.5, -0.16))
    ax.grid(axis="x", visible=False)
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fname, facecolor="white")
    plt.close(fig)


def _plot_roc(proba: dict, y_te, fname: str, task: str) -> None:
    fig, ax = plt.subplots(figsize=(5.6, 4.6))
    for i, (name, p) in enumerate(proba.items()):
        fpr, tpr, _ = roc_curve(y_te, p)
        ax.plot(fpr, tpr, color=P[i % len(P)], linewidth=1.4,
                label=f"{name} (AUC={roc_auc_score(y_te, p):.3f})")
    ax.plot([0, 1], [0, 1], "--", color="#888888", linewidth=1)
    ax.set_xlabel("假正率 FPR")
    ax.set_ylabel("真正率 TPR")
    ax.set_title(f"{task}ROC 曲线")
    ax.legend(fontsize=7.6, loc="lower right")
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fname, facecolor="white")
    plt.close(fig)


def _plot_confusion_pr(name: str, p, y_te, thr: float, fname: str, task: str) -> None:
    fig, axes = plt.subplots(1, 2, figsize=(9.6, 3.8),
                             gridspec_kw={"width_ratios": [1, 1.35]})
    cm = confusion_matrix(y_te, (p >= thr).astype(int))
    ax = axes[0]
    ax.imshow(cm, cmap="Blues")
    for i in range(2):
        for j in range(2):
            ax.text(j, i, f"{cm[i, j]:,}", ha="center", va="center",
                    color="white" if cm[i, j] > cm.max() / 2 else "#222222", fontsize=12)
    ax.set_xticks([0, 1])
    ax.set_xticklabels(["预测为否", "预测为是"])
    ax.set_yticks([0, 1])
    ax.set_yticklabels(["实际为否", "实际为是"])
    ax.set_title(f"{name} 混淆矩阵（阈值={thr:.2f}）")
    ax.grid(False)

    prec, rec, _ = precision_recall_curve(y_te, p)
    ap = average_precision_score(y_te, p)
    axes[1].plot(rec, prec, color=P[0], linewidth=1.8, label=f"AP={ap:.3f}")
    axes[1].fill_between(rec, prec, alpha=0.12, color=P[0])
    axes[1].set_xlabel("召回率 Recall")
    axes[1].set_ylabel("精确率 Precision")
    axes[1].set_title(f"{task}精确率—召回率曲线")
    axes[1].legend(fontsize=9)
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fname, facecolor="white")
    plt.close(fig)


def _plot_threshold(p, y_te, best_thr: float, fname: str, title: str) -> None:
    ths = np.linspace(0.05, 0.95, 60)
    f1 = [f1_score(y_te, (p >= t).astype(int), zero_division=0) for t in ths]
    pr = [precision_score(y_te, (p >= t).astype(int), zero_division=0) for t in ths]
    rc = [recall_score(y_te, (p >= t).astype(int), zero_division=0) for t in ths]
    fig, ax = plt.subplots(figsize=(5.8, 3.8))
    ax.plot(ths, pr, color=P[2], label="Precision", linewidth=1.5)
    ax.plot(ths, rc, color=P[1], label="Recall", linewidth=1.5)
    ax.plot(ths, f1, color=P[0], label="F1", linewidth=2.0)
    ax.axvline(best_thr, color="#666666", linestyle="--", linewidth=1)
    ax.annotate(f"最优阈值 {best_thr:.2f}", xy=(best_thr, 0.06),
                xytext=(best_thr + 0.04, 0.12), fontsize=8.5,
                arrowprops={"arrowstyle": "->", "color": "#666666", "lw": 0.9})
    ax.set_xlabel("分类阈值")
    ax.set_ylabel("指标取值")
    ax.set_title(title)
    ax.legend(fontsize=8.5, loc="center right")
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fname, facecolor="white")
    plt.close(fig)


def _feature_importance(model, columns, name: str, fname: str, task: str,
                        x_te=None, y_te=None) -> np.ndarray:
    est = model
    if isinstance(model, Pipeline):
        est = model.steps[-1][1]
    if hasattr(est, "feature_importances_"):
        imp = np.asarray(est.feature_importances_, dtype=float)
    elif hasattr(est, "coef_"):
        imp = np.abs(np.asarray(est.coef_).ravel())
    elif x_te is not None:
        # 支持向量机、K 近邻等无原生重要性的模型，用置换重要性衡量
        from sklearn.inspection import permutation_importance
        r = permutation_importance(model, x_te, y_te, n_repeats=8, n_jobs=1,
                                   scoring="roc_auc", random_state=config.RANDOM_STATE)
        imp = np.clip(np.asarray(r.importances_mean, dtype=float), 0, None)
    else:
        imp = np.ones(len(columns))
    imp = imp / imp.sum() if imp.sum() > 0 else np.ones(len(columns)) / len(columns)
    order = np.argsort(imp)[::-1][:15]
    from .features import FEATURE_CN
    labels = [FEATURE_CN.get(columns[i], columns[i]) for i in order][::-1]
    fig, ax = plt.subplots(figsize=(6.6, 4.6))
    ax.barh(labels, imp[order][::-1], color=P[4], alpha=0.9, height=0.62)
    ax.set_xlabel("重要性（归一化）")
    ax.set_title(f"{name} 特征重要性前15位")
    ax.tick_params(axis="y", labelsize=8.6)
    ax.grid(axis="y", visible=False)
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fname, facecolor="white")
    plt.close(fig)
    return imp


def tune(x: pd.DataFrame, y: pd.Series, task: str) -> dict:
    """对随机森林与 XGBoost 做网格搜索调参。"""
    x_tr, x_te, y_tr, y_te = train_test_split(
        x, y, test_size=0.25, stratify=y, random_state=config.RANDOM_STATE)
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=config.RANDOM_STATE)

    grids = {
        "随机森林": (RandomForestClassifier(class_weight="balanced", n_jobs=1,
                                       random_state=config.RANDOM_STATE),
                 {"n_estimators": [200, 400], "max_depth": [8, 12, None],
                  "min_samples_leaf": [1, 3]}),
        "XGBoost": (XGBClassifier(n_jobs=1, eval_metric="logloss",
                                 random_state=config.RANDOM_STATE),
                    {"n_estimators": [200, 400], "max_depth": [3, 5],
                     "learning_rate": [0.05, 0.1]}),
    }
    out = {}
    for name, (est, grid) in grids.items():
        # 网格搜索内部不再并行：Windows 下进程池与 XGBoost 的 DMatrix 析构存在冲突
        gs = GridSearchCV(est, grid, scoring="roc_auc", cv=skf, n_jobs=1)
        gs.fit(x_tr, y_tr)
        p = gs.predict_proba(x_te)[:, 1]
        out[name] = {"最优参数": {k: (v if v is not None else "None")
                              for k, v in gs.best_params_.items()},
                     "交叉验证AUC": round(float(gs.best_score_), 4),
                     "测试集AUC": round(float(roc_auc_score(y_te, p)), 4),
                     "测试集F1": round(float(f1_score(y_te, (p >= 0.5).astype(int))), 4)}
    return out


def imbalance_study(x: pd.DataFrame, y: pd.Series, task: str,
                    fig_name: str = "fig_imbalance.png") -> dict:
    """对比原始分布、类别权重、随机欠采样、随机过采样与 SMOTE 的效果。"""
    base = RandomForestClassifier(n_estimators=300, max_depth=12, min_samples_leaf=3,
                                  n_jobs=-1, random_state=config.RANDOM_STATE)
    strategies = {
        "原始分布": base,
        "类别权重": RandomForestClassifier(n_estimators=300, max_depth=12,
                                       min_samples_leaf=3, class_weight="balanced",
                                       n_jobs=-1, random_state=config.RANDOM_STATE),
    }
    for name, sampler in (("随机欠采样", RandomUnderSampler(random_state=config.RANDOM_STATE)),
                          ("随机过采样", RandomOverSampler(random_state=config.RANDOM_STATE)),
                          ("SMOTE", SMOTE(random_state=config.RANDOM_STATE, k_neighbors=5))):
        strategies[name] = ImbPipeline([("sampler", sampler),
                                        ("clf", clone(base))])

    x_tr, x_te, y_tr, y_te = train_test_split(
        x, y, test_size=0.25, stratify=y, random_state=config.RANDOM_STATE)
    skf = StratifiedKFold(n_splits=5, shuffle=True, random_state=config.RANDOM_STATE)
    rows = []
    for name, est in strategies.items():
        aucs, f1s = [], []
        for tr, va in skf.split(x_tr, y_tr):
            m = clone(est).fit(x_tr.iloc[tr], y_tr.iloc[tr])
            p = m.predict_proba(x_tr.iloc[va])[:, 1]
            aucs.append(roc_auc_score(y_tr.iloc[va], p))
            f1s.append(f1_score(y_tr.iloc[va], (p >= 0.5).astype(int)))
        m = clone(est).fit(x_tr, y_tr)
        p = m.predict_proba(x_te)[:, 1]
        rows.append({"策略": name,
                     "CV_AUC": round(float(np.mean(aucs)), 4),
                     "CV_F1": round(float(np.mean(f1s)), 4),
                     "测试集AUC": round(float(roc_auc_score(y_te, p)), 4),
                     "测试集F1": round(float(f1_score(y_te, (p >= 0.5).astype(int))), 4),
                     "测试集Recall": round(float(recall_score(y_te, (p >= 0.5).astype(int))), 4)})
    df = pd.DataFrame(rows)

    fig, ax = plt.subplots(figsize=(7.4, 3.6))
    xs = np.arange(len(df))
    for i, c in enumerate(["CV_AUC", "测试集AUC", "CV_F1", "测试集F1"]):
        ax.bar(xs + (i - 1.5) * 0.19, df[c], width=0.19, label=c, color=P[i], alpha=0.9)
    ax.set_xticks(xs)
    ax.set_xticklabels(df["策略"], fontsize=9)
    ax.set_ylim(0, 1.02)
    ax.set_ylabel("指标取值")
    ax.set_title(f"{task}类别不平衡处理策略对比")
    ax.legend(ncol=4, fontsize=8.2, loc="upper center", bbox_to_anchor=(0.5, -0.14))
    ax.grid(axis="x", visible=False)
    fig.tight_layout()
    fig.savefig(config.FIG_DIR / fig_name, facecolor="white")
    plt.close(fig)
    df.to_csv(config.OUT_DIR / "imbalance_study.csv", index=False, encoding="utf-8-sig")
    return {"对比表": df}


def top_customers_scoring(prefix: str, feats: pd.DataFrame, p: np.ndarray, y: pd.Series,
                          threshold: float, n: int = 20) -> pd.DataFrame:
    out = feats[["CustomerID", "recency", "frequency", "monetary",
                 "avg_order_value", "n_products"]].copy()
    out["预测概率"] = np.round(p, 4)
    out["真实标签"] = y.values
    out["建议动作"] = np.where(out["预测概率"] >= threshold, "重点跟进", "常规维护")
    out = out.sort_values("预测概率", ascending=False).head(n)
    out.to_csv(config.OUT_DIR / f"{prefix}_top_customers.csv", index=False, encoding="utf-8-sig")
    return out


def dump_json(obj: dict, name: str) -> None:
    (config.OUT_DIR / name).write_text(
        json.dumps(obj, ensure_ascii=False, indent=2, default=str), encoding="utf-8")
