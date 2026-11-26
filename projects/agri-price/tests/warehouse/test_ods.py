import pytest

from shared.spark import build_spark
from warehouse.ods import read_raw, run


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


@pytest.mark.slow
def test_read_raw_strips_bom(tmp_path, spark):
    raw = tmp_path / "bom.csv"
    raw.write_text("date,market,price_avg\n2021-01-01,市场A,2.5\n", encoding="utf-8-sig")
    df = read_raw(spark, raw)
    assert df.columns[0] == "date"
    assert df.count() == 1


@pytest.mark.slow
def test_ods_preserves_rows_and_splits_months(tmp_path):
    raw = tmp_path / "raw.csv"
    lines = [
        "date,market,product,price_avg,unit",
        "2021-01-05,市场A,大白菜,2.5,元/公斤",
        "2021/1/6,市场A,大白菜,2.6,元/公斤",
        "2021.01.07,市场A,大白菜,2.7,元/公斤",
        "2021年01月08日,市场A,大白菜,2.8,元/公斤",
        "无法解析,市场A,大白菜,2.9,元/公斤",
        "2021-02-01,市场A,大白菜,3.0,元/公斤",
    ]
    raw.write_text("\n".join(lines) + "\n", encoding="utf-8-sig")

    out = tmp_path / "ods"
    summary = run(raw, out)

    assert summary["rows_in"] == 6
    assert summary["rows_out"] == 6
    assert summary["partitions"] == ["2021-01", "2021-02", "unknown"]
    assert "ingest_time" in summary["columns"]
    assert "dt" in summary["columns"]
