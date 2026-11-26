"""Feature-engineering + model comparison for v4.

Everything is evaluated on the same stratified split as train.py for a fair
comparison.  No target-derived columns (qrank/sitelinks/pop/pop_pct/tier) are
used as features.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

import numpy as np
import pandas as pd
from lightgbm import LGBMClassifier, LGBMRegressor
from sklearn.compose import ColumnTransformer
from sklearn.decomposition import TruncatedSVD
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.metrics import accuracy_score, f1_score
from sklearn.model_selection import StratifiedKFold, train_test_split
from sklearn.preprocessing import OneHotEncoder, StandardScaler
from xgboost import XGBClassifier, XGBRegressor

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.train import load_data  # noqa: E402

KW = ["museum", "gallery", "art", "history", "church", "cathedral", "temple", "mosque",
      "palace", "castle", "tower", "bridge", "park", "garden", "market", "view",
      "tour", "royal", "national", "unesco", "heritage", "zoo", "aquarium", "square",
      "monument", "memorial", "stadium", "theatre", "opera"]


def build_v4(df):
    df = df.copy()
    df["desc"] = df.desc.fillna("").astype(str)
    df["name"] = df.name.fillna("").astype(str)
    df["desc_len"] = df.desc.str.len()
    for city, grp in df.groupby("city"):
        lat0 = np.radians(grp.lat.mean())
        xy = np.c_[grp.lon * 111.32 * np.cos(lat0), grp.lat * 110.57]
        from scipy.spatial import cKDTree
        tree = cKDTree(xy)
        for radius, name in [(0.3, "dens_300m"), (1.0, "dens_1km")]:
            df.loc[grp.index, name] = [len(tree.query_ball_point(p, radius)) - 1 for p in xy]
        df.loc[grp.index, "cat_rarity"] = 1 - grp.category.map(grp.category.value_counts(normalize=True))
    df[["dens_300m", "dens_1km", "cat_rarity"]] = df[["dens_300m", "dens_1km", "cat_rarity"]].fillna(0)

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

    # ---- new cheap features ----
    df["name_len"] = df.name.str.len()
    df["name_words"] = df.name.str.split().str.len().fillna(0)
    df["desc_words"] = df.desc.str.split().str.len().fillna(0)
    df["desc_sents"] = df.desc.str.count(r"[.!?]") + 1
    df["desc_upper"] = df.desc.str.count(r"[A-Z]") / df.desc_len.clip(lower=1)
    df["desc_digit"] = df.desc.str.count(r"\d") / df.desc_len.clip(lower=1)
    low = df.desc.str.lower()
    for kw in KW:
        df[f"kw_{kw}"] = low.str.contains(kw, regex=False).astype(int)
    df["cat_freq_city"] = df.groupby(["city", "category"]).name.transform("count") / df.groupby("city").name.transform("count")
    df["desc_rank_city"] = df.groupby("city").desc_len.rank(pct=True)
    df["price_rank_city"] = df.groupby("city").price_eur.rank(pct=True, na_option="bottom")
    df["dist_rank_city"] = df.groupby("city").dist_center_km.rank(pct=True)
    df["has_wiki"] = df.wikipedia.notna().astype(int)
    df["has_qid"] = df.wikidata.notna().astype(int)

    num_cols = ["log_price", "has_price", "is_free", "log_desc", "hours_known", "open_duration",
                "log_dist", "log_dens300", "log_dens1k", "cat_rarity", "log_arrivals_pc",
                "log_gdp", "price_level", "log_homicide", "temp_annual", "precip_annual",
                "lat_rel", "lon_rel", "name_len", "name_words", "desc_words", "desc_sents",
                "desc_upper", "desc_digit", "cat_freq_city", "desc_rank_city",
                "price_rank_city", "dist_rank_city", "has_wiki", "has_qid"] + [f"kw_{k}" for k in KW]
    for c in num_cols:
        df[c] = pd.to_numeric(df[c], errors="coerce").fillna(df[c].median())

    # word TF-IDF + SVD
    tf = TfidfVectorizer(max_features=4000, min_df=2, stop_words="english",
                         ngram_range=(1, 2), sublinear_tf=True)
    Xt = tf.fit_transform(df.desc)
    svd = TruncatedSVD(n_components=24, random_state=RANDOM_STATE)
    Xs = svd.fit_transform(Xt)
    text_cols = [f"text_svd_{i}" for i in range(24)]
    df[text_cols] = Xs

    # name char TF-IDF + SVD
    tfn = TfidfVectorizer(analyzer="char_wb", ngram_range=(2, 4), max_features=2000,
                          min_df=2, sublinear_tf=True)
    Xn = tfn.fit_transform(df.name.str.lower())
    svdn = TruncatedSVD(n_components=12, random_state=RANDOM_STATE)
    Xns = svdn.fit_transform(Xn)
    name_cols = [f"name_svd_{i}" for i in range(12)]
    df[name_cols] = Xns

    # desc char TF-IDF + SVD (captures non-English morphology)
    tfc = TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5), max_features=4000,
                          min_df=2, sublinear_tf=True)
    Xc = tfc.fit_transform(df.desc.str.lower())
    svdc = TruncatedSVD(n_components=12, random_state=RANDOM_STATE)
    Xcs = svdc.fit_transform(Xc)
    char_cols = [f"char_svd_{i}" for i in range(12)]
    df[char_cols] = Xcs

    cat_cols = ["category", "city"]
    df["category"] = df.category.fillna("landmark")
    df["city"] = df.city.fillna("unknown")
    scaler = StandardScaler()
    Xnum = scaler.fit_transform(df[num_cols + text_cols + name_cols + char_cols])
    enc = OneHotEncoder(handle_unknown="ignore", sparse_output=False)
    Xcat = enc.fit_transform(df[cat_cols])
    feats = num_cols + text_cols + name_cols + char_cols + list(enc.get_feature_names_out(cat_cols))
    return df, np.c_[Xnum, Xcat], feats, num_cols + text_cols + name_cols + char_cols


def met(name, y, pred):
    print(f"{name:34s} acc={accuracy_score(y, pred):.4f}  macroF1={f1_score(y, pred, average='macro'):.4f}")


def main():
    df, X, feats, base_cols = build_v4(load_data())
    y = df.tier.values
    pct = df.pop_pct.values
    idx = np.arange(len(df))
    tr, te = train_test_split(idx, test_size=0.2, stratify=y, random_state=RANDOM_STATE)
    tr, va = train_test_split(tr, test_size=0.2, stratify=y[tr], random_state=RANDOM_STATE)
    print("shape", X.shape)

    clf = LGBMClassifier(n_estimators=900, learning_rate=0.025, num_leaves=31,
                         min_child_samples=15, subsample=0.85, colsample_bytree=0.8,
                         reg_lambda=1.0, class_weight="balanced", random_state=RANDOM_STATE,
                         n_jobs=-1, verbose=-1)
    clf.fit(X[tr], y[tr])
    met("LGBM enhanced classifier", y[te], clf.predict(X[te]))

    reg = LGBMRegressor(n_estimators=1000, learning_rate=0.02, num_leaves=31,
                        min_child_samples=15, subsample=0.85, colsample_bytree=0.8,
                        reg_lambda=1.0, random_state=RANDOM_STATE, n_jobs=-1, verbose=-1)
    reg.fit(X[tr], pct[tr], eval_set=[(X[va], pct[va])])
    rp = np.clip(reg.predict(X[te]), 0, 1)
    met("LGBM enhanced reg 0.5/0.8", y[te], (rp >= 0.5).astype(int) + (rp >= 0.8).astype(int))

    xgb = XGBClassifier(n_estimators=700, learning_rate=0.03, max_depth=5,
                        subsample=0.85, colsample_bytree=0.8, reg_lambda=1.0,
                        objective="multi:softprob", num_class=3, tree_method="hist",
                        random_state=RANDOM_STATE, n_jobs=-1, eval_metric="mlogloss")
    sw = np.array([len(y[tr]) / (3 * max(1, np.sum(y[tr] == c))) for c in range(3)])[y[tr]]
    xgb.fit(X[tr], y[tr], sample_weight=sw)
    met("XGB enhanced classifier", y[te], xgb.predict(X[te]))

    xr = XGBRegressor(n_estimators=800, learning_rate=0.025, max_depth=5,
                      subsample=0.85, colsample_bytree=0.8, reg_lambda=1.0,
                      tree_method="hist", random_state=RANDOM_STATE, n_jobs=-1)
    xr.fit(X[tr], pct[tr])
    rp2 = np.clip(xr.predict(X[te]), 0, 1)
    met("XGB enhanced reg 0.5/0.8", y[te], (rp2 >= 0.5).astype(int) + (rp2 >= 0.8).astype(int))

    # blend classifier probability with regression percentile
    pc = clf.predict_proba(X[te])
    # convert regression to a 3-class soft-ish score (thresholded)
    pr = np.zeros_like(pc)
    pr[:, 0] = np.clip(1 - rp, 0, 1)
    pr[:, 1] = np.clip(np.minimum(rp, 1 - rp) * 2, 0, 1)
    pr[:, 2] = np.clip(rp, 0, 1)
    pr = pr / pr.sum(1, keepdims=True)
    for w in [0.2, 0.3, 0.4, 0.5]:
        b = (1 - w) * pc + w * pr
        met(f"blend clf+reg w={w}", y[te], b.argmax(1))

    # CV for enhanced LightGBM
    cv = StratifiedKFold(5, shuffle=True, random_state=RANDOM_STATE)
    sc = []
    for a, b in cv.split(X, y):
        m = LGBMClassifier(n_estimators=700, learning_rate=0.03, num_leaves=31,
                           class_weight="balanced", random_state=RANDOM_STATE,
                           n_jobs=-1, verbose=-1)
        m.fit(X[a], y[a])
        sc.append(f1_score(y[b], m.predict(X[b]), average="macro"))
    print("enhanced LGBM CV", round(float(np.mean(sc)), 4), "+-", round(float(np.std(sc)), 4), [round(s, 3) for s in sc])


if __name__ == "__main__":
    main()
