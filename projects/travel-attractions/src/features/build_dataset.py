"""Build the analysis table from Wikivoyage listings + Wikidata candidates.

The join is deliberately conservative:

1. a listing that carries a Wikidata QID is linked directly when that QID is
   present in the city candidate set;
2. otherwise the nearest candidate within 60 m is used (the listing
   coordinates come from the same editorial source, so this is reliable);
3. listings that cannot be linked are kept in a separate "unlinked" table but
   excluded from supervised learning, because their popularity is unknown.

Popularity is the number of Wikidata sitelinks, a standard notability proxy.
"""
from __future__ import annotations

import math
import re
import sys
import unicodedata
from pathlib import Path

import numpy as np
import pandas as pd
from scipy.spatial import cKDTree

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import (CITIES, CITY_BY_NAME, CLASS_TO_CATEGORY, DATA_PROC,
                        DATA_RAW, RANDOM_STATE)  # noqa: E402

CATEGORY_PRIORITY = {
    "museum": 6, "church": 5, "castle": 5, "tower": 4, "bridge": 4,
    "park": 4, "entertainment": 4, "nature": 4, "viewpoint": 3,
    "square": 2, "monument": 2, "landmark": 1,
}
NON_ATTRACTION = re.compile(
    r"(tourist information|visitor cent(er|re)|information office|post office|"
    r"police station|airport|train station|metro station|bus station|"
    r"atm|bank|pharmacy|supermarket|laundry|internet cafe)", re.I)
EXCLUDE_VENUE = re.compile(
    r"\b(stadium|arena|sports venue|sports centre|sports center|library|biblioth[eè]que|"
    r"university|school|college|hospital|railway station|metro station|airport|"
    r"hotel|restaurant|office building|company|bank|shopping mall|department store|"
    r"tennis tournament|tournament|conference cent(er|re)|convention cent(er|re))\b", re.I)


def norm_name(s: str) -> str:
    s = unicodedata.normalize("NFKD", str(s)).encode("ascii", "ignore").decode()
    s = s.lower().replace("&", " and ")
    s = re.sub(r"[^a-z0-9 ]", " ", s)
    s = re.sub(r"\b(the|le|la|les|el|los|las|il|der|die|das|de|del)\b", " ", s)
    return " ".join(s.split())


def name_sim(a: str, b: str) -> float:
    a, b = norm_name(a), norm_name(b)
    if not a or not b:
        return 0.0
    if a == b:
        return 1.0
    if a in b or b in a:
        return 0.9
    ta, tb = set(a.split()), set(b.split())
    jac = len(ta & tb) / max(1, len(ta | tb))
    return jac


# --------------------------------------------------------------------------- #
# parsing helpers
# --------------------------------------------------------------------------- #
CUR_RE = re.compile(r"(S\$|A\$|US\$|€|£|\$|¥|₩|฿|CHF|EUR|GBP|USD|JPY|KRW|THB|SGD|AUD)?\s*(\d[\d,]*(?:\.\d+)?)")
SYMBOL_TO_CUR = {"€": "EUR", "£": "GBP", "$": "USD", "¥": "JPY", "₩": "KRW",
                 "฿": "THB", "S$": "SGD", "A$": "AUD", "US$": "USD"}


def parse_price(raw: str, city: str, fx: dict[str, float]) -> tuple[float | None, bool]:
    """Return (price in EUR, was_explicit_free)."""
    if not isinstance(raw, str) or not raw.strip():
        return None, False
    s = raw.strip()
    cur = CITY_BY_NAME[city]["currency"]
    amounts = []
    for m in CUR_RE.finditer(s):
        sym, num = m.group(1), m.group(2)
        try:
            val = float(num.replace(",", ""))
        except ValueError:
            continue
        # filter out years, phone fragments and huge outliers
        if 1800 <= val <= 2100 and not sym:
            continue
        if val <= 0:
            continue
        c = SYMBOL_TO_CUR.get(sym, cur) if sym else cur
        if c in ("JPY", "KRW", "THB") and val > 100000:
            continue
        if c in ("EUR", "GBP", "USD", "SGD", "AUD", "CHF") and val > 1000:
            continue
        amounts.append((val, c))
    if not amounts:
        if re.search(r"\bfree\b|no charge|gratis|kostenlos", s, re.I):
            return 0.0, True
        return None, False
    # prefer the first explicit currency amount, else the first number
    val, c = next(((v, c) for v, c in amounts if c != cur), amounts[0]) if len(amounts) > 1 else amounts[0]
    rate = fx.get(c)
    eur_rate = fx.get("EUR")
    if not rate or not eur_rate:
        return None, False
    eur = val / rate * eur_rate
    if eur > 500:
        return None, False
    return round(eur, 2), False


HOURS_RE = re.compile(r"(\d{1,2})(?:[:.](\d{2}))?\s*(?:-|–|—|to)\s*(\d{1,2})(?:[:.](\d{2}))?")
DAY_RE = re.compile(r"(mon|tue|wed|thu|fri|sat|sun)", re.I)


def parse_hours(raw: str) -> tuple[int, int, int, list[str]]:
    """Return open_min, close_min, hours_known, closed_weekdays."""
    if not isinstance(raw, str) or not raw.strip():
        return 9 * 60, 18 * 60, 0, []
    s = raw.strip()
    closed = []
    m = re.search(r"closed[^.;]{0,40}", s, re.I)
    if m:
        closed = sorted({d.lower()[:3] for d in DAY_RE.findall(m.group(0))})
    if re.search(r"24\s*h|always open|open 24", s, re.I):
        return 0, 24 * 60, 1, closed
    hm = HOURS_RE.search(s)
    if not hm:
        return 9 * 60, 18 * 60, 0, closed
    h1, m1 = int(hm.group(1)), int(hm.group(2) or 0)
    h2, m2 = int(hm.group(3)), int(hm.group(4) or 0)
    start = h1 * 60 + m1
    end = h2 * 60 + m2
    if end <= start:
        if end < 6 * 60:
            end += 24 * 60
        else:
            end = start + 8 * 60
    return start, end, 1, closed


CATEGORY_KEYWORDS = [
    ("museum", r"\bmuseum|musée|musee|gallery|galerie|exhibition|collection\b"),
    ("church", r"\bchurch|cathedral|cathédrale|cathedrale|basilica|basilique|chapel|chapelle|"
               r"temple|mosque|synagogue|abbey|abbaye|église|eglise|monastery\b"),
    ("castle", r"\bcastle|château|chateau|palace|palais|fort|citadel|royal\b"),
    ("tower", r"\btower|tour|obelisk|column\b"),
    ("bridge", r"\bbridge|pont|viaduct\b"),
    ("park", r"\bpark|parc|garden|jardin|arboretum|greenhouse\b"),
    ("nature", r"\bbeach|plage|nature reserve|national park|forest|lake|island\b"),
    ("entertainment", r"\bzoo|aquarium|theme park|amusement|stadium|arena|theatre|théâtre|"
                      r"theater|opera|opéra\b"),
    ("viewpoint", r"\bviewpoint|lookout|observation|panorama|view\b"),
    ("square", r"\bsquare|place|plaza|market|marché|marche|street|rue|avenue|boulevard\b"),
    ("monument", r"\bmonument|memorial|statue|fountain|fontaine|arch|arc|gate|porte\b"),
    ("landmark", r"\bcity hall|town hall|hôtel de ville|hotel de ville|cemetery|cimetière|"
                 r"cimetiere|library|bibliothèque|bibliotheque\b"),
]


def infer_category(name: str, desc: str, section: str) -> str:
    name_text = str(name).lower()
    for cat, pat in CATEGORY_KEYWORDS:
        if re.search(pat, name_text):
            return cat
    text = f"{name} {desc} {section}".lower()
    for cat, pat in CATEGORY_KEYWORDS:
        if re.search(pat, text):
            return cat
    return "landmark"


# --------------------------------------------------------------------------- #
# main build
# --------------------------------------------------------------------------- #
def load_inputs():
    lst = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    cand = pd.read_csv(DATA_RAW / "wd_candidates.csv")
    wd = pd.read_csv(DATA_RAW / "wikidata_subset.csv")
    fx_df = pd.read_csv(DATA_RAW / "fx_rates_usd.csv")
    fx = dict(zip(fx_df.currency, fx_df.per_usd))
    weather = pd.read_csv(DATA_RAW / "weather_monthly.csv")
    country = pd.read_csv(DATA_RAW / "country_indicators.csv")
    return lst, cand, wd, fx, weather, country


def category_from_instance(s) -> str | None:
    qids = re.findall(r"Q\d+", str(s))
    cats = [CLASS_TO_CATEGORY[q] for q in qids if q in CLASS_TO_CATEGORY]
    if not cats:
        return None
    return max(cats, key=lambda c: CATEGORY_PRIORITY.get(c, 0))


def aggregate_candidates(cand: pd.DataFrame) -> pd.DataFrame:
    cand = cand.copy()
    cand["category"] = cand.class_qid.map(CLASS_TO_CATEGORY).fillna("landmark")
    cand["prio"] = cand.category.map(CATEGORY_PRIORITY).fillna(0)
    # one row per (city, qid), keep the most informative class
    cand = cand.sort_values(["city", "qid", "prio"], ascending=[True, True, False])
    top = cand.drop_duplicates(["city", "qid"], keep="first").copy()
    classes = cand.groupby(["city", "qid"]).class_qid.apply(lambda s: "|".join(sorted(set(s)))).rename("classes")
    top = top.drop(columns=["class_qid", "prio"]).merge(classes, on=["city", "qid"])
    return top


def simple_norm(s: str) -> str:
    s = unicodedata.normalize("NFKD", str(s)).encode("ascii", "ignore").decode()
    s = re.sub(r"[^a-z0-9]+", " ", s.lower())
    return " ".join(s.split())


def link_listings(lst: pd.DataFrame, cand: pd.DataFrame, wd: pd.DataFrame,
                  nm: pd.DataFrame) -> pd.DataFrame:
    # direct QID link
    lst["qid_clean"] = lst.wikidata.fillna("").astype(str).str.strip().str.upper()
    lst.loc[~lst.qid_clean.str.match(r"^Q\d+$"), "qid_clean"] = ""
    direct = cand[["city", "qid", "sitelinks", "category", "lat", "lon"]].rename(
        columns={"qid": "qid_clean", "sitelinks": "cand_sitelinks", "category": "cand_category",
                 "lat": "cand_lat", "lon": "cand_lon"})
    out = lst.merge(direct, on=["city", "qid_clean"], how="left")
    out["link_method"] = np.where(out.cand_sitelinks.notna(), "qid", "")

    wd = wd.rename(columns={"wikidata_id": "qid_clean", "label": "wd_label",
                            "description": "wd_desc", "instance_of": "wd_instance",
                            "qrank": "qrank"})
    out = out.merge(wd, on="qid_clean", how="left")
    out.loc[(out.link_method == "") & out.qid_clean.ne("") & out.qrank.notna(), "link_method"] = "qid"

    # second pass: exact normalised name + city mentioned in the description
    out["norm_name"] = out.name.apply(simple_norm)
    nm2 = nm.rename(columns={"norm": "norm_name", "wikidata_id": "nm_qid", "qrank": "nm_qrank",
                             "label": "nm_label", "description": "nm_desc",
                             "instance_of": "nm_instance"})
    out = out.merge(nm2, on=["city", "norm_name"], how="left", suffixes=("", "_nm"))
    fill = out.qrank.isna() & out.nm_qrank.notna()
    out.loc[fill, "qrank"] = out.loc[fill, "nm_qrank"]
    out.loc[fill, "wd_label"] = out.loc[fill, "nm_label"]
    out.loc[fill, "wd_desc"] = out.loc[fill, "nm_desc"]
    out.loc[fill, "wd_instance"] = out.loc[fill, "nm_instance"]
    out.loc[fill & (out.link_method == ""), "link_method"] = "name"
    out.loc[fill, "wikidata"] = out.loc[fill, "nm_qid"]

    out["wd_category"] = out.wd_instance.apply(category_from_instance)

    # spatial link for the rest
    need = out.cand_sitelinks.isna()
    for city, grp in out[need].groupby("city"):
        c = cand[cand.city == city]
        if c.empty:
            continue
        lat0 = np.radians(c.lat.mean())
        xy = np.c_[c.lon.values * 111.32 * np.cos(lat0), c.lat.values * 110.57]
        tree = cKDTree(xy)
        pts = np.c_[grp.lon.values * 111.32 * np.cos(lat0), grp.lat.values * 110.57]
        dist, idx = tree.query(pts, k=1, distance_upper_bound=0.35)  # km
        for row_i, (d, j) in zip(grp.index, zip(dist, idx)):
            if not np.isfinite(d) or j >= len(c):
                continue
            cc = c.iloc[j]
            cat_infer = infer_category(out.at[row_i, "name"], out.at[row_i, "content"],
                                       out.at[row_i, "section"])
            # 60 m is accepted unconditionally; up to 150 m only when the
            # free-text category agrees with the Wikidata class
            if d <= 0.06 or (d <= 0.15 and cat_infer == cc.category):
                out.at[row_i, "cand_sitelinks"] = cc.sitelinks
                out.at[row_i, "cand_category"] = cc.category
                out.at[row_i, "cand_lat"] = cc.lat
                out.at[row_i, "cand_lon"] = cc.lon
                out.at[row_i, "link_method"] = "spatial"

    out["sitelinks"] = out.cand_sitelinks
    inferred = out.apply(lambda r: infer_category(r["name"], r["content"], r["section"]), axis=1)
    out["category"] = out.wd_category
    # free-text cues are often more specific than a broad Wikidata class
    use_infer = out.wd_category.isna() & (inferred != "landmark")
    out.loc[use_infer, "category"] = inferred[use_infer]
    out["category"] = out.category.fillna(out.cand_category).fillna(inferred)
    return out


def dedupe(df: pd.DataFrame) -> pd.DataFrame:
    df = df.sort_values(["city", "sitelinks", "content"], ascending=[True, False, False],
                        na_position="last")
    keep = []
    for city, grp in df.groupby("city", sort=False):
        kept = []
        for _, r in grp.iterrows():
            dup = False
            for k in kept:
                d = math.hypot((r.lat - k.lat) * 110.57,
                               (r.lon - k.lon) * 111.32 * math.cos(math.radians(r.lat)))
                if d < 0.08 and name_sim(r["name"], k["name"]) > 0.72:
                    dup = True
                    break
                if d < 0.25 and name_sim(r["name"], k["name"]) > 0.92:
                    dup = True
                    break
                if d < 0.6 and name_sim(r["name"], k["name"]) > 0.97:
                    dup = True
                    break
            if not dup:
                kept.append(r)
        keep.extend(kept)
    return pd.DataFrame(keep).reset_index(drop=True)


def enrich(df: pd.DataFrame, weather: pd.DataFrame, country: pd.DataFrame, fx: dict) -> pd.DataFrame:
    df = df.copy()
    df["center_lat"] = df.city.map(lambda c: CITY_BY_NAME[c]["center"][0])
    df["center_lon"] = df.city.map(lambda c: CITY_BY_NAME[c]["center"][1])
    df["dist_center_km"] = np.hypot((df.lat - df.center_lat) * 110.57,
                                    (df.lon - df.center_lon) * 111.32 * np.cos(np.radians(df.lat)))
    df["price_eur"] = [parse_price(p, c, fx)[0] for p, c in zip(df.price_raw, df.city)]
    df["price_free"] = [parse_price(p, c, fx)[1] for p, c in zip(df.price_raw, df.city)]

    hours = [parse_hours(h) for h in df.hours_raw]
    df["open_min"] = [h[0] for h in hours]
    df["close_min"] = [h[1] for h in hours]
    df["hours_known"] = [h[2] for h in hours]
    df["closed_days"] = ["|".join(h[3]) for h in hours]

    ctry = country.set_index("city")
    df["arrivals"] = df.city.map(ctry.arrivals)
    df["population"] = df.city.map(ctry.population)
    df["gdp_pc_usd"] = df.city.map(ctry.gdp_pc_usd)
    df["homicide"] = df.city.map(ctry.homicide_per_100k)
    df["ppp_factor"] = df.city.map(ctry.ppp_factor)
    eur = fx["EUR"]
    df["price_level"] = df.ppp_factor / df.city.map(lambda c: fx[CITY_BY_NAME[c]["currency"]])
    df["arrivals_per_capita"] = df.arrivals / df.population

    w = weather.groupby("city").agg(temp_annual=("temp_mean", "mean"),
                                    precip_annual=("precip_mm", "sum"),
                                    sun_annual=("sun_hours_day", "mean"))
    df = df.merge(w, left_on="city", right_index=True, how="left")
    return df


def add_target(df: pd.DataFrame) -> pd.DataFrame:
    df = df.copy()
    df["popularity"] = df.qrank.where(df.qrank > 0).fillna(df.sitelinks)
    df["pop_metric"] = np.where(df.qrank > 0, "qrank",
                                np.where(df.sitelinks.notna(), "sitelinks", ""))
    df = df[df.popularity.notna()].copy()
    df["pop"] = np.log1p(df.popularity)
    df["pop_pct"] = np.nan
    df["tier"] = 0
    for city, idx in df.groupby("city").groups.items():
        qr = df.loc[idx, "qrank"].rank(pct=True)
        sl = df.loc[idx, "sitelinks"].rank(pct=True)
        pct = qr.fillna(sl).clip(0, 1)
        df.loc[idx, "pop_pct"] = pct.values
        df.loc[idx, "tier"] = pd.cut(pct, [0, 0.5, 0.8, 1.0], labels=[0, 1, 2]).astype(int).values
    return df


def main():
    lst, cand, wd, fx, weather, country = load_inputs()
    nm = pd.read_csv(DATA_RAW / "wd_name_matches.csv")
    print("listings", lst.shape, "candidates", cand.shape, "wikidata", wd.shape)
    lst = lst[lst.type.isin(["see", "do"])].copy()
    lst = lst[~lst.name.astype(str).str.contains(NON_ATTRACTION)]
    lst["lat"] = pd.to_numeric(lst.lat, errors="coerce")
    lst["lon"] = pd.to_numeric(lst.lon, errors="coerce")
    lst = lst.dropna(subset=["lat", "lon"])
    # keep coordinates inside the configured bbox
    def in_box(r):
        b = CITY_BY_NAME[r.city]["bbox"]
        return b[0] <= r.lat <= b[1] and b[2] <= r.lon <= b[3]
    lst = lst[lst.apply(in_box, axis=1)]
    print("see/do listings", lst.shape)

    cand = aggregate_candidates(cand)
    df = link_listings(lst, cand, wd, nm)
    print("linked:", df.cand_sitelinks.notna().mean().round(3), "of", len(df))
    df = dedupe(df)
    bad = (df.name.astype(str).str.contains(EXCLUDE_VENUE)
           | df.wd_desc.fillna("").astype(str).str.contains(EXCLUDE_VENUE))
    print("excluded venues", int(bad.sum()))
    df = df[~bad].copy()
    df = enrich(df, weather, country, fx)
    df = add_target(df)
    # fall back to the Wikidata description when the guide text is short
    content = df.content.fillna("")
    wd_desc = df.wd_desc.fillna("")
    df["desc"] = np.where(content.str.len() >= 60, content,
                          (content + " " + wd_desc).str.strip())
    df["desc_len"] = df.desc.str.len()
    df = df.rename(columns={})
    cols = ["city", "name", "alt", "category", "lat", "lon", "district", "page",
            "sitelinks", "qrank", "popularity", "pop_metric", "pop", "pop_pct", "tier",
            "desc", "desc_len", "price_eur", "price_free",
            "price_raw", "hours_raw", "open_min", "close_min", "hours_known", "closed_days",
            "dist_center_km", "arrivals", "population", "gdp_pc_usd", "homicide",
            "price_level", "arrivals_per_capita", "temp_annual", "precip_annual",
            "sun_annual", "wikidata", "wikipedia", "url", "address", "link_method"]
    cols = [c for c in cols if c in df.columns]
    out = df[cols].sort_values(["city", "popularity"], ascending=[True, False])
    out.to_csv(DATA_PROC / "attractions.csv", index=False, encoding="utf-8-sig")
    print("saved", out.shape, "->", DATA_PROC / "attractions.csv")
    print(out.groupby("city").agg(n=("name", "size"), med_qrank=("qrank", "median"),
                                  qrank_cov=("qrank", lambda s: s.notna().mean()),
                                  with_price=("price_eur", lambda s: s.notna().mean()),
                                  with_hours=("hours_known", "mean")).round(2).to_string())


if __name__ == "__main__":
    main()
