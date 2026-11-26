"""CatBoost + XGBoost blend on v4 features."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
from catboost import CatBoostClassifier
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from xgboost import XGBClassifier

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.experiment_v4b import build_v4  # noqa: E402
from src.models.train import load_data  # noqa: E402

XGB_PARAMS = dict(n_estimators=800, learning_rate=0.015, max_depth=4, subsample=0.95,
                  colsample_bytree=0.7, reg_lambda=3.0, min_child_weight=3)


def main():
    df, X, feats, _ = build_v4(load_data())
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    xgb = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                        random_state=RANDOM_STATE, n_jobs=-1, eval_metric="mlogloss", **XGB_PARAMS)
    xgb.fit(X[tr], y[tr], sample_weight=sw)
    keep = np.argsort(xgb.feature_importances_)[::-1][:100]
    xgb2 = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                         random_state=RANDOM_STATE, n_jobs=-1, eval_metric="mlogloss", **XGB_PARAMS)
    xgb2.fit(X[tr][:, keep], y[tr], sample_weight=sw)
    xv, xt = xgb2.predict_proba(X[va][:, keep]), xgb2.predict_proba(X[te][:, keep])
    print("XGB", round(f1_score(y[va], xv.argmax(1), average="macro"), 4),
          round(f1_score(y[te], xt.argmax(1), average="macro"), 4))

    cats = []
    for seed in [42, 7, 123]:
        c = CatBoostClassifier(iterations=800, learning_rate=0.03, depth=6, l2_leaf_reg=3,
                               loss_function="MultiClass", auto_class_weights="Balanced",
                               random_seed=seed, verbose=False, thread_count=-1,
                               allow_writing_files=False)
        c.fit(X[tr], y[tr])
        cats.append(c)
    cvp = np.mean([c.predict_proba(X[va]) for c in cats], axis=0)
    ctp = np.mean([c.predict_proba(X[te]) for c in cats], axis=0)
    print("CAT seed3", round(f1_score(y[va], cvp.argmax(1), average="macro"), 4),
          round(f1_score(y[te], ctp.argmax(1), average="macro"), 4),
          round(accuracy_score(y[te], ctp.argmax(1)), 4))

    best = (-1, None)
    for w in np.arange(0.0, 0.71, 0.05):
        bv = (1 - w) * xv + w * cvp
        b = (1 - w) * xt + w * ctp
        f = f1_score(y[va], bv.argmax(1), average="macro")
        if f > best[0]:
            best = (f, w)
    w = best[1]
    bt = (1 - w) * xt + w * ctp
    print("blend best", round(w, 2), "val", round(best[0], 4),
          "test", round(f1_score(y[te], bt.argmax(1), average="macro"), 4),
          "acc", round(accuracy_score(y[te], bt.argmax(1)), 4))


if __name__ == "__main__":
    main()
