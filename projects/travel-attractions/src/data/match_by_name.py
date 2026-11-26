"""Second-pass entity linking by exact normalised name + city/country context.

Wikivoyage listings do not always carry a Wikidata QID.  For those rows we
look up the full Wikidata label index and keep matches whose description
mentions the city or country, which disambiguates common names such as
"Central Park" or "City Hall".  The highest-QRank match wins.
"""
from __future__ import annotations

import re
import sys
import unicodedata
from pathlib import Path

import duckdb
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITIES, CITY_BY_NAME, DATA_RAW  # noqa: E402


def simple_norm(s: str) -> str:
    s = unicodedata.normalize("NFKD", str(s)).encode("ascii", "ignore").decode()
    s = s.lower()
    s = re.sub(r"[^a-z0-9]+", " ", s)
    return " ".join(s.split())


def main():
    lst = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    lst = lst[lst.type.isin(["see", "do"])].copy()
    lst = lst[lst.name.astype(str).str.len() >= 4]
    lst["norm"] = lst.name.apply(simple_norm)
    lst = lst[lst.norm.str.len() >= 4]
    lst["country"] = lst.city.map(lambda c: CITY_BY_NAME[c]["country"])
    names = lst[["city", "country", "norm"]].drop_duplicates()
    print("names to look up", len(names))

    con = duckdb.connect()
    con.register("names", names)
    path = str(DATA_RAW / "wikidata.parquet").replace("\\", "/")
    out_path = str(DATA_RAW / "wd_name_matches.csv").replace("\\", "/")
    con.execute(f"""
        COPY (
            WITH matches AS (
                SELECT n.city, n.norm, w.wikidata_id, w.label, w.description,
                       w.instance_of, w.qrank,
                       ROW_NUMBER() OVER (PARTITION BY n.city, n.norm ORDER BY w.qrank DESC NULLS LAST) AS rn
                FROM read_parquet('{path}') w
                JOIN names n
                  ON regexp_replace(regexp_replace(lower(w.label), '[^a-z0-9]+', ' ', 'g'), '^ +| +$', '', 'g') = n.norm
                WHERE w.qrank IS NOT NULL
                  AND w.qrank > 0
                  AND lower(w.description) LIKE '%' || lower(n.city) || '%'
            )
            SELECT city, norm, wikidata_id, label, description, instance_of, qrank
            FROM matches WHERE rn = 1
        ) TO '{out_path}' (FORMAT CSV, HEADER)
    """)
    out = pd.read_csv(out_path)
    print(out.shape)
    print(out.groupby("city").size().to_string())
    print(out.head(10).to_string()[:2000])


if __name__ == "__main__":
    main()
