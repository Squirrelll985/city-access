"""模型训练、超参数搜索、交叉验证与测试集评估。"""
from __future__ import annotations

import json
import time
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from sklearn.ensemble import HistGradientBoostingClassifier, RandomForestClassifier
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import (
    accuracy_score,
    balanced_accuracy_score,
    classification_report,
    cohen_kappa_score,
    confusion_matrix,
    f1_score,
    log_loss,
    precision_score,
    recall_score,
    roc_auc_score,
)
from sklearn.model_selection import RandomizedSearchCV, StratifiedKFold, cross_validate
from sklearn.pipeline import Pipeline
from sklearn.preprocessing import StandardScaler
from sklearn.tree import DecisionTreeClassifier

import config as cfg
from features import FeatureBundle, load_bundle


def build_models(seed: int = cfg.RANDOM_STATE) -> dict[str, object]:
    return {
        "LogisticRegression": Pipeline([
            ("scaler", StandardScaler()),
            ("clf", LogisticRegression(
                C=1.0, max_iter=2000, class_weight="balanced",
                random_state=seed,
            )),
        ]),
        "DecisionTree": DecisionTreeClassifier(
            max_depth=8, min_samples_leaf=30, class_weight="balanced",
            random_state=seed,
        ),
        "RandomForest": RandomForestClassifier(
            n_estimators=260, min_samples_leaf=2, max_features="sqrt",
            class_weight="balanced_subsample", n_jobs=-1, random_state=seed,
        ),
        "HistGradientBoosting": HistGradientBoostingClassifier(
            learning_rate=0.08, max_iter=300, max_leaf_nodes=31,
            min_samples_leaf=40, l2_regularization=0.5,
            early_stopping=True, validation_fraction=0.1, n_iter_no_change=25,
            class_weight="balanced", random_state=seed,
        ),
    }


def tune_hist_gradient_boosting(
    X: pd.DataFrame, y: np.ndarray
) -> tuple[HistGradientBoostingClassifier, pd.DataFrame]:
    base = HistGradientBoostingClassifier(
        early_stopping=True, validation_fraction=0.1, n_iter_no_change=25,
        class_weight="balanced", random_state=cfg.RANDOM_STATE,
    )
    search = RandomizedSearchCV(
        estimator=base,
        param_distributions=cfg.HGB_SEARCH_SPACE,
        n_iter=8,
        scoring="f1_macro",
        cv=StratifiedKFold(n_splits=3, shuffle=True, random_state=cfg.RANDOM_STATE),
        refit=True,
        n_jobs=-1,
        random_state=cfg.RANDOM_STATE,
        return_train_score=True,
        verbose=1,
    )
    search.fit(X, y)
    table = pd.DataFrame(search.cv_results_).sort_values("rank_test_score")
    cols = ["rank_test_score", "mean_test_score", "std_test_score",
            "mean_train_score", "params"]
    table[cols].to_csv(cfg.TABLE_DIR / "hgb_search_results.csv", index=False,
                       encoding="utf-8-sig")
    return search.best_estimator_, table


def _positive_proba(model, X: pd.DataFrame) -> np.ndarray:
    if hasattr(model, "predict_proba"):
        return model.predict_proba(X)
    scores = model.decision_function(X)
    scores = np.asarray(scores)
    if scores.ndim == 1:
        scores = np.column_stack([-scores, scores])
    exp = np.exp(scores - scores.max(axis=1, keepdims=True))
    return exp / exp.sum(axis=1, keepdims=True)


def evaluate_model(model, X: pd.DataFrame, y: np.ndarray) -> dict:
    y_pred = model.predict(X)
    proba = _positive_proba(model, X)
    result = {
        "accuracy": float(accuracy_score(y, y_pred)),
        "balanced_accuracy": float(balanced_accuracy_score(y, y_pred)),
        "precision_macro": float(precision_score(y, y_pred, average="macro", zero_division=0)),
        "recall_macro": float(recall_score(y, y_pred, average="macro", zero_division=0)),
        "f1_macro": float(f1_score(y, y_pred, average="macro", zero_division=0)),
        "f1_weighted": float(f1_score(y, y_pred, average="weighted", zero_division=0)),
        "roc_auc_ovr_macro": float(roc_auc_score(y, proba, multi_class="ovr", average="macro")),
        "cohen_kappa": float(cohen_kappa_score(y, y_pred)),
        "log_loss": float(log_loss(y, proba, labels=list(range(len(cfg.CLASS_NAMES))))),
    }
    report = classification_report(
        y, y_pred, labels=list(range(4)), target_names=cfg.CLASS_NAMES,
        output_dict=True, zero_division=0,
    )
    result["per_class"] = report
    return result


def main() -> None:
    bundle: FeatureBundle = load_bundle()
    X_train, X_test = bundle.X_train, bundle.X_test
    y_train, y_test = bundle.y_train, bundle.y_test
    print(f"[模型] 训练集 {X_train.shape}，测试集 {X_test.shape}")

    cv = StratifiedKFold(n_splits=5, shuffle=True, random_state=cfg.RANDOM_STATE)
    models = build_models()
    comparison_rows = []
    fitted: dict[str, object] = {}
    cv_details: dict[str, dict] = {}

    for name, model in models.items():
        start = time.perf_counter()
        scores = cross_validate(
            model, X_train, y_train, cv=cv,
            scoring={"accuracy": "accuracy", "f1_macro": "f1_macro"},
            n_jobs=-1, return_train_score=False,
        )
        fit_seconds = time.perf_counter() - start
        model.fit(X_train, y_train)
        result = evaluate_model(model, X_test, y_test)
        result["cv_f1_macro_mean"] = float(scores["test_f1_macro"].mean())
        result["cv_f1_macro_std"] = float(scores["test_f1_macro"].std())
        result["cv_accuracy_mean"] = float(scores["test_accuracy"].mean())
        result["cv_accuracy_std"] = float(scores["test_accuracy"].std())
        result["cv_seconds"] = round(fit_seconds, 2)
        fitted[name] = model
        comparison_rows.append({
            "model": name,
            "cv_f1_macro": result["cv_f1_macro_mean"],
            "cv_f1_std": result["cv_f1_macro_std"],
            "cv_accuracy": result["cv_accuracy_mean"],
            "test_accuracy": result["accuracy"],
            "test_balanced_accuracy": result["balanced_accuracy"],
            "test_f1_macro": result["f1_macro"],
            "test_f1_weighted": result["f1_weighted"],
            "test_roc_auc": result["roc_auc_ovr_macro"],
            "cv_seconds": result["cv_seconds"],
        })
        cv_details[name] = result
        print(f"  - {name}: 测试集 macro-F1={result['f1_macro']:.4f}, "
              f"准确率={result['accuracy']:.4f}")

    print("[调参] 开始 HistGradientBoosting 随机搜索……")
    tuned_hgb, search_table = tune_hist_gradient_boosting(X_train, y_train)
    tuned_scores = cross_validate(
        tuned_hgb, X_train, y_train, cv=cv,
        scoring={"accuracy": "accuracy", "f1_macro": "f1_macro"},
        n_jobs=-1, return_train_score=False,
    )
    tuned_result = evaluate_model(tuned_hgb, X_test, y_test)
    tuned_result["best_params"] = tuned_hgb.get_params()
    tuned_result["cv_f1_macro_mean"] = float(tuned_scores["test_f1_macro"].mean())
    tuned_result["cv_f1_macro_std"] = float(tuned_scores["test_f1_macro"].std())
    tuned_result["cv_accuracy_mean"] = float(tuned_scores["test_accuracy"].mean())
    tuned_result["cv_accuracy_std"] = float(tuned_scores["test_accuracy"].std())
    tuned_result["search_best_f1_3fold"] = float(search_table.iloc[0]["mean_test_score"])
    fitted["TunedHistGradientBoosting"] = tuned_hgb
    comparison_rows.append({
        "model": "TunedHistGradientBoosting",
        "cv_f1_macro": tuned_result["cv_f1_macro_mean"],
        "cv_f1_std": tuned_result["cv_f1_macro_std"],
        "cv_accuracy": tuned_result["cv_accuracy_mean"],
        "test_accuracy": tuned_result["accuracy"],
        "test_balanced_accuracy": tuned_result["balanced_accuracy"],
        "test_f1_macro": tuned_result["f1_macro"],
        "test_f1_weighted": tuned_result["f1_weighted"],
        "test_roc_auc": tuned_result["roc_auc_ovr_macro"],
        "cv_seconds": np.nan,
    })
    print(f"  - TunedHGB: 测试集 macro-F1={tuned_result['f1_macro']:.4f}, "
          f"准确率={tuned_result['accuracy']:.4f}")

    comparison = pd.DataFrame(comparison_rows)
    comparison.to_csv(cfg.TABLE_DIR / "model_comparison.csv", index=False, encoding="utf-8-sig")

    best_name = comparison.sort_values("test_f1_macro", ascending=False).iloc[0]["model"]
    best_model = fitted[best_name]
    joblib.dump(best_model, cfg.MODEL_PATH)
    best_result = cv_details.get(best_name, tuned_result)
    best_result["model_name"] = best_name
    best_result["feature_names"] = bundle.feature_names

    y_pred = best_model.predict(X_test)
    proba = _positive_proba(best_model, X_test)
    cm = confusion_matrix(y_test, y_pred, labels=list(range(4)))
    cm_df = pd.DataFrame(cm, index=cfg.CLASS_NAMES, columns=cfg.CLASS_NAMES)
    cm_df.to_csv(cfg.TABLE_DIR / "confusion_matrix.csv", encoding="utf-8-sig")
    cm_norm = cm / cm.sum(axis=1, keepdims=True)
    pd.DataFrame(cm_norm, index=cfg.CLASS_NAMES, columns=cfg.CLASS_NAMES).to_csv(
        cfg.TABLE_DIR / "confusion_matrix_normalized.csv", encoding="utf-8-sig"
    )
    per_class = pd.DataFrame(best_result["per_class"]).T
    per_class.to_csv(cfg.TABLE_DIR / "classification_report.csv", encoding="utf-8-sig")

    pred_df = pd.read_csv(cfg.TEST_PATH, encoding="utf-8-sig", parse_dates=["timestamp"])
    pred_df = pred_df[["record_id", "machine_id", "timestamp", "load_pct",
                       "vibration_x", "bearing_temp", cfg.TARGET]].copy()
    pred_df["predicted"] = y_pred
    pred_df["correct"] = (pred_df[cfg.TARGET] == pred_df["predicted"]).astype(int)
    for k, name in enumerate(cfg.CLASS_NAMES):
        pred_df[f"proba_{k}"] = proba[:, k]
    pred_df.to_csv(cfg.TABLE_DIR / "test_predictions.csv", index=False, encoding="utf-8-sig")

    payload = {
        "best_model": best_name,
        "best_model_cn": {
            "LogisticRegression": "逻辑回归",
            "DecisionTree": "决策树",
            "RandomForest": "随机森林",
            "HistGradientBoosting": "直方图梯度提升树",
            "TunedHistGradientBoosting": "调参后直方图梯度提升树",
        }[best_name],
        "dataset": {
            "train_rows": int(len(X_train)),
            "test_rows": int(len(X_test)),
            "feature_count": int(X_train.shape[1]),
            "features": bundle.feature_names,
            "class_counts": {cfg.CLASS_NAMES[k]: int((y_test == k).sum()) for k in range(4)},
        },
        "models": {name: {k: v for k, v in res.items() if k != "per_class"}
                   for name, res in cv_details.items()},
        "tuned_hgb": {k: v for k, v in tuned_result.items()
                      if k not in {"per_class", "best_params"}},
        "best": best_result,
        "confusion_matrix": cm.tolist(),
        "class_names": cfg.CLASS_NAMES,
    }
    with open(cfg.METRICS_PATH, "w", encoding="utf-8") as f:
        json.dump(payload, f, ensure_ascii=False, indent=2)
    print(f"[完成] 最优模型：{best_name}；指标已写入 {cfg.METRICS_PATH}")


if __name__ == "__main__":
    main()
