"""Collect attraction candidates from Wikidata via the QLever SPARQL endpoint.

QLever (University of Freiburg) exposes a full Wikidata index and is reachable
from networks where query.wikidata.org is not.  For every destination city we
query all items whose P31 is one of the attraction classes, that carry a
coordinate inside the city bounding box, together with the number of sitelinks
(a widely used notability / popularity proxy).

The endpoint enforces a request quota, so the script is resumable: it writes
one row per city to data/raw/wd_candidates.csv after each successful query and
skips cities that are already present.

Outputs
-------
data/raw/wd_candidates.csv : city, qid, lat, lon, sitelinks, class_qid
data/raw/wd_labels.csv     : qid, label
"""
from __future__ import annotations

import sys
import time
from pathlib import Path

import pandas as pd
import requests

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CLASS_QIDS, CITIES, DATA_RAW  # noqa: E402

EP = "https://qlever.cs.uni-freiburg.de/api/wikidata"
HEADERS = {
    "Accept": "application/sparql-results+json",
    "User-Agent": "travel-attraction-course-project/1.0 (student research)",
}
PREFIX = """PREFIX wd: <http://www.wikidata.org/entity/>
PREFIX wdt: <http://www.wikidata.org/prop/direct/>
PREFIX wikibase: <http://wikiba.se/ontology#>
PREFIX rdfs: <http://www.w3.org/2000/01/rdf-schema#>
PREFIX geo: <http://www.opengis.net/ont/geosparql#>
PREFIX geof: <http://www.opengis.net/def/function/geosparql/>
"""


def sparql(query: str, retries: int = 7, pause: float = 15.0) -> list[dict]:
    """Run a SELECT query, returning the bindings. Backs off on HTTP 429."""
    last = None
    for attempt in range(retries):
        try:
            r = requests.get(EP, params={"query": query}, headers=HEADERS, timeout=300)
            if r.status_code == 429:
                wait = 45 + 15 * attempt
                print(f"  429 quota, sleeping {wait}s ...", flush=True)
                time.sleep(wait)
                continue
            if r.status_code != 200:
                raise RuntimeError(f"HTTP {r.status_code}: {r.text[:200]}")
            payload = r.json()
            if "exception" in payload:
                raise RuntimeError(payload["exception"][:300])
            return payload["results"]["bindings"]
        except Exception as exc:  # noqa: BLE001
            last = exc
            wait = pause * (attempt + 1)
            print(f"  retry {attempt + 1}/{retries} after {wait:.1f}s: {exc}", flush=True)
            time.sleep(wait)
    raise RuntimeError(f"SPARQL failed: {last}")


def city_query(city: dict, with_label: bool = False) -> str:
    min_lat, max_lat, min_lon, max_lon = city["bbox"]
    values = " ".join(f"wd:{q}" for q in CLASS_QIDS)
    polygon = (
        f"POLYGON(({min_lon} {min_lat}, {max_lon} {min_lat}, "
        f"{max_lon} {max_lat}, {min_lon} {max_lat}, {min_lon} {min_lat}))"
    )
    label_part = '?item rdfs:label ?label . FILTER(LANG(?label)="en")' if with_label else ""
    label_var = "?label " if with_label else ""
    return PREFIX + f"""SELECT ?item ?cls ?lat ?lon ?sl {label_var}WHERE {{
  VALUES ?cls {{ {values} }}
  ?item wdt:P31 ?cls ; wdt:P625 ?coord ; wikibase:sitelinks ?sl .
  BIND(geof:latitude(?coord) AS ?lat)
  BIND(geof:longitude(?coord) AS ?lon)
  FILTER(geof:sfWithin(?coord, "{polygon}"^^geo:wktLiteral))
  FILTER(?sl >= 2)
  {label_part}
}}"""


def collect_candidates() -> pd.DataFrame:
    out_path = DATA_RAW / "wd_candidates.csv"
    done = set()
    frames = []
    if out_path.exists():
        old = pd.read_csv(out_path)
        done = set(old.city.unique())
        frames.append(old)
        print("resume, already have:", sorted(done))

    for i, city in enumerate(CITIES, 1):
        if city["name"] in done:
            continue
        print(f"[{i}/{len(CITIES)}] {city['name']} ...", flush=True)
        rows = sparql(city_query(city))
        recs = [{
            "city": city["name"],
            "qid": r["item"]["value"].rsplit("/", 1)[-1],
            "class_qid": r["cls"]["value"].rsplit("/", 1)[-1],
            "lat": float(r["lat"]["value"]),
            "lon": float(r["lon"]["value"]),
            "sitelinks": int(r["sl"]["value"]),
        } for r in rows]
        df = pd.DataFrame(recs)
        print(f"  rows={len(df)} unique_items={df.qid.nunique()}")
        frames.append(df)
        pd.concat(frames, ignore_index=True).drop_duplicates(
            ["city", "qid", "class_qid"]
        ).to_csv(out_path, index=False, encoding="utf-8-sig")
        time.sleep(12)

    out = pd.concat(frames, ignore_index=True).drop_duplicates(["city", "qid", "class_qid"])
    out.to_csv(out_path, index=False, encoding="utf-8-sig")
    print("saved", out.shape, "->", out_path)
    return out


def collect_labels(qids: list[str], batch: int = 100) -> pd.DataFrame:
    out_path = DATA_RAW / "wd_labels.csv"
    recs = []
    done = set()
    if out_path.exists():
        old = pd.read_csv(out_path)
        recs = old.to_dict("records")
        done = set(old.qid)
        print("resume labels:", len(done))
    todo = [q for q in qids if q not in done]
    total = (len(todo) + batch - 1) // batch
    for i in range(0, len(todo), batch):
        chunk = todo[i:i + batch]
        values = " ".join(f"wd:{q}" for q in chunk)
        q = PREFIX + (
            f'SELECT ?item ?label WHERE {{ VALUES ?item {{ {values} }} '
            '?item rdfs:label ?label . FILTER(LANG(?label)="en") }'
        )
        rows = sparql(q)
        for r in rows:
            recs.append({"qid": r["item"]["value"].rsplit("/", 1)[-1], "label": r["label"]["value"]})
        print(f"  labels {i + len(chunk)}/{len(todo)} (+{len(rows)})", flush=True)
        pd.DataFrame(recs).drop_duplicates("qid").to_csv(out_path, index=False, encoding="utf-8-sig")
        time.sleep(6)

    out = pd.DataFrame(recs).drop_duplicates("qid")
    out.to_csv(out_path, index=False, encoding="utf-8-sig")
    print("saved labels", out.shape)
    return out


if __name__ == "__main__":
    cand = collect_candidates()
    qids = sorted(cand.qid.unique().tolist())
    print("unique qids", len(qids))
    collect_labels(qids)
