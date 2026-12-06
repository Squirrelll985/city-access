import numpy as np

from sign_speech.config import ALL_KEYS
from sign_speech.dataset import load_dataset
from sign_speech.inference import SentenceBuffer, SignRecognizer


def _best_sample(data, key):
    keys = data["keys"]
    cls = keys.index(key)
    idx = np.where(data["y"] == cls)[0]
    rec = SignRecognizer()
    best = max(idx, key=lambda i: float(rec.model.predict_proba(data["X"][i])[0][cls]))
    return int(best), data["right"][best], data["left"][best]


def test_live_pipeline_triggers_word():
    data = load_dataset()
    rec = SignRecognizer()
    idx, right, left = _best_sample(data, "palm")
    triggered = []
    for t in range(45):
        state = rec.update(right, left, t / 30.0)
        if state.triggered_key:
            triggered.append(state.triggered_key)
    assert state.top_key == "palm"
    assert triggered == ["palm"]


def test_holding_sign_does_not_repeat():
    data = load_dataset()
    rec = SignRecognizer()
    idx, right, left = _best_sample(data, "like")
    triggers = []
    for t in range(150):
        state = rec.update(right, left, t / 30.0)
        if state.triggered_key:
            triggers.append(state.triggered_key)
    assert triggers == ["like"]


def test_reset_rearms():
    data = load_dataset()
    rec = SignRecognizer()
    idx, right, left = _best_sample(data, "ok")
    for t in range(30):
        rec.update(right, left, t / 30.0)
    rec.reset()
    assert rec.state.top_key == ""
    trig = []
    for t in range(120, 150):
        state = rec.update(right, left, t / 30.0)
        if state.triggered_key:
            trig.append(state.triggered_key)
    assert trig == ["ok"]


def test_no_gesture_is_silent():
    data = load_dataset()
    rec = SignRecognizer()
    idx, right, left = _best_sample(data, "no_gesture")
    for t in range(60):
        state = rec.update(right, left, t / 30.0)
        assert state.triggered_key is None
    assert state.top_key == "no_gesture"


def test_sentence_buffer_dedupes():
    buf = SentenceBuffer()
    assert buf.add("好", 10.0)
    assert not buf.add("好", 10.5)
    assert buf.add("爱", 12.0)
    assert buf.text == "好爱"
    buf.clear()
    assert buf.text == ""
