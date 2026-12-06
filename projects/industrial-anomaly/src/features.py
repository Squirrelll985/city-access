"""特征构造、缺失值填补、稳健截尾与互信息特征选择。"""
from __future__ import annotations

import json
from dataclasses import dataclass

import joblib
import numpy as np
import pandas as pd
from sklearn.feature_selection import mutual_info_classif

import config as cfg


def engineer_features(df: pd.DataFrame) -> pd.DataFrame:
    """构造具有明确物理含义的衍生特征，全部为逐行运算，不跨样本泄漏。"""
    out = df.copy()
    out["vib_rms"] = np.sqrt(
        (out["vibration_x"] ** 2 + out["vibration_y"] ** 2 + out["vibration_z"] ** 2) / 3.0
    )
    out["temp_rise"] = out["bearing_temp"] - out["ambient_temp"]
    out["current_per_load"] = out["motor_current"] / (out["load_pct"] + 1.0)
    out["mech_stress"] = out["vib_rms"] * out["torque_nm"]
    out["power_proxy"] = out["speed_rpm"] * out["torque_nm"] / 9550.0
    out["oil_health"] = out["oil_pressure"] / (out["oil_particle"] + 1.0)
    out["thermal_load"] = out["temp_rise"] * out["load_pct"] / 100.0
    out["speed_deviation"] = (out["speed_rpm"] - 1500.0).abs()
    out["log_oil_particle"] = np.log1p(out["oil_particle"].clip(lower=0))
    return out


def add_shift_dummies(df: pd.DataFrame) -> pd.DataFrame:
    out = df.copy()
    out["shift_1"] = (out["shift"] == 1).astype(np.int8)
    out["shift_2"] = (out["shift"] == 2).astype(np.int8)
    return out.drop(columns=["shift"])


@dataclass
class FeatureBundle:
    X_train: pd.DataFrame
    X_test: pd.DataFrame
    y_train: np.ndarray
    y_test: np.ndarray
    feature_names: list[str]
    all_feature_names: list[str]
    mi_scores: pd.DataFrame


def _fit_clip_bounds(X: pd.DataFrame, cols: list[str]) -> dict[str, tuple[float, float]]:
    bounds = {}
    for col in cols:
        low, high = X[col].quantile([0.01, 0.99])
        bounds[col] = (float(low), float(high))
    return bounds


def _apply_clip(X: pd.DataFrame, bounds: dict[str, tuple[float, float]]) -> pd.DataFrame:
    out = X.copy()
    for col, (low, high) in bounds.items():
        out[col] = out[col].clip(low, high)
    return out


def _drop_high_correlation(
    X: pd.DataFrame, scores: pd.Series, threshold: float = 0.985
) -> tuple[list[str], list[tuple[str, str]]]:
    corr = X.corr().abs()
    upper = corr.where(np.triu(np.ones(corr.shape), k=1).astype(bool))
    dropped: list[str] = []
    pairs: list[tuple[str, str]] = []
    for col in upper.columns:
        partners = upper.index[upper[col] > threshold].tolist()
        for partner in partners:
            if partner in dropped or col in dropped:
                continue
            weaker = col if scores.get(col, 0) < scores.get(partner, 0) else partner
            if weaker not in dropped:
                dropped.append(weaker)
                pairs.append((partner, col))
    return [c for c in X.columns if c not in dropped], pairs


def build_features(
    train: pd.DataFrame, test: pd.DataFrame, top_k: int = 18
) -> FeatureBundle:
    y_train = train[cfg.TARGET].to_numpy()
    y_test = test[cfg.TARGET].to_numpy()

    train_eng = add_shift_dummies(engineer_features(train))
    test_eng = add_shift_dummies(engineer_features(test))

    candidate_cols = [c for c in train_eng.columns if c not in cfg.ID_COLUMNS + [cfg.TARGET]]
    X_train = train_eng[candidate_cols].copy()
    X_test = test_eng[candidate_cols].copy()

    # 截尾边界与中位数只在训练集上估计。
    bounds = _fit_clip_bounds(X_train, candidate_cols)
    X_train = _apply_clip(X_train, bounds)
    X_test = _apply_clip(X_test, bounds)
    medians = X_train.median(numeric_only=True)
    X_train = X_train.fillna(medians)
    X_test = X_test.fillna(medians)

    mi = mutual_info_classif(
        X_train, y_train, discrete_features=False,
        n_neighbors=5, random_state=cfg.RANDOM_STATE,
    )
    scores = pd.Series(mi, index=X_train.columns).sort_values(ascending=False)
    after_corr, corr_pairs = _drop_high_correlation(X_train, scores, threshold=0.985)
    ranked = scores.loc[[c for c in scores.index if c in after_corr]]
    selected = ranked.head(top_k).index.tolist()
    selected = [c for c in X_train.columns if c in selected]

    mi_table = pd.DataFrame({
        "feature": scores.index,
        "mutual_info": scores.values,
        "selected": [f in selected for f in scores.index],
    })
    mi_table.to_csv(cfg.TABLE_DIR / "feature_selection_mi.csv", index=False, encoding="utf-8-sig")

    meta = {
        "top_k": top_k,
        "candidate_count": len(candidate_cols),
        "selected_count": len(selected),
        "selected_features": selected,
        "correlation_pruned_pairs": corr_pairs,
        "clip_bounds": {k: list(v) for k, v in bounds.items()},
        "medians": {k: float(v) for k, v in medians.items()},
    }
    with open(cfg.TABLE_DIR / "feature_metadata.json", "w", encoding="utf-8") as f:
        json.dump(meta, f, ensure_ascii=False, indent=2)

    return FeatureBundle(
        X_train=X_train[selected],
        X_test=X_test[selected],
        y_train=y_train,
        y_test=y_test,
        feature_names=selected,
        all_feature_names=candidate_cols,
        mi_scores=mi_table,
    )


def save_bundle(bundle: FeatureBundle) -> None:
    payload = {
        "X_train": bundle.X_train,
        "X_test": bundle.X_test,
        "y_train": bundle.y_train,
        "y_test": bundle.y_test,
        "feature_names": bundle.feature_names,
        "all_feature_names": bundle.all_feature_names,
        "mi_scores": bundle.mi_scores,
    }
    joblib.dump(payload, cfg.PROCESSED_DIR / "features_bundle.joblib")


def load_bundle() -> FeatureBundle:
    payload = joblib.load(cfg.PROCESSED_DIR / "features_bundle.joblib")
    return FeatureBundle(**payload)


def main() -> None:
    train = pd.read_csv(cfg.TRAIN_PATH, encoding="utf-8-sig", parse_dates=["timestamp"])
    test = pd.read_csv(cfg.TEST_PATH, encoding="utf-8-sig", parse_dates=["timestamp"])
    bundle = build_features(train, test)
    save_bundle(bundle)
    print(f"[特征工程] 候选特征 {len(bundle.all_feature_names)} 个，"
          f"筛选后保留 {len(bundle.feature_names)} 个")
    print("入选特征：" + "、".join(bundle.feature_names))


if __name__ == "__main__":
    main()
