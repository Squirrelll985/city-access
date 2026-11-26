import pytest

from shared.spark import build_spark
from warehouse.dim import build_dim_market, build_dim_product
from warehouse.dws import build_daily, build_monthly


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


@pytest.mark.slow
def test_dim_product_has_stable_ids(spark):
    dwd = spark.sql(
        """
        SELECT * FROM VALUES
          ('大白菜', '蔬菜', '秋宝', '一级', '山东', '散装'),
          ('土豆', '蔬菜', '荷兰十五', '中等', '甘肃', '袋装'),
          ('大白菜', '蔬菜', '秋宝', '一级', '山东', '散装')
        AS t(product, category, variety, spec, origin, packaging)
        """
    )

    first = build_dim_product(dwd).collect()
    second = build_dim_product(dwd).collect()
    mapping = {row["product"]: row["product_id"] for row in first}

    assert set(mapping) == {"大白菜", "土豆"}
    assert set(mapping.values()) == {1, 2}
    assert mapping == {row["product"]: row["product_id"] for row in second}


@pytest.mark.slow
def test_dim_market_price_factor(spark):
    dwd = spark.sql(
        """
        SELECT * FROM VALUES
          ('北京', '北京', '市场A', '销地', 10.0D),
          ('北京', '北京', '市场A', '销地', 10.0D),
          ('山东', '济南', '市场B', '产地', 5.0D),
          ('山东', '济南', '市场B', '产地', 5.0D)
        AS t(province, city, market, market_type, price_avg)
        """
    )

    rows = build_dim_market(dwd).orderBy("market_id").collect()
    assert len(rows) == 2
    assert rows[0]["market"] == "市场A"
    assert rows[0]["price_factor"] == pytest.approx(1.3333, abs=1e-3)
    assert rows[1]["price_factor"] == pytest.approx(0.6667, abs=1e-3)


@pytest.mark.slow
def test_daily_ma7(spark):
    dwd = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-02', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-03', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-04', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-05', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-06', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0),
          (DATE '2021-01-07', '大白菜', '市场A', '蔬菜', '北京', 20.0D, 9.0D, 11.0D, 100.0D, 120.0D, 1000.0D, 0)
        AS t(date, product, market, category, province, price_avg, price_low, price_high,
             volume, arrival_volume, turnover, is_outlier)
        """
    )

    rows = build_daily(dwd).orderBy("date").collect()
    assert rows[0]["ma7"] == pytest.approx(10.0)
    assert rows[-1]["ma7"] == pytest.approx(round((10 * 6 + 20) / 7, 2))


@pytest.mark.slow
def test_monthly_index_and_mom(spark):
    dwd = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-05', '大白菜', '市场A', '蔬菜', '北京', 10.0D, 9.0D, 11.0D, 1.0D, 1.0D, 1.0D, 0),
          (DATE '2021-02-05', '大白菜', '市场A', '蔬菜', '北京', 12.0D, 9.0D, 11.0D, 1.0D, 1.0D, 1.0D, 0),
          (DATE '2021-03-05', '大白菜', '市场A', '蔬菜', '北京', 9.0D, 9.0D, 11.0D, 1.0D, 1.0D, 1.0D, 0)
        AS t(date, product, market, category, province, price_avg, price_low, price_high,
             volume, arrival_volume, turnover, is_outlier)
        """
    )

    rows = build_monthly(build_daily(dwd)).orderBy("month").collect()
    assert [row["price_index"] for row in rows] == [100.0, 120.0, 90.0]
    assert rows[1]["mom"] == pytest.approx(20.0)
    assert rows[2]["mom"] == pytest.approx(-25.0)
    assert rows[0]["mom"] is None
