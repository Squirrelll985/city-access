import tempfile
from pathlib import Path

import numpy as np
import torch

from sign_speech.config import ALL_KEYS
from sign_speech.model import GestureMLP, load_checkpoint, save_checkpoint


def test_forward_shape():
    model = GestureMLP(input_dim=128, n_classes=len(ALL_KEYS))
    logits = model(torch.zeros(4, 128))
    assert logits.shape == (4, len(ALL_KEYS))
    proba = model.predict_proba(np.zeros((3, 128), np.float32))
    assert proba.shape == (3, len(ALL_KEYS))
    np.testing.assert_allclose(proba.sum(axis=1), 1.0, atol=1e-5)


def test_checkpoint_roundtrip():
    model = GestureMLP(input_dim=128, n_classes=len(ALL_KEYS))
    x = np.random.default_rng(0).normal(size=(2, 128)).astype(np.float32)
    before = model.predict_proba(x)
    with tempfile.TemporaryDirectory() as d:
        path = Path(d) / "m.pt"
        save_checkpoint(path, model, keys=list(ALL_KEYS), meta={"test": True})
        loaded, payload = load_checkpoint(path)
        after = loaded.predict_proba(x)
    np.testing.assert_allclose(before, after, atol=1e-6)
    assert payload["keys"] == list(ALL_KEYS)
    assert payload["input_dim"] == 128
