"""Build/load the compact landmark dataset used by the classifier.

Source: the HaGRID-derived MediaPipe landmark export
``GestureDetectionConnoisseurs/preprocessed_hand_skeletons`` on Hugging Face.
Only the ten target gestures plus the ``no_gesture`` rejection class are kept,
so the checked-in dataset is small and the training run is quick.
"""

from __future__ import annotations

import json
from collections import Counter
from pathlib import Path

import numpy as np
import pandas as pd

from .config import (
    ALL_KEYS,
    CLASS_KEYS,
    HAGRID_CSV,
    PROCESSED_NPZ,
    REJECT_KEY,
)
from .features import feature_vector, hand_is_valid

# HaGRID contains a few orientation / variant duplicates that carry the same
# meaning for our vocabulary.  Folding them into one class gives the model
# useful rotation invariance without adding new spoken words.
SOURCE_ALIASES = {
    "stop_inverted": "stop",
    "peace_inverted": "peace",
    "hand_heart2": "hand_heart",
}


def _hands_from_json(payload: str) -> tuple[np.ndarray | None, np.ndarray | None]:
    """Return (right, left) 21x2 arrays from one skeleton_json cell."""
    data = json.loads(payload)
    hands = data.get("hand_landmarks") or []
    handedness = data.get("handedness") or []

    parsed: list[tuple[str, np.ndarray]] = []
    for idx, hand in enumerate(hands):
        if not hand or len(hand) != 21:
            continue
        pts = np.array(
            [[float(p["x"]), float(p["y"]), float(p.get("z", 0.0))] for p in hand],
            dtype=np.float32,
        )
        label = "Right"
        if idx < len(handedness) and handedness[idx]:
            label = str(handedness[idx][0].get("category_name") or "Right")
        parsed.append((label, pts))

    if not parsed:
        return None, None

    right = next((p for label, p in parsed if label.lower() == "right"), None)
    left = next((p for label, p in parsed if label.lower() == "left"), None)

    # Duplicate/missing labels: assign the remaining hands deterministically by
    # horizontal position (image x; larger x is the viewer's right).
    leftovers = [p for _, p in parsed]
    for p in list(leftovers):
        if right is not None and p is right:
            leftovers.remove(p)
        elif left is not None and p is left:
            leftovers.remove(p)
    leftovers.sort(key=lambda p: float(p[0, 0]), reverse=True)
    if right is None and leftovers:
        right = leftovers.pop(0)
    if left is None and leftovers:
        left = leftovers.pop(0)

    if right is not None and not hand_is_valid(right):
        right = None
    if left is not None and not hand_is_valid(left):
        left = None
    return right, left


def build_dataset(
    csv_path: Path = HAGRID_CSV,
    out_path: Path = PROCESSED_NPZ,
    *,
    include_reject: bool = True,
    verbose: bool = True,
) -> dict:
    """Parse the raw CSV, extract features and save a compressed .npz."""
    if not csv_path.exists():
        raise FileNotFoundError(
            f"找不到原始数据 {csv_path}。请先运行 python tools/download_data.py "
            "或按 README 说明放置 hagrid_gestures.csv。"
        )

    keys = list(CLASS_KEYS) + ([REJECT_KEY] if include_reject else [])
    key_to_idx = {k: i for i, k in enumerate(keys)}
    wanted = set(keys)

    df = pd.read_csv(csv_path, usecols=["category", "skeleton_json"])
    features: list[np.ndarray] = []
    labels: list[int] = []
    right_raw: list[np.ndarray] = []
    left_raw: list[np.ndarray] = []
    kept = Counter()
    skipped = Counter()

    for category, payload in zip(df["category"], df["skeleton_json"]):
        category = SOURCE_ALIASES.get(str(category), str(category))
        if category not in wanted:
            continue
        right, left = _hands_from_json(payload)
        if right is None and left is None:
            skipped[category] += 1
            continue
        vec = feature_vector(right, left)
        if not vec[84:].any():
            skipped[category] += 1
            continue
        features.append(vec)
        labels.append(key_to_idx[str(category)])
        right_raw.append(right if right is not None else np.zeros((21, 3), np.float32))
        left_raw.append(left if left is not None else np.zeros((21, 3), np.float32))
        kept[str(category)] += 1

    if not features:
        raise RuntimeError("没有解析到任何有效样本，请检查 CSV 格式。")

    X = np.stack(features).astype(np.float32)
    y = np.asarray(labels, dtype=np.int64)
    R = np.stack(right_raw).astype(np.float32)
    L = np.stack(left_raw).astype(np.float32)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    np.savez_compressed(
        out_path,
        X=X,
        y=y,
        right=R,
        left=L,
        keys=np.asarray(keys),
    )

    if verbose:
        print(f"数据集已写入: {out_path}")
        print(f"  样本数: {len(X)}  特征维度: {X.shape[1]}")
        for k in keys:
            print(f"  {k:12s} {kept[k]:4d}  (跳过 {skipped[k]})")
    return {"X": X, "y": y, "right": R, "left": L, "keys": keys}


def load_dataset(path: Path = PROCESSED_NPZ) -> dict:
    if not path.exists():
        return build_dataset()
    data = np.load(path, allow_pickle=False)
    keys = [str(k) for k in data["keys"]]
    return {
        "X": data["X"].astype(np.float32),
        "y": data["y"].astype(np.int64),
        "right": data["right"].astype(np.float32),
        "left": data["left"].astype(np.float32),
        "keys": keys,
    }


def stratified_folds(y: np.ndarray, n_splits: int = 5, seed: int = 42):
    """Deterministic stratified K-fold indices (no sklearn dependency)."""
    rng = np.random.default_rng(seed)
    folds: list[np.ndarray] = [[] for _ in range(n_splits)]
    for cls in np.unique(y):
        idx = np.where(y == cls)[0]
        rng.shuffle(idx)
        for i, sample in enumerate(idx):
            folds[i % n_splits].append(int(sample))
    out = []
    all_idx = np.arange(len(y))
    for f in folds:
        val = np.array(sorted(f), dtype=np.int64)
        train = np.setdiff1d(all_idx, val, assume_unique=False)
        out.append((train, val))
    return out


def counts(y: np.ndarray, keys: list[str]) -> dict[str, int]:
    c = Counter(int(v) for v in y)
    return {k: c.get(i, 0) for i, k in enumerate(keys)}
