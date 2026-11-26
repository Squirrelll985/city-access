"""Seed ensemble, class weights, thresholds, feature selection for XGB v4."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from xgboost import XGBClassifier

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.experiment_v4b import build_v4  # noqa: E402
from src.models.train import load_data  # noqa: E402

PARAMS = dict(n_estimators=800, learning_rate=0.015, max_depth=4, subsample=0.95,
              colsample_bytree=0.7, reg_lambda=3.0, min_child_weight=3)


def fit(X, y, tr, seed=42, weights="inv", **kw):
    m = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                      random_state=seed, n_jobs=-1, eval_metric="mlogloss", **kw)
    if weights == "inv":
        sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    elif weights == "sqrt":
        sw = np.sqrt(np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)]))[y[tr]]
    else:
        sw = None
    m.fit(X[tr], y[tr], sample_weight=sw)
    return m


def main():
    df, X, feats, _ = build_v4(load_data())
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    for w in ["inv", "sqrt", "none"]:
        m = fit(X, y, tr, weights=w, **PARAMS)
        vp, tp = m.predict_proba(X[va]), m.predict_proba(X[te])
        print(w, "val", round(f1_score(y[va], vp.argmax(1), average="macro"), 4),
              "test", round(f1_score(y[te], tp.argmax(1), average="macro"), 4))

    # seed ensemble
    vps, tps = [], []
    for s in [42, 7, 123, 2024, 3407]:
        m = fit(X, y, tr, seed=s, **PARAMS)
        vps.append(m.predict_proba(X[va])); tps.append(m.predict_proba(X[te]))
    vp, tp = np.mean(vps, axis=0), np.mean(tps, axis=0)
    print("seed5 val", round(f1_score(y[va], vp.argmax(1), average="macro"), 4),
          "test", round(f1_score(y[te], tp.argmax(1), average="macro"), 4),
          "acc", round(accuracy_score(y[te], tp.argmax(1)), 4))

    # class multipliers tuned on validation
    best = (-1, None)
    for w1 in np.arange(0.7, 1.31, 0.05):
        for w2 in np.arange(0.7, 1.31, 0.05):
            ww = np.array([1.0, w1, w2])
            pr = (vp * ww).argmax(1)
            f = f1_score(y[va], pr, average="macro")
            if f > best[0]:
                best = (f, (1.0, w1, w2))
    ww = np.array(best[1])
    print("mult best", tuple(round(x, 2) for x in ww), "val", round(best[0], 4),
          "test", round(f1_score(y[te], (tp * ww).argmax(1), average="macro"), 4))

    # feature importance selection
    m = fit(X, y, tr, **PARAMS)
    imp = m.feature_importances_
    order = np.argsort(imp)[::-1]
    for k in [40, 60, 80, 100, 120]:
        keep = order[:k]
        mk = fit(X[:, keep], y, tr, **PARAMS)
        vpk, tpk = mk.predict_proba(X[va][:, keep]), mk.predict_proba(X[te][:, keep])
        print("top", k, "val", round(f1_score(y[va], vpk.argmax(1), average="macro"), 4),
              "test", round(f1_score(y[te], tpk.argmax(1), average="macro"), 4))


if __name__ == "__main__":
    main()
