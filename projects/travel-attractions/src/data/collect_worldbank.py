"""Country-level context indicators from the World Bank API."""
from __future__ import annotations

import sys
import time
from pathlib import Path

import pandas as pd
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITIES, DATA_RAW  # noqa: E402

INDICATORS = {
    "ST.INT.ARVL": "arrivals",
    "ST.INT.RCPT.CD": "receipts_usd",
    "NY.GDP.PCAP.CD": "gdp_pc_usd",
    "PA.NUS.PPP": "ppp_factor",
    "SP.POP.TOTL": "population",
    "VC.IHR.PSRC.P5": "homicide_per_100k",
}
BASE = "https://api.worldbank.org/v2/country/{iso}/indicator/{ind}?format=json&date=2015:2025&per_page=50"


def fetch_indicator(iso3: str, ind: str) -> tuple[float | None, int | None]:
    for attempt in range(3):
        try:
            r = requests.get(BASE.format(iso=iso3, ind=ind), timeout=60)
            r.raise_for_status()
            payload = r.json()
            if len(payload) < 2 or payload[1] is None:
                return None, None
            for row in payload[1]:  # newest first
                if row["value"] is not None:
                    return float(row["value"]), int(row["date"])
            return None, None
        except Exception as exc:  # noqa: BLE001
            print("  retry", ind, iso3, exc)
            time.sleep(2)
    return None, None


if __name__ == "__main__":
    recs = []
    for i, city in enumerate(CITIES, 1):
        print(f"[{i}/{len(CITIES)}] {city['country']} ({city['iso3']})")
        row = {"city": city["name"], "country": city["country"], "iso3": city["iso3"]}
        for ind, name in INDICATORS.items():
            val, year = fetch_indicator(city["iso3"], ind)
            row[name] = val
            row[name + "_year"] = year
            time.sleep(0.2)
        recs.append(row)
    out = pd.DataFrame(recs)
    out.to_csv(DATA_RAW / "country_indicators.csv", index=False, encoding="utf-8-sig")
    print(out[["city", "arrivals", "gdp_pc_usd", "ppp_factor", "homicide_per_100k"]].to_string())
