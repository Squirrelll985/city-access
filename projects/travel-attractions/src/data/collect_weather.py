"""Monthly climate normals for each destination (Open-Meteo historical archive).

The archive API is free and needs no key.  We aggregate 2019-2025 daily data
into monthly normals: mean temperature, monthly precipitation, rainy days and
daily sunshine hours.
"""
from __future__ import annotations

import sys
import time
from pathlib import Path

import pandas as pd
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITIES, DATA_RAW  # noqa: E402

URL = "https://archive-api.open-meteo.com/v1/archive"
START, END = "2019-01-01", "2025-12-31"


def fetch(city: dict) -> pd.DataFrame:
    lat, lon = city["center"]
    params = {
        "latitude": lat, "longitude": lon,
        "start_date": START, "end_date": END,
        "daily": "temperature_2m_mean,precipitation_sum,sunshine_duration",
        "timezone": "auto",
    }
    for attempt in range(4):
        try:
            r = requests.get(URL, params=params, timeout=180)
            r.raise_for_status()
            daily = r.json()["daily"]
            break
        except Exception as exc:  # noqa: BLE001
            print("  retry", attempt, exc)
            time.sleep(3 * (attempt + 1))
    else:
        raise RuntimeError(f"weather failed for {city['name']}")

    df = pd.DataFrame({
        "date": pd.to_datetime(daily["time"]),
        "temp": daily["temperature_2m_mean"],
        "precip": daily["precipitation_sum"],
        "sun": daily["sunshine_duration"],
    })
    df["month"] = df.date.dt.month
    df["year"] = df.date.dt.year
    df["rainy"] = (df.precip > 1.0).astype(int)
    # normalise sunshine seconds -> hours
    df["sun_h"] = df.sun / 3600.0

    g = df.groupby(["year", "month"]).agg(
        temp=("temp", "mean"), precip=("precip", "sum"),
        rainy=("rainy", "sum"), sun_h=("sun_h", "sum"),
        days=("date", "count"),
    ).reset_index()
    norm = g.groupby("month").agg(
        temp_mean=("temp", "mean"),
        precip_mm=("precip", "mean"),
        rainy_days=("rainy", "mean"),
        sun_hours_day=("sun_h", lambda s: s.mean() / 30.4),
    ).reset_index()
    norm["city"] = city["name"]
    return norm


if __name__ == "__main__":
    frames = []
    for i, city in enumerate(CITIES, 1):
        print(f"[{i}/{len(CITIES)}] weather {city['name']}")
        frames.append(fetch(city))
        time.sleep(0.5)
    out = pd.concat(frames, ignore_index=True)
    out = out[["city", "month", "temp_mean", "precip_mm", "rainy_days", "sun_hours_day"]]
    out.to_csv(DATA_RAW / "weather_monthly.csv", index=False, encoding="utf-8-sig")
    print(out.shape, "->", DATA_RAW / "weather_monthly.csv")
