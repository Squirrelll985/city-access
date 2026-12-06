import numpy as np

from sign_speech.inference import PredictionState
from sign_speech.ui import Renderer


def test_render_empty_state():
    renderer = Renderer(1280, 760)
    frame = np.zeros((480, 640, 3), np.uint8)
    canvas = renderer.render(frame, [], PredictionState(), "", fps=30, tts_on=True)
    assert canvas.shape == (760, 1280, 3)
    assert canvas.dtype == np.uint8
    assert int(canvas.sum()) > 0


def test_wrap_does_not_raise():
    renderer = Renderer(1280, 760)
    from PIL import Image, ImageDraw

    img = Image.new("RGB", (200, 100))
    draw = ImageDraw.Draw(img)
    lines = renderer.wrap(draw, "你好，这是一段比较长的识别结果文本", 18, 180, max_lines=3)
    assert 1 <= len(lines) <= 3
