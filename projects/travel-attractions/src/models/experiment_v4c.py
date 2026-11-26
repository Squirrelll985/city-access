"""XGBoost tuning + ablation on the v4 feature set."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import StratifiedKFold, train_test_split
from xgboost import XGBClassifier

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.experiment_v4b import build_v4  # noqa: E402
from src.models.train import load_data  # noqa: E402


def fit_eval(X, y, tr, va, te, **kw):
    m = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                      random_state=RANDOM_STATE, n_jobs=-1, eval_metric="mlogloss", **kw)
    sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    m.fit(X[tr], y[tr], sample_weight=sw)
    vp = m.predict_proba(X[va])
    tp = m.predict_proba(X[te])
    return m, vp, tp


def main():
    df, X, feats, base_cols = build_v4(load_data())
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    base = dict(n_estimators=700, learning_rate=0.03, max_depth=5, subsample=0.85,
                colsample_bytree=0.8, reg_lambda=1.0, min_child_weight=1)
    m, vp, tp = fit_eval(X, y, tr, va, te, **base)
    print("base val", round(f1_score(y[va], vp.argmax(1), average="macro"), 4),
          "test", round(f1_score(y[te], tp.argmax(1), average="macro"), 4))

    # random search on validation
    rng = np.random.default_rng(42)
    best = (-1, None, None, None)
    for i in range(30):
        kw = dict(
            n_estimators=int(rng.choice([600, 800, 1000, 1200])),
            learning_rate=float(rng.choice([0.015, 0.02, 0.03])),
            max_depth=int(rng.choice([3, 4, 5, 6])),
            subsample=float(rng.choice([0.75, 0.85, 0.95])),
            colsample_bytree=float(rng.choice([0.55, 0.7, 0.85])),
            reg_lambda=float(rng.choice([0.5, 1.0, 3.0])),
            min_child_weight=int(rng.choice([1, 3, 5])),
        )
        _, vp, tp = fit_eval(X, y, tr, va, te, **kw)
        f = f1_score(y[va], vp.argmax(1), average="macro")
        if f > best[0]:
            best = (f, kw, tp, vp)
            print("new best", round(f, 4), kw)
    f, kw, tp, vp = best
    print("BEST val", round(f, 4), kw)
    print("BEST test", round(f1_score(y[te], tp.argmax(1), average="macro"), 4),
          "acc", round(accuracy_score(y[te], tp.argmax(1)), 4))

    # 5-fold CV with best params
    cv = StratifiedKFold(5, shuffle=True, random_state=RANDOM_STATE)
    scores = []
    for a, b in cv.split(X, y):
        m = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                          random_state=RANDOM_STATE, n_jobs=-1, eval_metric="mlogloss", **kw)
        sw = np.array([len(y[a]) / (3 * max(1, np.sum(y[a] == c))) for c in range(3)])[y[a]]
        m.fit(X[a], y[a], sample_weight=sw)
        scores.append(f1_score(y[b], m.predict(X[b]), average="macro"))
    print("CV", round(float(np.mean(scores)), 4), "+-", round(float(np.std(scores)), 4),
          [round(s, 3) for s in scores])

    # ablation: drop link flags, text blocks
    def drop(prefixes):
        keep = [i for i, f in enumerate(feats) if not any(f.startswith(p) for p in prefixes)]
        return X[:, keep], len(keep)

    for label, prefixes in [("no link flags", ["has_wiki", "has_qid"]),
                            ("no name/char SVD", ["name_svd_", "char_svd_"]),
                            ("no text SVD", ["text_svd_", "name_svd_", "char_svd_"])]:
        Xa, d = drop(prefixes)
        m, vp, tp = fit_eval(Xa, y, tr, va, te, **kw)
        print(label, "dims", d, "val", round(f1_score(y[va], vp.argmax(1), average="macro"), 4),
              "test", round(f1_score(y[te], tp.argmax(1), average="macro"), 4))


if __name__ == "__main__":
    main()
