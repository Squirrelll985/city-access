"""MediaPipe HandLandmarker wrapper used by the live application."""

from __future__ import annotations

import os
import shutil
import tempfile
import time
from dataclasses import dataclass
from pathlib import Path

import numpy as np

os.environ.setdefault("GLOG_minloglevel", "2")

try:  # MediaPipe is only needed for the live camera application.
    import mediapipe as mp
    from mediapipe.tasks import python as mpp
    from mediapipe.tasks.python import vision
except Exception:  # pragma: no cover - handled at runtime
    mp = None
    mpp = None
    vision = None

from .config import HAND_MODEL_PATH


def _ascii_safe_model_path(path: Path) -> Path:
    """Return an ASCII-only copy of *path* for MediaPipe's C++ file loader."""
    path = Path(path)
    if all(ord(ch) < 128 for ch in str(path)):
        return path
    dst = Path(tempfile.gettempdir()) / "signvoice_assets" / path.name
    try:
        if not dst.exists() or dst.stat().st_size != path.stat().st_size:
            dst.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(path, dst)
        return dst
    except Exception:
        return path


@dataclass
class DetectedHand:
    points: np.ndarray  # (21, 3) normalised image coordinates
    label: str          # "Left" / "Right"
    score: float

    @property
    def wrist(self) -> np.ndarray:
        return self.points[0, :2]


class HandTracker:
    def __init__(
        self,
        model_path: Path = HAND_MODEL_PATH,
        *,
        num_hands: int = 2,
        min_detection: float = 0.4,
        min_presence: float = 0.4,
        min_tracking: float = 0.4,
    ):
        if mp is None or vision is None:
            raise RuntimeError(
                "未安装 mediapipe。请运行: pip install -r requirements.txt"
            )
        if not Path(model_path).exists():
            raise FileNotFoundError(
                f"缺少手部关键点模型: {model_path}\n"
                "请运行 python tools/download_data.py 下载 hand_landmarker.task"
            )
        # MediaPipe's C++ loader cannot open paths containing non-ASCII
        # characters on Windows (a common case for Chinese project folders).
        safe_model = _ascii_safe_model_path(Path(model_path))
        self._last_ts = -1
        base = mpp.BaseOptions(model_asset_path=str(safe_model))
        opts = vision.HandLandmarkerOptions(
            base_options=base,
            running_mode=vision.RunningMode.VIDEO,
            num_hands=int(num_hands),
            min_hand_detection_confidence=float(min_detection),
            min_hand_presence_confidence=float(min_presence),
            min_tracking_confidence=float(min_tracking),
        )
        self._landmarker = vision.HandLandmarker.create_from_options(opts)

    def detect(self, frame_bgr: np.ndarray, timestamp_ms: float | None = None) -> list[DetectedHand]:
        if timestamp_ms is None:
            timestamp_ms = time.perf_counter() * 1000.0
        ts = int(timestamp_ms)
        if ts <= self._last_ts:
            ts = self._last_ts + 1
        self._last_ts = ts

        rgb = frame_bgr[:, :, ::-1].copy()
        image = mp.Image(image_format=mp.ImageFormat.SRGB, data=rgb)
        result = self._landmarker.detect_for_video(image, ts)

        hands: list[DetectedHand] = []
        for landmarks, handedness in zip(result.hand_landmarks, result.handedness):
            pts = np.array([[p.x, p.y, p.z] for p in landmarks], dtype=np.float32)
            label = "Right"
            score = 0.0
            if handedness:
                label = str(handedness[0].category_name or "Right")
                score = float(handedness[0].score or 0.0)
            hands.append(DetectedHand(points=pts, label=label, score=score))
        return hands

    @staticmethod
    def assign_slots(
        hands: list[DetectedHand],
    ) -> tuple[np.ndarray | None, np.ndarray | None, str]:
        """Map detected hands onto the classifier's (right, left) slots.

        Returns the two point arrays and the label of the dominant hand.
        """
        right = next((h for h in hands if h.label.lower() == "right"), None)
        left = next((h for h in hands if h.label.lower() == "left"), None)

        if right is None and left is None and hands:
            hands = sorted(hands, key=lambda h: float(h.score), reverse=True)
            right = hands[0]
            if len(hands) > 1:
                left = hands[1]
        elif right is not None and left is not None and right is left:
            left = None

        # If MediaPipe gives two identical labels, use image x as a tie-breaker.
        if right is None and left is not None and len(hands) > 1:
            other = next((h for h in hands if h is not left), None)
            if other is not None:
                right = other
        if left is None and right is not None and len(hands) > 1:
            other = next((h for h in hands if h is not right), None)
            if other is not None:
                left = other

        dominant = "Right"
        if right is None and left is not None:
            dominant = "Left"
        return (
            right.points if right is not None else None,
            left.points if left is not None else None,
            dominant,
        )

    def close(self) -> None:
        try:
            self._landmarker.close()
        except Exception:
            pass
