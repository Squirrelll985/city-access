"""Local upload and preview for the teaching edition."""
from pathlib import Path
from threading import Lock
from uuid import uuid4

import cv2
from flask import Flask, jsonify, render_template, request, send_from_directory, url_for
import numpy as np

ROOT = Path(__file__).resolve().parent
RESULTS = ROOT / "tmp"
WEIGHTS = ROOT / "yolov3_tiny_mAP-0.7465.h5"
app = Flask(__name__)
app.config["MAX_CONTENT_LENGTH"] = 12 * 1024 * 1024
_model = None
_model_lock = Lock()


@app.get("/")
def index():
    return render_template("index.html", ready=WEIGHTS.is_file())


@app.post("/upload")
def upload():
    image = request.files.get("file")
    if image is None:
        return jsonify(status=0, message="请选择一张图片"), 400
    raw = np.frombuffer(image.read(), dtype=np.uint8)
    data = cv2.imdecode(raw, cv2.IMREAD_COLOR) if raw.size else None
    if data is None:
        return jsonify(status=0, message="图片无法解码"), 400
    if not WEIGHTS.is_file():
        return jsonify(status=0, message="请先放入兼容的 YOLOv3-tiny 权重"), 503
    global _model
    name = uuid4().hex + ".jpg"
    for folder in ("ct", "draw"):
        (RESULTS / folder).mkdir(parents=True, exist_ok=True)
    source = RESULTS / "ct" / name
    if not cv2.imwrite(str(source), data):
        return jsonify(status=0, message="暂时无法保存图片"), 500
    try:
        with _model_lock:
            if _model is None:
                from processor.detector import Detector
                _model = Detector()
            summary = _model.detect(source.as_posix())
    except Exception:
        app.logger.exception("Teaching inference failed")
        source.unlink(missing_ok=True)
        (RESULTS / "draw" / name).unlink(missing_ok=True)
        return jsonify(status=0, message="推理失败，请检查权重与依赖版本"), 500
    return jsonify(status=1, image_url=url_for("output", folder="ct", name=name),
                   draw_url=url_for("output", folder="draw", name=name), image_info=summary)


@app.get("/tmp/<folder>/<name>")
def output(folder, name):
    if folder not in {"ct", "draw"} or len(name) != 36 or not name.endswith(".jpg"):
        return "", 404
    return send_from_directory(RESULTS / folder, name)


if __name__ == "__main__":
    app.run(host="127.0.0.1", port=5003, debug=False)
