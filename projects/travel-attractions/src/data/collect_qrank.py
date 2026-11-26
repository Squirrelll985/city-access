"""Download the QRank dump with parallel HTTP range requests and keep only
the QIDs that occur in our Wikivoyage listings.

QRank aggregates page views across Wikimedia projects into a single
popularity score per Wikidata item.  The public dump is ~126 MB gzipped and
the server throttles a single connection, so we fetch 8 byte ranges in
parallel, concatenate them in order and decompress the result.
"""
from __future__ import annotations

import gzip
import io
import sys
import threading
from concurrent.futures import ThreadPoolExecutor, as_completed
from pathlib import Path

import pandas as pd
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import DATA_RAW  # noqa: E402

URL = "https://qrank.toolforge.org/download/qrank.csv.gz"
TOTAL = 126_008_420
N = 8
CHUNK = TOTAL // N + 1
TMP = DATA_RAW / "qrank_parts"
TMP.mkdir(exist_ok=True)
lock = threading.Lock()
done_bytes = [0]


def fetch(i: int) -> Path:
    start = i * CHUNK
    end = min(TOTAL - 1, (i + 1) * CHUNK - 1)
    out = TMP / f"part{i:02d}"
    if out.exists() and out.stat().st_size == end - start + 1:
        with lock:
            done_bytes[0] += out.stat().st_size
        return out
    headers = {"Range": f"bytes={start}-{end}", "User-Agent": "research-project/1.0"}
    for attempt in range(5):
        try:
            with requests.get(URL, headers=headers, stream=True, timeout=600) as r:
                r.raise_for_status()
                with open(out, "wb") as f:
                    for chunk in r.iter_content(1 << 16):
                        f.write(chunk)
            with lock:
                done_bytes[0] += out.stat().st_size
                print(f"  part{i} done {done_bytes[0]/1e6:.1f}/{TOTAL/1e6:.1f} MB", flush=True)
            return out
        except Exception as exc:  # noqa: BLE001
            print(f"  part{i} retry {attempt}: {exc}", flush=True)
    raise RuntimeError(f"part {i} failed")


if __name__ == "__main__":
    with ThreadPoolExecutor(max_workers=N) as ex:
        futs = [ex.submit(fetch, i) for i in range(N)]
        parts = [f.result() for f in as_completed(futs)]
    parts = sorted(parts)
    raw = DATA_RAW / "qrank.csv.gz"
    with open(raw, "wb") as out:
        for p in parts:
            out.write(p.read_bytes())
    print("concatenated", raw.stat().st_size, "expected", TOTAL)

    # keep only QIDs used by the listings
    listings = pd.read_csv(DATA_RAW / "wv_listings_raw.csv")
    keep = set(listings.wikidata.dropna().astype(str).str.upper())
    print("qids of interest", len(keep))
    rows = []
    with gzip.open(raw, "rt", encoding="utf-8", errors="ignore") as f:
        header = f.readline()
        for line in f:
            qid, _, score = line.partition(",")
            if qid in keep:
                rows.append((qid, float(score)))
    out = pd.DataFrame(rows, columns=["qid", "qrank"])
    out.to_csv(DATA_RAW / "qrank_scores.csv", index=False, encoding="utf-8-sig")
    print("matched", out.shape, "->", DATA_RAW / "qrank_scores.csv")
