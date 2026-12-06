"""Landmark normalisation, feature vectors and augmentation.

The public HaGRID landmark export and MediaPipe's live HandLandmarker both use
21 landmarks in the same topology (0 = wrist, 9 = middle-finger MCP).  We use
that shared topology to make training and inference interchangeable.

Feature layout (128 values, ``use_z=True``):
    right hand 21 * (x, y)   -> 42
    left  hand 21 * (x, y)   -> 42
    right hand 21 * z        -> 21
    left  hand 21 * z        -> 21
    presence (right, left)   -> 2

With ``use_z=False`` the two z blocks are omitted (86 values).

Both hands share one origin/scale (the primary wrist and palm length) so the
relative placement of the two hands is preserved.  This matters for signs such
as the two-handed heart.
"""

from __future__ import annotations

import numpy as np

NUM_LANDMARKS = 21
EPS = 1e-6
CLIP = 6.0
CLIP_Z = 3.0


def _as_points(points) -> np.ndarray | None:
    if points is None:
        return None
    arr = np.asarray(points, dtype=np.float32)
    if arr.ndim != 2 or arr.shape[0] != NUM_LANDMARKS or arr.shape[1] < 2:
        return None
    if not np.isfinite(arr[:, :2]).all():
        return None
    return arr


def hand_is_valid(points, min_palm: float = 1e-4) -> bool:
    p = _as_points(points)
    if p is None:
        return False
    if float(np.abs(p[:, :2]).sum()) < 1e-8:
        return False
    return float(np.linalg.norm(p[9, :2] - p[0, :2])) > min_palm


def feature_vector(
    right: np.ndarray | None,
    left: np.ndarray | None,
    *,
    use_z: bool = True,
    clip: float = CLIP,
) -> np.ndarray:
    """Build the model input from two optional (21, 2 or 3) landmark arrays.

    Coordinates may be pixels or normalised image coordinates; the result is
    scale/translation invariant because everything is expressed relative to the
    primary wrist and palm length.
    """
    r = _as_points(right)
    l = _as_points(left)
    valid_r = r is not None and hand_is_valid(r)
    valid_l = l is not None and hand_is_valid(l)
    dim = 128 if use_z else 86

    primary = r if valid_r else (l if valid_l else None)
    if primary is None:
        return np.zeros(dim, dtype=np.float32)

    origin = primary[0, :2].astype(np.float32)
    scale = float(np.linalg.norm(primary[9, :2] - primary[0, :2]))
    if scale < EPS:
        scale = 1.0
    z0 = float(primary[0, 2]) if primary.shape[1] > 2 else 0.0

    def xy(p):
        q = (p[:, :2].astype(np.float32) - origin) / scale
        return np.clip(q, -clip, clip).reshape(-1)

    def z(p):
        if p.shape[1] < 3:
            return np.zeros(21, dtype=np.float32)
        q = (p[:, 2].astype(np.float32) - z0) / scale
        return np.clip(q, -CLIP_Z, CLIP_Z)

    vec = np.zeros(dim, dtype=np.float32)
    if valid_r:
        vec[0:42] = xy(r)
    if valid_l:
        vec[42:84] = xy(l)
    if use_z:
        if valid_r:
            vec[84:105] = z(r)
        if valid_l:
            vec[105:126] = z(l)
        p_off = 126
    else:
        p_off = 84
    vec[p_off] = 1.0 if valid_r else 0.0
    vec[p_off + 1] = 1.0 if valid_l else 0.0
    return vec


def mirror_vector(vec: np.ndarray) -> np.ndarray:
    """Mirror a feature vector: swap hands and negate every x coordinate."""
    v = np.asarray(vec, dtype=np.float32).copy()
    use_z = v.size == 128
    right = v[0:42].reshape(21, 2).copy()
    left = v[42:84].reshape(21, 2).copy()
    right[:, 0] *= -1.0
    left[:, 0] *= -1.0
    v[0:42] = left.reshape(-1)
    v[42:84] = right.reshape(-1)
    if use_z:
        zr = v[84:105].copy()
        zl = v[105:126].copy()
        v[84:105] = zl
        v[105:126] = zr
        v[126], v[127] = v[127], v[126]
    else:
        v[84], v[85] = v[85], v[84]
    return v


def augment_vector(
    vec: np.ndarray,
    rng: np.random.Generator,
    *,
    p_mirror: float = 0.5,
    p_drop_second: float = 0.03,
    p_drop_z: float = 0.12,
    max_rotation_deg: float = 12.0,
    scale_jitter: float = 0.06,
    translation: float = 0.04,
    noise: float = 0.008,
) -> np.ndarray:
    """Random but label-preserving augmentation for static hand shapes."""
    v = np.asarray(vec, dtype=np.float32).copy()
    use_z = v.size == 128
    p_off = 126 if use_z else 84

    if rng.random() < p_mirror:
        v = mirror_vector(v)
    if p_drop_second > 0 and rng.random() < p_drop_second:
        if v[p_off + 1] > 0.5:
            v[42:84] = 0.0
            if use_z:
                v[105:126] = 0.0
            v[p_off + 1] = 0.0
        elif v[p_off] > 0.5:
            v[0:42] = 0.0
            if use_z:
                v[84:105] = 0.0
            v[p_off] = 0.0

    theta = np.deg2rad(rng.uniform(-max_rotation_deg, max_rotation_deg))
    c, s = float(np.cos(theta)), float(np.sin(theta))
    rot = np.array([[c, -s], [s, c]], dtype=np.float32)
    for off in (0, 42):
        if v[p_off + off // 42] < 0.5:
            continue
        pts = v[off:off + 42].reshape(21, 2) @ rot.T
        v[off:off + 42] = pts.reshape(-1)

    v[:84] *= float(rng.uniform(1.0 - scale_jitter, 1.0 + scale_jitter))
    v[:84] += rng.normal(0.0, translation, 84).astype(np.float32)
    v[:84] += rng.normal(0.0, noise, 84).astype(np.float32)

    if use_z:
        # z is noisier in live MediaPipe output; regularise the model to cope.
        if rng.random() < p_drop_z:
            if v[p_off] > 0.5:
                v[84:105] = 0.0
            if v[p_off + 1] > 0.5:
                v[105:126] = 0.0
        v[84:126] *= float(rng.uniform(0.92, 1.08))
        v[84:126] += rng.normal(0.0, 0.02, 42).astype(np.float32)
        v[84:126] = np.clip(v[84:126], -CLIP_Z, CLIP_Z)

    v[p_off] = 1.0 if v[p_off] > 0.5 else 0.0
    v[p_off + 1] = 1.0 if v[p_off + 1] > 0.5 else 0.0
    return np.clip(v, -CLIP, CLIP).astype(np.float32)


def rotate_landmarks(points: np.ndarray, degrees: float) -> np.ndarray:
    """Small helper used by tests / visualisation."""
    p = _as_points(points)
    if p is None:
        return np.zeros((NUM_LANDMARKS, 2), np.float32)
    t = np.deg2rad(degrees)
    c, s = np.cos(t), np.sin(t)
    return (p[:, :2] @ np.array([[c, -s], [s, c]], dtype=np.float32).T).astype(np.float32)
