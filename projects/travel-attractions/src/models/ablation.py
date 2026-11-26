"""Edge-type ablation for the graph models (used in the report)."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
import pandas as pd
import torch
from sklearn.model_selection import train_test_split

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import OUT_TAB, RANDOM_STATE  # noqa: E402
from src.models.gnn import GAT, GraphSAGE, add_self_loops  # noqa: E402
from src.models.train import build_features, build_graph, load_data, train_torch_model  # noqa: E402


def main():
    df = load_data()
    df, Xnum, Xcat, num_cols, cat_cols, enc, scaler, tfidf, svd, feats = build_features(df)
    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)
    X = torch.tensor(np.c_[Xnum, Xcat].astype(np.float32))
    yt = torch.tensor(y, dtype=torch.long)
    rows = []
    for kind, kw in [("none", None), ("spatial", dict(k_spatial=8, k_cat=0, k_sem=0)),
                     ("category", dict(k_spatial=0, k_cat=5, k_sem=0)),
                     ("semantic", dict(k_spatial=0, k_cat=0, k_sem=8)),
                     ("all", dict(k_spatial=7, k_cat=3, k_sem=5))]:
        e = add_self_loops(torch.zeros((2, 0), dtype=torch.long), len(df)) if kw is None else build_graph(df, Xnum, **kw)
        for name, model in [("GAT", GAT(X.shape[1], 48, 3, heads=2, dropout=0.35)),
                            ("GraphSAGE", GraphSAGE(X.shape[1], 96, 3, dropout=0.3))]:
            _, _, _, res, _, _ = train_torch_model(model, X, e, yt, tr, va, te,
                                                   epochs=220, lr=0.003, wd=1e-3, patience=45)
            rows.append({"edges": kind, "model": name, "n_edges": int(e.shape[1]),
                         "macro_f1": res["macro_f1"], "accuracy": res["accuracy"],
                         "auc": res["auc_ovr"]})
    out = pd.DataFrame(rows)
    out.to_csv(OUT_TAB / "edge_ablation.csv", index=False, encoding="utf-8-sig")
    print(out.to_string(index=False))


if __name__ == "__main__":
    main()
