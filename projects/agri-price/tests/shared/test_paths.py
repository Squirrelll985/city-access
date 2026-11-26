import pytest

from shared.paths import LAYERS, ensure_dirs, layer_dir, logs_dir


def test_layers_are_five_plus_raw():
    assert LAYERS == ("raw", "ods", "dwd", "dim", "dws", "ads")


def test_layer_dir_returns_absolute_path():
    path = layer_dir("dwd")
    assert path.name == "dwd"
    assert path.is_absolute()


def test_layer_dir_rejects_unknown_layer():
    with pytest.raises(ValueError):
        layer_dir("unknown")


def test_ensure_dirs_creates_all():
    created = ensure_dirs()
    assert set(created) == set(LAYERS) | {"logs"}
    for path in created.values():
        assert path.exists()
    assert logs_dir().name == "logs"
