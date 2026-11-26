# -*- coding: utf-8 -*-
"""数据分层目录约定：raw / ods / dwd / dim / dws / ads。"""

from __future__ import annotations

from pathlib import Path

from shared.config import PROJECT_ROOT, get_settings

LAYERS: tuple[str, ...] = ("raw", "ods", "dwd", "dim", "dws", "ads")


def layer_dir(layer: str) -> Path:
    if layer not in LAYERS:
        raise ValueError(f"未知数据层: {layer}，可选 {LAYERS}")
    return get_settings().data_root / layer


def logs_dir() -> Path:
    return PROJECT_ROOT / "logs"


def ensure_dirs() -> dict[str, Path]:
    paths = {layer: layer_dir(layer) for layer in LAYERS}
    paths["logs"] = logs_dir()
    for path in paths.values():
        path.mkdir(parents=True, exist_ok=True)
    return paths
