"""GraphSAGE + ensemble on the v4 feature set."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
import torch
import torch.nn.functional as F
from lightgbm import LGBMClassifier
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import train_test_split
from xgboost import XGBClassifier

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.experiment_v4b import build_v4  # noqa: E402
from src.models.gnn import GraphSAGE  # noqa: E402
from src.models.train import build_graph, load_data, train_torch_model  # noqa: E402


def main():
    df, X, feats, _ = build_v4(load_data())
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    xgb = XGBClassifier(objective="multi:softprob", num_class=3, tree_method="hist",
                        n_estimators=800, learning_rate=0.015, max_depth=4,
                        subsample=0.95, colsample_bytree=0.7, reg_lambda=3.0,
                        min_child_weight=3, random_state=RANDOM_STATE, n_jobs=-1,
                        eval_metric="mlogloss")
    sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    xgb.fit(X[tr], y[tr], sample_weight=sw)
    xp = xgb.predict_proba(X[te])
    xv = xgb.predict_proba(X[va])
    print("XGB test", round(f1_score(y[te], xp.argmax(1), average="macro"), 4))

    lgb = LGBMClassifier(n_estimators=800, learning_rate=0.025, num_leaves=31,
                         min_child_samples=15, subsample=0.85, colsample_bytree=0.8,
                         reg_lambda=1.0, class_weight="balanced", random_state=RANDOM_STATE,
                         n_jobs=-1, verbose=-1)
    lgb.fit(X[tr], y[tr])
    lp = lgb.predict_proba(X[te])
    lv = lgb.predict_proba(X[va])
    print("LGBM test", round(f1_score(y[te], lp.argmax(1), average="macro"), 4))

    Xt = torch.tensor(X, dtype=torch.float32)
    yt = torch.tensor(y, dtype=torch.long)

    def sage_run(tag, edges):
        torch.manual_seed(RANDOM_STATE)
        model = GraphSAGE(X.shape[1], 128, 3, dropout=0.3)
        m, pte, pred, res, hist, _ = train_torch_model(model, Xt, edges, yt, tr, va, te)
        m.eval()
        with torch.no_grad():
            out, _ = m(Xt, edges)
            pall = F.softmax(out, dim=1).numpy()
        pv = pall[va]
        print(tag, "test", round(f1_score(y[te], pte.argmax(1), average="macro"), 4),
              "acc", round(accuracy_score(y[te], pte.argmax(1)), 4))
        return pall[te], pv

    edges_all = build_graph(df, X)
    sp, sv = sage_run("SAGE all edges", edges_all)
    edges_sp = build_graph(df, X, k_cat=0)
    sp2, sv2 = sage_run("SAGE spatial", edges_sp)

    # blend selection on validation
    for name, (sp_, sv_) in [("all", (sp, sv)), ("spatial", (sp2, sv2))]:
        for w in [0.15, 0.25, 0.35, 0.45, 0.55]:
            bv = (1 - w) * xv + w * sv_
            bt = (1 - w) * xp + w * sp_
            print(f"blend {name} w={w:.2f} val={f1_score(y[va], bv.argmax(1), average='macro'):.4f} "
                  f"test={f1_score(y[te], bt.argmax(1), average='macro'):.4f}")

    # three-way: xgb + lgb + sage, small grid
    best = (-1, None)
    for wl in [0.0, 0.1, 0.2, 0.3]:
        for ws in [0.2, 0.3, 0.4, 0.5]:
            if wl + ws >= 1:
                continue
            wx = 1 - wl - ws
            bv = wx * xv + wl * lv + ws * sv
            f = f1_score(y[va], bv.argmax(1), average="macro")
            if f > best[0]:
                best = (f, (wx, wl, ws))
    wx, wl, ws = best[1]
    bt = wx * xp + wl * lp + ws * sp
    print("3-way best", best[1], "val", round(best[0], 4),
          "test", round(f1_score(y[te], bt.argmax(1), average="macro"), 4),
          "acc", round(accuracy_score(y[te], bt.argmax(1)), 4))


if __name__ == "__main__":
    main()
