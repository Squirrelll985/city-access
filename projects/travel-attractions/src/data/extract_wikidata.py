"""Extract the Wikidata rows (label, description, P31, QRank) that we need.

The full linked-Wikimedia parquet has 12.5M items.  DuckDB filters it against
the QIDs that occur in the Wikivoyage listings and in the QLever candidate
table, which takes a couple of seconds and keeps the deliverable small.
"""
from __future__ import annotations

import sys
from pathlib import Path

import duckdb
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_RAW  # noqa: E402

SRC = DATA_RAW / "wikidata.parquet"
OUT = DATA_RAW / "wikidata_subset.csv"


def main():
    listing = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    qids = set(listing.wikidata.dropna().astype(str).str.upper())
    cand_path = DATA_RAW / "wd_candidates.csv"
    if cand_path.exists():
        cand = pd.read_csv(cand_path)
        qids |= set(cand.qid.dropna().astype(str).str.upper())
    # a few extra QIDs used for category labels / manual checks
    qids |= {"Q33506", "Q16970", "Q4989906", "Q23413", "Q12518", "Q12280",
             "Q22698", "Q174782", "Q570116", "Q243", "Q19675"}
    qids = sorted(q for q in qids if q.startswith("Q") and q[1:].isdigit())
    print("qids of interest", len(qids))

    con = duckdb.connect()
    df = pd.DataFrame({"wikidata_id": qids})
    con.register("qids", df)
    path = str(SRC).replace("\\", "/")
    con.execute(f"""
        COPY (
            SELECT w.wikidata_id, w.label, w.description, w.instance_of, w.qrank
            FROM read_parquet('{path}') w
            JOIN qids q ON q.wikidata_id = w.wikidata_id
        ) TO '{str(OUT).replace(chr(92), "/")}' (FORMAT CSV, HEADER, DELIMITER ',')
    """)
    out = pd.read_csv(OUT)
    print(out.shape)
    print(out.head(5).to_string()[:1500])
    print("qrank coverage", out.qrank.notna().mean().round(3))


if __name__ == "__main__":
    main()
