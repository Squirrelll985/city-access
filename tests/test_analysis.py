from __future__ import annotations

import math

from shapely.geometry import Point, shape

from core.analysis import get_service
from core.config import CATEGORY_ORDER, TIME_BANDS

service = get_service()


def test_network_connected_and_grid_population():
    assert len(service.nodes) > 200
    assert len(service.edges) > 300
    assert abs(service.total_population - 56_200) / 56_200 < 0.03
    assert len(service.grid) > 1000


def test_coverage_bands_are_monotonic():
    for cat in CATEGORY_ORDER:
        rates = [
            service.overview["bands"][band]["categories"][cat]["coverage"]
            for band in TIME_BANDS
        ]
        assert rates[0] <= rates[1] <= rates[2] <= 1.0
        assert rates[2] >= 0.5
    for band in TIME_BANDS:
        assert 0 <= service.overview["bands"][band]["all_coverage"] <= 1


def test_community_scores_and_analysis():
    assert len(service.communities) == 9
    for community in service.communities:
        data = service.community_analysis(community["id"])
        assert 0 <= data["score"] <= 100
        assert data["grade"] in {"A", "B+", "B", "C", "D"}
        assert len(data["isochrones"]) == 3
        assert data["walk15_count"] >= 1
        assert set(data["categories"]) == set(CATEGORY_ORDER)
        assert 0 <= data["coverage"]["all"] <= 100
        for cat in CATEGORY_ORDER:
            row = data["categories"][cat]
            assert row["coverage_bands"]["300"] <= row["coverage_bands"]["600"]
            assert row["coverage_bands"]["600"] <= row["coverage_bands"]["900"]
        for iso in data["isochrones"]:
            geom = shape(iso["geometry"])
            assert geom.is_valid
            assert geom.area > 0


def test_isochrone_contains_origin():
    data = service.community_analysis("C06")
    origin = Point(data["origin"]["lon"], data["origin"]["lat"])
    five = shape(next(i for i in data["isochrones"] if i["band"] == 300)["geometry"])
    fifteen = shape(next(i for i in data["isochrones"] if i["band"] == 900)["geometry"])
    assert five.buffer(0.0004).contains(origin)
    assert fifteen.contains(origin)


def test_point_analysis_and_bounds():
    data = service.point_analysis(104.0835, 30.6420)
    assert data["type"] == "point"
    assert 0 <= data["score"] <= 100
    assert len(data["isochrones"]) == 3
    assert data["nearest_community"] is not None

    try:
        service.point_analysis(100.0, 20.0)
    except ValueError:
        pass
    else:  # pragma: no cover
        raise AssertionError("out-of-bounds point should raise")


def test_service_area_and_heatmap():
    for cat in CATEGORY_ORDER:
        area = service.service_area(cat, 900)
        geom = shape(area["geometry"])
        assert geom.is_valid and geom.area > 0
    heat = service.heatmap(900)
    assert len(heat["features"]) == len(service.grid)
    levels = {f["properties"]["level"] for f in heat["features"]}
    assert levels <= {0, 1, 2, 3}


def test_suggest_and_simulate():
    suggestion = service.suggest_site("park")
    assert suggestion["newly_covered_population"] >= 0
    assert math.isfinite(suggestion["candidate"]["lon"])
    result = service.simulate("park", suggestion["candidate"]["lon"], suggestion["candidate"]["lat"])
    assert result["after"]["coverage"] >= result["before"]["coverage"]
    assert result["newly_covered_population"] >= 0
    assert len(result["new_cells"]["features"]) == result["newly_covered_cells"] or result[
        "newly_covered_cells"
    ] > 700


def test_report_svg_contains_layers():
    analysis = service.community_analysis("C06")
    svg = service.report_map_svg(analysis)
    assert "<svg" in svg
    assert "东湖社区" in svg
    assert svg.count("<path") > 10
