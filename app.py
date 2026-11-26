"""城市社区生活圈可达性分析系统 · Flask 入口。"""
from __future__ import annotations

import json
from datetime import datetime

from flask import Flask, Response, jsonify, render_template, request
from markupsafe import Markup

from core.analysis import get_service
from core.config import CATEGORIES, CATEGORY_ORDER, DEFAULT_BAND, TIME_BANDS

app = Flask(__name__, static_folder="static", template_folder="templates")
app.config["JSON_AS_ASCII"] = False
service = get_service()


def _error(message: str, status: int = 400):
    return jsonify({"ok": False, "error": message}), status


def _band(value) -> int:
    try:
        band = int(value or DEFAULT_BAND)
    except (TypeError, ValueError):
        return DEFAULT_BAND
    return band if band in TIME_BANDS else DEFAULT_BAND


@app.get("/")
def index():
    return render_template("index.html", meta=service.meta)


@app.get("/favicon.ico")
def favicon():
    return Response(status=204)


@app.get("/api/health")
def health():
    return jsonify(
        {
            "ok": True,
            "status": "ready",
            "communities": len(service.communities),
            "facilities": len(service.facilities),
            "grid_cells": len(service.grid),
            "network_nodes": len(service.nodes),
            "time": datetime.now().isoformat(timespec="seconds"),
        }
    )


@app.get("/api/map")
def api_map():
    city = service.city
    stats = {row["id"]: row for row in service.overview["community_rows"]}
    communities = []
    for feat in city["communities"]["features"]:
        item = {"type": "Feature", "geometry": feat["geometry"], "properties": dict(feat["properties"])}
        row = stats.get(item["properties"]["id"], {})
        item["properties"].update(
            {
                "score": row.get("score"),
                "grade": row.get("grade"),
                "coverage": row.get("coverage"),
            }
        )
        communities.append(item)

    facilities = []
    for feat in city["facilities"]["features"]:
        item = {"type": "Feature", "geometry": feat["geometry"], "properties": dict(feat["properties"])}
        item["properties"]["color"] = CATEGORIES[item["properties"]["category"]]["color"]
        facilities.append(item)

    payload = {
        "meta": city["meta"],
        "district": city["district"],
        "communities": {"type": "FeatureCollection", "features": communities},
        "facilities": {"type": "FeatureCollection", "features": facilities},
        "roads": city["roads"],
        "paths": city["paths"],
        "blocks": city["blocks"],
        "buildings": city["buildings"],
        "water": city["water"],
        "parks": city["parks"],
        "labels": city["labels"],
    }
    resp = jsonify(payload)
    resp.headers["Cache-Control"] = "public, max-age=300"
    return resp


@app.get("/api/overview")
def api_overview():
    payload = dict(service.overview)
    payload["meta"] = service.meta
    payload["categories"] = CATEGORIES
    return jsonify(payload)


@app.get("/api/community/<cid>/analysis")
def api_community(cid: str):
    if cid not in service.community_by_id:
        return _error("未找到该社区", 404)
    try:
        data = service.community_analysis(cid, _band(request.args.get("band")))
    except Exception as exc:  # pragma: no cover - 防御性处理
        app.logger.exception("community analysis failed")
        return _error(f"分析失败：{exc}", 500)
    return jsonify(data)


@app.get("/api/analysis")
def api_point_analysis():
    lon = request.args.get("lon", type=float)
    lat = request.args.get("lat", type=float)
    if lon is None or lat is None:
        return _error("缺少经纬度参数")
    try:
        data = service.point_analysis(lon, lat, _band(request.args.get("band")))
    except ValueError as exc:
        return _error(str(exc))
    except Exception as exc:  # pragma: no cover
        app.logger.exception("point analysis failed")
        return _error(f"分析失败：{exc}", 500)
    return jsonify(data)


@app.get("/api/service-areas")
def api_service_areas():
    band = _band(request.args.get("band"))
    raw = request.args.get("categories", "")
    requested = [c.strip() for c in raw.split(",") if c.strip()]
    cats = [c for c in CATEGORY_ORDER if not requested or c in requested]
    features = [service.service_area(cat, band) for cat in cats]
    return jsonify(
        {
            "type": "FeatureCollection",
            "band": band,
            "minutes": band // 60,
            "features": features,
        }
    )


@app.get("/api/heatmap")
def api_heatmap():
    band = _band(request.args.get("band"))
    payload = service.heatmap(band)
    resp = jsonify(payload)
    resp.headers["Cache-Control"] = "public, max-age=300"
    return resp


@app.post("/api/spatial-query")
def api_spatial_query():
    body = request.get_json(silent=True) or {}
    geometry = body.get("geometry")
    if not geometry:
        return _error("缺少 geometry 参数")
    categories = body.get("categories") or []
    try:
        data = service.spatial_query(geometry, categories)
        cid = body.get("community_id")
        if cid and cid in service.community_by_id:
            times = {
                row["id"]: row["time_min"]
                for row in service.community_analysis(cid)["facilities"]
            }
            for row in data["facilities"]:
                row["walk_minutes"] = times.get(row["id"])
            data["facilities"].sort(
                key=lambda row: (row["walk_minutes"] is None, row["walk_minutes"] or 999)
            )
            data["from_community"] = service.community_by_id[cid]["name"]
    except ValueError as exc:
        return _error(str(exc))
    return jsonify(data)


@app.post("/api/simulate")
def api_simulate():
    body = request.get_json(silent=True) or {}
    try:
        data = service.simulate(
            body.get("category", "market"),
            float(body.get("lon")),
            float(body.get("lat")),
            _band(body.get("band")),
        )
    except (TypeError, ValueError) as exc:
        return _error(str(exc))
    return jsonify(data)


@app.get("/api/suggest-site")
def api_suggest_site():
    cat = request.args.get("category", "market")
    try:
        data = service.suggest_site(cat, _band(request.args.get("band")))
    except (TypeError, ValueError) as exc:
        return _error(str(exc))
    return jsonify(data)


@app.get("/api/search")
def api_search():
    q = (request.args.get("q") or "").strip()
    if not q:
        return jsonify({"results": []})
    results = []
    for c in service.communities:
        if q in c["name"]:
            results.append(
                {
                    "type": "community",
                    "id": c["id"],
                    "name": c["name"],
                    "subtitle": f"{c['population']:,} 人 · 社区",
                    "lon": c["center"][0],
                    "lat": c["center"][1],
                }
            )
    for f in service.facilities:
        if q in f["name"] or q in CATEGORIES[f["category"]]["name"]:
            results.append(
                {
                    "type": "facility",
                    "id": f["id"],
                    "name": f["name"],
                    "subtitle": f"{CATEGORIES[f['category']]['name']} · {f['address']}",
                    "category": f["category"],
                    "lon": f["geometry"].x,
                    "lat": f["geometry"].y,
                }
            )
    return jsonify({"results": results[:12]})


@app.get("/api/export/community/<cid>.geojson")
def export_geojson(cid: str):
    if cid not in service.community_by_id:
        return _error("未找到该社区", 404)
    data, filename = service.community_geojson(cid)
    return Response(
        json.dumps(data, ensure_ascii=False, indent=2),
        mimetype="application/geo+json",
        headers={"Content-Disposition": f'attachment; filename="{filename}"'},
    )


@app.get("/api/export/community/<cid>.csv")
def export_csv(cid: str):
    if cid not in service.community_by_id:
        return _error("未找到该社区", 404)
    data, filename = service.community_csv(cid)
    return Response(
        "\ufeff" + data,
        mimetype="text/csv; charset=utf-8",
        headers={"Content-Disposition": f'attachment; filename="{filename}"'},
    )


@app.get("/report/<cid>")
def report(cid: str):
    if cid not in service.community_by_id:
        return "未找到该社区", 404
    analysis = service.community_analysis(cid)
    overview = service.overview
    svg = service.report_map_svg(analysis)
    return render_template(
        "report.html",
        analysis=analysis,
        overview=overview,
        meta=service.meta,
        categories=CATEGORIES,
        order=CATEGORY_ORDER,
        svg=Markup(svg),
        now=datetime.now().strftime("%Y年%m月%d日 %H:%M"),
    )


@app.errorhandler(404)
def not_found(_):
    if request.path.startswith("/api/"):
        return _error("接口不存在", 404)
    return "页面不存在", 404


@app.errorhandler(500)
def server_error(exc):
    app.logger.exception("server error: %s", exc)
    if request.path.startswith("/api/"):
        return _error("服务器内部错误", 500)
    return "服务器内部错误", 500


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="城市社区生活圈可达性分析系统")
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=5000)
    parser.add_argument("--debug", action="store_true")
    args = parser.parse_args()
    print(f"生活圈分析系统启动: http://{args.host}:{args.port}")
    app.run(host=args.host, port=args.port, debug=args.debug, use_reloader=False)
