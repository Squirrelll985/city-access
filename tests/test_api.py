from __future__ import annotations

import json

import pytest

from app import app

client = app.test_client()


def test_health():
    res = client.get("/api/health")
    assert res.status_code == 200
    data = res.get_json()
    assert data["ok"] is True
    assert data["communities"] == 9
    assert data["facilities"] == 34


def test_map_payload_has_layers_not_network():
    res = client.get("/api/map")
    assert res.status_code == 200
    data = res.get_json()
    assert "network" not in data
    assert len(data["communities"]["features"]) == 9
    assert len(data["facilities"]["features"]) == 34
    assert len(data["roads"]["features"]) > 20
    assert data["blocks"]["features"]
    assert data["buildings"]["features"]


def test_overview():
    data = client.get("/api/overview").get_json()
    assert data["grade"] in {"A", "B+", "B", "C", "D"}
    assert len(data["community_rows"]) == 9
    assert len(data["bands"]) == 3
    assert data["blind_spot_count"] >= 0


def test_community_analysis_endpoint():
    res = client.get("/api/community/C06/analysis")
    assert res.status_code == 200
    data = res.get_json()
    assert data["community"]["name"] == "东湖社区"
    assert len(data["isochrones"]) == 3
    assert data["facilities"]
    assert client.get("/api/community/UNKNOWN/analysis").status_code == 404


def test_point_analysis_endpoint():
    res = client.get("/api/analysis?lon=104.0835&lat=30.6420")
    assert res.status_code == 200
    data = res.get_json()
    assert data["type"] == "point"
    assert 0 <= data["score"] <= 100
    assert client.get("/api/analysis?lon=100&lat=20").status_code == 400
    assert client.get("/api/analysis").status_code == 400


def test_service_areas_and_heatmap():
    data = client.get("/api/service-areas?categories=park&band=900").get_json()
    assert len(data["features"]) == 1
    assert data["features"][0]["properties"]["category"] == "park"
    heat = client.get("/api/heatmap?band=600").get_json()
    assert heat["band"] == 600
    assert len(heat["features"]) > 1000


def test_spatial_query():
    geom = {
        "type": "Polygon",
        "coordinates": [
            [
                [104.078, 30.638],
                [104.090, 30.638],
                [104.090, 30.648],
                [104.078, 30.648],
                [104.078, 30.638],
            ]
        ],
    }
    res = client.post("/api/spatial-query", json={"geometry": geom, "community_id": "C06"})
    assert res.status_code == 200
    data = res.get_json()
    assert data["total"] >= 1
    assert data["area_ha"] > 0
    assert sum(v["count"] for v in data["by_category"].values()) == data["total"]
    assert all("walk_minutes" in f for f in data["facilities"])

    res = client.post(
        "/api/spatial-query", json={"geometry": geom, "categories": ["park"]}
    )
    data = res.get_json()
    assert all(f["category"] == "park" for f in data["facilities"])
    assert client.post("/api/spatial-query", json={}).status_code == 400


def test_simulate_and_suggest():
    suggestion = client.get("/api/suggest-site?category=park").get_json()
    assert suggestion["candidate"]["lon"]
    res = client.post(
        "/api/simulate",
        json={
            "category": "park",
            "lon": suggestion["candidate"]["lon"],
            "lat": suggestion["candidate"]["lat"],
        },
    )
    assert res.status_code == 200
    data = res.get_json()
    assert data["delta_pp"] >= 0
    assert data["after"]["coverage"] >= data["before"]["coverage"]
    assert data["nearest_community"]


def test_search():
    data = client.get("/api/search?q=公园").get_json()
    assert data["results"]
    assert any(r["type"] == "facility" for r in data["results"])
    communities = client.get("/api/search?q=社区").get_json()["results"]
    assert len([r for r in communities if r["type"] == "community"]) == 9


def test_exports_and_report():
    geo = client.get("/api/export/community/C06.geojson")
    assert geo.status_code == 200
    payload = json.loads(geo.data)
    assert payload["type"] == "FeatureCollection"
    assert any(f["properties"].get("kind") == "isochrone" for f in payload["features"])

    csv = client.get("/api/export/community/C06.csv")
    assert csv.status_code == 200
    assert csv.data.startswith(b"\xef\xbb\xbf")
    assert "步行时间" in csv.data.decode("utf-8-sig")

    report = client.get("/report/C06")
    assert report.status_code == 200
    assert "社区生活圈可达性诊断报告".encode() in report.data
    assert "东湖社区".encode() in report.data


def test_favicon_and_404():
    assert client.get("/favicon.ico").status_code == 204
    res = client.get("/api/not-exist")
    assert res.status_code == 404
    assert res.get_json()["ok"] is False
