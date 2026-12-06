"""Runtime classifier wrapper with temporal smoothing and word triggering."""

from __future__ import annotations

import time
from dataclasses import dataclass, field
from pathlib import Path

import numpy as np

from .config import (
    ALL_KEYS,
    CLASSIFIER_PATH,
    DEFAULT_COOLDOWN,
    DEFAULT_DWELL,
    DEFAULT_THRESHOLD,
    WORD_BY_KEY,
)
from .features import feature_vector, hand_is_valid
from .model import load_checkpoint


@dataclass
class PredictionState:
    hand_present: bool = False
    proba: np.ndarray = field(default_factory=lambda: np.zeros(len(ALL_KEYS), np.float32))
    top_key: str = ""
    top_zh: str = "—"
    top_prob: float = 0.0
    second_key: str = ""
    second_prob: float = 0.0
    stable: bool = False
    dwell: float = 0.0
    triggered_key: str | None = None
    status: str = "等待手部"
    keys: tuple[str, ...] = ()
    armed: bool = True


class SignRecognizer:
    """Classifies one frame and turns flickering predictions into words."""

    def __init__(
        self,
        model_path: Path = CLASSIFIER_PATH,
        *,
        threshold: float = DEFAULT_THRESHOLD,
        dwell_sec: float = DEFAULT_DWELL,
        cooldown: float = DEFAULT_COOLDOWN,
        ema: float = 0.55,
        missing_reset_sec: float = 0.45,
    ):
        self.model, self.payload = load_checkpoint(model_path)
        self.keys = list(self.payload["keys"])
        self.threshold = float(threshold)
        self.dwell_sec = float(dwell_sec)
        self.cooldown = float(cooldown)
        self.ema_alpha = float(ema)
        self.missing_reset_sec = float(missing_reset_sec)

        self._ema: np.ndarray | None = None
        self._candidate: str | None = None
        self._candidate_since = 0.0
        self._last_emit = -1e9
        self._last_seen = -1e9
        self._armed = True
        self._last_emitted_key: str | None = None
        self._different_since = 0.0
        self._low_since = 0.0
        self._state = PredictionState(keys=tuple(self.keys))

    # ------------------------------------------------------------------
    @property
    def state(self) -> PredictionState:
        return self._state

    def reset(self) -> None:
        self._ema = None
        self._candidate = None
        self._candidate_since = 0.0
        self._last_emit = -1e9
        self._last_seen = -1e9
        self._armed = True
        self._last_emitted_key = None
        self._different_since = 0.0
        self._low_since = 0.0
        self._state = PredictionState(keys=tuple(self.keys))

    # ------------------------------------------------------------------
    def _top(self, proba: np.ndarray) -> tuple[int, int]:
        order = np.argsort(proba)[::-1]
        return int(order[0]), int(order[1])

    def update(
        self,
        right: np.ndarray | None,
        left: np.ndarray | None,
        now: float | None = None,
    ) -> PredictionState:
        now = time.monotonic() if now is None else float(now)
        valid = (right is not None and hand_is_valid(right)) or (
            left is not None and hand_is_valid(left)
        )
        if not valid:
            if now - self._last_seen > self.missing_reset_sec:
                self._ema = None
                self._candidate = None
            if now - self._last_seen > 0.30:
                self._armed = True
            self._state = PredictionState(
                hand_present=False,
                status="等待手部",
                proba=self._state.proba if self._ema is None else self._ema,
                keys=tuple(self.keys),
            )
            return self._state

        self._last_seen = now
        vec = feature_vector(right, left)
        proba = self.model.predict_proba(vec)[0].astype(np.float32)
        proba = np.clip(proba, 1e-6, 1.0)
        proba /= proba.sum()

        if self._ema is None:
            self._ema = proba
        else:
            a = self.ema_alpha
            self._ema = a * self._ema + (1.0 - a) * proba
            self._ema /= self._ema.sum()

        smoothed = self._ema
        i1, i2 = self._top(smoothed)
        top_key = self.keys[i1] if i1 < len(self.keys) else ""
        second_key = self.keys[i2] if i2 < len(self.keys) else ""
        top_prob = float(smoothed[i1])
        second_prob = float(smoothed[i2])
        word = WORD_BY_KEY.get(top_key)

        if top_key != self._candidate:
            self._candidate = top_key
            self._candidate_since = now

        stable_for = now - self._candidate_since
        confident = (
            word is not None
            and top_key != "no_gesture"
            and top_prob >= self.threshold
            and stable_for >= self.dwell_sec
        )

        # Re-arm only after the sign has visibly changed or been released.
        # Without this, holding one sign would repeat the word every cooldown.
        if not self._armed:
            changed = top_key != self._last_emitted_key and top_prob >= self.threshold
            released = top_prob < self.threshold * 0.65
            if changed:
                if self._different_since <= 0:
                    self._different_since = now
                if now - self._different_since >= 0.20:
                    self._armed = True
            else:
                self._different_since = 0.0
            if released:
                if self._low_since <= 0:
                    self._low_since = now
                if now - self._low_since >= 0.25:
                    self._armed = True
            else:
                self._low_since = 0.0

        triggered = None
        if self._armed and confident and (now - self._last_emit) >= self.cooldown:
            triggered = top_key
            self._last_emit = now
            self._last_emitted_key = top_key
            self._armed = False
            self._different_since = 0.0
            self._low_since = 0.0
            self._candidate_since = now  # require a fresh dwell for a repeat

        if word is not None:
            if triggered:
                status = "已识别"
            elif not self._armed and top_key == self._last_emitted_key:
                status = "已播报"
            elif top_prob >= self.threshold:
                status = "识别中"
            else:
                status = "请保持手势"
            top_zh = word.zh
        else:
            status = "未识别" if top_prob >= self.threshold else "请保持手势"
            top_zh = "静音"

        self._state = PredictionState(
            hand_present=True,
            proba=smoothed.copy(),
            top_key=top_key,
            top_zh=top_zh,
            top_prob=top_prob,
            second_key=second_key,
            second_prob=second_prob,
            stable=confident,
            dwell=stable_for,
            triggered_key=triggered,
            status=status,
            keys=tuple(self.keys),
            armed=self._armed,
        )
        return self._state

    def top_k(self, k: int = 3) -> list[tuple[str, str, float]]:
        proba = self._state.proba
        order = np.argsort(proba)[::-1][:k]
        out = []
        for i in order:
            key = self.keys[int(i)]
            word = WORD_BY_KEY.get(key)
            out.append((key, word.zh if word else "静音", float(proba[int(i)])))
        return out


class SentenceBuffer:
    """Accumulates recognized words and speaks them as a short sentence."""

    def __init__(self, max_chars: int = 60, gap_sec: float = 0.9):
        self.text = ""
        self.max_chars = max_chars
        self.gap_sec = gap_sec
        self.last_added = -1e9

    def add(self, word: str, now: float | None = None) -> bool:
        now = time.monotonic() if now is None else float(now)
        if not word:
            return False
        # Suppress an immediate duplicate caused by the dwell/cooldown gates.
        if self.text.endswith(word) and (now - self.last_added) < 2.0:
            return False
        self.text = (self.text + word)[-self.max_chars:]
        self.last_added = now
        return True

    def clear(self) -> None:
        self.text = ""
        self.last_added = -1e9

    def speakable(self) -> str:
        return self.text.strip()
