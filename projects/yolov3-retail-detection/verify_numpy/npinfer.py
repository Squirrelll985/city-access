# -*- coding: utf-8 -*-
"""YOLOv3-tiny forward pass in pure NumPy, reading the Keras .h5 weight file.

Reproduces exactly the graph defined in train/core/model/one_stage/yolov3/yolov3.py
(YOLOv3_Tiny + Header). Used only for verification / metric recomputation.
"""
import h5py
import numpy as np


def _pad_same(x, k, s):
    """TF 'SAME' padding for square kernel/stride."""
    h, w = x.shape[0:2]
    if k == 1:
        return x, 0, 0
    out_h = int(np.ceil(h / s))
    out_w = int(np.ceil(w / s))
    pad_h = max((out_h - 1) * s + k - h, 0)
    pad_w = max((out_w - 1) * s + k - w, 0)
    if pad_h or pad_w:
        x = np.pad(x, ((pad_h // 2, pad_h - pad_h // 2),
                       (pad_w // 2, pad_w - pad_w // 2), (0, 0)), mode="constant")
    return x, pad_h, pad_w


def conv2d(x, w, b=None, stride=1, padding="same"):
    k = w.shape[0]
    if padding == "same":
        x, _, _ = _pad_same(x, k, stride)
    hh = (x.shape[0] - k) // stride + 1
    ww = (x.shape[1] - k) // stride + 1
    c_in = x.shape[2]
    c_out = w.shape[3]
    # im2col via strided view
    s1, s2, s3 = x.strides
    patches = np.lib.stride_tricks.as_strided(
        x, shape=(hh, ww, k, k, c_in),
        strides=(s1 * stride, s2 * stride, s1, s2, s3), writeable=False)
    cols = patches.reshape(hh * ww, k * k * c_in)
    out = cols @ w.reshape(k * k * c_in, c_out)
    if b is not None:
        out = out + b
    return out.reshape(hh, ww, c_out)


def batch_norm(x, gamma, beta, mean, var, eps=1e-3):
    return (x - mean) / np.sqrt(var + eps) * gamma + beta


def leaky(x, alpha=0.1):
    return np.where(x > 0, x, x * alpha)


def maxpool(x, size=2, stride=2, padding="same"):
    if padding == "same":
        h, w = x.shape[0:2]
        out_h = int(np.ceil(h / stride))
        out_w = int(np.ceil(w / stride))
        ph = max((out_h - 1) * stride + size - h, 0)
        pw = max((out_w - 1) * stride + size - w, 0)
        if ph or pw:
            x = np.pad(x, ((0, ph), (0, pw), (0, 0)),
                       mode="constant", constant_values=-np.inf)
    hh = (x.shape[0] - size) // stride + 1
    ww = (x.shape[1] - size) // stride + 1
    s1, s2, s3 = x.strides
    patches = np.lib.stride_tricks.as_strided(
        x, shape=(hh, ww, size, size, x.shape[2]),
        strides=(s1 * stride, s2 * stride, s1, s2, s3), writeable=False)
    return patches.max(axis=(2, 3))


def upsample2(x):
    return np.repeat(np.repeat(x, 2, axis=0), 2, axis=1)


def sigmoid(x):
    return 1.0 / (1.0 + np.exp(-x))


class YOLOv3TinyNumpy(object):
    """Weights-only re-implementation of the project's eval_model."""

    LAYERS = [
        # (name, kind, conv_index, bn_index, stride)
        ("conv0", "cbl", 0, 0, 1),
        ("pool0", "pool", None, None, 2),
        ("conv1", "cbl", 1, 1, 1),
        ("pool1", "pool", None, None, 2),
        ("conv2", "cbl", 2, 2, 1),
        ("pool2", "pool", None, None, 2),
        ("conv3", "cbl", 3, 3, 1),
        ("pool3", "pool", None, None, 2),
        ("conv4", "cbl", 4, 4, 1),
        ("pool4", "pool", None, None, 2),
        ("conv5", "cbl", 5, 5, 1),
        ("pool5", "pool", None, None, 1),
        ("conv6", "cbl", 6, 6, 1),
        ("conv7", "cbl", 7, 7, 1),
        ("conv8", "cbl", 8, 8, 1),
        ("head0", "head", 9, None, 1),
        ("conv10", "cbl", 10, 9, 1),
        ("conv11", "cbl", 11, 10, 1),
        ("head1", "head", 12, None, 1),
    ]

    def __init__(self, weight_path, anchors, mask, strides,
                 num_classes=5, score_threshold=0.5, iou_threshold=0.5,
                 max_boxes=100):
        self.anchors = np.asarray(anchors, dtype=np.float32)
        self.mask = np.asarray(mask)
        self.strides = np.asarray(strides)
        self.num_classes = num_classes
        self.score_threshold = score_threshold
        self.iou_threshold = iou_threshold
        self.max_boxes = max_boxes

        self.w = {}
        with h5py.File(weight_path, "r") as f:
            for key in f.keys():
                names = [n.decode() if isinstance(n, bytes) else n
                         for n in f[key].attrs.get("weight_names", [])]
                if not names:
                    continue
                self.w[key] = [np.asarray(f[key][n], dtype=np.float32) for n in names]

    # ---------- graph ----------
    def _cbl(self, x, conv_i, bn_i, stride=1):
        cname = "conv2d" if conv_i == 0 else "conv2d_%d" % conv_i
        bname = "batch_normalization" if bn_i == 0 else "batch_normalization_%d" % bn_i
        k = self.w[cname][0]
        g, b, m, v = self.w[bname]
        x = conv2d(x, k, stride=stride)
        x = batch_norm(x, g, b, m, v)
        return leaky(x)

    def forward(self, image_u8, input_size=416):
        """image_u8: HxWx3 uint8, already letterboxed to input_size."""
        x = image_u8.astype(np.float32) / 255.0

        x = self._cbl(x, 0, 0)
        x = maxpool(x, 2, 2)
        x = self._cbl(x, 1, 1)
        x = maxpool(x, 2, 2)
        x = self._cbl(x, 2, 2)
        x = maxpool(x, 2, 2)
        x = self._cbl(x, 3, 3)
        x = maxpool(x, 2, 2)
        x = x_8 = self._cbl(x, 4, 4)
        x = maxpool(x, 2, 2)
        x = self._cbl(x, 5, 5)
        x = maxpool(x, 2, 1)
        x = self._cbl(x, 6, 6)
        x = x_13 = self._cbl(x, 7, 7)
        x = self._cbl(x, 8, 8)
        k, b = self.w["conv2d_9"]
        out0 = conv2d(x, k, b)

        x = self._cbl(x_13, 10, 9)
        x = upsample2(x)
        x = np.concatenate([x, x_8], axis=-1)
        x = self._cbl(x, 11, 10)
        k, b = self.w["conv2d_12"]
        out1 = conv2d(x, k, b)
        return [out0, out1]

    # ---------- header ----------
    def decode(self, feats):
        boxes, objs, clss = [], [], []
        for i, logits in enumerate(feats):
            anchors = self.anchors[self.mask[i]]
            stride = self.strides[i]
            gh, gw = logits.shape[0:2]
            lg = logits.reshape(gh, gw, len(anchors), self.num_classes + 5)
            xy = sigmoid(lg[..., 0:2])
            wh = np.exp(lg[..., 2:4])
            obj = sigmoid(lg[..., 4:5])
            cls = sigmoid(lg[..., 5:])

            gy, gx = np.meshgrid(np.arange(gh), np.arange(gw), indexing="ij")
            grid = np.stack([gx, gy], axis=-1).astype(np.float32)  # [gh,gw,2]
            xy = (xy + grid[:, :, None, :]) * stride
            wh = wh * anchors.reshape(1, 1, -1, 2)
            x1y1 = xy - wh / 2.0
            x2y2 = xy + wh / 2.0
            box = np.concatenate([x1y1, x2y2], axis=-1)

            boxes.append(box.reshape(-1, 4))
            objs.append(obj.reshape(-1, 1))
            clss.append(cls.reshape(-1, self.num_classes))
        boxes = np.concatenate(boxes, axis=0)
        scores = np.concatenate(objs, axis=0) * np.concatenate(clss, axis=0)
        return boxes, scores

    @staticmethod
    def _nms(boxes, scores, iou_thr, top_k):
        order = np.argsort(-scores)
        keep = []
        while order.size > 0 and len(keep) < top_k:
            i = order[0]
            keep.append(i)
            if order.size == 1:
                break
            rest = order[1:]
            xx1 = np.maximum(boxes[i, 0], boxes[rest, 0])
            yy1 = np.maximum(boxes[i, 1], boxes[rest, 1])
            xx2 = np.minimum(boxes[i, 2], boxes[rest, 2])
            yy2 = np.minimum(boxes[i, 3], boxes[rest, 3])
            iw = np.maximum(xx2 - xx1, 0.0)
            ih = np.maximum(yy2 - yy1, 0.0)
            inter = iw * ih
            area_i = (boxes[i, 2] - boxes[i, 0]) * (boxes[i, 3] - boxes[i, 1])
            area_r = (boxes[rest, 2] - boxes[rest, 0]) * (boxes[rest, 3] - boxes[rest, 1])
            iou = inter / np.maximum(area_i + area_r - inter, 1e-8)
            order = rest[iou <= iou_thr]
        return np.asarray(keep, dtype=np.int64)

    def postprocess(self, boxes, scores):
        """Equivalent to tf.image.combined_non_max_suppression(per class)."""
        det_boxes, det_scores, det_classes = [], [], []
        for c in range(self.num_classes):
            sc = scores[:, c]
            idx = np.where(sc > self.score_threshold)[0]
            if idx.size == 0:
                continue
            bb = boxes[idx]
            ss = sc[idx]
            keep = self._nms(bb, ss, self.iou_threshold, self.max_boxes)
            det_boxes.append(bb[keep])
            det_scores.append(ss[keep])
            det_classes.append(np.full(keep.size, c, dtype=np.int64))
        if not det_boxes:
            return (np.zeros((0, 4), np.float32), np.zeros((0,), np.float32),
                    np.zeros((0,), np.int64))
        b = np.concatenate(det_boxes, 0)
        s = np.concatenate(det_scores, 0)
        c = np.concatenate(det_classes, 0)
        order = np.argsort(-s)[: self.max_boxes]
        return b[order], s[order], c[order]

    def predict(self, image_u8, input_size=416):
        feats = self.forward(image_u8, input_size)
        boxes, scores = self.decode(feats)
        return self.postprocess(boxes, scores)
