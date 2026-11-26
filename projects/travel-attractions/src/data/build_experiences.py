"""Build an 'experience' pool from Wikivoyage do/eat/buy/drink listings.

The supervised attraction table only keeps see/do items that have a Wikidata
QRank, which biases the planner towards museums and churches.  This script
adds tours, cruises, food stops, markets and nightlife as a separate, lightly
scored pool used only by the itinerary agent (never by the trained model).
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

import numpy as np
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITY_BY_NAME, DATA_PROC, DATA_RAW  # noqa: E402
from src.features.build_dataset import parse_hours, parse_price  # noqa: E402

BAD = re.compile(
    r"(tourist information|visitor cent(er|re)|post office|police|airport|"
    r"train station|metro station|bus station|atm|bank|pharmacy|supermarket|"
    r"laundry|internet cafe|hotel|hostel|apartment|airbnb|mcdonald|starbucks|"
    r"kfc|subway|burger king|domino'?s|gym|fitness|cinema|movie|archive|"
    r"library|playground|skate|sport|swim|climb|golf|tennis|stadium|arena|"
    r"bowling|karaoke|pathe arena|diamond)", re.I)
TOUR_KW = re.compile(
    r"tour|cruise|boat|canal|walk|bike|cycling|workshop|class|tasting|"
    r"concert|show|performance|market|markt|bazaar|food|brewery|distillery", re.I)


def category_for(row) -> str:
    t = str(row["type"]).lower()
    name = str(row["name"]).lower()
    desc = str(row["content"]).lower()
    text = f"{name} {desc}"
    if t == "eat":
        return "food"
    if t == "drink":
        return "nightlife"
    if t == "buy":
        return "market" if re.search(r"market|markt|bazaar|marché|mercad", text) else "shopping"
    # do
    if re.search(r"park|garden|plantsoen", name):
        return "park"
    if re.search(r"museum|gallery", text):
        return "museum"
    if re.search(r"church|cathedral|basilica|temple", text):
        return "church"
    if re.search(r"zoo|aquarium", text):
        return "entertainment"
    if re.search(r"cruise|boat|canal|sail|ferry", text):
        return "cruise"
    if re.search(r"bike|cycling|bicycle", text):
        return "bike"
    if re.search(r"walking tour|guided tour|city tour", text):
        return "walk"
    if re.search(r"concert|theatre|theater|show|performance|opera|music", text):
        return "show"
    return "experience"


def main():
    raw = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    wd = pd.read_csv(DATA_RAW / "wikidata_subset.csv")
    qrank = dict(zip(wd.wikidata_id.astype(str).str.upper(), wd.qrank))
    fx_df = pd.read_csv(DATA_RAW / "fx_rates_usd.csv")
    fx = dict(zip(fx_df.currency, fx_df.per_usd))

    raw = raw[raw.type.isin(["do", "eat", "buy", "drink"])].copy()
    raw = raw[~raw.name.astype(str).str.contains(BAD)]
    raw["lat"] = pd.to_numeric(raw.lat, errors="coerce")
    raw["lon"] = pd.to_numeric(raw.lon, errors="coerce")
    raw = raw.dropna(subset=["lat", "lon", "name"])

    def in_box(r):
        b = CITY_BY_NAME[r.city]["bbox"]
        return b[0] <= r.lat <= b[1] and b[2] <= r.lon <= b[3]

    raw = raw[raw.apply(in_box, axis=1)]
    raw["dist_center_km"] = [
        np.hypot((r.lat - CITY_BY_NAME[r.city]["center"][0]) * 110.57,
                 (r.lon - CITY_BY_NAME[r.city]["center"][1]) * 111.32 * np.cos(np.radians(r.lat)))
        for r in raw.itertuples()]
    raw = raw[raw.dist_center_km <= 8.0]
    raw["category"] = raw.apply(category_for, axis=1)
    # keep only do-items that are really activities/experiences, not gyms etc.
    raw = raw[~((raw.type == "do") & (raw.category == "experience")
                & ~raw.content.fillna("").str.contains(TOUR_KW))]
    raw = raw[~((raw.type == "do") & (raw.category == "experience")
                & ~raw.name.fillna("").str.contains(TOUR_KW))]
    raw["price_eur"] = [parse_price(p, c, fx)[0] for p, c in zip(raw.price_raw, raw.city)]
    hours = [parse_hours(h) for h in raw.hours_raw]
    raw["open_min"] = [h[0] for h in hours]
    raw["close_min"] = [h[1] for h in hours]
    raw["hours_known"] = [h[2] for h in hours]
    raw["desc"] = raw.content.fillna("").astype(str)
    raw["desc_len"] = raw.desc.str.len()
    raw["qid"] = raw.wikidata.fillna("").astype(str).str.upper()
    raw["qrank"] = raw.qid.map(qrank)
    base = 0.45 + 0.25 * np.minimum(raw.desc_len / 500, 1)
    base += np.where(raw.category.isin(["cruise", "walk", "bike"]), 0.14, 0)
    base += np.where(raw.category.isin(["food", "market", "show"]), 0.08, 0)
    base += np.where(raw.qrank.notna(), 0.15 * np.minimum(np.log1p(raw.qrank) / 15, 1), 0)
    raw["prob_must"] = base.clip(0.35, 0.92)
    raw["tier"] = 1
    raw["source"] = "experience"
    raw["name_zh"] = ""

    # a small Chinese dictionary for common Amsterdam experiences
    manual = {
        "Canal Cruise": "运河游船", "Blue Boat Company": "蓝船游船",
        "Stromma": "斯特罗玛游船", "Foodhallen": "美食大厅",
        "Ten Katemarkt": "十猫市场", "Albert Cuyp Market": "阿尔伯特市场",
        "Bloemenmarkt": "花卉市场", "Heineken Experience": "喜力体验馆",
        "Free Walking Tour": "免费城市徒步", "Bike City Tours": "自行车城市游",
    }
    raw["name_zh"] = raw.name.map(manual).fillna("")

    cols = ["city", "name", "name_zh", "category", "lat", "lon", "district", "desc",
            "desc_len", "price_eur", "open_min", "close_min", "hours_known",
            "prob_must", "tier", "source", "wikidata", "qrank", "dist_center_km"]
    out = raw[cols].drop_duplicates(["city", "name", "category"]).reset_index(drop=True)
    out.to_csv(DATA_PROC / "experiences.csv", index=False, encoding="utf-8-sig")
    print(out.shape)
    print(out.groupby(["city", "category"]).size().unstack(fill_value=0).to_string())


if __name__ == "__main__":
    main()
