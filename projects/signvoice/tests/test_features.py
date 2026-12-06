import numpy as np
import pytest

from sign_speech.dataset import load_dataset
from sign_speech.features import (
    augment_vector,
    feature_vector,
    hand_is_valid,
    mirror_vector,
)


@pytest.fixture(scope="module")
def sample():
    data = load_dataset()
    idx = int(np.where(data["y"] == data["keys"].index("palm"))[0][0])
    return data["right"][idx], data["left"][idx]


def test_feature_shape_and_presence(sample):
    r, l = sample
    vec = feature_vector(r, l)
    assert vec.shape == (128,)
    assert vec[126] == 1.0  # right present
    assert np.isfinite(vec).all()
    assert np.abs(vec[:84]).max() <= 6.0


def test_no_hand_is_zero():
    vec = feature_vector(None, None)
    assert vec.shape == (128,)
    assert not vec.any()


def test_normalisation_is_translation_and_scale_invariant(sample):
    r, l = sample
    a = feature_vector(r, l)
    b = feature_vector(r * 2.3 + np.array([120.0, -40.0, 8.0], np.float32),
                       l * 2.3 + np.array([120.0, -40.0, 8.0], np.float32))
    np.testing.assert_allclose(a[:126], b[:126], atol=2e-4)


def test_mirror_twice_is_identity(sample):
    r, l = sample
    vec = feature_vector(r, l)
    np.testing.assert_allclose(mirror_vector(mirror_vector(vec)), vec, atol=1e-6)


def test_mirror_swaps_hands_when_both_present():
    r = np.zeros((21, 3), np.float32)
    l = np.zeros((21, 3), np.float32)
    r[:, 0], r[:, 1] = np.linspace(0, 1, 21), np.linspace(0, 1, 21)
    l[:, 0], l[:, 1] = np.linspace(2, 3, 21), np.linspace(0, -1, 21)
    vec = feature_vector(r, l)
    m = mirror_vector(vec)
    expected = vec[42:84].reshape(21, 2) * np.array([-1.0, 1.0], np.float32)
    np.testing.assert_allclose(m[0:42].reshape(21, 2), expected, atol=1e-6)
    assert m[126] == vec[127] and m[127] == vec[126]


def test_augment_keeps_presence_and_size(sample):
    r, l = sample
    vec = feature_vector(r, l)
    rng = np.random.default_rng(0)
    for _ in range(20):
        out = augment_vector(vec, rng)
        assert out.shape == (128,)
        assert out[126] in (0.0, 1.0)
        assert out[127] in (0.0, 1.0)
        assert np.isfinite(out).all()


def test_invalid_hand():
    assert not hand_is_valid(None)
    assert not hand_is_valid(np.zeros((21, 3), np.float32))
    p = np.zeros((21, 3), np.float32)
    p[:, 0] = np.arange(21)
    p[:, 1] = np.arange(21) * 0.5
    assert hand_is_valid(p)
