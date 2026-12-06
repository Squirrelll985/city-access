"""Project-wide configuration: paths, vocabulary and model defaults."""

from __future__ import annotations

from dataclasses import dataclass, asdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent

DATA_DIR = ROOT / "data"
RAW_DIR = DATA_DIR / "raw"
PROCESSED_DIR = DATA_DIR / "processed"
MODEL_DIR = ROOT / "models"
RUNS_DIR = ROOT / "runs"

HAGRID_CSV = RAW_DIR / "hagrid_gestures.csv"
PROCESSED_NPZ = PROCESSED_DIR / "hagrid_10words.npz"
CLASSIFIER_PATH = MODEL_DIR / "gesture_classifier.pt"
LABEL_MAP_PATH = MODEL_DIR / "label_map.json"
HAND_MODEL_PATH = MODEL_DIR / "hand_landmarker.task"


@dataclass(frozen=True)
class Word:
    """One recognizable sign and the Chinese phrase it speaks."""

    key: str          # HaGRID source category
    zh: str           # Chinese phrase that is spoken / displayed
    pinyin: str
    en: str
    hint: str         # short instruction shown in the UI
    color: str        # accent colour used by the UI


# 10 high-frequency, visually distinct daily-communication words.
# Order matters: it is the class order used by the trained classifier.
WORDS: tuple[Word, ...] = (
    Word("palm", "你好", "nǐ hǎo", "Hello", "五指张开，掌心朝向镜头", "#22D3EE"),
    Word("like", "好", "hǎo", "Good", "拇指向上，其余四指握拳", "#34D399"),
    Word("dislike", "不好", "bù hǎo", "Bad", "拇指向下", "#F87171"),
    Word("fist", "加油", "jiā yóu", "Cheer up", "五指握拳", "#FBBF24"),
    Word("stop", "停", "tíng", "Stop", "五指并拢，掌心向前", "#FB7185"),
    Word("ok", "好的", "hǎo de", "OK", "拇指与食指成圈", "#A78BFA"),
    Word("peace", "胜利", "shèng lì", "Victory", "食指、中指伸出呈 V 形", "#60A5FA"),
    Word("call", "打电话", "dǎ diàn huà", "Call me", "拇指、小指伸出", "#F472B6"),
    Word("point", "等一下", "děng yí xià", "Wait", "食指向上伸出", "#FCD34D"),
    Word("hand_heart", "爱", "ài", "Love", "拇指与食指交叉比心", "#F43F5E"),
)

WORD_BY_KEY = {w.key: w for w in WORDS}
CLASS_KEYS = tuple(w.key for w in WORDS)
CLASS_NAMES_ZH = tuple(w.zh for w in WORDS)

# An extra rejection class: a visible hand that is not one of the ten signs.
# It lets the model stay silent instead of forcing every hand pose into a word.
REJECT_KEY = "no_gesture"
REJECT_WORD = Word(
    "no_gesture", "静音", "—", "No sign", "未识别到有效手语", "#64748B"
)
ALL_KEYS = CLASS_KEYS + (REJECT_KEY,)
ALL_WORDS = WORDS + (REJECT_WORD,)

# Model / feature defaults. Feature vectors are two hands of 21 (x, y, z)
# landmarks plus two presence flags: 21*3*2 + 2 = 128.
INPUT_DIM = 128
USE_Z = True
DEFAULT_HIDDEN = 192
DEFAULT_DROPOUT = 0.25
DEFAULT_SEED = 42

# Runtime defaults.
DEFAULT_CAMERA = 0
DEFAULT_THRESHOLD = 0.70
DEFAULT_COOLDOWN = 1.6      # seconds before the same word may fire again
DEFAULT_DWELL = 0.45        # seconds a prediction must stay stable before firing
DISPLAY_WIDTH = 1280
DISPLAY_HEIGHT = 760
CAMERA_WIDTH = 960
CAMERA_HEIGHT = 720


def word_dict() -> list[dict]:
    """Serialisable vocabulary, written next to the exported model."""
    return [asdict(w) for w in WORDS]
