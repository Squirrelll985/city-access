"""生成一套可离线运行、风格统一的示范城区数据。

说明：底图、道路、社区边界与设施点位均为程序化生成的示意数据，
用于展示 Web GIS 空间分析流程，不代表真实地理测绘成果。
"""
from __future__ import annotations

import heapq
import json
import math
import random
from collections import defaultdict, deque
from typing import Sequence

from shapely.geometry import LineString, MultiPoint, Point, Polygon
from shapely.ops import unary_union, voronoi_diagram

from .config import (
    CATEGORIES,
    CITY_DATA_PATH,
    CITY_NAME,
    DATA_DIR,
    DATA_NOTE,
    DEFAULT_BAND,
    DISTRICT_NAME,
    TIME_BANDS,
    WALK_SPEED,
)
from .geo import (
    blob,
    feature_collection,
    geom_to_feature,
    label_point,
    local_polygon,
    rotate_geom,
    segment_length,
    to_lonlat,
    visible_segments,
)

ANGLE = 7.5
SEED = 20241021

DISTRICT_COORDS = [
    (-1460, -1060),
    (-980, -1240),
    (-220, -1280),
    (640, -1210),
    (1260, -980),
    (1450, -300),
    (1390, 460),
    (1180, 980),
    (560, 1280),
    (-180, 1340),
    (-850, 1180),
    (-1320, 850),
    (-1480, 180),
    (-1520, -520),
]

COMMUNITIES = [
    {"id": "C01", "name": "观音桥社区", "x": -760, "y": 820, "population": 6800},
    {"id": "C02", "name": "河滨社区", "x": -210, "y": 980, "population": 4500},
    {"id": "C03", "name": "莲桂西路社区", "x": -930, "y": 120, "population": 6100},
    {"id": "C04", "name": "沙河堡社区", "x": -820, "y": -690, "population": 5600},
    {"id": "C05", "name": "龙舟路社区", "x": -160, "y": -520, "population": 7800},
    {"id": "C06", "name": "东湖社区", "x": 290, "y": 180, "population": 5400},
    {"id": "C07", "name": "翡翠城社区", "x": 780, "y": 700, "population": 7200},
    {"id": "C08", "name": "石牛堰社区", "x": 1070, "y": 90, "population": 5900},
    {"id": "C09", "name": "牛沙路社区", "x": 780, "y": -640, "population": 6900},
]

FACILITIES = [
    # 菜场
    {"id": "M01", "name": "东湖综合市场", "category": "market", "x": 330, "y": 245, "hours": "06:00–19:30", "address": "东湖大道 · 东湖社区"},
    {"id": "M02", "name": "莲桂菜市", "category": "market", "x": -870, "y": 145, "hours": "06:00–19:00", "address": "莲桂路 · 莲桂西路社区"},
    {"id": "M03", "name": "龙舟路生鲜市场", "category": "market", "x": -95, "y": -390, "hours": "06:00–20:00", "address": "龙舟路 · 龙舟路社区"},
    {"id": "M04", "name": "牛沙路农贸市场", "category": "market", "x": 860, "y": -525, "hours": "05:30–19:30", "address": "牛沙路 · 牛沙路社区"},
    {"id": "M05", "name": "沙河堡便民菜场", "category": "market", "x": -730, "y": -780, "hours": "06:30–19:00", "address": "沙河堡街 · 沙河堡社区"},
    {"id": "M06", "name": "翡翠城生活市集", "category": "market", "x": 735, "y": 640, "hours": "07:00–21:00", "address": "翡翠城路 · 翡翠城社区"},
    {"id": "M07", "name": "河滨早市", "category": "market", "x": -155, "y": 930, "hours": "05:30–11:00", "address": "河滨路 · 河滨社区"},
    {"id": "M08", "name": "石牛堰生鲜集市", "category": "market", "x": 1120, "y": 150, "hours": "06:00–19:00", "address": "石牛堰路 · 石牛堰社区"},
    # 药店
    {"id": "P01", "name": "同仁堂药房（东湖店）", "category": "pharmacy", "x": 265, "y": 275, "hours": "08:00–22:00", "address": "东湖大道 · 东湖社区"},
    {"id": "P02", "name": "一心堂（莲桂路店）", "category": "pharmacy", "x": -820, "y": -25, "hours": "08:00–21:30", "address": "莲桂路 · 莲桂西路社区"},
    {"id": "P03", "name": "德仁堂（龙舟路店）", "category": "pharmacy", "x": -190, "y": -555, "hours": "08:00–22:00", "address": "龙舟路 · 龙舟路社区"},
    {"id": "P04", "name": "海王星辰（翡翠城店）", "category": "pharmacy", "x": 830, "y": 615, "hours": "09:00–22:00", "address": "翡翠城路 · 翡翠城社区"},
    {"id": "P05", "name": "杏林春堂（牛沙路店）", "category": "pharmacy", "x": 800, "y": -560, "hours": "08:00–21:00", "address": "牛沙路 · 牛沙路社区"},
    {"id": "P06", "name": "高济药房（河滨店）", "category": "pharmacy", "x": -95, "y": 865, "hours": "08:00–21:30", "address": "河滨路 · 河滨社区"},
    {"id": "P07", "name": "益丰大药房（沙河堡店）", "category": "pharmacy", "x": -645, "y": -650, "hours": "08:00–21:00", "address": "沙河堡街 · 沙河堡社区"},
    {"id": "P08", "name": "国大药房（石牛堰店）", "category": "pharmacy", "x": 1030, "y": 35, "hours": "08:30–21:00", "address": "石牛堰路 · 石牛堰社区"},
    {"id": "P09", "name": "瑞康药房（观音桥店）", "category": "pharmacy", "x": -705, "y": 700, "hours": "08:00–20:30", "address": "观音桥街 · 观音桥社区"},
    {"id": "P10", "name": "便民药房（东湖西街店）", "category": "pharmacy", "x": 105, "y": 75, "hours": "07:30–22:30", "address": "东湖西街 · 东湖社区"},
    # 公园
    {"id": "G01", "name": "东湖公园", "category": "park", "x": 505, "y": 350, "hours": "全天开放", "address": "东湖大道 · 东湖社区"},
    {"id": "G02", "name": "沙河生态绿廊", "category": "park", "x": -315, "y": 330, "hours": "全天开放", "address": "沙河东岸 · 莲桂西路社区"},
    {"id": "G03", "name": "翡翠城口袋公园", "category": "park", "x": 1000, "y": 745, "hours": "全天开放", "address": "翡翠城路 · 翡翠城社区"},
    {"id": "G04", "name": "莲桂街心花园", "category": "park", "x": -985, "y": 235, "hours": "全天开放", "address": "莲桂路 · 莲桂西路社区"},
    {"id": "G05", "name": "龙舟路社区公园", "category": "park", "x": 185, "y": -745, "hours": "06:00–22:00", "address": "龙舟路 · 龙舟路社区"},
    {"id": "G06", "name": "牛沙路口袋公园", "category": "park", "x": 1085, "y": -305, "hours": "全天开放", "address": "牛沙路 · 牛沙路社区"},
    {"id": "G07", "name": "河滨公园", "category": "park", "x": -155, "y": 1095, "hours": "全天开放", "address": "河滨路 · 河滨社区"},
    # 学校
    {"id": "S01", "name": "成都七中育才学校（东湖校区）", "category": "school", "x": 475, "y": 795, "hours": "07:30–18:00", "address": "东湖大道 · 翡翠城社区"},
    {"id": "S02", "name": "盐道街小学（东湖分校）", "category": "school", "x": 95, "y": 430, "hours": "07:50–17:30", "address": "东湖一巷 · 东湖社区"},
    {"id": "S03", "name": "龙舟路小学", "category": "school", "x": -345, "y": -380, "hours": "07:50–17:30", "address": "龙舟路 · 龙舟路社区"},
    {"id": "S04", "name": "莲新中学", "category": "school", "x": -760, "y": 350, "hours": "07:30–18:00", "address": "莲新路 · 观音桥社区"},
    {"id": "S05", "name": "锦江区第二幼儿园", "category": "school", "x": 205, "y": -120, "hours": "08:00–17:00", "address": "东湖西街 · 东湖社区"},
    {"id": "S06", "name": "翡翠城小学", "category": "school", "x": 930, "y": 520, "hours": "07:50–17:30", "address": "翡翠城路 · 翡翠城社区"},
    {"id": "S07", "name": "沙河堡小学", "category": "school", "x": -700, "y": -900, "hours": "07:50–17:30", "address": "沙河堡街 · 沙河堡社区"},
    {"id": "S08", "name": "牛沙路幼儿园", "category": "school", "x": 860, "y": -795, "hours": "08:00–17:00", "address": "牛沙路 · 牛沙路社区"},
    {"id": "S09", "name": "石牛堰学校", "category": "school", "x": 1170, "y": -105, "hours": "07:50–17:30", "address": "石牛堰路 · 石牛堰社区"},
]

XS = list(range(-1600, 1601, 220))
YS = list(range(-1500, 1501, 210))

X_ROADS = {
    -1160: ("莲桂路", "secondary", 18),
    -940: ("莲新路", "local", 12),
    -500: ("锦华路", "primary", 22),
    -280: ("东湖西街", "local", 12),
    600: ("翡翠城东街", "local", 12),
    820: ("翡翠城路", "secondary", 18),
    1260: ("石牛堰路", "secondary", 15),
    1480: ("二环路东五段", "primary", 28),
}
Y_ROADS = {
    -1080: ("沙河堡街", "local", 12),
    -870: ("牛沙路", "secondary", 18),
    -450: ("龙舟路", "primary", 22),
    -30: ("东湖一巷", "local", 11),
    180: ("东湖大道", "primary", 26),
    600: ("观音桥街", "local", 12),
    1020: ("河滨路", "secondary", 15),
}

ROAD_LABELS = [
    ("东湖大道", -760, 180, "primary"),
    ("龙舟路", -720, -450, "primary"),
    ("锦华路", -500, 720, "primary"),
    ("二环路东五段", 1480, -520, "primary"),
    ("莲桂路", -1160, -280, "secondary"),
    ("牛沙路", 420, -870, "secondary"),
    ("翡翠城路", 820, 760, "secondary"),
    ("石牛堰路", 1260, -560, "secondary"),
    ("河滨路", -420, 1020, "secondary"),
    ("沙河堡街", -560, -1080, "local"),
    ("东湖一巷", 520, -30, "local"),
    ("观音桥街", -690, 600, "local"),
    ("莲新路", -940, -420, "local"),
]


def _poly(coords):
    return Polygon(coords)


def _grid_line(points: Sequence[tuple[float, float]]) -> LineString:
    return LineString(points)


def _road_line(kind: str, coord: float, horizontal: bool) -> LineString:
    if horizontal:
        line = LineString([(-2200, coord), (2200, coord)])
    else:
        line = LineString([(coord, -2200), (coord, 2200)])
    return rotate_geom(line, ANGLE)


def _cell_polygon(x0, x1, y0, y1) -> Polygon:
    return rotate_geom(Polygon([(x0, y0), (x1, y0), (x1, y1), (x0, y1)]), ANGLE)


def _inside_bbox(point, geom: Polygon, pad=0.0):
    minx, miny, maxx, maxy = geom.bounds
    return minx + pad <= point[0] <= maxx - pad and miny + pad <= point[1] <= maxy - pad


def _community_for_point(point: Point, community_polys: dict[str, Polygon]) -> str | None:
    for cid, poly in community_polys.items():
        if poly.contains(point) or poly.touches(point):
            return cid
    return None


def _build_graph(line_geoms: list[LineString]):
    merged = unary_union(line_geoms)
    lines = visible_segments(merged)
    node_index: dict[tuple[float, float], int] = {}
    nodes: list[tuple[float, float]] = []
    edges: dict[tuple[int, int], float] = {}

    def _node_id(x: float, y: float) -> int:
        key = (round(x, 1), round(y, 1))
        if key not in node_index:
            node_index[key] = len(nodes)
            nodes.append((x, y))
        return node_index[key]

    for line in lines:
        coords = list(line.coords)
        for (x1, y1), (x2, y2) in zip(coords, coords[1:]):
            if math.hypot(x2 - x1, y2 - y1) < 0.4:
                continue
            a = _node_id(x1, y1)
            b = _node_id(x2, y2)
            if a == b:
                continue
            key = (a, b) if a < b else (b, a)
            length = math.hypot(x2 - x1, y2 - y1)
            if key not in edges or length < edges[key]:
                edges[key] = length

    adjacency: dict[int, list[tuple[int, float]]] = defaultdict(list)
    for (a, b), length in edges.items():
        adjacency[a].append((b, length))
        adjacency[b].append((a, length))

    # 将公园游径、被河流打断的支路等小连通分量接入主路网。
    visited = set()
    comps: list[list[int]] = []
    for start in range(len(nodes)):
        if start in visited:
            continue
        q = deque([start])
        visited.add(start)
        comp = []
        while q:
            cur = q.popleft()
            comp.append(cur)
            for nxt, _ in adjacency[cur]:
                if nxt not in visited:
                    visited.add(nxt)
                    q.append(nxt)
        comps.append(comp)
    comps.sort(key=len, reverse=True)

    if len(comps) > 1:
        main = set(comps[0])
        connectors = []
        for comp in comps[1:]:
            best = None
            for a in comp:
                ax, ay = nodes[a]
                for b in main:
                    bx, by = nodes[b]
                    d = math.hypot(ax - bx, ay - by)
                    if best is None or d < best[0]:
                        best = (d, a, b)
            if best and best[0] <= 180:
                _, a, b = best
                length = math.hypot(nodes[a][0] - nodes[b][0], nodes[a][1] - nodes[b][1])
                adjacency[a].append((b, length))
                adjacency[b].append((a, length))
                connectors.append((a, b, length))
                main.update(comp)
            else:
                # 极少数完全孤立的游径不参与可达性计算，但仍保留在显示层。
                pass

    return nodes, adjacency


def _dijkstra(adjacency, sources: Sequence[int]):
    dist = [math.inf] * len(adjacency)
    heap = []
    for s in sources:
        dist[s] = 0.0
        heapq.heappush(heap, (0.0, s))
    while heap:
        d, u = heapq.heappop(heap)
        if d > dist[u] + 1e-9:
            continue
        for v, w in adjacency.get(u, ()):
            nd = d + w
            if nd + 1e-9 < dist[v]:
                dist[v] = nd
                heapq.heappush(heap, (nd, v))
    return dist


def _network_components(adjacency):
    seen = set()
    comps = []
    for start in range(len(adjacency)):
        if start in seen:
            continue
        q = deque([start])
        seen.add(start)
        comp = []
        while q:
            u = q.popleft()
            comp.append(u)
            for v, _ in adjacency[u]:
                if v not in seen:
                    seen.add(v)
                    q.append(v)
        comps.append(comp)
    return comps


def generate_city() -> dict:
    rng = random.Random(SEED)

    district = _poly(DISTRICT_COORDS)
    river_line = LineString(
        [
            (-235, 1460),
            (-285, 1180),
            (-345, 930),
            (-300, 690),
            (-365, 455),
            (-330, 205),
            (-405, -40),
            (-435, -320),
            (-395, -570),
            (-470, -845),
            (-520, -1110),
            (-495, -1380),
        ]
    )
    river = river_line.buffer(32, quad_segs=8).intersection(district)
    lake = blob(610, 300, 132, 84, points=20, irregularity=0.07, seed=11).intersection(district)
    east_park = blob(600, 315, 300, 230, points=24, irregularity=0.08, seed=21).intersection(district)
    greenway = river_line.buffer(76, quad_segs=6).intersection(district)

    park_specs = [
        ("东湖公园", east_park, "#D6E4C3"),
        ("沙河生态绿廊", greenway, "#DCE8CC"),
        ("莲桂街心花园", blob(-1000, 230, 92, 64, seed=31).intersection(district), "#DCE8CC"),
        ("龙舟路社区公园", blob(205, -735, 126, 80, seed=32).intersection(district), "#DCE8CC"),
        ("牛沙路口袋公园", blob(1090, -315, 82, 58, seed=33).intersection(district), "#DCE8CC"),
        ("翡翠城口袋公园", blob(1005, 760, 96, 68, seed=34).intersection(district), "#DCE8CC"),
        ("河滨公园", blob(-150, 1095, 152, 94, seed=35).intersection(district), "#DCE8CC"),
    ]
    park_polys = {name: poly for name, poly, _ in park_specs}
    park_union = unary_union([p for p in park_polys.values() if not p.is_empty])

    water_union = unary_union([river, lake])
    land_union = district.difference(water_union)

    # ---------------- 道路 ----------------
    roads: list[dict] = []
    road_geoms: list[LineString] = []
    park_exclusion = east_park.union(
        unary_union(
            [
                p
                for name, p in park_polys.items()
                if name not in ("沙河生态绿廊",)
            ]
        )
    )

    def add_road(line: LineString, name: str, kind: str, width: float):
        if line.is_empty:
            return
        # 所有道路避开大型公园；支路还需避让河道，主干道保留为桥梁。
        exclusion = park_exclusion
        if kind == "local":
            exclusion = exclusion.union(river.buffer(11))
        clipped = line.difference(exclusion).intersection(district)
        for seg in visible_segments(clipped):
            coords = list(seg.coords)
            if segment_length(coords) < 18:
                continue
            bridge = bool(seg.intersects(river)) and kind != "local"
            props = {
                "kind": kind,
                "width": width,
                "name": name,
                "bridge": bridge,
            }
            roads.append(geom_to_feature(seg, props))
            road_geoms.append(seg)

    for x in XS:
        name, kind, width = X_ROADS.get(x, ("", "local", 10))
        add_road(_road_line(kind, x, False), name, kind, width)
    for y in YS:
        name, kind, width = Y_ROADS.get(y, ("", "local", 10))
        add_road(_road_line(kind, y, True), name, kind, width)

    # ---------------- 公园游径 / 绿道 ----------------
    paths: list[dict] = []
    path_geoms: list[LineString] = []

    def add_path(line: LineString, name: str = ""):
        clipped = line.difference(water_union.buffer(7)).intersection(district)
        for seg in visible_segments(clipped):
            if seg.length < 15:
                continue
            paths.append(geom_to_feature(seg, {"kind": "path", "width": 4, "name": name}))
            path_geoms.append(seg)

    # 东湖环湖步道
    ring = []
    for i in range(49):
        a = 2 * math.pi * i / 48
        ring.append((610 + math.cos(a) * 158, 300 + math.sin(a) * 106))
    add_path(LineString(ring), "东湖环湖步道")
    add_path(LineString([(360, 380), (440, 520), (560, 590), (720, 520), (860, 360)]), "东湖林荫步道")
    # 沙河两侧绿道
    for offset in (-48, 48):
        coords = [(x + offset, y) for x, y in river_line.coords]
        add_path(LineString(coords), "沙河绿道")
    # 社区口袋公园小径
    add_path(LineString([(140, -760), (205, -710), (270, -760)]), "社区公园步道")
    add_path(LineString([(-1040, 250), (-1000, 210), (-960, 250)]), "街心花园步道")

    all_network_lines = road_geoms + path_geoms
    nodes, adjacency = _build_graph(all_network_lines)
    comps = _network_components(adjacency)
    print(f"[citygen] network: {len(nodes)} nodes, {sum(len(v) for v in adjacency.values())//2} edges, {len(comps)} components")
    if comps:
        main_size = max(len(c) for c in comps)
        print(f"[citygen] main component: {main_size}/{len(nodes)}")

    # ---------------- 街区与建筑 ----------------
    blocks = []
    buildings = []
    community_seeds = sorted(COMMUNITIES, key=lambda c: c["id"])

    def near_major(x, y):
        for rx, ry in [(-500, 180), (820, -450), (-500, -450), (600, 180), (1260, -870)]:
            if math.hypot(x - rx, y - ry) < 230:
                return True
        return False

    for i in range(len(XS) - 1):
        for j in range(len(YS) - 1):
            x0, x1 = XS[i] + 10, XS[i + 1] - 10
            y0, y1 = YS[j] + 10, YS[j + 1] - 10
            cell = _cell_polygon(x0, x1, y0, y1)
            block = cell.intersection(land_union).buffer(-1.5)
            if block.is_empty:
                continue
            polys = [block] if block.geom_type == "Polygon" else list(block.geoms)
            for poly in polys:
                if poly.area < 380:
                    continue
                cx, cy = poly.centroid.x, poly.centroid.y
                if near_major(cx, cy) and rng.random() < 0.46:
                    landuse = "commercial"
                elif rng.random() < 0.09:
                    landuse = "public"
                elif poly.area < 1300:
                    landuse = "courtyard"
                else:
                    landuse = "residential"
                blocks.append(
                    geom_to_feature(
                        poly,
                        {
                            "landuse": landuse,
                            "area": round(poly.area),
                            "tone": rng.randint(0, 3),
                        },
                    )
                )

                if landuse in ("residential", "commercial") and poly.area > 1500:
                    inner = poly.buffer(-8)
                    if inner.is_empty:
                        continue
                    count = min(9, max(2, int(poly.area / 2600)))
                    made = 0
                    attempts = 0
                    while made < count and attempts < count * 9:
                        attempts += 1
                        minx, miny, maxx, maxy = inner.bounds
                        px = rng.uniform(minx, maxx)
                        py = rng.uniform(miny, maxy)
                        bw = rng.uniform(16, 34)
                        bh = rng.uniform(12, 24)
                        footprint = rotate_geom(
                            Polygon(
                                [
                                    (px - bw / 2, py - bh / 2),
                                    (px + bw / 2, py - bh / 2),
                                    (px + bw / 2, py + bh / 2),
                                    (px - bw / 2, py + bh / 2),
                                ]
                            ),
                            ANGLE,
                        )
                        if inner.contains(footprint):
                            buildings.append(
                                geom_to_feature(
                                    footprint,
                                    {
                                        "levels": rng.randint(3, 18) if landuse == "residential" else rng.randint(2, 8),
                                        "landuse": landuse,
                                    },
                                )
                            )
                            made += 1

    # ---------------- 社区边界（Voronoi） ----------------
    seed_points = MultiPoint([(c["x"], c["y"]) for c in COMMUNITIES])
    cells = voronoi_diagram(seed_points, envelope=district.envelope.buffer(250))
    cell_geoms = [g for g in cells.geoms if g.geom_type == "Polygon"]
    community_features = []
    community_polys: dict[str, Polygon] = {}
    for c in COMMUNITIES:
        seed = Point(c["x"], c["y"])
        chosen = None
        for g in cell_geoms:
            if g.contains(seed):
                chosen = g
                break
        if chosen is None:
            chosen = seed.buffer(260)
        poly = chosen.intersection(district).buffer(0)
        if poly.is_empty:
            poly = seed.buffer(240).intersection(district)
        community_polys[c["id"]] = poly
        area = poly.area
        community_features.append(
            geom_to_feature(
                poly,
                {
                    "id": c["id"],
                    "name": c["name"],
                    "population": c["population"],
                    "area_m2": round(area),
                    "density": round(c["population"] / (area / 1_000_000), 1),
                    "center": list(to_lonlat(*label_point(poly))),
                    "label": list(to_lonlat(*label_point(poly))),
                },
            )
        )

    # ---------------- 设施点位吸附到步行网络 ----------------
    node_arr = nodes
    facility_features = []
    for f in FACILITIES:
        target = Point(f["x"], f["y"])
        best = min(
            range(len(node_arr)),
            key=lambda i: (node_arr[i][0] - f["x"]) ** 2 + (node_arr[i][1] - f["y"]) ** 2,
        )
        nx, ny = node_arr[best]
        cid = _community_for_point(target, community_polys)
        if cid is None:
            cid = _community_for_point(Point(nx, ny), community_polys)
        cname = next((c["name"] for c in COMMUNITIES if c["id"] == cid), "")
        cat = CATEGORIES[f["category"]]
        facility_features.append(
            geom_to_feature(
                Point(nx, ny),
                {
                    "id": f["id"],
                    "name": f["name"],
                    "category": f["category"],
                    "category_name": cat["name"],
                    "address": f["address"],
                    "hours": f["hours"],
                    "community_id": cid,
                    "community_name": cname,
                    "node": best,
                    "source": "演示数据",
                },
            )
        )

    # ---------------- 地图标注 ----------------
    labels = []
    for text, x, y, kind in ROAD_LABELS:
        rx, ry = _rotate(x, y)
        labels.append(
            {
                "type": "road",
                "text": text,
                "x": list(to_lonlat(rx, ry)),
                "angle": ANGLE if kind == "primary" else ANGLE,
                "kind": kind,
            }
        )
    # 竖向道路的文字需要竖排阅读
    for idx, (text, x, y, kind) in enumerate(ROAD_LABELS):
        if x in (1480, -1160, 820, 1260, -500):
            labels[idx]["angle"] = 90 + ANGLE

    for c in COMMUNITIES:
        labels.append(
            {
                "type": "community",
                "text": c["name"],
                "x": list(to_lonlat(*_rotate(c["x"], c["y"]))),
                "angle": 0,
                "kind": "community",
            }
        )
    labels.extend(
        [
            {"type": "water", "text": "沙河", "x": list(to_lonlat(*_rotate(-380, 720))), "angle": 84, "kind": "water"},
            {"type": "water", "text": "东湖", "x": list(to_lonlat(*_rotate(610, 300))), "angle": 0, "kind": "water"},
            {"type": "park", "text": "东湖公园", "x": list(to_lonlat(*_rotate(735, 440))), "angle": 0, "kind": "park"},
            {"type": "park", "text": "沙河生态绿廊", "x": list(to_lonlat(*_rotate(-455, 900))), "angle": 84, "kind": "park"},
        ]
    )

    # 网络数据（局部坐标，供服务端分析使用）
    network = {
        "nodes": [[round(x, 2), round(y, 2)] for x, y in nodes],
        "edges": [
            [a, b, round(length, 2)]
            for a, neighbors in adjacency.items()
            for b, length in neighbors
            if a < b
        ],
        "components": len(comps),
    }

    population = sum(c["population"] for c in COMMUNITIES)
    area_km2 = district.area / 1_000_000
    bounds = [
        list(to_lonlat(district.bounds[0] - 90, district.bounds[1] - 90)),
        list(to_lonlat(district.bounds[2] + 90, district.bounds[3] + 90)),
    ]

    meta = {
        "city_name": CITY_NAME,
        "district_name": DISTRICT_NAME,
        "title": "城市社区生活圈可达性分析系统",
        "subtitle": "15-minute community life circle accessibility",
        "center": list(to_lonlat(20, 20)),
        "bounds": bounds,
        "population": population,
        "community_count": len(COMMUNITIES),
        "area_km2": round(area_km2, 2),
        "walk_speed": WALK_SPEED,
        "time_bands": list(TIME_BANDS),
        "default_band": DEFAULT_BAND,
        "categories": CATEGORIES,
        "data_note": DATA_NOTE,
        "generated_with": "程序化示范数据 · Shapely",
        "projection": "local equirectangular",
        "network_nodes": len(nodes),
        "network_edges": network["edges"].__len__(),
    }

    city = {
        "meta": meta,
        "district": geom_to_feature(district, {"name": DISTRICT_NAME, "area_km2": round(area_km2, 2)}),
        "communities": feature_collection(community_features),
        "facilities": feature_collection(facility_features),
        "roads": feature_collection(roads),
        "paths": feature_collection(paths),
        "blocks": feature_collection(blocks),
        "buildings": feature_collection(buildings),
        "water": feature_collection(
            [
                geom_to_feature(river, {"name": "沙河", "kind": "river"}),
                geom_to_feature(lake, {"name": "东湖", "kind": "lake"}),
            ]
        ),
        "parks": feature_collection(
            [geom_to_feature(poly, {"name": name, "kind": "park"}) for name, poly, _ in park_specs if not poly.is_empty]
        ),
        "labels": labels,
        "network": network,
    }
    return city


def _rotate(x: float, y: float) -> tuple[float, float]:
    a = math.radians(ANGLE)
    return (x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a))


def save_city(city: dict | None = None) -> dict:
    DATA_DIR.mkdir(parents=True, exist_ok=True)
    city = city or generate_city()
    with CITY_DATA_PATH.open("w", encoding="utf-8") as fh:
        json.dump(city, fh, ensure_ascii=False, separators=(",", ":"))
    size = CITY_DATA_PATH.stat().st_size / 1024
    print(f"[citygen] saved demo_city.json ({size:.0f} KB)")
    return city


if __name__ == "__main__":
    save_city()
