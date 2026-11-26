import pytest

from shared.spark import build_spark
from warehouse import dwd_rules


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


@pytest.mark.slow
def test_normalize_names_and_unify_unit(spark):
    df = spark.sql(
        """
        SELECT * FROM VALUES
          (' 万邦 农产品批发市场', '蔬菜', '番茄', '元/斤', 1.0D, 1.2D, 1.1D, 1.5D, 0.9D)
        AS t(market, category, product, unit, price_low, price_high, price_avg, price_retail, price_ref)
        """
    )

    renamed = dwd_rules.normalize_names(df)
    row = renamed.collect()[0]
    assert row["_flag_name"] == 1
    assert row["market"] == "万邦农产品批发市场"
    assert row["product"] == "西红柿"

    unified = dwd_rules.unify_unit(renamed)
    row = unified.collect()[0]
    assert row["_flag_unit"] == 1
    assert row["unit"] == "元/公斤"
    assert row["price_avg"] == pytest.approx(2.2)
    assert row["price_high"] == pytest.approx(2.4)


@pytest.mark.slow
def test_dedup_keeps_earliest_row(spark):
    df = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '市场A', '大白菜', 2.0D, TIMESTAMP '2026-01-01 00:00:00'),
          (DATE '2021-01-01', '市场A', '大白菜', 9.9D, TIMESTAMP '2026-02-01 00:00:00'),
          (DATE '2021-01-02', '市场A', '大白菜', 2.1D, TIMESTAMP '2026-01-01 00:00:00')
        AS t(business_date, market, product, price_avg, ingest_time)
        """
    )

    deduped = dwd_rules.dedup(df)
    assert deduped.count() == 2
    kept = deduped.orderBy("business_date").collect()[0]
    assert kept["price_avg"] == pytest.approx(2.0)


@pytest.mark.slow
def test_fill_missing_uses_neighbour_median(spark):
    df = spark.sql(
        """
        SELECT * FROM VALUES
          (DATE '2021-01-01', '市场A', '大白菜', 2.0D),
          (DATE '2021-01-02', '市场A', '大白菜', 2.2D),
          (DATE '2021-01-03', '市场A', '大白菜', CAST(NULL AS DOUBLE)),
          (DATE '2021-01-04', '市场A', '大白菜', 2.4D)
        AS t(business_date, market, product, price_avg)
        """
    )

    filled = dwd_rules.fill_missing(df, window_days=7)
    row = filled.filter("business_date = DATE '2021-01-03'").collect()[0]
    assert row["_flag_fill"] == 1
    assert row["price_avg"] == pytest.approx(2.2)


@pytest.mark.slow
def test_mark_outliers_flags_negative_and_extreme(spark):
    df = spark.sql(
        """
        SELECT * FROM VALUES
          ('市场A', '大白菜', 2.0D), ('市场A', '大白菜', 2.1D),
          ('市场A', '大白菜', 2.2D), ('市场A', '大白菜', 2.3D),
          ('市场A', '大白菜', -5.0D), ('市场A', '大白菜', 200.0D)
        AS t(market, product, price_avg)
        """
    )

    flagged = dwd_rules.mark_outliers(df, iqr_factor=1.5, multiplier=10.0)
    assert flagged.filter("_flag_neg = 1").count() == 1
    assert flagged.filter("_flag_extreme = 1").count() == 1
    assert flagged.filter("is_outlier = 1").count() == 2
