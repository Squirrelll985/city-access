"""Train and evaluate the popularity-tier models.

Models
------
* LightGBM on tabular + TF-IDF/SVD text features (baseline)
* MLP with the same features (no graph)
* GCN and GAT on a spatial/semantic attraction graph (extension)

The target has three ordered tiers defined *within each city* by the
popularity proxy (QRank or Wikidata sitelinks): 0 = 普通, 1 = 值得去,
2 = 必去.  All metrics are reported on a held-out 20% test split; LightGBM is
additionally evaluated with 5-fold cross-validation.
"""
from __future__ import annotations

import json
import sys
import time
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
import numpy as np
import pandas as pd
import seaborn as sns
import torch
import torch.nn.functional as F
from lightgbm import LGBMClassifier
from scipy.spatial import cKDTree
from sklearn.compose import ColumnTransformer
from sklearn.decomposition import TruncatedSVD
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import (accuracy_score, classification_report,
                             confusion_matrix, f1_score, roc_auc_score)
from sklearn.model_selection import StratifiedKFold, train_test_split
from sklearn.preprocessing import OneHotEncoder, StandardScaler

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_PROC, OUT_FIG, OUT_MODEL, OUT_TAB, RANDOM_STATE  # noqa: E402
from src.models.gnn import (GAT, GCN, MLP, GraphSAGE, add_self_loops,
                            normalize_adj)  # noqa: E402

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False
sns.set_theme(style="whitegrid", font="Microsoft YaHei")
PALETTE = ["#2E86AB", "#F18F01", "#C73E1D", "#3B1F2B", "#6BAA75"]
TIER_NAMES = ["普通", "值得去", "必去"]


# --------------------------------------------------------------------------- #
def load_data() -> pd.DataFrame:
    df = pd.read_csv(DATA_PROC / "attractions.csv")
    df = df[df.tier.notna()].copy()
    df["tier"] = df.tier.astype(int)
    df["desc"] = df.desc.fillna("").astype(str)
    df["desc_len"] = df.desc.str.len()
    # density features
    for city, grp in df.groupby("city"):
        lat0 = np.radians(grp.lat.mean())
        xy = np.c_[grp.lon * 111.32 * np.cos(lat0), grp.lat * 110.57]
        tree = cKDTree(xy)
        for radius, name in [(0.3, "dens_300m"), (1.0, "dens_1km")]:
            counts = np.array([len(tree.query_ball_point(p, radius)) - 1 for p in xy])
            df.loc[grp.index, name] = counts
        df.loc[grp.index, "cat_rarity"] = 1 - grp.category.map(
            grp.category.value_counts(normalize=True))
    df[["dens_300m", "dens_1km", "cat_rarity"]] = df[["dens_300m", "dens_1km", "cat_rarity"]].fillna(0)
    return df.reset_index(drop=True)


def build_features(df: pd.DataFrame):
    df = df.copy()
    df["log_price"] = np.log1p(df.price_eur.fillna(0))
    df["has_price"] = df.price_eur.notna().astype(int)
    df["is_free"] = (df.price_eur.fillna(-1) == 0).astype(int)
    df["log_desc"] = np.log1p(df.desc_len)
    df["open_duration"] = ((df.close_min - df.open_min) / 60).clip(1, 16)
    df["log_dist"] = np.log1p(df.dist_center_km)
    df["log_dens300"] = np.log1p(df.dens_300m)
    df["log_dens1k"] = np.log1p(df.dens_1km)
    df["log_arrivals_pc"] = np.log1p(df.arrivals_per_capita)
    df["log_gdp"] = np.log1p(df.gdp_pc_usd)
    df["log_homicide"] = np.log1p(df.homicide.fillna(df.homicide.median()))
    df["lat_rel"] = (df.lat - df.groupby("city").lat.transform("mean")) * 110.57
    df["lon_rel"] = (df.lon - df.groupby("city").lon.transform("mean")) * 111.32 * np.cos(np.radians(df.lat))
    num_cols = ["log_price", "has_price", "is_free", "log_desc", "hours_known",
                "open_duration", "log_dist", "log_dens300", "log_dens1k",
                "cat_rarity", "log_arrivals_pc", "log_gdp", "price_level",
                "log_homicide", "temp_annual", "precip_annual", "lat_rel", "lon_rel"]
    for c in num_cols:
        df[c] = pd.to_numeric(df[c], errors="coerce").fillna(df[c].median())

    tfidf = TfidfVectorizer(max_features=4000, min_df=2, stop_words="english",
                            ngram_range=(1, 2), sublinear_tf=True)
    Xtxt = tfidf.fit_transform(df.desc)
    n_svd = min(24, max(2, Xtxt.shape[1] - 1))
    svd = TruncatedSVD(n_components=n_svd, random_state=RANDOM_STATE)
    Xsvd = svd.fit_transform(Xtxt)
    text_cols = [f"text_svd_{i}" for i in range(n_svd)]
    df[text_cols] = Xsvd

    cat_cols = ["category", "city"]
    df["category"] = df.category.fillna("landmark")
    df["city"] = df.city.fillna("unknown")
    scaler = StandardScaler()
    Xnum = scaler.fit_transform(df[num_cols + text_cols])
    enc = OneHotEncoder(handle_unknown="ignore", sparse_output=False)
    Xcat = enc.fit_transform(df[cat_cols])
    feats = num_cols + text_cols + list(enc.get_feature_names_out(cat_cols))
    return df, Xnum, Xcat, num_cols + text_cols, cat_cols, enc, scaler, tfidf, svd, feats


def build_graph(df: pd.DataFrame, Xfeat: np.ndarray, k_spatial: int = 7, k_cat: int = 3,
                k_sem: int = 0):
    edges = set()
    for city, grp in df.groupby("city"):
        idx = grp.index.to_numpy()
        lat0 = np.radians(grp.lat.mean())
        xy = np.c_[grp.lon * 111.32 * np.cos(lat0), grp.lat * 110.57]
        tree = cKDTree(xy)
        k = min(k_spatial, len(grp) - 1)
        if k > 0:
            dist, nb = tree.query(xy, k=k + 1)
            for i in range(len(grp)):
                for d, j in zip(dist[i][1:], nb[i][1:]):
                    if d <= 1.5:
                        a, b = idx[i], idx[j]
                        edges.add((min(a, b), max(a, b)))
        for cat, sub in grp.groupby("category"):
            if len(sub) < 2:
                continue
            sub_idx = sub.index.to_numpy()
            xy2 = np.c_[sub.lon * 111.32 * np.cos(lat0), sub.lat * 110.57]
            kk = min(k_cat, len(sub) - 1)
            if kk <= 0:
                continue
            dist, nb = cKDTree(xy2).query(xy2, k=kk + 1)
            for i in range(len(sub)):
                for d, j in zip(dist[i][1:], nb[i][1:]):
                    if d <= 2.0:
                        a, b = sub_idx[i], sub_idx[j]
                        edges.add((min(a, b), max(a, b)))

    # semantic kNN: connect attractions that look alike even across cities
    from sklearn.neighbors import NearestNeighbors
    kk = min(k_sem, len(Xfeat) - 1)
    if kk > 0:
        nn = NearestNeighbors(n_neighbors=kk + 1, metric="cosine").fit(Xfeat)
        _, nbr = nn.kneighbors(Xfeat)
        for i in range(len(Xfeat)):
            for j in nbr[i][1:]:
                a, b = int(i), int(j)
                edges.add((min(a, b), max(a, b)))

    e = np.array(sorted(edges), dtype=np.int64).T if edges else np.zeros((2, 0), dtype=np.int64)
    src = np.concatenate([e[0], e[1]])
    dst = np.concatenate([e[1], e[0]])
    return torch.tensor(np.stack([src, dst]), dtype=torch.long)


# --------------------------------------------------------------------------- #
def metrics(y_true, prob, pred) -> dict:
    out = {
        "accuracy": accuracy_score(y_true, pred),
        "macro_f1": f1_score(y_true, pred, average="macro"),
        "weighted_f1": f1_score(y_true, pred, average="weighted"),
    }
    try:
        out["auc_ovr"] = roc_auc_score(y_true, prob, multi_class="ovr", average="macro")
    except ValueError:
        out["auc_ovr"] = np.nan
    return out


def train_lightgbm(df, Xnum, Xcat, feats, tr, va, te):
    X = np.c_[Xnum, Xcat]
    model = LGBMClassifier(
        n_estimators=700, learning_rate=0.03, num_leaves=31, max_depth=-1,
        min_child_samples=20, subsample=0.85, colsample_bytree=0.85,
        reg_lambda=1.0, class_weight="balanced", random_state=RANDOM_STATE,
        n_jobs=-1, verbose=-1,
    )
    model.fit(pd.DataFrame(X[tr], columns=feats), df.tier.values[tr],
              eval_set=[(pd.DataFrame(X[va], columns=feats), df.tier.values[va])],
              eval_metric="multi_logloss",
              callbacks=[])
    prob = model.predict_proba(pd.DataFrame(X[te], columns=feats))
    pred = prob.argmax(1)
    res = metrics(df.tier.values[te], prob, pred)
    return model, prob, pred, res


def train_torch_model(model, X, edge_index, y, tr, va, te, use_adj=False,
                      epochs=300, lr=0.005, wd=5e-4, patience=60):
    torch.manual_seed(RANDOM_STATE)
    opt = torch.optim.Adam(model.parameters(), lr=lr, weight_decay=wd)
    y_np = y.cpu().numpy()
    weights = torch.tensor(
        [len(y_np[tr]) / (3 * max(1, np.sum(y_np[tr] == c))) for c in range(3)],
        dtype=torch.float32)
    loss_fn = torch.nn.CrossEntropyLoss(weight=weights)
    adj = normalize_adj(edge_index, len(y)) if use_adj else None
    best = {"f1": -1, "state": None, "epoch": 0}
    history = []
    for ep in range(epochs):
        model.train()
        opt.zero_grad()
        out, _ = model(X, adj if use_adj else edge_index)
        loss = loss_fn(out[tr], y[tr])
        loss.backward()
        opt.step()
        model.eval()
        with torch.no_grad():
            out, _ = model(X, adj if use_adj else edge_index)
            pred = out.argmax(1).cpu().numpy()
            val_f1 = f1_score(y[va].cpu().numpy(), pred[va], average="macro")
            train_loss = loss.item()
        history.append((ep, train_loss, val_f1))
        if val_f1 > best["f1"] + 1e-4:
            best = {"f1": val_f1, "state": {k: v.clone() for k, v in model.state_dict().items()},
                    "epoch": ep}
        elif ep - best["epoch"] > patience:
            break
    model.load_state_dict(best["state"])
    model.eval()
    with torch.no_grad():
        out, att = model(X, adj if use_adj else edge_index)
        prob = F.softmax(out, dim=1).cpu().numpy()
        pred = prob.argmax(1)
    res = metrics(y[te].cpu().numpy(), prob[te], pred[te])
    res["best_epoch"] = best["epoch"]
    return model, prob[te], pred[te], res, history, att


def main():
    t0 = time.time()
    df = load_data()
    print("rows", len(df), "cities", df.city.nunique())
    print(df.groupby("city").tier.value_counts().unstack(fill_value=0).to_string())
    df, Xnum, Xcat, num_cols, cat_cols, enc, scaler, tfidf, svd, feats = build_features(df)
    print("feature dims", Xnum.shape, Xcat.shape)

    y = df.tier.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)

    results = {}
    # ---------------- LightGBM ----------------
    lgb_model, lgb_prob, lgb_pred, lgb_res = train_lightgbm(
        df, Xnum, Xcat, feats, tr, va, te)
    results["LightGBM"] = lgb_res
    print("LightGBM", lgb_res)

    # 5-fold CV for the baseline
    Xall = np.c_[Xnum, Xcat]
    cv = StratifiedKFold(5, shuffle=True, random_state=RANDOM_STATE)
    cv_scores = []
    for k, (a, b) in enumerate(cv.split(Xall, y)):
        m = LGBMClassifier(n_estimators=500, learning_rate=0.03, num_leaves=31,
                           class_weight="balanced", random_state=RANDOM_STATE + k,
                           n_jobs=-1, verbose=-1)
        m.fit(pd.DataFrame(Xall[a], columns=feats), y[a])
        p = m.predict(pd.DataFrame(Xall[b], columns=feats))
        cv_scores.append(f1_score(y[b], p, average="macro"))
    results["LightGBM_CV"] = {"macro_f1_mean": float(np.mean(cv_scores)),
                              "macro_f1_std": float(np.std(cv_scores))}
    print("CV", results["LightGBM_CV"])

    # ---------------- neural models ----------------
    Xfull = np.c_[Xnum, Xcat].astype(np.float32)
    Xt = torch.tensor(Xfull)
    yt = torch.tensor(y, dtype=torch.long)
    edge_index = build_graph(df, Xnum)
    print("edges", edge_index.shape[1])
    edge_no = add_self_loops(torch.zeros((2, 0), dtype=torch.long), len(df))

    def run(name, model, use_adj=False, edges=edge_index):
        print("training", name)
        m, prob, pred, res, hist, att = train_torch_model(
            model, Xt, edges, yt, tr, va, te, use_adj=use_adj)
        results[name] = res
        print(name, {k: round(v, 4) if isinstance(v, float) else v for k, v in res.items()})
        return m, prob, pred, res, hist, att

    mlp, mlp_prob, mlp_pred, mlp_res, mlp_hist, _ = run(
        "MLP", MLP(Xfull.shape[1], 128, 3, dropout=0.3))
    gcn, gcn_prob, gcn_pred, gcn_res, gcn_hist, _ = run(
        "GCN", GCN(Xfull.shape[1], 128, 3, dropout=0.3), use_adj=True)
    sage, sage_prob, sage_pred, sage_res, sage_hist, _ = run(
        "GraphSAGE", GraphSAGE(Xfull.shape[1], 128, 3, dropout=0.3))
    gat, gat_prob, gat_pred, gat_res, gat_hist, gat_att = run(
        "GAT", GAT(Xfull.shape[1], 64, 3, heads=4, dropout=0.3))
    ggat, ggat_prob, ggat_pred, ggat_res, ggat_hist, _ = run(
        "GatedGAT", GAT(Xfull.shape[1], 48, 3, heads=2, dropout=0.35, gated=True))
    gat_ne, *_ = run("GAT_no_edges", GAT(Xfull.shape[1], 64, 3, heads=4, dropout=0.3),
                     edges=edge_no)

    # ablation: no text features (drop the SVD block)
    n_text = len([c for c in num_cols if c.startswith("text_svd_")])
    keep = [i for i, c in enumerate(num_cols) if not c.startswith("text_svd_")]
    Xnt = np.c_[Xnum[:, keep], Xcat].astype(np.float32)
    gat_nt = GAT(Xnt.shape[1], 64, 3, heads=4, dropout=0.3)
    m_nt, prob_nt, pred_nt, res_nt, _, _ = train_torch_model(
        gat_nt, torch.tensor(Xnt), edge_index, yt, tr, va, te)
    results["GAT_no_text"] = res_nt

    # probability ensemble (the three models make different errors)
    blend = 0.35 * lgb_prob + 0.45 * sage_prob + 0.20 * mlp_prob
    results["Ensemble"] = metrics(y[te], blend, blend.argmax(1))
    print("Ensemble", results["Ensemble"])

    # ---------------- save metrics ----------------
    rows = []
    for name, r in results.items():
        if name == "LightGBM_CV":
            continue
        rows.append({"model": name, **{k: r.get(k) for k in
                                       ["accuracy", "macro_f1", "weighted_f1", "auc_ovr"]}})
    met = pd.DataFrame(rows)
    met.to_csv(OUT_TAB / "model_metrics.csv", index=False, encoding="utf-8-sig")
    pd.DataFrame([results["LightGBM_CV"]]).to_csv(
        OUT_TAB / "lightgbm_cv.csv", index=False, encoding="utf-8-sig")
    with open(OUT_TAB / "results.json", "w", encoding="utf-8") as f:
        json.dump({k: {kk: (float(vv) if isinstance(vv, (np.floating, float)) else vv)
                       for kk, vv in v.items()} for k, v in results.items()},
                  f, ensure_ascii=False, indent=2)

    # predictions
    pd.DataFrame({"y_true": y[te], "lgb": lgb_pred, "mlp": mlp_pred,
                  "gcn": gcn_pred, "sage": sage_pred, "gat": gat_pred,
                  "ensemble": blend.argmax(1)}).to_csv(
        OUT_TAB / "test_predictions.csv", index=False, encoding="utf-8-sig")
    df.iloc[te].assign(pred_lgb=lgb_pred, pred_gat=gat_pred,
                       prob_must_lgb=lgb_prob[:, 2], prob_must_gat=gat_prob[:, 2]).to_csv(
        OUT_TAB / "test_with_predictions.csv", index=False, encoding="utf-8-sig")

    # reports
    for name, pred in [("LightGBM", lgb_pred), ("GAT", gat_pred), ("GCN", gcn_pred)]:
        rep = classification_report(y[te], pred, target_names=TIER_NAMES,
                                    output_dict=True, zero_division=0)
        pd.DataFrame(rep).T.to_csv(OUT_TAB / f"report_{name}.csv", encoding="utf-8-sig")

    # ---------------- figures ----------------
    fig, ax = plt.subplots(figsize=(8, 4.2))
    plot_df = met.melt(id_vars="model", value_vars=["accuracy", "macro_f1", "weighted_f1"],
                       var_name="metric", value_name="score")
    sns.barplot(data=plot_df, x="model", y="score", hue="metric", ax=ax, palette=PALETTE[:3])
    ax.set_ylim(0.3, 1.0)
    ax.set_xlabel("")
    ax.set_ylabel("分数")
    ax.set_title("各模型在测试集上的表现")
    ax.legend(title="", ncol=3, loc="lower right")
    plt.xticks(rotation=15)
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_model_comparison.png", dpi=200)
    plt.close()

    fig, axes = plt.subplots(1, 2, figsize=(9, 4))
    for ax, pred, name in [(axes[0], lgb_pred, "LightGBM"), (axes[1], gat_pred, "GAT")]:
        cm = confusion_matrix(y[te], pred)
        sns.heatmap(cm, annot=True, fmt="d", cmap="Blues", ax=ax,
                    xticklabels=TIER_NAMES, yticklabels=TIER_NAMES, cbar=False)
        ax.set_title(name)
        ax.set_xlabel("预测")
        ax.set_ylabel("真实")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_confusion.png", dpi=200)
    plt.close()

    fig, ax = plt.subplots(figsize=(6, 3.6))
    h = np.array(gat_hist)
    ax.plot(h[:, 0], h[:, 1], label="训练损失", color=PALETTE[2])
    ax2 = ax.twinx()
    ax2.plot(h[:, 0], h[:, 2], label="验证集 Macro-F1", color=PALETTE[0])
    ax.set_xlabel("Epoch")
    ax.set_ylabel("损失")
    ax2.set_ylabel("Macro-F1")
    ax.set_title("GAT 训练过程")
    lines = ax.get_lines() + ax2.get_lines()
    ax.legend(lines, [l.get_label() for l in lines], loc="center right")
    plt.tight_layout()
    plt.savefig(OUT_FIG / "fig_training_curve.png", dpi=200)
    plt.close()

    # per-city F1
    test_df = df.iloc[te].copy()
    test_df["pred_lgb"] = lgb_pred
    test_df["pred_gat"] = gat_pred
    per_city = []
    for city, grp in test_df.groupby("city"):
        if grp.tier.nunique() < 2:
            continue
        per_city.append({"city": city,
                         "lgb": f1_score(grp.tier, grp.pred_lgb, average="macro"),
                         "gat": f1_score(grp.tier, grp.pred_gat, average="macro")})
    pc = pd.DataFrame(per_city)
    pc.to_csv(OUT_TAB / "per_city_f1.csv", index=False, encoding="utf-8-sig")
    if len(pc):
        fig, ax = plt.subplots(figsize=(8, 3.6))
        pc.set_index("city")[["lgb", "gat"]].plot(kind="bar", ax=ax, color=PALETTE[:2])
        ax.set_ylabel("Macro-F1")
        ax.set_title("分城市测试集表现")
        ax.legend(["LightGBM", "GAT"], frameon=False)
        plt.xticks(rotation=30, ha="right")
        plt.tight_layout()
        plt.savefig(OUT_FIG / "fig_per_city.png", dpi=200)
        plt.close()

    # score every attraction for the downstream planner
    all_prob = lgb_model.predict_proba(pd.DataFrame(Xall, columns=feats))
    gat.eval(); mlp.eval(); sage.eval()
    with torch.no_grad():
        out_g, _ = gat(Xt, edge_index)
        gat_all = F.softmax(out_g, dim=1).cpu().numpy()
        out_m, _ = mlp(Xt, edge_index)
        mlp_all = F.softmax(out_m, dim=1).cpu().numpy()
        out_s, _ = sage(Xt, edge_index)
        sage_all = F.softmax(out_s, dim=1).cpu().numpy()
    ens_all = 0.35 * all_prob + 0.45 * sage_all + 0.20 * mlp_all
    scored = df.assign(prob_must_lgb=all_prob[:, 2], prob_must_gat=gat_all[:, 2],
                       prob_must_mlp=mlp_all[:, 2], prob_must_sage=sage_all[:, 2],
                       pred_lgb=all_prob.argmax(1), pred_gat=gat_all.argmax(1),
                       pred_ens=ens_all.argmax(1))
    scored["prob_must"] = sage_all[:, 2]
    scored.to_csv(DATA_PROC / "attractions_scored.csv", index=False, encoding="utf-8-sig")

    # save models/artifacts
    torch.save(gat.state_dict(), OUT_MODEL / "gat.pt")
    torch.save(gcn.state_dict(), OUT_MODEL / "gcn.pt")
    import joblib
    joblib.dump({"lgb": lgb_model, "scaler": scaler, "ohe": enc, "tfidf": tfidf,
                 "svd": svd, "num_cols": num_cols, "cat_cols": cat_cols,
                 "feats": feats, "X": Xall, "y": y,
                 "meta": df[["city", "name", "tier", "category"]]},
                OUT_MODEL / "preprocess.joblib")
    print("done in", round(time.time() - t0, 1), "s")
    print(met.to_string(index=False))


if __name__ == "__main__":
    main()
