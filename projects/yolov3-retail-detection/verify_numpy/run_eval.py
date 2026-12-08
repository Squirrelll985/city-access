# -*- coding: utf-8 -*-
"""独立复核脚本：用 NumPy 重新实现 YOLOv3-tiny 前向，在测试清单上评估精度。

与训练环境解耦，只依赖 numpy / opencv-python / h5py / pyyaml。

用法（在本目录下执行）：
    python run_eval.py            # 默认 416 输入
    python run_eval.py 352        # 指定网络输入尺寸
"""
import json
import os
import sys
import time

import cv2
import numpy as np
import yaml

HERE = os.path.dirname(os.path.abspath(__file__))
SRC = os.path.abspath(os.path.join(HERE, "..", "train"))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "evalkit"))

from npinfer import YOLOv3TinyNumpy  # noqa: E402


def imread_unicode(path):
    buf = np.fromfile(path, dtype=np.uint8)
    return cv2.imdecode(buf, cv2.IMREAD_COLOR)


def letterbox(image, size):
    """与 core/image/common.py 中的 preprocess_image 完全一致（填充值 127，等比缩放，居中）。"""
    h, w = image.shape[:2]
    scale = min(size / w, size / h)
    nw, nh = int(scale * w), int(scale * h)
    resized = cv2.resize(image, (nw, nh), interpolation=cv2.INTER_LINEAR)
    padded = np.full((size, size, 3), 127, dtype=np.uint8)
    dw, dh = (size - nw) // 2, (size - nh) // 2
    padded[dh:nh + dh, dw:nw + dw, :] = resized
    return padded, scale, dw, dh


def boxes_to_original(boxes, scale, dw, dh, w, h):
    b = boxes.astype(np.float32).copy()
    b[:, [0, 2]] = np.clip((b[:, [0, 2]] - dw) / scale, 0., w)
    b[:, [1, 3]] = np.clip((b[:, [1, 3]] - dh) / scale, 0., h)
    return b


def load_cfg():
    with open(os.path.join(SRC, "cfgs", "yolov3_tiny.yaml"), encoding="utf-8") as f:
        yolo = yaml.safe_load(f)["yolo"]
    with open(os.path.join(SRC, "data", "supermarket.name"), encoding="utf-8") as f:
        names = [ln.strip() for ln in f if ln.strip()]
    yolo["anchors"] = np.array([[int(v) for v in p.split(",")] for p in yolo["anchors"].split()])
    yolo["mask"] = np.array([[int(v) for v in p.split(",")] for p in yolo["mask"].split()])
    yolo["strides"] = [int(v) for v in yolo["strides"].split(",")]
    yolo["names"] = names
    yolo["num_classes"] = len(names)
    return yolo


def main():
    size = int(sys.argv[1]) if len(sys.argv) > 1 else 416
    yolo = load_cfg()
    model = YOLOv3TinyNumpy(
        os.path.join(SRC, "yolov3_tiny_mAP-0.7465.h5"),
        anchors=yolo["anchors"], mask=yolo["mask"], strides=yolo["strides"],
        num_classes=yolo["num_classes"],
        score_threshold=float(yolo["score_threshold"]),
        iou_threshold=float(yolo["iou_threshold"]),
        max_boxes=int(yolo["max_boxes"]),
    )

    test_txt = os.path.join(SRC, "data", "test.txt")
    img_dir = os.path.join(SRC, "data", "supermarket", "img")
    with open(test_txt, encoding="utf-8") as f:
        paths = [os.path.join(img_dir, ln.split()[0].replace("\\", "/").split("/")[-1])
                 for ln in f if ln.strip()]

    outdir = os.path.join(HERE, "out")
    os.makedirs(outdir, exist_ok=True)
    pred_txt = os.path.join(outdir, "pred_%d.txt" % size)
    visdir = os.path.join(outdir, "vis_%d" % size)
    os.makedirs(visdir, exist_ok=True)

    names = yolo["names"]
    colors = [(160, 90, 70), (70, 120, 60), (60, 100, 150), (120, 70, 120), (60, 150, 170)]
    times = []
    with open(pred_txt, "w", encoding="utf-8") as fo:
        for i, path in enumerate(paths, 1):
            img = cv2.cvtColor(imread_unicode(path), cv2.COLOR_BGR2RGB)
            h, w = img.shape[:2]
            lb, scale, dw, dh = letterbox(img, size)
            t0 = time.time()
            boxes, scores, classes = model.predict(lb, size)
            times.append((time.time() - t0) * 1000.0)
            boxes = boxes_to_original(boxes, scale, dw, dh, w, h)

            line = "data/supermarket/img/" + os.path.basename(path)
            for b, s, c in zip(boxes, scores, classes):
                line += " {:.2f},{:.2f},{:.2f},{:.2f},{},{:.4f}".format(
                    b[0], b[1], b[2], b[3], int(c), float(s))
            fo.write(line + "\n")

            canvas = cv2.cvtColor(img, cv2.COLOR_RGB2BGR).copy()
            for b, s, c in zip(boxes, scores, classes):
                x1, y1, x2, y2 = [int(v) for v in b]
                col = colors[int(c) % len(colors)]
                cv2.rectangle(canvas, (x1, y1), (x2, y2), col, 2)
                cv2.putText(canvas, "%s %.2f" % (names[int(c)], s), (x1 + 2, max(y1 - 5, 12)),
                            cv2.FONT_HERSHEY_SIMPLEX, 0.6, col, 2, cv2.LINE_AA)
            ok, buf = cv2.imencode(".png", canvas)
            buf.tofile(os.path.join(visdir, os.path.basename(path)))
            if i % 10 == 0:
                print("  %d/%d" % (i, len(paths)), flush=True)

    print("mean latency %.1f ms (n=%d)" % (np.mean(times), len(times)))

    from coco_map import _COCOEval

    name_path = os.path.join(SRC, "data", "supermarket.name")
    E = _COCOEval(test_txt, pred_txt, name_path)
    E.evaluate()
    E.accumulate()
    E.summarize()

    prec = E.eval["precision"]
    per_class = {}
    for k, n in enumerate(names):
        pk = prec[:, :, k, 0, 2]
        vals = pk[pk > -1]
        per_class[n] = float(np.mean(vals)) if vals.size else 0.0

    res = {
        "input_size": size,
        "n_images": len(paths),
        "mAP@[0.5:0.95]": float(E.stats[0]),
        "mAP@0.5": float(E.stats[1]),
        "mAP@0.75": float(E.stats[2]),
        "per_class_AP": per_class,
        "mean_latency_ms": float(np.mean(times)),
    }
    with open(os.path.join(outdir, "metrics_%d.json" % size), "w", encoding="utf-8") as f:
        json.dump(res, f, ensure_ascii=False, indent=1)
    print(json.dumps(res, ensure_ascii=False, indent=1))


if __name__ == "__main__":
    main()
