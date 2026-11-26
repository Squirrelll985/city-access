import pytest

from analysis.metrics import (
    add_mom_yoy,
    add_rolling_metrics,
    build_category_daily,
    build_global_daily,
    build_kpi_summary,
    build_market_daily,
    build_product_daily,
    build_rank_change,
    build_spread,
)
from shared.spark import build_spark


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


def _daily(spark):
    return spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '大白菜', '市场A', '蔬菜', 10.0D, 100.0D),
          (DATE '2021-01-01', '大白菜', '市场B', '蔬菜', 12.0D, 100.0D),
          (DATE '2021-01-02', '大白菜', '市场A', '蔬菜', 12.0D, 120.0D),
          (DATE '2021-01-02', '大白菜', '市场B', '蔬菜', 14.0D, 120.0D),
          (DATE '2021-01-03', '大白菜', '市场A', '蔬菜', 9.0D, 90.0D),
          (DATE '2021-01-03', '大白菜', '市场B', '蔬菜', 11.0D, 90.0D)
        AS t(date, product, market, category, price_avg, volume)
        """
    )


@pytest.mark.slow
def test_product_daily_mom(spark):
    product_daily = add_mom_yoy(build_product_daily(_daily(spark)), ["product"])
    rows = {row["date"].isoformat(): row for row in product_daily.collect()}

    assert rows["2021-01-01"]["price_avg"] == pytest.approx(11.0)
    assert rows["2021-01-01"]["volume"] == pytest.approx(200.0)
    assert rows["2021-01-01"]["mom"] is None
    assert rows["2021-01-02"]["mom"] == pytest.approx(18.18)
    assert rows["2021-01-03"]["mom"] == pytest.approx(-23.08)


@pytest.mark.slow
def test_spread_rate(spark):
    spread = build_spread(_daily(spark))
    rows = {row["date"].isoformat(): row["spread_rate"] for row in spread.collect()}
    assert rows["2021-01-01"] == pytest.approx(18.18)
    assert rows["2021-01-02"] == pytest.approx(15.38)


@pytest.mark.slow
def test_corr_and_volatility(spark):
    series = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '大白菜', '蔬菜', 1.0D, 2.0D),
          (DATE '2021-01-02', '大白菜', '蔬菜', 2.0D, 4.0D),
          (DATE '2021-01-03', '大白菜', '蔬菜', 3.0D, 6.0D),
          (DATE '2021-01-04', '大白菜', '蔬菜', 4.0D, 8.0D),
          (DATE '2021-01-05', '大白菜', '蔬菜', 5.0D, 10.0D)
        AS t(date, product, category, price_avg, volume)
        """
    )
    result = add_rolling_metrics(series, ["product"]).orderBy("date").collect()

    assert result[0]["corr_30"] is None
    assert result[-1]["corr_30"] == pytest.approx(1.0)
    assert result[-1]["volatility_30"] == pytest.approx(52.7, abs=0.1)


@pytest.mark.slow
def test_rank_change_top10(spark):
    day1 = ", ".join(
        f"(DATE '2021-01-01', '品种{i:02d}', '蔬菜', 10.0D, 100.0D)" for i in range(12)
    )
    day2 = ", ".join(
        f"(DATE '2021-01-02', '品种{i:02d}', '蔬菜', {10.0 + i + 1:.1f}D, 100.0D)" for i in range(12)
    )
    product_daily = spark.sql(
        f"SELECT * FROM VALUES {day1}, {day2} AS t(date, product, category, price_avg, volume)"
    )
    dim_product = spark.sql("SELECT 1 AS product_id, '品种00' AS product")

    ranked = build_rank_change(product_daily, dim_product).orderBy("rank_no").collect()

    assert len(ranked) == 10
    assert [row["rank_no"] for row in ranked] == list(range(1, 11))
    assert ranked[0]["change_pct"] == pytest.approx(120.0)
    assert ranked[0]["direction"] == "up"


@pytest.mark.slow
def test_kpi_summary_is_long_format(spark):
    daily = _daily(spark)
    product_daily = add_rolling_metrics(
        add_mom_yoy(build_product_daily(daily), ["product"]), ["product"]
    ).join(build_spread(daily), on=["date", "product"], how="left")
    global_daily = add_mom_yoy(build_global_daily(daily), [])
    category_daily = add_mom_yoy(build_category_daily(daily), ["category"])
    market_daily = add_mom_yoy(build_market_daily(daily), ["market"])

    kpi = build_kpi_summary(global_daily, category_daily, product_daily, market_daily)
    codes = {row["metric_code"] for row in kpi.select("metric_code").distinct().collect()}

    # 同比需要 365 天以上序列，本用例只有 3 天，故只校验其余指标
    assert {"AVG_PRICE", "MOM", "VOLUME", "PRODUCT_COUNT", "SPREAD", "VOLATILITY", "CORR"} <= codes
    assert kpi.filter("scope_type = 'global'").count() > 0
    assert kpi.filter("scope_type = 'product'").count() > 0
