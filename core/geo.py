"""轻量地理工具：局部平面坐标、GeoJSON 序列化、形状构造。"""
from __future__ import annotations

import math
import random
from typing import Iterable, Sequence

import numpy as np
from shapely import transform as shapely_transform
from shapely.geometry import (
    LineString,
    MultiLineString,
    MultiPoint,
    Point,
    Polygon,
    mapping,
)
from shapely.geometry.base import BaseGeometry
from shapely.ops import unary_union

from .config import LON0, LAT0, M_PER_DEG_LAT, M_PER_DEG_LON


def to_lonlat(x: float, y: float) -> tuple[float, float]:
    """局部米制坐标 -> 经纬度。"""
    return (LON0 + x / M_PER_DEG_LON, LAT0 + y / M_PER_DEG_LAT)


def to_local(lon: float, lat: float) -> tuple[float, float]:
    """经纬度 -> 局部米制坐标。"""
    return ((lon - LON0) * M_PER_DEG_LON, (lat - LAT0) * M_PER_DEG_LAT)


def lonlat_geom_to_local(geom: BaseGeometry) -> BaseGeometry:
    """将 WGS84 经纬度几何转换为局部米制坐标（向量化，避免昂贵的逐点操作）。"""

    def _tx(coords):
        arr = np.asarray(coords, dtype=float)
        x = (arr[:, 0] - LON0) * M_PER_DEG_LON
        y = (arr[:, 1] - LAT0) * M_PER_DEG_LAT
        return np.column_stack([x, y])

    return shapely_transform(geom, _tx)


def local_geom_to_lonlat(geom: BaseGeometry) -> BaseGeometry:
    """将局部坐标几何转换为 WGS84 经纬度几何。"""

    def _tx(coords):
        return [to_lonlat(x, y) for x, y in coords]

    if geom.is_empty:
        return geom
    if geom.geom_type == "Point":
        return Point(to_lonlat(geom.x, geom.y))
    if geom.geom_type in ("LineString", "LinearRing"):
        return LineString(_tx(list(geom.coords)))
    if geom.geom_type == "Polygon":
        return Polygon(_tx(list(geom.exterior.coords)), [_tx(list(r.coords)) for r in geom.interiors])
    if geom.geom_type.startswith("Multi") or geom.geom_type == "GeometryCollection":
        parts = [local_geom_to_lonlat(g) for g in geom.geoms]
        if geom.geom_type == "MultiPoint":
            return MultiPoint(parts)
        if geom.geom_type == "MultiLineString":
            return MultiLineString(parts)
        if geom.geom_type == "MultiPolygon":
            from shapely.geometry import MultiPolygon

            return MultiPolygon(parts)
        return unary_union(parts)
    raise TypeError(f"unsupported geometry: {geom.geom_type}")


def _round_coords(obj, precision: int = 6):
    if isinstance(obj, (list, tuple)):
        if obj and isinstance(obj[0], (int, float)):
            return [round(float(v), precision) for v in obj]
        return [_round_coords(v, precision) for v in obj]
    if isinstance(obj, dict):
        return {k: _round_coords(v, precision) for k, v in obj.items()}
    return obj


def geom_to_feature(geom: BaseGeometry, properties: dict | None = None) -> dict:
    """局部几何 -> GeoJSON Feature（自动转经纬度、压缩小数位）。"""
    lonlat = local_geom_to_lonlat(geom)
    return {
        "type": "Feature",
        "properties": properties or {},
        "geometry": _round_coords(mapping(lonlat)),
    }


def feature_collection(features: Iterable[dict]) -> dict:
    return {"type": "FeatureCollection", "features": list(features)}


def polygon_feature(geom: BaseGeometry, properties: dict | None = None) -> dict:
    return geom_to_feature(geom, properties)


def local_polygon(coords: Sequence[tuple[float, float]]) -> Polygon:
    return Polygon(coords)


def blob(
    cx: float,
    cy: float,
    rx: float,
    ry: float,
    *,
    points: int = 18,
    irregularity: float = 0.12,
    seed: int = 1,
) -> Polygon:
    """构造带轻微起伏的椭圆状绿地 / 水面边界，避免机械的正圆。"""
    rng = random.Random(seed)
    coords = []
    for i in range(points):
        angle = 2 * math.pi * i / points
        wobble = 1.0 + rng.uniform(-irregularity, irregularity)
        coords.append((cx + math.cos(angle) * rx * wobble, cy + math.sin(angle) * ry * wobble))
    return Polygon(coords).buffer(0)


def rotate_point(x: float, y: float, angle_deg: float) -> tuple[float, float]:
    a = math.radians(angle_deg)
    return (x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a))


def rotate_geom(geom: BaseGeometry, angle_deg: float, origin=(0.0, 0.0)) -> BaseGeometry:
    from shapely import affinity

    return affinity.rotate(geom, angle_deg, origin=origin, use_radians=False)


def circle(cx: float, cy: float, radius: float, resolution: int = 20) -> Polygon:
    return Point(cx, cy).buffer(radius, quad_segs=resolution)


def segment_length(coords: Sequence[tuple[float, float]]) -> float:
    return sum(math.dist(a, b) for a, b in zip(coords, coords[1:]))


def visible_segments(geom: BaseGeometry) -> list[LineString]:
    """把任意线几何展开为 LineString 列表。"""
    if geom.is_empty:
        return []
    if geom.geom_type == "LineString":
        return [geom]
    if geom.geom_type in ("MultiLineString", "GeometryCollection"):
        out: list[LineString] = []
        for part in geom.geoms:
            out.extend(visible_segments(part))
        return out
    return []


def label_point(geom: BaseGeometry) -> tuple[float, float]:
    p = geom.representative_point()
    return (p.x, p.y)
