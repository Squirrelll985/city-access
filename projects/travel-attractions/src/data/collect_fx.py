"""Daily foreign-exchange reference rates (USD base) from open.er-api.com."""
from __future__ import annotations

import sys
from pathlib import Path

import pandas as pd
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_RAW  # noqa: E402


def fetch_rates() -> pd.DataFrame:
    r = requests.get("https://open.er-api.com/v6/latest/USD", timeout=60)
    r.raise_for_status()
    payload = r.json()
    rates = payload["rates"]
    df = pd.DataFrame(sorted(rates.items()), columns=["currency", "per_usd"])
    df["fetched_utc"] = payload.get("time_last_update_utc")
    df.to_csv(DATA_RAW / "fx_rates_usd.csv", index=False, encoding="utf-8-sig")
    return df


if __name__ == "__main__":
    df = fetch_rates()
    print(df[df.currency.isin(["EUR", "GBP", "JPY", "KRW", "THB", "SGD", "AUD"])].to_string(index=False))
