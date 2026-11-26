"""空间分析核心：步行网络、等时圈、覆盖率、空间查询与选址模拟。"""
from __future__ import annotations

import heapq
import json
import math
from collections import defaultdict
from datetime import datetime
from pathlib import Path
from typing import Iterable

import numpy as np
from shapely.geometry import LineString, Point, Polygon, mapping, shape
from shapely.ops import unary_union

from .config import (
    CATEGORIES,
    CATEGORY_ORDER,
    CITY_DATA_PATH,
    COVERAGE_TARGET,
    DEFAULT_BAND,
    DISTRICT_NAME,
    TIME_BANDS,
    WALK_SPEED,
)
from .geo import feature_collection, geom_to_feature, lonlat_geom_to_local, to_local, to_lonlat


def dijkstra(adjacency: list[list[tuple[int, float]]], sources: Iterable[int]) -> list[float]:
    """无向带权图最短路，权重为米。"""
    dist = [math.inf] * len(adjacency)
    heap: list[tuple[float, int]] = []
    for s in sources:
        if 0 <= s < len(adjacency):
            dist[s] = 0.0
            heapq.heappush(heap, (0.0, s))
    while heap:
        d, u = heapq.heappop(heap)
        if d > dist[u] + 1e-9:
            continue
        for v, w in adjacency[u]:
            nd = d + w
            if nd + 1e-9 < dist[v]:
                dist[v] = nd
                heapq.heappush(heap, (nd, v))
    return dist


def path_to_svg(coords):
    return " ".join(f"{x:.1f},{y:.1f}" for x, y in coords)


class AnalysisService:
    def __init__(self, city_path: Path = CITY_DATA_PATH):
        with Path(city_path).open(encoding="utf-8") as fh:
            self.city = json.load(fh)
        self.meta = self.city["meta"]
        self.district = shape(self.city["district"]["geometry"])
        self.district_local = lonlat_geom_to_local(self.district)

        self.communities = []
        self.community_polys: dict[str, Polygon] = {}
        for feat in self.city["communities"]["features"]:
            props = dict(feat["properties"])
            geom = shape(feat["geometry"])
            props["geometry"] = geom
            props["local"] = lonlat_geom_to_local(geom)
            self.communities.append(props)
            self.community_polys[props["id"]] = props["local"]
        self.community_by_id = {c["id"]: c for c in self.communities}

        self.facilities = []
        for feat in self.city["facilities"]["features"]:
            props = dict(feat["properties"])
            props["geometry"] = shape(feat["geometry"])
            props["local"] = Point(*to_local(props["geometry"].x, props["geometry"].y))
            self.facilities.append(props)
        self.facility_by_id = {f["id"]: f for f in self.facilities}
        self.facilities_by_cat: dict[str, list[dict]] = {c: [] for c in CATEGORY_ORDER}
        for f in self.facilities:
            self.facilities_by_cat[f["category"]].append(f)

        nodes = np.asarray(self.city["network"]["nodes"], dtype=float)
        self.nodes = nodes
        self.adjacency: list[list[tuple[int, float]]] = [[] for _ in range(len(nodes))]
        self.edges: list[tuple[int, int, float]] = []
        for a, b, length in self.city["network"]["edges"]:
            self.adjacency[a].append((int(b), float(length)))
            self.adjacency[b].append((int(a), float(length)))
            self.edges.append((int(a), int(b), float(length)))

        self.grid = self._build_grid()
        self.grid_population = np.asarray([c["population"] for c in self.grid], dtype=float)
        self.grid_access_m = np.asarray([c["access_m"] for c in self.grid], dtype=float)
        self.grid_node = np.asarray([c["node"] for c in self.grid], dtype=int)
        self.total_population = float(self.grid_population.sum())

        self.cat_node_dist: dict[str, list[float]] = {}
        self.cat_seconds: dict[str, np.ndarray] = {}
        for cat in CATEGORY_ORDER:
            sources = sorted({f["node"] for f in self.facilities_by_cat[cat]})
            self.cat_node_dist[cat] = dijkstra(self.adjacency, sources)
            self.cat_seconds[cat] = self._grid_seconds(self.cat_node_dist[cat])

        self._community_cache: dict[str, dict] = {}
        self._point_cache: dict[tuple[float, float, int], dict] = {}
        self._iso_cache: dict[tuple[str, tuple[int, ...]], list[dict]] = {}
        self._service_cache: dict[tuple[str, int], dict] = {}
        self._heatmap_cache: dict[int, dict] = {}
        self._community_dijkstra: dict[str, list[float]] = {}
        self._community_stats = self._build_community_stats()
        self.overview = self._build_overview()

    # ------------------------------------------------------------------
    # 基础构建
    # ------------------------------------------------------------------
    def _nearest_node(self, x: float, y: float) -> int:
        d2 = (self.nodes[:, 0] - x) ** 2 + (self.nodes[:, 1] - y) ** 2
        return int(np.argmin(d2))

    def _build_grid(self) -> list[dict]:
        minx, miny, maxx, maxy = self.district_local.bounds
        step = 55.0
        cells: list[dict] = []
        community_density = {
            c["id"]: c["population"] / max(c["local"].area, 1) for c in self.communities
        }
        default_density = self.meta["population"] / max(self.district_local.area, 1)
        x = minx
        while x < maxx:
            y = miny
            while y < maxy:
                rect = Polygon(
                    [(x, y), (x + step, y), (x + step, y + step), (x, y + step)]
                )
                inter = rect.intersection(self.district_local)
                if not inter.is_empty and inter.area > 260:
                    polys = [inter] if inter.geom_type == "Polygon" else list(inter.geoms)
                    for poly in polys:
                        if poly.area < 260:
                            continue
                        centroid = poly.centroid
                        node = self._nearest_node(centroid.x, centroid.y)
                        nx, ny = self.nodes[node]
                        access = math.hypot(centroid.x - nx, centroid.y - ny)
                        cid = self._community_at(centroid)
                        density = community_density.get(cid, default_density) if cid else default_density
                        cells.append(
                            {
                                "poly": poly,
                                "centroid": centroid,
                                "node": node,
                                "access_m": access,
                                "area": poly.area,
                                "community_id": cid,
                                "population": poly.area * density,
                            }
                        )
                y += step
            x += step
        return cells

    def _community_at(self, point: Point) -> str | None:
        for cid, poly in self.community_polys.items():
            if poly.contains(point):
                return cid
        best = None
        for cid, poly in self.community_polys.items():
            d = poly.distance(point)
            if best is None or d < best[0]:
                best = (d, cid)
        return best[1] if best and best[0] < 40 else None

    def _grid_seconds(self, node_dist: list[float]) -> np.ndarray:
        d = np.asarray([node_dist[i] for i in self.grid_node], dtype=float)
        return (self.grid_access_m * 1.2 + d) / WALK_SPEED

    def _build_community_stats(self) -> dict[str, dict]:
        stats: dict[str, dict] = {}
        for c in self.communities:
            idx = [i for i, cell in enumerate(self.grid) if cell["community_id"] == c["id"]]
            pop = self.grid_population[idx] if idx else np.array([])
            rates = {}
            rates_by_band = {}
            for cat in CATEGORY_ORDER:
                seconds = self.cat_seconds[cat][idx] if idx else np.array([])
                for band in TIME_BANDS:
                    covered = float(pop[seconds <= band].sum() / pop.sum()) if pop.sum() else 0.0
                    rates_by_band.setdefault(band, {})[cat] = covered
                rates[cat] = rates_by_band[DEFAULT_BAND][cat]
            all_rates = {}
            for band in TIME_BANDS:
                if idx:
                    covered_all = np.ones(len(idx), dtype=bool)
                    for cat in CATEGORY_ORDER:
                        covered_all &= self.cat_seconds[cat][idx] <= band
                    all_rates[band] = float(pop[covered_all].sum() / pop.sum()) if pop.sum() else 0.0
                else:
                    all_rates[band] = 0.0
            stats[c["id"]] = {
                "population": float(pop.sum()),
                "rates": rates,
                "rates_by_band": rates_by_band,
                "all_rates": all_rates,
                "all_rate": all_rates[DEFAULT_BAND],
            }
        return stats

    def _build_overview(self) -> dict:
        band_stats = {}
        for band in TIME_BANDS:
            cat_stats = {}
            for cat in CATEGORY_ORDER:
                covered = self.cat_seconds[cat] <= band
                rate = float(self.grid_population[covered].sum() / self.total_population)
                cat_stats[cat] = {
                    "coverage": rate,
                    "covered_population": int(self.grid_population[covered].sum()),
                    "facilities": len(self.facilities_by_cat[cat]),
                }
            all_covered = np.ones(len(self.grid), dtype=bool)
            for cat in CATEGORY_ORDER:
                all_covered &= self.cat_seconds[cat] <= band
            band_stats[band] = {
                "categories": cat_stats,
                "all_coverage": float(self.grid_population[all_covered].sum() / self.total_population),
            }

        community_rows = []
        for c in self.communities:
            s = self._community_stats[c["id"]]
            score, grade, nearest = self._score_community(c["id"], DEFAULT_BAND, s)
            community_rows.append(
                {
                    "id": c["id"],
                    "name": c["name"],
                    "population": c["population"],
                    "score": round(score, 1),
                    "grade": grade,
                    "coverage": round(s["all_rate"] * 100, 1),
                    "rates": {k: round(v * 100, 1) for k, v in s["rates"].items()},
                    "nearest": nearest,
                }
            )

        gaps = []
        for c in self.communities:
            s = self._community_stats[c["id"]]
            for cat in CATEGORY_ORDER:
                rate = s["rates"][cat]
                if rate < 0.7:
                    gaps.append(
                        {
                            "community_id": c["id"],
                            "community_name": c["name"],
                            "category": cat,
                            "category_name": CATEGORIES[cat]["name"],
                            "coverage": round(rate * 100, 1),
                            "uncovered_population": int(round(c["population"] * (1 - rate))),
                            "advice": CATEGORIES[cat]["advice"],
                        }
                    )
        gaps.sort(key=lambda g: (-g["uncovered_population"], g["coverage"]))
        top_gaps = gaps[:8]

        total_cov = band_stats[DEFAULT_BAND]["all_coverage"]
        category_mean = float(
            np.mean([band_stats[DEFAULT_BAND]["categories"][cat]["coverage"] for cat in CATEGORY_ORDER])
        )
        composite_index = category_mean * 100 * 0.62 + total_cov * 100 * 0.38
        return {
            "total_population": int(self.total_population),
            "declared_population": self.meta["population"],
            "community_count": len(self.communities),
            "facility_count": len(self.facilities),
            "district_area_km2": self.meta["area_km2"],
            "bands": band_stats,
            "community_rows": sorted(community_rows, key=lambda r: r["score"], reverse=True),
            "gaps": top_gaps,
            "blind_spot_count": len(gaps),
            "composite_coverage": round(total_cov * 100, 1),
            "category_mean": round(category_mean * 100, 1),
            "composite_index": round(composite_index, 1),
            "grade": self._grade(composite_index),
        }

    # ------------------------------------------------------------------
    # 评分
    # ------------------------------------------------------------------
    @staticmethod
    def _grade(score: float) -> str:
        if score >= 85:
            return "A"
        if score >= 75:
            return "B+"
        if score >= 65:
            return "B"
        if score >= 55:
            return "C"
        return "D"

    @staticmethod
    def _time_score(minutes: float | None) -> float:
        if minutes is None:
            return 10.0
        if minutes <= 5:
            return 100.0
        if minutes <= 10:
            return 85.0
        if minutes <= 15:
            return 68.0
        if minutes <= 20:
            return 38.0
        return 12.0

    def _facility_times_from_node(self, node: int, access_m: float = 0.0) -> tuple[list[float], list[float]]:
        dist = dijkstra(self.adjacency, [node])
        times = []
        distances = []
        for f in self.facilities:
            d = dist[f["node"]]
            if math.isinf(d):
                times.append(math.inf)
                distances.append(math.inf)
            else:
                total = access_m * 1.2 + d
                distances.append(total)
                times.append(total / WALK_SPEED)
        return times, distances

    def _score_community(self, cid: str, band: int, stats: dict | None = None):
        stats = stats or self._community_stats[cid]
        c = self.community_by_id[cid]
        p = c["local"].representative_point()
        node = self._nearest_node(p.x, p.y)
        nx, ny = self.nodes[node]
        access = math.hypot(p.x - nx, p.y - ny)
        if cid not in self._community_dijkstra:
            self._community_dijkstra[cid] = dijkstra(self.adjacency, [node])
        dist = self._community_dijkstra[cid]
        nearest = {}
        for cat in CATEGORY_ORDER:
            best = None
            best_f = None
            for f in self.facilities_by_cat[cat]:
                d = dist[f["node"]]
                if math.isinf(d):
                    continue
                t = (access * 1.2 + d) / WALK_SPEED / 60
                if best is None or t < best:
                    best = t
                    best_f = f
            nearest[cat] = {
                "minutes": round(best, 1) if best is not None else None,
                "facility": best_f["name"] if best_f else None,
                "facility_id": best_f["id"] if best_f else None,
            }
        coverage_score = float(np.mean([stats["rates"][cat] for cat in CATEGORY_ORDER])) * 100
        time_score = float(np.mean([self._time_score(nearest[cat]["minutes"]) for cat in CATEGORY_ORDER]))
        score = coverage_score * 0.55 + time_score * 0.45
        return score, self._grade(score), nearest

    # ------------------------------------------------------------------
    # 等时圈 / 服务范围
    # ------------------------------------------------------------------
    def _buffer_network(self, threshold: float, dist: list[float], radius: float) -> Polygon | None:
        lines = []
        for a, b, _ in self.edges:
            if dist[a] <= threshold and dist[b] <= threshold:
                lines.append(LineString([self.nodes[a], self.nodes[b]]))
        if not lines:
            return None
        merged = unary_union(lines)
        buffered = merged.buffer(radius, quad_segs=6)
        return buffered.intersection(self.district_local).buffer(0)

    def iso_for_community(self, cid: str) -> list[dict]:
        key = (cid, TIME_BANDS)
        if key in self._iso_cache:
            return self._iso_cache[key]
        c = self.community_by_id[cid]
        p = c["local"].representative_point()
        node = self._nearest_node(p.x, p.y)
        dist = dijkstra(self.adjacency, [node])
        result = self._make_iso(dist, node, radius_by_band={300: 72, 600: 96, 900: 120})
        self._iso_cache[key] = result
        return result

    def iso_for_point(self, lon: float, lat: float) -> list[dict]:
        x, y = to_local(lon, lat)
        node = self._nearest_node(x, y)
        dist = dijkstra(self.adjacency, [node])
        return self._make_iso(dist, node, radius_by_band={300: 72, 600: 96, 900: 120})

    def _make_iso(self, dist: list[float], origin_node: int, radius_by_band: dict[int, float]) -> list[dict]:
        out = []
        for band in TIME_BANDS:
            thresh = band * WALK_SPEED
            radius = radius_by_band.get(band, 50)
            geom = self._buffer_network(thresh, dist, radius)
            if geom is None or geom.is_empty:
                geom = Point(self.nodes[origin_node]).buffer(radius)
            geom = geom.simplify(9, preserve_topology=True)
            out.append(
                {
                    "band": band,
                    "minutes": band // 60,
                    "label": f"{band // 60}分钟",
                    "geometry": geom_to_feature(
                        geom,
                        {
                            "band": band,
                            "minutes": band // 60,
                            "label": f"{band // 60}分钟步行圈",
                        },
                    )["geometry"],
                }
            )
        return out

    def service_area(self, cat: str, band: int = DEFAULT_BAND) -> dict:
        key = (cat, band)
        if key in self._service_cache:
            return self._service_cache[key]
        threshold = band * WALK_SPEED
        geom = self._buffer_network(threshold, self.cat_node_dist[cat], 92)
        if geom is None:
            geom = unary_union([f["local"].buffer(60) for f in self.facilities_by_cat[cat]]).intersection(
                self.district_local
            )
        geom = geom.simplify(10, preserve_topology=True)
        feat = geom_to_feature(
            geom,
            {
                "category": cat,
                "category_name": CATEGORIES[cat]["name"],
                "band": band,
                "minutes": band // 60,
                "color": CATEGORIES[cat]["color"],
            },
        )
        self._service_cache[key] = feat
        return feat

    # ------------------------------------------------------------------
    # 社区诊断
    # ------------------------------------------------------------------
    def community_analysis(self, cid: str, band: int = DEFAULT_BAND) -> dict:
        if cid not in self.community_by_id:
            raise KeyError(cid)
        cache_key = cid
        if cache_key in self._community_cache:
            cached = self._community_cache[cache_key]
            if band == DEFAULT_BAND:
                return cached
        c = self.community_by_id[cid]
        p = c["local"].representative_point()
        node = self._nearest_node(p.x, p.y)
        nx, ny = self.nodes[node]
        access = math.hypot(p.x - nx, p.y - ny)
        dist = dijkstra(self.adjacency, [node])
        times, distances = self._facility_times_from_node(node, access)

        fac_rows = []
        for f, t, d in zip(self.facilities, times, distances):
            fac_rows.append(
                {
                    "id": f["id"],
                    "name": f["name"],
                    "category": f["category"],
                    "category_name": CATEGORIES[f["category"]]["name"],
                    "address": f["address"],
                    "hours": f["hours"],
                    "lon": f["geometry"].x,
                    "lat": f["geometry"].y,
                    "time_min": round(t / 60, 1) if not math.isinf(t) else None,
                    "distance_m": round(d) if not math.isinf(d) else None,
                    "within_15": bool(t <= 900) if not math.isinf(t) else False,
                }
            )
        fac_rows.sort(key=lambda row: (row["time_min"] is None, row["time_min"] or 999))

        cat_rows = {}
        for cat in CATEGORY_ORDER:
            cat_fac = [f for f in fac_rows if f["category"] == cat]
            nearest = cat_fac[0] if cat_fac else None
            counts = {band_: sum(1 for f in cat_fac if f["time_min"] is not None and f["time_min"] * 60 <= band_) for band_ in TIME_BANDS}
            stats = self._community_stats[cid]
            cat_rows[cat] = {
                "key": cat,
                "name": CATEGORIES[cat]["name"],
                "color": CATEGORIES[cat]["color"],
                "coverage": round(stats["rates"][cat] * 100, 1),
                "coverage_bands": {
                    str(b): round(stats["rates_by_band"][b][cat] * 100, 1) for b in TIME_BANDS
                },
                "nearest": nearest,
                "counts": {str(k): v for k, v in counts.items()},
                "within_15": counts[900] > 0,
            }

        stats = self._community_stats[cid]
        nearest = {
            cat: {
                "minutes": cat_rows[cat]["nearest"]["time_min"] if cat_rows[cat]["nearest"] else None,
                "facility": cat_rows[cat]["nearest"]["name"] if cat_rows[cat]["nearest"] else None,
            }
            for cat in CATEGORY_ORDER
        }
        coverage_score = float(np.mean([stats["rates"][cat] for cat in CATEGORY_ORDER])) * 100
        time_score = float(np.mean([self._time_score(nearest[cat]["minutes"]) for cat in CATEGORY_ORDER]))
        score = coverage_score * 0.55 + time_score * 0.45
        all_rate = stats["all_rates"][DEFAULT_BAND]

        gaps = []
        for cat in CATEGORY_ORDER:
            rate = stats["rates"][cat]
            ntime = nearest[cat]["minutes"]
            if rate < 0.7 or (ntime is not None and ntime > 15) or ntime is None:
                gaps.append(
                    {
                        "category": cat,
                        "name": CATEGORIES[cat]["name"],
                        "coverage": round(rate * 100, 1),
                        "nearest_minutes": ntime,
                        "advice": CATEGORIES[cat]["advice"],
                        "severity": "high" if rate < 0.5 else "medium",
                    }
                )
        gaps.sort(key=lambda g: g["coverage"])

        if score >= 85:
            level_text = "设施配置均衡，已形成较为完整的 15 分钟生活圈"
        elif score >= 75:
            level_text = "总体可达性良好，仍有少数设施类型需要补强"
        elif score >= 65:
            level_text = "基本达到生活圈要求，但设施分布不够均衡"
        else:
            level_text = "存在明显设施短板，建议优先补齐基础民生设施"
        top_gap = gaps[0] if gaps else None
        narrative = (
            f"{c['name']}综合可达指数为 {score:.1f}（{self._grade(score)} 级），{level_text}。"
            f"四类设施 15 分钟人口覆盖率为 {all_rate * 100:.1f}%"
        )
        if top_gap:
            narrative += f"，当前最突出短板是{top_gap['name']}，覆盖率仅 {top_gap['coverage']:.1f}%。"
        else:
            narrative += "，四类设施均无明显短板。"
        recommendations = []
        for gap in gaps[:3]:
            recommendations.append(
                {
                    "title": f"补齐{gap['name']}短板",
                    "text": gap["advice"],
                    "category": gap["category"],
                }
            )
        if not recommendations:
            recommendations.append(
                {
                    "title": "保持设施品质",
                    "text": "在现状基础上优化无障碍通行、夜间照明与慢行接驳，提升设施使用品质。",
                    "category": "all",
                }
            )

        iso = self.iso_for_community(cid)
        origin = c["local"].representative_point()
        payload = {
            "type": "community",
            "community": {
                "id": c["id"],
                "name": c["name"],
                "population": c["population"],
                "density": c["density"],
                "area_m2": c["area_m2"],
                "center": c["center"],
            },
            "origin": {
                "lon": to_lonlat(origin.x, origin.y)[0],
                "lat": to_lonlat(origin.x, origin.y)[1],
                "label": c["name"],
            },
            "score": round(score, 1),
            "grade": self._grade(score),
            "coverage": {
                "all": round(all_rate * 100, 1),
                "covered_population": int(stats["population"] * all_rate),
                "population": int(stats["population"]),
            },
            "category_mean": round(coverage_score, 1),
            "mean_nearest_minutes": round(
                float(np.mean([nearest[cat]["minutes"] or 25 for cat in CATEGORY_ORDER])), 1
            ),
            "walk15_count": sum(1 for f in fac_rows if f["within_15"]),
            "all_categories_15": sum(1 for cat in CATEGORY_ORDER if cat_rows[cat]["within_15"]),
            "categories": cat_rows,
            "nearest": nearest,
            "gaps": gaps,
            "recommendations": recommendations,
            "narrative": narrative,
            "isochrones": iso,
            "facilities": fac_rows,
            "policy": "对照《城市居住区规划设计标准》与完整社区建设要求，以 5—10—15 分钟步行圈评估基本公共服务均等化水平。",
            "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
        }
        if band == DEFAULT_BAND:
            self._community_cache[cache_key] = payload
        return payload

    # ------------------------------------------------------------------
    # 自选点诊断
    # ------------------------------------------------------------------
    def point_analysis(self, lon: float, lat: float, band: int = DEFAULT_BAND) -> dict:
        x, y = to_local(lon, lat)
        point = Point(x, y)
        if not self.district_local.buffer(80).contains(point):
            raise ValueError("所选位置不在示范片区范围内")
        node = self._nearest_node(x, y)
        nx, ny = self.nodes[node]
        access = math.hypot(x - nx, y - ny)
        key = (round(lon, 6), round(lat, 6), band)
        if key in self._point_cache:
            return self._point_cache[key]
        dist = dijkstra(self.adjacency, [node])
        times, distances = self._facility_times_from_node(node, access)
        fac_rows = []
        for f, t, d in zip(self.facilities, times, distances):
            fac_rows.append(
                {
                    "id": f["id"],
                    "name": f["name"],
                    "category": f["category"],
                    "category_name": CATEGORIES[f["category"]]["name"],
                    "address": f["address"],
                    "hours": f["hours"],
                    "lon": f["geometry"].x,
                    "lat": f["geometry"].y,
                    "time_min": round(t / 60, 1) if not math.isinf(t) else None,
                    "distance_m": round(d) if not math.isinf(d) else None,
                    "within_15": bool(t <= 900) if not math.isinf(t) else False,
                }
            )
        fac_rows.sort(key=lambda row: (row["time_min"] is None, row["time_min"] or 999))

        cat_rows = {}
        nearest = {}
        for cat in CATEGORY_ORDER:
            cat_fac = [f for f in fac_rows if f["category"] == cat]
            top = cat_fac[0] if cat_fac else None
            nearest[cat] = {
                "minutes": top["time_min"] if top else None,
                "facility": top["name"] if top else None,
            }
            cat_rows[cat] = {
                "key": cat,
                "name": CATEGORIES[cat]["name"],
                "color": CATEGORIES[cat]["color"],
                "coverage": 100.0 if top and top["within_15"] else 0.0,
                "coverage_bands": {
                    str(b): (100.0 if top and top["time_min"] is not None and top["time_min"] * 60 <= b else 0.0)
                    for b in TIME_BANDS
                },
                "nearest": top,
                "counts": {
                    str(b): sum(
                        1 for f in cat_fac if f["time_min"] is not None and f["time_min"] * 60 <= b
                    )
                    for b in TIME_BANDS
                },
                "within_15": bool(top and top["within_15"]),
            }
        time_score = float(np.mean([self._time_score(nearest[cat]["minutes"]) for cat in CATEGORY_ORDER]))
        type_coverage = sum(1 for cat in CATEGORY_ORDER if cat_rows[cat]["within_15"]) / 4
        score = time_score * 0.7 + type_coverage * 100 * 0.3
        all_ok = type_coverage == 1
        gaps = [
            {
                "category": cat,
                "name": CATEGORIES[cat]["name"],
                "coverage": cat_rows[cat]["coverage"],
                "nearest_minutes": nearest[cat]["minutes"],
                "advice": CATEGORIES[cat]["advice"],
                "severity": "high" if not cat_rows[cat]["within_15"] else "medium",
            }
            for cat in CATEGORY_ORDER
            if not cat_rows[cat]["within_15"] or (nearest[cat]["minutes"] or 99) > 15
        ]

        nearest_community = min(
            self.communities, key=lambda c: self.community_polys[c["id"]].distance(point)
        ) if self.communities else None
        minutes_text = "、".join(
            f"{CATEGORIES[c]['name']}{nearest[c]['minutes']:.0f}分钟"
            for c in CATEGORY_ORDER
            if nearest[c]["minutes"] is not None
        )
        narrative = (
            f"所选位置位于{nearest_community['name']}附近，综合步行可达指数 {score:.1f}（{self._grade(score)} 级）。"
            f"步行 15 分钟内可达 {sum(1 for c in CATEGORY_ORDER if cat_rows[c]['within_15'])}/4 类设施"
        )
        if minutes_text:
            narrative += f"；最近设施用时：{minutes_text}。"
        else:
            narrative += "。"
        if gaps:
            narrative += f"建议优先关注{gaps[0]['name']}配置。"
        else:
            narrative += "四类基本设施均可达，生活圈完整性较好。"

        payload = {
            "type": "point",
            "community": None,
            "nearest_community": {
                "id": nearest_community["id"],
                "name": nearest_community["name"],
                "distance_m": round(self.community_polys[nearest_community["id"]].distance(point)),
            },
            "origin": {"lon": lon, "lat": lat, "label": "自定义位置"},
            "score": round(score, 1),
            "grade": self._grade(score),
            "coverage": {
                "all": round(type_coverage * 100, 1),
                "covered_population": None,
                "population": None,
            },
            "category_mean": round(type_coverage * 100, 1),
            "mean_nearest_minutes": round(
                float(np.mean([nearest[c]["minutes"] or 25 for c in CATEGORY_ORDER])), 1
            ),
            "walk15_count": sum(1 for f in fac_rows if f["within_15"]),
            "all_categories_15": sum(1 for cat in CATEGORY_ORDER if cat_rows[cat]["within_15"]),
            "categories": cat_rows,
            "nearest": nearest,
            "gaps": gaps,
            "recommendations": [
                {
                    "title": f"补齐{g['name']}短板",
                    "text": g["advice"],
                    "category": g["category"],
                }
                for g in gaps[:3]
            ],
            "narrative": narrative,
            "isochrones": self.iso_for_point(lon, lat),
            "facilities": fac_rows,
            "policy": "以所选位置为起点，沿步行网络计算 5—10—15 分钟等时圈，识别日常公共服务短板。",
            "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
        }
        self._point_cache[key] = payload
        return payload

    # ------------------------------------------------------------------
    # 热力图 / 空间查询 / 模拟
    # ------------------------------------------------------------------
    def heatmap(self, band: int = DEFAULT_BAND) -> dict:
        if band in self._heatmap_cache:
            return self._heatmap_cache[band]
        features = []
        for i, cell in enumerate(self.grid):
            count = sum(1 for cat in CATEGORY_ORDER if self.cat_seconds[cat][i] <= band)
            if count == 0:
                level = 0
            elif count <= 2:
                level = 1
            elif count == 3:
                level = 2
            else:
                level = 3
            feat = geom_to_feature(
                cell["poly"],
                {
                    "count": count,
                    "level": level,
                    "score": round(count / 4 * 100),
                    "population": round(cell["population"]),
                    "community_id": cell["community_id"],
                },
            )
            features.append(feat)
        payload = {
            "type": "FeatureCollection",
            "band": band,
            "features": features,
        }
        self._heatmap_cache[band] = payload
        return payload

    def spatial_query(self, geometry: dict, categories: list[str] | None = None) -> dict:
        try:
            geom = shape(geometry)
        except Exception as exc:
            raise ValueError(f"无法解析空间范围：{exc}") from exc
        if geom.is_empty:
            raise ValueError("空间范围为空")
        if not geom.is_valid:
            geom = geom.buffer(0)
        local_geom = lonlat_geom_to_local(geom)
        if local_geom.area < 1:
            raise ValueError("空间范围过小")
        if local_geom.area > self.district_local.area * 1.4:
            raise ValueError("空间范围超出示范片区")
        cats = [c for c in CATEGORY_ORDER if not categories or c in categories]
        matched = []
        for f in self.facilities:
            if f["category"] not in cats:
                continue
            if local_geom.intersects(f["local"]):
                matched.append(f)
        facility_rows = []
        for f in matched:
            facility_rows.append(
                {
                    "id": f["id"],
                    "name": f["name"],
                    "category": f["category"],
                    "category_name": CATEGORIES[f["category"]]["name"],
                    "address": f["address"],
                    "hours": f["hours"],
                    "lon": f["geometry"].x,
                    "lat": f["geometry"].y,
                }
            )
        by_cat = {
            cat: {
                "name": CATEGORIES[cat]["name"],
                "color": CATEGORIES[cat]["color"],
                "count": sum(1 for f in facility_rows if f["category"] == cat),
            }
            for cat in CATEGORY_ORDER
        }

        population = 0.0
        for cell in self.grid:
            if local_geom.intersects(cell["poly"]):
                inter = local_geom.intersection(cell["poly"]).area
                if cell["poly"].area > 0:
                    population += cell["population"] * min(1.0, inter / cell["poly"].area)
        community_rows = []
        for c in self.communities:
            if local_geom.intersects(c["local"]):
                inter = local_geom.intersection(c["local"]).area
                share = inter / max(local_geom.area, 1)
                community_rows.append(
                    {
                        "id": c["id"],
                        "name": c["name"],
                        "population": c["population"],
                        "intersection_share": round(min(1.0, share) * 100, 1),
                    }
                )
        community_rows.sort(key=lambda row: row["intersection_share"], reverse=True)
        counts = {str(b): 0 for b in TIME_BANDS}
        return {
            "area_m2": round(local_geom.area),
            "area_ha": round(local_geom.area / 10_000, 2),
            "population": int(round(population)),
            "communities": community_rows,
            "by_category": by_cat,
            "total": len(facility_rows),
            "facilities": facility_rows,
            "geometry": mapping(geom),
            "summary": f"范围内共查询到 {len(facility_rows)} 处设施，涉及 {len(community_rows)} 个社区，覆盖约 {population/10000:.1f} 万人。",
        }

    def simulate(self, cat: str, lon: float, lat: float, band: int = DEFAULT_BAND) -> dict:
        if cat not in CATEGORIES:
            raise ValueError("未知设施类型")
        x, y = to_local(lon, lat)
        if not self.district_local.buffer(50).contains(Point(x, y)):
            raise ValueError("拟选址位置不在示范片区内")
        node = self._nearest_node(x, y)
        nx, ny = self.nodes[node]
        access = math.hypot(x - nx, y - ny)
        dist = dijkstra(self.adjacency, [node])
        cand_seconds = (access * 1.2 + np.asarray(dist, dtype=float)[self.grid_node]) / WALK_SPEED
        base_seconds = self.cat_seconds[cat]
        old_covered = base_seconds <= band
        new_covered = np.minimum(base_seconds, cand_seconds) <= band
        newly = new_covered & ~old_covered
        affected = defaultdict(float)
        for i in np.where(newly)[0]:
            cid = self.grid[i]["community_id"] or "unknown"
            affected[cid] += self.grid_population[i]
        affected_rows = []
        for cid, pop in sorted(affected.items(), key=lambda kv: kv[1], reverse=True):
            c = self.community_by_id.get(cid)
            affected_rows.append(
                {
                    "id": cid,
                    "name": c["name"] if c else "片区外",
                    "newly_covered_population": int(round(pop)),
                }
            )
        nearest_community = min(
            self.communities, key=lambda c: c["local"].distance(Point(x, y))
        ) if self.communities else None
        before_rate = float(self.grid_population[old_covered].sum() / self.total_population)
        after_rate = float(self.grid_population[new_covered].sum() / self.total_population)

        band_rates = {}
        for b in TIME_BANDS:
            old_b = base_seconds <= b
            new_b = np.minimum(base_seconds, cand_seconds) <= b
            band_rates[str(b)] = {
                "before": round(float(self.grid_population[old_b].sum() / self.total_population) * 100, 2),
                "after": round(float(self.grid_population[new_b].sum() / self.total_population) * 100, 2),
            }

        newly_features = []
        for i in np.where(newly)[0]:
            if len(newly_features) >= 700:
                break
            cell = self.grid[i]
            newly_features.append(
                geom_to_feature(
                    cell["poly"],
                    {"population": round(cell["population"]), "community_id": cell["community_id"]},
                )
            )

        return {
            "category": cat,
            "category_name": CATEGORIES[cat]["name"],
            "candidate": {"lon": lon, "lat": lat},
            "nearest_community": {
                "id": nearest_community["id"],
                "name": nearest_community["name"],
            } if nearest_community else None,
            "band": band,
            "before": {
                "coverage": round(before_rate * 100, 2),
                "covered_population": int(self.grid_population[old_covered].sum()),
                "count": len(self.facilities_by_cat[cat]),
            },
            "after": {
                "coverage": round(after_rate * 100, 2),
                "covered_population": int(self.grid_population[new_covered].sum()),
                "count": len(self.facilities_by_cat[cat]) + 1,
            },
            "delta_pp": round((after_rate - before_rate) * 100, 2),
            "newly_covered_population": int(round(self.grid_population[newly].sum())),
            "newly_covered_cells": int(newly.sum()),
            "affected_communities": affected_rows,
            "band_rates": band_rates,
            "new_cells": feature_collection(newly_features),
        }

    def suggest_site(self, cat: str, band: int = DEFAULT_BAND) -> dict:
        """在步行网络节点中搜索新增设施综合效益最高的位置。"""
        if cat not in CATEGORIES:
            raise ValueError("未知设施类型")
        base_seconds = self.cat_seconds[cat]
        old_covered = base_seconds <= band
        existing = [f["local"] for f in self.facilities_by_cat[cat]]
        total_pop = self.total_population
        best = None
        for node, (x, y) in enumerate(self.nodes):
            p = Point(x, y)
            if any(p.distance(g) < 95 for g in existing):
                continue
            dist = dijkstra(self.adjacency, [node])
            cand = np.asarray(dist, dtype=float)[self.grid_node] / WALK_SPEED
            newly = (np.minimum(base_seconds, cand) <= band) & ~old_covered
            pop = float(self.grid_population[newly].sum())
            if best is None or pop > best["population"]:
                best = {
                    "node": node,
                    "population": pop,
                    "x": x,
                    "y": y,
                    "candidate": None,
                }
        if best is None:
            raise ValueError("未找到合适的候选位置")
        lon, lat = to_lonlat(best["x"], best["y"])
        c = min(self.communities, key=lambda item: item["local"].distance(Point(best["x"], best["y"])))
        before = float(self.grid_population[old_covered].sum() / total_pop) * 100
        best["candidate"] = {"lon": lon, "lat": lat}
        return {
            "category": cat,
            "category_name": CATEGORIES[cat]["name"],
            "candidate": {"lon": lon, "lat": lat},
            "nearest_community": {"id": c["id"], "name": c["name"]},
            "newly_covered_population": int(round(best["population"])),
            "delta_pp": round(best["population"] / total_pop * 100, 2),
            "before_coverage": round(before, 2),
            "message": f"推荐在{c['name']}周边新增{CATEGORIES[cat]['name']}，预计可新增覆盖 {round(best['population'])} 人。",
        }

    # ------------------------------------------------------------------
    # 导出
    # ------------------------------------------------------------------
    def community_geojson(self, cid: str) -> tuple[dict, str]:
        analysis = self.community_analysis(cid)
        features = []
        for iso in analysis["isochrones"]:
            features.append(
                {
                    "type": "Feature",
                    "properties": {"kind": "isochrone", "band": iso["band"], "label": iso["label"]},
                    "geometry": iso["geometry"],
                }
            )
        features.append(
            {
                "type": "Feature",
                "properties": {"kind": "origin", "name": analysis["community"]["name"]},
                "geometry": {"type": "Point", "coordinates": [analysis["origin"]["lon"], analysis["origin"]["lat"]]},
            }
        )
        for f in analysis["facilities"]:
            features.append(
                {
                    "type": "Feature",
                    "properties": {
                        "kind": "facility",
                        "id": f["id"],
                        "name": f["name"],
                        "category": f["category"],
                        "walk_minutes": f["time_min"],
                    },
                    "geometry": {"type": "Point", "coordinates": [f["lon"], f["lat"]]},
                }
            )
        data = {
            "type": "FeatureCollection",
            "name": f"{analysis['community']['name']}生活圈分析",
            "features": features,
        }
        return data, f"life_circle_{cid}.geojson"

    def community_csv(self, cid: str) -> tuple[str, str]:
        analysis = self.community_analysis(cid)
        lines = ["设施编号,设施名称,设施类型,地址,步行时间(分钟),步行距离(米),15分钟可达"]
        for f in analysis["facilities"]:
            vals = [
                f["id"],
                f["name"],
                f["category_name"],
                f["address"],
                "" if f["time_min"] is None else f"{f['time_min']:.1f}",
                "" if f["distance_m"] is None else str(f["distance_m"]),
                "是" if f["within_15"] else "否",
            ]
            lines.append(",".join('"' + str(v).replace('"', '""') + '"' for v in vals))
        return "\n".join(lines), f"life_circle_{cid}.csv"

    # ------------------------------------------------------------------
    # 报告用 SVG 简图
    # ------------------------------------------------------------------
    def report_map_svg(self, analysis: dict, width: int = 760, height: int = 500) -> str:
        minx, miny, maxx, maxy = self.district_local.bounds
        pad = 30
        scale = min((width - pad * 2) / (maxx - minx), (height - pad * 2) / (maxy - miny))
        ox = (width - (maxx - minx) * scale) / 2
        oy = (height - (maxy - miny) * scale) / 2

        def proj(x, y):
            return (ox + (x - minx) * scale, height - (oy + (y - miny) * scale))

        def path_of(geom):
            geoms = [geom] if geom.geom_type == "Polygon" else list(geom.geoms)
            parts = []
            for g in geoms:
                pts = [proj(*c) for c in g.exterior.coords]
                parts.append("M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts) + " Z")
            return " ".join(parts)

        def line_path_of(geom):
            geoms = [geom] if geom.geom_type == "LineString" else list(geom.geoms)
            parts = []
            for g in geoms:
                pts = [proj(*c) for c in g.coords]
                parts.append("M" + " L".join(f"{x:.1f},{y:.1f}" for x, y in pts))
            return " ".join(parts)

        district_path = path_of(self.district_local)
        parts = [
            f'<svg viewBox="0 0 {width} {height}" xmlns="http://www.w3.org/2000/svg">',
            f'<rect width="{width}" height="{height}" fill="#f6f2e9"/>',
            f'<path d="{district_path}" fill="#efe9dd" stroke="#26372f" stroke-width="1.5"/>',
        ]
        for feat in self.city["parks"]["features"]:
            g = lonlat_geom_to_local(shape(feat["geometry"]))
            parts.append(
                f'<path d="{path_of(g)}" fill="#e2eccf" fill-opacity=".85" stroke="#c5d5b2" stroke-width=".5"/>'
            )
        for feat in self.city["water"]["features"]:
            g = lonlat_geom_to_local(shape(feat["geometry"]))
            parts.append(
                f'<path d="{path_of(g)}" fill="#c6e2e7" stroke="#a9cdd4" stroke-width=".5"/>'
            )
        for feat in self.city["roads"]["features"]:
            g = lonlat_geom_to_local(shape(feat["geometry"]))
            kind = feat["properties"].get("kind")
            width_ = {"primary": 1.1, "secondary": .8, "local": .45}.get(kind, .4)
            parts.append(
                f'<path d="{line_path_of(g)}" fill="none" stroke="#fffdf8" stroke-width="{width_ + 1.2}" stroke-linecap="round"/>'
            )
            parts.append(
                f'<path d="{line_path_of(g)}" fill="none" stroke="#cfc3af" stroke-width="{width_}" stroke-linecap="round"/>'
            )
        for c in self.communities:
            parts.append(
                f'<path d="{path_of(c["local"])}" fill="none" stroke="#a99e8b" stroke-width=".65" stroke-dasharray="3 3"/>'
            )
        for iso in reversed(analysis["isochrones"]):
            g = lonlat_geom_to_local(shape(iso["geometry"]))
            parts.append(
                f'<path d="{path_of(g)}" fill="#2f6f56" fill-opacity="{0.06 + (iso["band"]/900)*0.10}" stroke="#2f6f56" stroke-opacity=".35" stroke-width=".8"/>'
            )
        for f in analysis["facilities"]:
            if f["time_min"] is None or f["time_min"] > 15:
                continue
            x, y = proj(*to_local(f["lon"], f["lat"]))
            color = CATEGORIES[f["category"]]["color"]
            parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="3" fill="{color}" stroke="#fff" stroke-width=".7"/>')
        x, y = proj(*to_local(analysis["origin"]["lon"], analysis["origin"]["lat"]))
        parts.append(f'<circle cx="{x:.1f}" cy="{y:.1f}" r="5.5" fill="#163f31" stroke="#fff" stroke-width="2"/>')
        parts.append(
            f'<text x="{x+10:.1f}" y="{y-8:.1f}" font-size="11" fill="#163f31" font-family="Microsoft YaHei, sans-serif">{analysis["community"]["name"]}</text>'
        )
        parts.append("</svg>")
        return "".join(parts)


_service: AnalysisService | None = None


def get_service() -> AnalysisService:
    global _service
    if _service is None:
        if not CITY_DATA_PATH.exists():
            from .citygen import save_city

            save_city()
        _service = AnalysisService()
    return _service
