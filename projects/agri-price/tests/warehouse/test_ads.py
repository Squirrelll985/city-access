import pytest

from shared.spark import build_spark
from warehouse.ads import build_fact_price_daily


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


@pytest.mark.slow
def test_fact_attaches_dimension_ids(spark):
    daily = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '大白菜', '市场A', 2.5D, 2.4D, 2.6D, 100.0D, 2.5D)
        AS t(date, product, market, price_avg, price_low, price_high, volume, ma7)
        """
    )
    dim_product = spark.sql("SELECT 1 AS product_id, '大白菜' AS product")
    dim_market = spark.sql("SELECT 7 AS market_id, '市场A' AS market")

    row = build_fact_price_daily(daily, dim_product, dim_market).collect()[0]
    assert row["product_id"] == 1
    assert row["market_id"] == 7
    assert row["dt"].isoformat() == "2021-01-01"
    assert row["price_avg"] == pytest.approx(2.5)


@pytest.mark.slow
def test_fact_fails_on_unmatched_dimension(spark):
    daily = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '土豆', '市场A', 2.5D, 2.4D, 2.6D, 100.0D, 2.5D)
        AS t(date, product, market, price_avg, price_low, price_high, volume, ma7)
        """
    )
    dim_product = spark.sql("SELECT 1 AS product_id, '大白菜' AS product")
    dim_market = spark.sql("SELECT 7 AS market_id, '市场A' AS market")

    with pytest.raises(RuntimeError, match="未能匹配到维表主键"):
        build_fact_price_daily(daily, dim_product, dim_market).collect()
