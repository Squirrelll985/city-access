# -*- coding: utf-8 -*-
"""统一日志：同时输出控制台与 logs/<name>.log。"""

from __future__ import annotations

import logging

from shared.paths import logs_dir

_FORMAT = "%(asctime)s %(levelname)s %(name)s %(message)s"


def get_logger(name: str) -> logging.Logger:
    logger = logging.getLogger(name)
    if logger.handlers:
        return logger

    logger.setLevel(logging.INFO)
    logger.propagate = False

    formatter = logging.Formatter(_FORMAT)
    target = logs_dir()
    target.mkdir(parents=True, exist_ok=True)

    file_handler = logging.FileHandler(target / f"{name}.log", encoding="utf-8")
    file_handler.setFormatter(formatter)
    console_handler = logging.StreamHandler()
    console_handler.setFormatter(formatter)

    logger.addHandler(file_handler)
    logger.addHandler(console_handler)
    return logger
