import pytest

from shared.spark import build_spark


@pytest.fixture(scope="module")
def spark():
    session = build_spark()
    yield session
    session.stop()


@pytest.mark.slow
def test_build_spark_uses_config(spark):
    from shared.config import get_config

    assert spark.sparkContext.master.startswith("local")
    expected = str(get_config()["spark"]["shuffle_partitions"])
    assert spark.conf.get("spark.sql.shuffle.partitions") == expected
    assert spark.range(2).count() == 2


@pytest.mark.slow
def test_build_spark_is_singleton():
    assert build_spark() is build_spark()
