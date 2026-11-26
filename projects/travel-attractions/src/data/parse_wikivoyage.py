"""Parse Wikivoyage wikitext into structured attraction / food / hotel listings.

Wikivoyage city guides store points of interest in templates such as

    {{see | name=Louvre Museum | lat=48.8606 | long=2.3376 | price=€17
          | hours=Mo,Th,Sa,Su 09:00-18:00 | content=... }}

This module extracts those templates (including the generic ``{{listing}}``
form), keeps the section they appear in, cleans the wiki markup, and writes
three tidy tables: attractions, sleep and eat listings.  City-level advice
sections (Stay safe, Respect, Cope ...) are exported separately and later used
for the "tourist trap / practical tips" component.
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITIES, DATA_RAW  # noqa: E402

LISTING_TEMPLATES = {"see", "do", "listing", "eat", "sleep", "buy", "drink"}
ATTRACTION_SECTIONS = {"see", "do"}

HEADING_RE = re.compile(r"^(={2,6})\s*(.+?)\s*\1\s*$", re.MULTILINE)


# --------------------------------------------------------------------------- #
# wiki markup helpers
# --------------------------------------------------------------------------- #
def find_templates(text: str):
    """Yield (start, end, body) for every top-level {{...}} block."""
    i = 0
    n = len(text)
    while i < n - 1:
        start = text.find("{{", i)
        if start == -1:
            return
        depth = 0
        j = start
        while j < n - 1:
            if text.startswith("{{", j):
                depth += 1
                j += 2
            elif text.startswith("}}", j):
                depth -= 1
                j += 2
                if depth == 0:
                    break
            else:
                j += 1
        if depth != 0:
            return
        yield start, j, text[start + 2:j - 2]
        i = j


def split_top_level(body: str, sep: str = "|") -> list[str]:
    parts, buf = [], []
    brace = link = 0
    i = 0
    while i < len(body):
        if body.startswith("{{", i):
            brace += 1; buf.append("{{"); i += 2; continue
        if body.startswith("}}", i):
            brace -= 1; buf.append("}}"); i += 2; continue
        if body.startswith("[[", i):
            link += 1; buf.append("[["); i += 2; continue
        if body.startswith("]]", i):
            link -= 1; buf.append("]]"); i += 2; continue
        ch = body[i]
        if ch == sep and brace == 0 and link == 0:
            parts.append("".join(buf)); buf = []
        else:
            buf.append(ch)
        i += 1
    parts.append("".join(buf))
    return parts


def parse_params(body: str) -> tuple[str, dict[str, str]]:
    parts = split_top_level(body)
    name = parts[0].strip().lower() if parts else ""
    params: dict[str, str] = {}
    for part in parts[1:]:
        if "=" not in part:
            continue
        k, v = part.split("=", 1)
        params[k.strip().lower()] = v.strip()
    return name, params


def clean_wiki(text: str) -> str:
    if not text:
        return ""
    s = text
    s = re.sub(r"<ref[^>]*>.*?</ref>", " ", s, flags=re.S | re.I)
    s = re.sub(r"<ref[^>]*/>", " ", s, flags=re.I)
    s = re.sub(r"<!--.*?-->", " ", s, flags=re.S)
    s = re.sub(r"\{\{dead link\|[^}]*\}\}", " ", s, flags=re.I)
    s = re.sub(r"\{\{lang\|[^|]*\|([^}]*)\}\}", r"\1", s, flags=re.I)
    s = re.sub(r"\{\{[^{}]*\}\}", " ", s)
    s = re.sub(r"\[\[[^\]|]*\|([^\]]*)\]\]", r"\1", s)
    s = re.sub(r"\[\[([^\]]*)\]\]", r"\1", s)
    s = re.sub(r"\[https?://\S+\s+([^\]]*)\]", r"\1", s)
    s = re.sub(r"\[https?://\S+\]", " ", s)
    s = re.sub(r"'{2,}", "", s)
    s = re.sub(r"<[^>]+>", " ", s)
    s = s.replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", '"')
    s = re.sub(r"\s+", " ", s)
    return s.strip(" ,;:")


def section_map(text: str) -> list[tuple[int, str, int]]:
    out = []
    for m in HEADING_RE.finditer(text):
        out.append((m.start(), m.group(2).strip(), len(m.group(1))))
    return out


def section_at(heads: list[tuple[int, str, int]], pos: int) -> tuple[str, str]:
    """Return (nearest heading, nearest level-2 heading) before pos."""
    cur, parent = "", ""
    for start, name, level in heads:
        if start <= pos:
            cur = name
            if level == 2:
                parent = name
        else:
            break
    return cur, parent


def extract_section_text(text: str, wanted: set[str]) -> dict[str, str]:
    """Return cleaned text for the requested level-2 sections."""
    heads = section_map(text)
    out: dict[str, str] = {}
    for idx, (start, name, level) in enumerate(heads):
        key = name.strip().lower()
        if key not in wanted:
            continue
        end = heads[idx + 1][0] if idx + 1 < len(heads) else len(text)
        for nxt_start, _, nxt_level in heads[idx + 1:]:
            if nxt_level <= level:
                end = nxt_start
                break
        out[key] = clean_wiki(text[start:end])
    return out


# --------------------------------------------------------------------------- #
# parsing
# --------------------------------------------------------------------------- #
def city_for_title(title: str) -> tuple[str, str, str] | None:
    """Return (city, district) for a page title, or None if not a target page."""
    for city in CITIES:
        for pref in city["wv_prefixes"]:
            if title == pref:
                return city["name"], "中心城区", pref
            if title.startswith(pref + "/"):
                return city["name"], title[len(pref) + 1:], pref
    return None


def parse_page(title: str, wikitext: str) -> tuple[list[dict], dict]:
    heads = section_map(wikitext)
    listings = []
    for start, end, body in find_templates(wikitext):
        tname, p = parse_params(body)
        if tname not in LISTING_TEMPLATES:
            continue
        typ = p.get("type", "").strip().lower() or tname
        if typ == "listing":
            typ = p.get("type", "").strip().lower()
        section, parent = section_at(heads, start)
        if typ not in {"see", "do"} and parent.strip().lower() in {"see", "do"}:
            typ = parent.strip().lower()
        rec = {
            "page": title,
            "section": section,
            "type": typ,
            "name": clean_wiki(p.get("name", "")),
            "alt": clean_wiki(p.get("alt", "")),
            "lat": p.get("lat", ""),
            "lon": p.get("long", p.get("lon", "")),
            "address": clean_wiki(p.get("address", "")),
            "price_raw": clean_wiki(p.get("price", "")),
            "hours_raw": clean_wiki(p.get("hours", "")),
            "content": clean_wiki(p.get("content", "")),
            "wikidata": p.get("wikidata", "").strip(),
            "wikipedia": p.get("wikipedia", "").strip(),
            "url": p.get("url", "").strip(),
        }
        if not rec["name"]:
            continue
        listings.append(rec)
    tips = extract_section_text(wikitext, {"stay safe", "respect", "cope", "understand",
                                           "get in", "get around", "eat", "sleep", "buy"})
    return listings, tips


def main() -> None:
    src = DATA_RAW / "wikivoyage.parquet"
    if not src.exists():
        raise SystemExit("wikivoyage.parquet not found")
    df = pd.read_parquet(src, columns=["title", "article_body_wikitext"])
    print("loaded", df.shape)

    listing_rows: list[dict] = []
    tip_rows: list[dict] = []
    page_count = 0
    for title, wikitext in zip(df["title"], df["article_body_wikitext"]):
        if not isinstance(title, str) or not isinstance(wikitext, str):
            continue
        hit = city_for_title(title)
        if hit is None:
            continue
        city, district, base = hit
        page_count += 1
        listings, tips = parse_page(title, wikitext)
        for rec in listings:
            rec.update(city=city, district=district, base_page=base)
            listing_rows.append(rec)
        for sec, txt in tips.items():
            if txt:
                tip_rows.append({"city": city, "page": title, "section": sec, "text": txt})
        if page_count % 20 == 0:
            print("  pages", page_count, "listings", len(listing_rows), flush=True)

    out = pd.DataFrame(listing_rows)
    out.to_csv(DATA_RAW / "wv_listings_raw.csv", index=False, encoding="utf-8-sig")
    tips_df = pd.DataFrame(tip_rows)
    tips_df.to_csv(DATA_RAW / "wv_city_tips.csv", index=False, encoding="utf-8-sig")
    print("pages", page_count, "listings", out.shape, "tips", tips_df.shape)
    print(out.groupby(["city", "type"]).size().unstack(fill_value=0).to_string())


if __name__ == "__main__":
    main()
