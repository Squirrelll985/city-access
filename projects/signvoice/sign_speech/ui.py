"""OpenCV + PIL dashboard for the live sign-to-speech demo."""

from __future__ import annotations

import time
from pathlib import Path

import cv2
import numpy as np
from PIL import Image, ImageDraw, ImageFont

from .config import (
    CAMERA_HEIGHT,
    CAMERA_WIDTH,
    DISPLAY_HEIGHT,
    DISPLAY_WIDTH,
    WORDS,
    WORD_BY_KEY,
)

# BGR colours used on the OpenCV camera layer.
RIGHT_COLOR = (238, 211, 34)   # cyan-ish
LEFT_COLOR = (182, 114, 244)   # pink-ish

HAND_EDGES = [
    (0, 1), (1, 2), (2, 3), (3, 4),
    (0, 5), (5, 6), (6, 7), (7, 8),
    (5, 9), (9, 10), (10, 11), (11, 12),
    (9, 13), (13, 14), (14, 15), (15, 16),
    (13, 17), (17, 18), (18, 19), (19, 20), (0, 17),
]

# Layout
CAM_X, CAM_Y = 24, 24
CAM_W, CAM_H = 936, 702
PANEL_X, PANEL_Y = 984, 24
PANEL_W, PANEL_H = 272, 712

BG = (7, 11, 20)
PANEL = (15, 23, 42)
PANEL_2 = (11, 18, 32)
BORDER = (30, 41, 59)
TEXT = (226, 232, 240)
MUTED = (148, 163, 184)
DIM = (100, 116, 139)
CYAN = (34, 211, 238)
GREEN = (52, 211, 153)
AMBER = (251, 191, 36)
RED = (248, 113, 113)
PINK = (244, 114, 182)


def _rgb(hex_color: str) -> tuple[int, int, int]:
    h = hex_color.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


def _font_path(bold: bool) -> str:
    candidates = [
        r"C:\Windows\Fonts\msyhbd.ttc" if bold else r"C:\Windows\Fonts\msyh.ttc",
        r"C:\Windows\Fonts\simhei.ttf",
        "/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc",
        "/System/Library/Fonts/PingFang.ttc",
    ]
    for c in candidates:
        if Path(c).exists():
            return c
    return ""


class Renderer:
    def __init__(self, width: int = DISPLAY_WIDTH, height: int = DISPLAY_HEIGHT):
        self.width = int(width)
        self.height = int(height)
        self._fonts: dict[tuple[int, bool], ImageFont.FreeTypeFont] = {}
        self._regular_path = _font_path(False)
        self._bold_path = _font_path(True) or self._regular_path

    # ------------------------------------------------------------------
    def font(self, size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
        key = (int(size), bool(bold))
        if key not in self._fonts:
            path = self._bold_path if bold else self._regular_path
            try:
                self._fonts[key] = ImageFont.truetype(path, int(size))
            except Exception:
                self._fonts[key] = ImageFont.load_default()
        return self._fonts[key]

    def text(self, draw: ImageDraw.ImageDraw, xy, s: str, size: int = 14,
             fill=TEXT, bold: bool = False, anchor: str | None = None) -> None:
        if not s:
            return
        draw.text(xy, s, font=self.font(size, bold), fill=fill, anchor=anchor)

    def text_width(self, s: str, size: int, bold: bool = False) -> float:
        return self.font(size, bold).getlength(s)

    def wrap(self, draw, s: str, size: int, max_width: float, max_lines: int = 3) -> list[str]:
        font = self.font(size)
        lines: list[str] = []
        cur = ""
        for ch in s:
            trial = cur + ch
            if font.getlength(trial) <= max_width or not cur:
                cur = trial
            else:
                lines.append(cur)
                cur = ch
                if len(lines) >= max_lines:
                    break
        if cur and len(lines) < max_lines:
            lines.append(cur)
        if len(lines) == max_lines:
            # Mark truncation only if there is remaining text.
            consumed = sum(len(x) for x in lines)
            if consumed < len(s):
                last = lines[-1]
                while last and font.getlength(last + "…") > max_width:
                    last = last[:-1]
                lines[-1] = last + "…"
        return lines

    # ------------------------------------------------------------------
    def _rounded(self, overlay: ImageDraw.ImageDraw, box, radius: int,
                 fill=None, outline=None, width: int = 1) -> None:
        overlay.rounded_rectangle(box, radius=radius, fill=fill, outline=outline, width=width)

    def _skeleton(self, frame: np.ndarray, hands) -> None:
        h, w = frame.shape[:2]
        for hand in hands or []:
            pts = np.asarray(hand.points, dtype=np.float32)
            if pts.shape[0] != 21:
                continue
            xy = np.stack([pts[:, 0] * w, pts[:, 1] * h], axis=1)
            xy[:, 0] = np.clip(xy[:, 0], 0, w - 1)
            xy[:, 1] = np.clip(xy[:, 1], 0, h - 1)
            color = RIGHT_COLOR if str(hand.label).lower() == "right" else LEFT_COLOR
            for a, b in HAND_EDGES:
                p1 = tuple(np.round(xy[a]).astype(int))
                p2 = tuple(np.round(xy[b]).astype(int))
                cv2.line(frame, p1, p2, (8, 12, 20), 8, cv2.LINE_AA)
                cv2.line(frame, p1, p2, color, 3, cv2.LINE_AA)
            for p in xy:
                c = tuple(np.round(p).astype(int))
                cv2.circle(frame, c, 5, (8, 12, 20), -1, cv2.LINE_AA)
                cv2.circle(frame, c, 3, color, -1, cv2.LINE_AA)

    # ------------------------------------------------------------------
    def render(
        self,
        frame_bgr: np.ndarray | None,
        hands,
        state,
        sentence: str,
        *,
        fps: float = 0.0,
        paused: bool = False,
        tts_on: bool = True,
        toast: str = "",
    ) -> np.ndarray:
        canvas = Image.new("RGB", (self.width, self.height), BG)

        # Camera image with rounded corners.
        if frame_bgr is not None:
            frame = cv2.resize(frame_bgr, (CAM_W, CAM_H), interpolation=cv2.INTER_LINEAR)
            self._skeleton(frame, hands)
        else:
            frame = np.zeros((CAM_H, CAM_W, 3), np.uint8)
            cv2.putText(frame, "NO CAMERA", (CAM_W // 2 - 80, CAM_H // 2),
                        cv2.FONT_HERSHEY_SIMPLEX, 1.0, (80, 90, 110), 2, cv2.LINE_AA)

        cam_rgb = cv2.cvtColor(frame, cv2.COLOR_BGR2RGB)
        cam_img = Image.fromarray(cam_rgb)
        mask = Image.new("L", (CAM_W, CAM_H), 0)
        ImageDraw.Draw(mask).rounded_rectangle([0, 0, CAM_W - 1, CAM_H - 1], radius=18, fill=255)
        canvas.paste(cam_img, (CAM_X, CAM_Y), mask)

        overlay = Image.new("RGBA", (self.width, self.height), (0, 0, 0, 0))
        od = ImageDraw.Draw(overlay)

        # Camera border and bottom information scrim.
        self._rounded(od, [CAM_X, CAM_Y, CAM_X + CAM_W, CAM_Y + CAM_H],
                      18, outline=(56, 189, 248, 90), width=2)
        self._rounded(od, [CAM_X + 1, CAM_Y + CAM_H - 150, CAM_X + CAM_W - 1, CAM_Y + CAM_H - 1],
                      18, fill=(3, 8, 18, 195))
        if paused:
            self._rounded(od, [CAM_X, CAM_Y, CAM_X + CAM_W, CAM_Y + CAM_H], 18,
                          fill=(3, 8, 18, 178))

        # Right panel.
        self._rounded(od, [PANEL_X, PANEL_Y, PANEL_X + PANEL_W, PANEL_Y + PANEL_H],
                      18, fill=(*PANEL, 248), outline=(*BORDER, 255), width=1)
        self._rounded(od, [PANEL_X + 18, 104, PANEL_X + 54, 107], 2, fill=(*CYAN, 210))

        # Status pill on the camera.
        status = getattr(state, "status", "等待手部")
        status_color = {
            "已识别": GREEN,
            "已播报": GREEN,
            "识别中": CYAN,
            "请保持手势": AMBER,
            "未识别": RED,
            "等待手部": DIM,
            "已暂停": (96, 165, 250),
        }.get(status, MUTED)
        self._rounded(od, [CAM_X + 18, CAM_Y + 18, CAM_X + 154, CAM_Y + 50],
                      16, fill=(3, 8, 18, 200), outline=(*status_color, 140), width=1)
        od.ellipse([CAM_X + 30, CAM_Y + 30, CAM_X + 40, CAM_Y + 40], fill=(*status_color, 255))

        canvas = Image.alpha_composite(canvas.convert("RGBA"), overlay).convert("RGB")
        draw = ImageDraw.Draw(canvas)

        # ----------------------------------------------------------------
        # Camera overlays (text).
        draw.ellipse([CAM_X + 30, CAM_Y + 30, CAM_X + 40, CAM_Y + 40], fill=status_color)
        self.text(draw, (CAM_X + 51, CAM_Y + 34), "已暂停" if paused else status,
                  14, TEXT if not paused else (147, 197, 253), bold=False, anchor="lm")
        self.text(draw, (CAM_X + CAM_W - 20, CAM_Y + 34), f"{fps:4.1f} FPS",
                  12, MUTED, anchor="rm")

        current = getattr(state, "top_zh", "—")
        pinyin = "—"
        hint = "把手放进画面，掌心朝向镜头"
        color = CYAN
        if not getattr(state, "hand_present", False):
            current = "待识别"
            pinyin = "举起手，稍作停留"
            color = DIM
        else:
            word = WORD_BY_KEY.get(getattr(state, "top_key", ""))
            if word is not None:
                pinyin = word.pinyin
                hint = word.hint
                color = _rgb(word.color)
            else:
                current = "静音"
                pinyin = "没有匹配到词表中的手势"
                hint = "抬起手，五指自然张开，稍作停留"
                color = DIM
        self.text(draw, (CAM_X + 42, CAM_Y + CAM_H - 132), current, 54, TEXT, bold=True)
        self.text(draw, (CAM_X + 44, CAM_Y + CAM_H - 58), pinyin, 16, color, bold=False)
        self.text(draw, (CAM_X + 44, CAM_Y + CAM_H - 30), hint, 13, MUTED)

        # Confidence bar on the camera.
        conf = float(getattr(state, "top_prob", 0.0))
        bar_x = CAM_X + CAM_W - 206
        bar_y = CAM_Y + CAM_H - 30
        draw.rounded_rectangle([bar_x, bar_y, bar_x + 160, bar_y + 7], radius=3,
                               fill=(30, 41, 59))
        if conf > 0:
            draw.rounded_rectangle(
                [bar_x, bar_y, bar_x + max(4, int(160 * conf)), bar_y + 7],
                radius=3, fill=color)
        self.text(draw, (CAM_X + CAM_W - 42, bar_y - 18), f"{conf * 100:4.0f}%",
                  12, color, bold=True, anchor="ra")

        if paused:
            self.text(draw, (CAM_X + CAM_W // 2, CAM_Y + CAM_H // 2 - 10), "已暂停",
                      42, TEXT, bold=True, anchor="mm")
            self.text(draw, (CAM_X + CAM_W // 2, CAM_Y + CAM_H // 2 + 38),
                      "按 SPACE 继续", 14, MUTED, anchor="mm")

        # ----------------------------------------------------------------
        # Right panel text.
        self.text(draw, (PANEL_X + 20, 40), "SignVoice", 31, TEXT, bold=True)
        self.text(draw, (PANEL_X + 20, 78), "手语 · 语音", 13, CYAN)
        self.text(draw, (PANEL_X + PANEL_W - 20, 44), "TTS ON" if tts_on else "TTS OFF",
                  10, GREEN if tts_on else DIM, bold=True, anchor="ra")

        # Current word card.
        self.text(draw, (PANEL_X + 20, 120), "当前识别", 11, MUTED)
        self.text(draw, (PANEL_X + 20, 140), current, 46, TEXT, bold=True)
        self.text(draw, (PANEL_X + 20, 198), pinyin, 13, color)
        self.text(draw, (PANEL_X + PANEL_W - 20, 146), f"{conf * 100:.0f}%",
                  22, color, bold=True, anchor="ra")
        draw.rounded_rectangle([PANEL_X + 20, 222, PANEL_X + PANEL_W - 20, 228],
                               radius=3, fill=(30, 41, 59))
        if conf > 0:
            draw.rounded_rectangle(
                [PANEL_X + 20, 222,
                 PANEL_X + 20 + max(6, int((PANEL_W - 40) * conf)), 228],
                radius=3, fill=color)

        # Top-3 candidates.
        self.text(draw, (PANEL_X + 20, 246), "候选词", 11, MUTED)
        top = []
        proba = getattr(state, "proba", None)
        keys = []
        try:
            keys = self._keys_from_state(state)
        except Exception:
            keys = []
        if proba is not None and getattr(state, "hand_present", False) and len(keys) == len(proba):
            order = np.argsort(proba)[::-1][:3]
            top = [(keys[int(i)], float(proba[int(i)])) for i in order]
        elif proba is not None and getattr(state, "hand_present", False):
            order = np.argsort(proba)[::-1][:3]
            top = [("", float(proba[int(i)])) for i in order]
        else:
            self.text(draw, (PANEL_X + 20, 280), "等待手部进入画面…", 12, DIM)

        for row, (key, p) in enumerate(top):
            y = 267 + row * 30
            word = WORD_BY_KEY.get(key)
            label = word.zh if word else "静音"
            c = _rgb(word.color) if word else DIM
            self.text(draw, (PANEL_X + 20, y), label, 14, TEXT)
            self.text(draw, (PANEL_X + PANEL_W - 20, y), f"{p * 100:.0f}%",
                      10, MUTED, anchor="ra")
            draw.rounded_rectangle([PANEL_X + 94, y + 6, PANEL_X + 214, y + 11],
                                   radius=2, fill=(30, 41, 59))
            if p > 0:
                draw.rounded_rectangle(
                    [PANEL_X + 94, y + 6,
                     PANEL_X + 94 + max(3, int(120 * p)), y + 11],
                    radius=2, fill=c)

        # Sentence.
        self.text(draw, (PANEL_X + 20, 372), "识别结果", 11, MUTED)
        draw.rounded_rectangle([PANEL_X + 18, 390, PANEL_X + PANEL_W - 18, 494],
                               radius=12, fill=PANEL_2, outline=BORDER)
        lines = self.wrap(draw, sentence, 18, PANEL_W - 56, max_lines=3) if sentence else []
        if not lines:
            self.text(draw, (PANEL_X + 32, 410), "识别到的词语会显示在这里", 13, DIM)
        else:
            for i, line in enumerate(lines):
                self.text(draw, (PANEL_X + 32, 408 + i * 27), line, 18, TEXT)
        if toast:
            self.text(draw, (PANEL_X + PANEL_W - 24, 372), toast, 10, GREEN, anchor="ra")

        # Vocabulary grid.
        self.text(draw, (PANEL_X + 20, 514), "词表 · 10 个常用词", 11, MUTED)
        cell_w, cell_h = 112, 28
        for i, word in enumerate(WORDS):
            col, row = i % 2, i // 2
            x = PANEL_X + 20 + col * (cell_w + 4)
            y = 537 + row * (cell_h + 3)
            active = getattr(state, "top_key", "") == word.key and getattr(state, "top_prob", 0) > 0.35
            if active:
                draw.rounded_rectangle([x - 4, y - 2, x + cell_w - 2, y + cell_h - 4],
                                       radius=7, fill=(24, 33, 52), outline=_rgb(word.color))
            dot = _rgb(word.color)
            draw.ellipse([x, y + 9, x + 7, y + 16], fill=dot)
            self.text(draw, (x + 13, y + 4), word.zh, 14,
                      TEXT if active else (203, 213, 225), bold=active)

        # Footer.
        self.text(draw, (PANEL_X + 20, 704), "Q 退出   C 清空   S 朗读", 9, DIM)
        self.text(draw, (PANEL_X + 20, 720), "M 镜像   SPACE 暂停   P 截图", 9, DIM)

        return cv2.cvtColor(np.asarray(canvas), cv2.COLOR_RGB2BGR)

    def _keys_from_state(self, state) -> list[str]:
        keys = getattr(state, "keys", None)
        if keys:
            return list(keys)
        # Fall back to the vocabulary order plus the rejection class.
        from .config import ALL_KEYS

        return list(ALL_KEYS)
