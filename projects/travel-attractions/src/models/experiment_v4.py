"""Quick experiments for improving the 3-tier popularity model."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
import pandas as pd
from lightgbm import LGBMClassifier, LGBMRegressor
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import StratifiedKFold, train_test_split

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.train import build_features, load_data  # noqa: E402


def report(name, y, pred):
    print(f"{name:28s} acc={accuracy_score(y, pred):.4f}  macroF1={f1_score(y, pred, average='macro'):.4f}")


def main():
    df = load_data()
    df, Xnum, Xcat, num_cols, cat_cols, enc, scaler, tfidf, svd, feats = build_features(df)
    X = np.c_[Xnum, Xcat]
    y = df.tier.values
    pct = df.pop_pct.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    # baseline
    clf = LGBMClassifier(n_estimators=700, learning_rate=0.03, num_leaves=31, max_depth=-1,
                         min_child_samples=20, subsample=0.85, colsample_bytree=0.85,
                         reg_lambda=1.0, class_weight="balanced", random_state=RANDOM_STATE,
                         n_jobs=-1, verbose=-1)
    clf.fit(X[tr], y[tr])
    p = clf.predict_proba(X[te])
    report("LGBM classifier", y[te], p.argmax(1))

    # regression on the continuous percentile
    reg = LGBMRegressor(n_estimators=900, learning_rate=0.025, num_leaves=31,
                        min_child_samples=20, subsample=0.85, colsample_bytree=0.85,
                        reg_lambda=1.0, random_state=RANDOM_STATE, n_jobs=-1, verbose=-1)
    reg.fit(X[tr], pct[tr], eval_set=[(X[va], pct[va])])
    rp = np.clip(reg.predict(X[te]), 0, 1)
    pred = (rp >= 0.5).astype(int) + (rp >= 0.8).astype(int)
    report("LGBM reg pct 0.5/0.8", y[te], pred)

    # tune thresholds on validation
    rv = np.clip(reg.predict(X[va]), 0, 1)
    best = (-1, None)
    for t1 in np.arange(0.30, 0.71, 0.01):
        for t2 in np.arange(0.65, 0.96, 0.01):
            if t2 <= t1:
                continue
            pr = (rv >= t1).astype(int) + (rv >= t2).astype(int)
            f = f1_score(y[va], pr, average="macro")
            if f > best[0]:
                best = (f, (t1, t2))
    t1, t2 = best[1]
    pred = (rp >= t1).astype(int) + (rp >= t2).astype(int)
    print("best val thresholds", round(t1, 2), round(t2, 2), "valF1", round(best[0], 4))
    report("LGBM reg tuned", y[te], pred)

    # two binary classifiers
    p1 = LGBMClassifier(n_estimators=600, learning_rate=0.03, num_leaves=31,
                        subsample=0.85, colsample_bytree=0.85, class_weight="balanced",
                        random_state=RANDOM_STATE, n_jobs=-1, verbose=-1)
    p2 = LGBMClassifier(n_estimators=600, learning_rate=0.03, num_leaves=31,
                        subsample=0.85, colsample_bytree=0.85, class_weight="balanced",
                        random_state=RANDOM_STATE, n_jobs=-1, verbose=-1)
    p1.fit(X[tr], (pct[tr] >= 0.5).astype(int))
    p2.fit(X[tr], (pct[tr] >= 0.8).astype(int))
    q1 = p1.predict_proba(X[te])[:, 1]
    q2 = p2.predict_proba(X[te])[:, 1]
    pred = (q1 >= 0.5).astype(int) + (q2 >= 0.5).astype(int)
    report("two binary 0.5", y[te], pred)
    pred = (q1 >= 0.5).astype(int) + (np.minimum(q2, q1) >= 0.5).astype(int)
    report("two binary monotone", y[te], pred)

    # blend classifier probs with regression-derived soft labels
    soft = np.clip(np.c_[1 - rp, np.minimum(rp, 1 - rp) * 0 + 0, rp], 0, 1)

    # 5-fold CV on train+val for regression thresholds (honest-ish)
    cv = StratifiedKFold(5, shuffle=True, random_state=RANDOM_STATE)
    scores = []
    for a, b in cv.split(X[tr], y[tr]):
        m = LGBMRegressor(n_estimators=700, learning_rate=0.03, num_leaves=31,
                          subsample=0.85, colsample_bytree=0.85, random_state=RANDOM_STATE,
                          n_jobs=-1, verbose=-1)
        m.fit(X[a], pct[a])
        pp = np.clip(m.predict(X[b]), 0, 1)
        pr = (pp >= 0.5).astype(int) + (pp >= 0.8).astype(int)
        scores.append(f1_score(y[b], pr, average="macro"))
    print("reg 5fold CV", round(float(np.mean(scores)), 4), "+-", round(float(np.std(scores)), 4), scores)


if __name__ == "__main__":
    main()
