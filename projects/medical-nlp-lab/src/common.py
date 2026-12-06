from __future__ import annotations

import json
import os
import random
from pathlib import Path
from typing import Any, Iterable

import numpy as np

ROOT = Path(__file__).resolve().parents[1]
DATA_DIR = ROOT / "data"
RESULT_DIR = ROOT / "results"
FIGURE_DIR = ROOT / "figures"
MODEL_DIR = ROOT / "models"
SCREENSHOT_DIR = ROOT / "screenshots"


def ensure_dirs() -> None:
    for path in (DATA_DIR, RESULT_DIR, FIGURE_DIR, MODEL_DIR, SCREENSHOT_DIR):
        path.mkdir(parents=True, exist_ok=True)


def set_seed(seed: int = 42) -> None:
    os.environ["PYTHONHASHSEED"] = str(seed)
    random.seed(seed)
    np.random.seed(seed)
    try:
        import torch

        torch.manual_seed(seed)
        if torch.cuda.is_available():
            torch.cuda.manual_seed_all(seed)
        if hasattr(torch.backends, "cudnn"):
            torch.backends.cudnn.deterministic = True
            torch.backends.cudnn.benchmark = False
    except ImportError:
        pass


def write_json(path: Path, data: Any) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")


def read_json(path: Path) -> Any:
    return json.loads(path.read_text(encoding="utf-8"))


def write_jsonl(path: Path, rows: Iterable[dict[str, Any]]) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with path.open("w", encoding="utf-8") as f:
        for row in rows:
            f.write(json.dumps(row, ensure_ascii=False) + "\n")


def read_jsonl(path: Path) -> list[dict[str, Any]]:
    with path.open("r", encoding="utf-8") as f:
        return [json.loads(line) for line in f if line.strip()]


def configure_chinese_font() -> str:
    """在常见 Windows/macOS/Linux 中文字体中自动选择，不依赖额外字体文件。"""
    import matplotlib
    from matplotlib import font_manager

    candidates = [
        "Microsoft YaHei",
        "SimHei",
        "PingFang SC",
        "Noto Sans CJK SC",
        "Noto Sans CJK JP",
        "WenQuanYi Zen Hei",
        "Arial Unicode MS",
        "DejaVu Sans",
    ]
    installed = {f.name for f in font_manager.fontManager.ttflist}
    chosen = next((name for name in candidates if name in installed), "DejaVu Sans")
    matplotlib.rcParams["font.sans-serif"] = [chosen]
    matplotlib.rcParams["axes.unicode_minus"] = False
    return chosen


def attribute_metrics(
    truths: list[dict[str, str]], predictions: list[dict[str, str]], attributes: list[str]
) -> dict[str, Any]:
    """按属性严格匹配，计算 micro Precision / Recall / F1。"""
    detail: dict[str, dict[str, float | int]] = {}
    total_tp = total_fp = total_fn = 0
    for attr in attributes:
        tp = fp = fn = 0
        for truth, pred in zip(truths, predictions):
            t = truth.get(attr, "").strip()
            p = pred.get(attr, "").strip()
            if t and p and t == p:
                tp += 1
            else:
                if p:
                    fp += 1
                if t:
                    fn += 1
        precision = tp / (tp + fp) if tp + fp else 1.0
        recall = tp / (tp + fn) if tp + fn else 1.0
        f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
        detail[attr] = {
            "precision": precision,
            "recall": recall,
            "f1": f1,
            "tp": tp,
            "fp": fp,
            "fn": fn,
        }
        total_tp += tp
        total_fp += fp
        total_fn += fn

    precision = total_tp / (total_tp + total_fp) if total_tp + total_fp else 1.0
    recall = total_tp / (total_tp + total_fn) if total_tp + total_fn else 1.0
    f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
    return {
        "overall": {"precision": precision, "recall": recall, "f1": f1},
        "attributes": detail,
        "counts": {"tp": total_tp, "fp": total_fp, "fn": total_fn},
    }


def load_torch_state(path: Path, map_location: str | object = "cpu"):
    """兼容不同 PyTorch 版本的安全权重读取。"""
    import torch

    try:
        return torch.load(path, map_location=map_location, weights_only=True)
    except TypeError:  # 较旧的 PyTorch 没有 weights_only 参数
        return torch.load(path, map_location=map_location)
