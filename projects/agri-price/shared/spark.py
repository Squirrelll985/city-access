# -*- coding: utf-8 -*-
"""SparkSession 工厂：统一参数，Windows 下固定使用当前解释器。"""

from __future__ import annotations

import os
import sys

from pyspark.sql import SparkSession

from shared.config import PROJECT_ROOT, get_config
from shared.logger import get_logger


def build_spark() -> SparkSession:
    """复用已存在的活动会话，否则按配置新建。"""
    active = SparkSession.getActiveSession()
    if active is not None:
        return active

    cfg = get_config().get("spark", {})

    os.environ.setdefault("PYSPARK_PYTHON", sys.executable)
    os.environ.setdefault("PYSPARK_DRIVER_PYTHON", sys.executable)

    local_dir = PROJECT_ROOT / "tmp" / "spark"
    local_dir.mkdir(parents=True, exist_ok=True)

    spark = (
        SparkSession.builder.appName(cfg.get("app_name", "agri-price"))
        .master(cfg.get("master", "local[*]"))
        .config("spark.driver.memory", cfg.get("driver_memory", "4g"))
        .config("spark.sql.shuffle.partitions", str(cfg.get("shuffle_partitions", 8)))
        .config("spark.sql.session.timeZone", "Asia/Shanghai")
        .config("spark.local.dir", str(local_dir))
        .config("spark.ui.showConsoleProgress", "false")
        .getOrCreate()
    )
    spark.sparkContext.setLogLevel(cfg.get("log_level", "WARN"))
    get_logger("spark").info(
        "Spark 就绪: master=%s version=%s", spark.sparkContext.master, spark.version
    )
    return spark
