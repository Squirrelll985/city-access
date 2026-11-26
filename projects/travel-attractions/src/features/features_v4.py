"""V4 feature engineering: structural + keyword + word/name/char SVD features."""
from __future__ import annotations

import sys
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.spatial import cKDTree
from sklearn.decomposition import TruncatedSVD
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.preprocessing import OneHotEncoder, StandardScaler

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import RANDOM_STATE  # noqa: E402
from src.models.train import load_data  # noqa: E402

KW = ["museum", "gallery", "art", "history", "church", "cathedral", "temple", "mosque",
      "palace", "castle", "tower", "bridge", "park", "garden", "market", "view",
      "tour", "royal", "national", "unesco", "heritage", "zoo", "aquarium", "square",
      "monument", "memorial", "stadium", "theatre", "opera"]


def build_v4(df: pd.DataFrame):
    df = df.copy()
    df["desc"] = df.desc.fillna("").astype(str)
    df["name"] = df.name.fillna("").astype(str)
    df["desc_len"] = df.desc.str.len()

    for city, grp in df.groupby("city"):
        lat0 = np.radians(grp.lat.mean())
        xy = np.c_[grp.lon * 111.32 * np.cos(lat0), grp.lat * 110.57]
        tree = cKDTree(xy)
        for radius, name in [(0.3, "dens_300m"), (1.0, "dens_1km")]:
            df.loc[grp.index, name] = [len(tree.query_ball_point(p, radius)) - 1 for p in xy]
        df.loc[grp.index, "cat_rarity"] = 1 - grp.category.map(
            grp.category.value_counts(normalize=True))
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

    df["name_len"] = df.name.str.len()
    df["name_words"] = df.name.str.split().str.len().fillna(0)
    df["desc_words"] = df.desc.str.split().str.len().fillna(0)
    df["desc_sents"] = df.desc.str.count(r"[.!?]") + 1
    df["desc_upper"] = df.desc.str.count(r"[A-Z]") / df.desc_len.clip(lower=1)
    df["desc_digit"] = df.desc.str.count(r"\d") / df.desc_len.clip(lower=1)
    low = df.desc.str.lower()
    for kw in KW:
        df[f"kw_{kw}"] = low.str.contains(kw, regex=False).astype(int)
    df["cat_freq_city"] = (df.groupby(["city", "category"]).name.transform("count")
                           / df.groupby("city").name.transform("count"))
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

    tf = TfidfVectorizer(max_features=4000, min_df=2, stop_words="english",
                         ngram_range=(1, 2), sublinear_tf=True)
    Xt = tf.fit_transform(df.desc)
    svd = TruncatedSVD(n_components=24, random_state=RANDOM_STATE)
    Xs = svd.fit_transform(Xt)

    tfn = TfidfVectorizer(analyzer="char_wb", ngram_range=(2, 4), max_features=2000,
                          min_df=2, sublinear_tf=True)
    Xn = tfn.fit_transform(df.name.str.lower())
    svdn = TruncatedSVD(n_components=12, random_state=RANDOM_STATE)
    Xns = svdn.fit_transform(Xn)

    tfc = TfidfVectorizer(analyzer="char_wb", ngram_range=(3, 5), max_features=4000,
                          min_df=2, sublinear_tf=True)
    Xc = tfc.fit_transform(df.desc.str.lower())
    svdc = TruncatedSVD(n_components=12, random_state=RANDOM_STATE)
    Xcs = svdc.fit_transform(Xc)

    text_cols = [f"text_svd_{i}" for i in range(24)]
    name_cols = [f"name_svd_{i}" for i in range(12)]
    char_cols = [f"char_svd_{i}" for i in range(12)]
    blocks = [df.reset_index(drop=True),
              pd.DataFrame(Xs, columns=text_cols),
              pd.DataFrame(Xns, columns=name_cols),
              pd.DataFrame(Xcs, columns=char_cols)]
    df = pd.concat(blocks, axis=1)

    cat_cols = ["category", "city"]
    df["category"] = df.category.fillna("landmark")
    df["city"] = df.city.fillna("unknown")
    scaler = StandardScaler()
    Xnum = scaler.fit_transform(df[num_cols + text_cols + name_cols + char_cols])
    enc = OneHotEncoder(handle_unknown="ignore", sparse_output=False)
    Xcat = enc.fit_transform(df[cat_cols])
    feats = num_cols + text_cols + name_cols + char_cols + list(enc.get_feature_names_out(cat_cols))
    return df, np.c_[Xnum, Xcat], feats, num_cols + text_cols + name_cols + char_cols
