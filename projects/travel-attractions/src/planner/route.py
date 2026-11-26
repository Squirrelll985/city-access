"""Itinerary construction: budget-aware ranking, day clustering and routing.

The planner mixes three pools:
* sightseeing attractions (museum / church / park / landmark ...),
* experiences (canal cruise, walking tour, show, market ...),
* food stops (one per day, inserted at lunch).

A budget profile changes hotel/meal/transport assumptions and the ticket cap,
so the same city produces visibly different plans for 穷游 / 经济 / 舒适 / 品质.
"""
from __future__ import annotations

import math
from collections import defaultdict

import numpy as np
import pandas as pd

DURATION = {"museum": 120, "church": 45, "castle": 90, "tower": 45, "bridge": 30,
            "park": 60, "nature": 75, "entertainment": 150, "viewpoint": 30,
            "square": 45, "monument": 30, "landmark": 60, "experience": 120,
            "cruise": 90, "walk": 120, "bike": 150, "show": 120, "food": 60,
            "market": 60, "nightlife": 90, "shopping": 60}

PACE_PER_DAY = {"轻松": 3, "适中": 4, "紧凑": 5}

CORE_CATS = {"museum", "church", "castle", "tower", "bridge", "park", "nature",
             "entertainment", "viewpoint", "square", "monument", "landmark"}
EXP_CATS = {"experience", "cruise", "walk", "bike", "market"}

CORE_CAPS = {"museum": 2, "church": 2, "castle": 1, "tower": 1, "bridge": 1,
             "park": 2, "nature": 1, "entertainment": 1, "viewpoint": 1,
             "square": 2, "monument": 1, "landmark": 2}
EXP_CAPS = {"experience": 2, "cruise": 1, "walk": 1, "bike": 1, "show": 1,
            "market": 1, "shopping": 1, "nightlife": 1}

BUDGET_PROFILES = {
    "穷游": {"hotel": 0.55, "meal": 0.55, "transport": 0.50, "ticket_cap": 10,
             "free_bonus": 0.12, "cheap_bonus": 0.15, "over_penalty": 0.50, "label": "穷游"},
    "经济": {"hotel": 0.80, "meal": 0.80, "transport": 0.80, "ticket_cap": 25,
             "free_bonus": 0.07, "cheap_bonus": 0.10, "over_penalty": 0.40, "label": "经济"},
    "舒适": {"hotel": 1.00, "meal": 1.00, "transport": 1.00, "ticket_cap": 50,
             "free_bonus": 0.03, "cheap_bonus": 0.06, "over_penalty": 0.30, "label": "舒适"},
    "品质": {"hotel": 1.40, "meal": 1.30, "transport": 1.20, "ticket_cap": 90,
             "free_bonus": 0.00, "cheap_bonus": 0.02, "over_penalty": 0.20, "label": "品质"},
    "奢华": {"hotel": 1.80, "meal": 1.60, "transport": 1.30, "ticket_cap": 150,
             "free_bonus": 0.00, "cheap_bonus": 0.00, "over_penalty": 0.10, "label": "奢华"},
}


def haversine(lat1, lon1, lat2, lon2):
    r = 6371.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = p2 - p1
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return 2 * r * math.asin(math.sqrt(a))


def travel_minutes(km: float) -> int:
    if km <= 1.5:
        return int(km / 4.5 * 60 + 5)
    return int(km / 16 * 60 + 15)


def visit_minutes(row) -> int:
    base = DURATION.get(row.category, 60)
    factor = 0.8 + 0.4 * min(float(row.desc_len) / 600.0, 1.0)
    return int(base * factor)


def rank_candidates(df: pd.DataFrame, interests: list[str],
                    must_see: list[str] | None = None,
                    budget_profile: dict | None = None,
                    seed: int | None = None):
    d = df.copy()
    d["interest"] = d.category.isin(interests).astype(float) if interests else 0.5
    d["score"] = (0.80 * d.get("prob_must", d["tier"] / 2.0)
                  + 0.20 * d["interest"])
    if budget_profile:
        cap = float(budget_profile.get("ticket_cap", 50))
        price = d.price_eur.fillna(0).clip(lower=0)
        d["score"] += float(budget_profile.get("cheap_bonus", 0.06)) * (price <= cap * 0.5).astype(float)
        d["score"] += float(budget_profile.get("free_bonus", 0.03)) * (price == 0).astype(float)
        d["score"] -= float(budget_profile.get("over_penalty", 0.30)) * (price > cap).astype(float)
    d["score"] += np.where(d.get("source", "") == "experience", 0.04, 0.0)
    if seed is not None:
        d["score"] += np.random.default_rng(seed).normal(0, 0.008, len(d))
    if must_see:
        d.loc[d.name.isin(must_see), "score"] += 0.5
    return d.sort_values("score", ascending=False)


def select_mmr(cand: pd.DataFrame, k: int, lam: float = 0.22,
               max_per_cat: dict | None = None) -> pd.DataFrame:
    """Greedy selection with a hard per-category cap and a repetition penalty."""
    chosen: list[int] = []
    counts: dict[str, int] = defaultdict(int)
    pool = cand.reset_index(drop=True)

    def fill(allow_cap: bool):
        while len(chosen) < min(k, len(pool)):
            best_i, best_val = None, -1e9
            for i, r in pool.iterrows():
                if i in chosen:
                    continue
                cat = r.category
                if allow_cap and max_per_cat and counts[cat] >= max_per_cat.get(cat, 2):
                    continue
                sim = counts[cat] / max(1, len(chosen))
                val = r.score - lam * (counts[cat] ** 1.5) - 0.08 * sim
                if val > best_val:
                    best_val, best_i = val, i
            if best_i is None:
                break
            chosen.append(best_i)
            counts[pool.at[best_i, "category"]] += 1

    fill(True)
    if len(chosen) < min(k, len(pool)):
        fill(False)
    return pool.loc[chosen].copy()


def order_route(points: pd.DataFrame, start_lat: float, start_lon: float) -> list[int]:
    """Nearest neighbour followed by 2-opt (open route)."""
    if points.empty:
        return []
    idx = list(points.index)
    route, cur = [], (start_lat, start_lon)
    while idx:
        nxt = min(idx, key=lambda i: haversine(cur[0], cur[1], points.at[i, "lat"], points.at[i, "lon"]))
        route.append(nxt)
        cur = (points.at[nxt, "lat"], points.at[nxt, "lon"])
        idx.remove(nxt)

    def dist(a, b):
        return haversine(points.at[a, "lat"], points.at[a, "lon"],
                         points.at[b, "lat"], points.at[b, "lon"])

    improved = True
    while improved:
        improved = False
        for i in range(len(route) - 1):
            for j in range(i + 1, len(route)):
                a = (start_lat, start_lon) if i == 0 else (points.at[route[i - 1], "lat"], points.at[route[i - 1], "lon"])
                b = (points.at[route[i], "lat"], points.at[route[i], "lon"])
                c = (points.at[route[j], "lat"], points.at[route[j], "lon"])
                d = None if j == len(route) - 1 else (points.at[route[j + 1], "lat"], points.at[route[j + 1], "lon"])
                old = haversine(*a, *b) + (haversine(*c, *d) if d else 0)
                new = haversine(*a, *c) + (haversine(*b, *d) if d else 0)
                if new + 1e-6 < old:
                    route[i:j + 1] = reversed(route[i:j + 1])
                    improved = True
    return route


def _food_for(points: pd.DataFrame, food: pd.DataFrame, used: set,
              budget_profile: dict | None) -> pd.Series | None:
    if food.empty:
        return None
    cand = food[~food.name.isin(used)].copy()
    if cand.empty:
        return None
    if budget_profile:
        cap = float(budget_profile.get("ticket_cap", 50))
        cheap = cand[cand.price_eur.fillna(0) <= max(15, cap)]
        if len(cheap) >= 3:
            cand = cheap
    clat, clon = points.lat.mean(), points.lon.mean()
    cand["d"] = [haversine(clat, clon, a, b) for a, b in zip(cand.lat, cand.lon)]
    cand["food_score"] = cand.prob_must - 0.06 * cand.d
    return cand.sort_values("food_score", ascending=False).iloc[0]


def _insert_food(items: list[dict], food_row: pd.Series | None) -> list[dict]:
    if food_row is None:
        return items
    start = 12 * 60 + 30
    insert_at = len(items)
    for i, it in enumerate(items):
        if it["start"] >= start:
            insert_at = i
            break
    prev_end = items[insert_at - 1]["end"] if insert_at > 0 else 9 * 60
    fstart = max(start, prev_end + 10)
    fend = fstart + 60
    food = {
        "name": food_row["name"], "name_zh": food_row.get("name_zh", ""),
        "category": "food", "kind": "餐饮", "start": fstart, "end": fend,
        "price": 0.0 if pd.isna(food_row.price_eur) else float(food_row.price_eur),
        "lat": float(food_row.lat), "lon": float(food_row.lon),
        "tier": 1, "why": "本地餐馆或市集，解决午餐，顺便体验当地生活",
    }
    out = items[:insert_at] + [food]
    shift = 60 + 10
    for it in items[insert_at:]:
        it = dict(it)
        it["start"] += shift
        it["end"] += shift
        if it["end"] <= 19 * 60 + 30:
            out.append(it)
    return out


def build_itinerary(df: pd.DataFrame, days: int, interests: list[str], pace: str = "适中",
                    hotel: tuple[float, float] | None = None,
                    must_see: list[str] | None = None,
                    budget_profile: dict | None = None,
                    seed: int = 42) -> list[dict]:
    per_day = PACE_PER_DAY.get(pace, 4)
    core = df[df.category.isin(CORE_CATS)].copy()
    exp_cats = set(EXP_CATS)
    if "nightlife" in interests:
        exp_cats.add("nightlife")
    if "show" in interests:
        exp_cats.add("show")
    exp = df[df.category.isin(exp_cats)].copy()
    food = df[df.category == "food"].copy()

    n_exp = min(days, len(exp)) if len(exp) else 0
    n_core = max(days * 2, days * per_day - n_exp - days)
    core_sel = select_mmr(rank_candidates(core, interests, must_see, budget_profile, seed),
                          n_core, max_per_cat=CORE_CAPS)
    exp_sel = select_mmr(rank_candidates(exp, interests, must_see, budget_profile, seed + 1),
                         n_exp, max_per_cat=EXP_CAPS) if n_exp else exp.iloc[0:0]
    selected = pd.concat([core_sel, exp_sel], ignore_index=True)
    if selected.empty:
        return []
    coords = selected[["lat", "lon"]].values
    k = min(days, len(selected))
    if k <= 1:
        labels = np.zeros(len(selected), dtype=int)
    else:
        center = coords.mean(axis=0)
        ang = np.arctan2(coords[:, 0] - center[0],
                         (coords[:, 1] - center[1]) * np.cos(np.radians(center[0])))
        order = np.argsort(ang)
        labels = np.zeros(len(selected), dtype=int)
        for d, chunk in enumerate(np.array_split(order, k)):
            labels[chunk] = d
    selected["day"] = labels

    start = hotel or (df.lat.mean(), df.lon.mean())
    used_food: set = set()
    itinerary = []
    for day in range(k):
        pts = selected[selected.day == day]
        order = order_route(pts, start[0], start[1])
        clock, cur = 9 * 60, start
        items = []
        for idx in order:
            r = pts.loc[idx]
            km = haversine(cur[0], cur[1], r.lat, r.lon)
            arrive = clock + travel_minutes(km)
            dur = visit_minutes(r)
            open_m = int(r.open_min) if pd.notna(r.open_min) else 9 * 60
            close_m = int(r.close_min) if pd.notna(r.close_min) else 18 * 60
            if arrive < open_m:
                arrive = open_m
            latest = min(close_m, 19 * 60)
            if arrive + 30 > latest:
                continue
            if arrive + dur > latest:
                dur = max(30, latest - arrive)
            end = arrive + dur
            kind = "体验" if r.category in EXP_CATS else "景点"
            items.append({
                "name": r["name"], "name_zh": r.get("name_zh", ""),
                "category": r.category, "kind": kind, "start": arrive, "end": end,
                "price": 0.0 if pd.isna(r.price_eur) else float(r.price_eur),
                "lat": float(r.lat), "lon": float(r.lon), "tier": int(r.tier),
                "why": _why(r, kind),
            })
            clock = end + 10
            cur = (r.lat, r.lon)

        f = _food_for(pts, food, used_food, budget_profile)
        if f is not None:
            used_food.add(f["name"])
        items = _insert_food(items, f)
        itinerary.append({"day": day + 1, "items": items})
    return itinerary


def _why(row, kind: str) -> str:
    cat = row.category
    if kind == "餐饮":
        return "本地餐馆或市集，边吃边感受城市日常"
    if cat == "cruise":
        return "从水上看城市，换个视角，也省脚力"
    if cat in ("walk", "bike"):
        return "用脚步或单车串起街区，适合慢慢逛"
    if cat == "show":
        return "晚上看一场演出，体验当地文化"
    if cat == "experience":
        return "不是打卡点，而是更贴近当地生活的体验"
    if cat == "market":
        return "本地市集，适合边逛边吃、带点手信"
    if cat in ("park", "nature"):
        return "城市里的喘息空间，适合散步和拍照"
    if cat in ("viewpoint", "tower"):
        return "登高看城市天际线，傍晚光线最好"
    if cat == "square":
        return "街区漫步的起点，周边小店和咖啡馆多"
    if cat == "museum":
        return "了解城市历史与艺术的代表性博物馆"
    if cat == "church":
        return "建筑与艺术价值兼备，安静看细节"
    if cat == "castle":
        return "城市权力与历史的象征，适合半日参观"
    if cat == "bridge":
        return "城市地标，顺路走走拍拍"
    if cat in ("monument", "landmark"):
        return "城市记忆的坐标，路过时值得停一下"
    return "热度与口碑都不错，顺路安排"


def itinerary_cost(itinerary: list[dict], city_cost: dict, days: int) -> dict:
    attractions = [i for d in itinerary for i in d["items"] if i.get("kind") != "餐饮"]
    foods = [i for d in itinerary for i in d["items"] if i.get("kind") == "餐饮"]
    tickets = sum(i["price"] for i in attractions)
    known_food = sum(i["price"] for i in foods)
    other_meals = max(0, 3 * days - len(foods)) * city_cost["meal"]
    meals = known_food + other_meals
    hotel = city_cost["hotel"] * max(1, days - 1)
    transport = city_cost["transport"] * days
    return {"tickets": round(tickets, 1), "meals": round(meals, 1),
            "hotel": round(hotel, 1), "transport": round(transport, 1),
            "total": round(tickets + meals + hotel + transport, 1)}
