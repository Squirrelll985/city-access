# -*- coding: utf-8 -*-
"""轻量级二维工程图绘制核心：同一份图元同时输出 PDF/PNG 与 DXF。

图元坐标单位为 mm（图纸坐标），文字高度单位为 mm。
"""

from __future__ import annotations

import math
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any, Iterable

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.patches import Circle, Polygon
import ezdxf
from ezdxf.enums import TextEntityAlignment

MM2PT = 72.0 / 25.4


def _pt(mm: float) -> float:
    return mm * MM2PT


@dataclass
class Drawing:
    width: float
    height: float
    title: str = ""
    items: list[dict[str, Any]] = field(default_factory=list)

    def line(self, p1, p2, lw=0.35, ls="-", layer="0"):
        self.items.append({"type": "line", "p1": p1, "p2": p2, "lw": lw, "ls": ls, "layer": layer})

    def poly(self, pts: Iterable, lw=0.35, ls="-", close=False, layer="0"):
        self.items.append({"type": "poly", "pts": list(pts), "lw": lw, "ls": ls, "close": close, "layer": layer})

    def circle(self, c, r, lw=0.35, ls="-", layer="0"):
        self.items.append({"type": "circle", "c": c, "r": r, "lw": lw, "ls": ls, "layer": layer})

    def hatch(self, pts: Iterable, pattern="ANSI31", scale=1.0, lw=0.2, layer="HATCH"):
        self.items.append({"type": "hatch", "pts": list(pts), "pattern": pattern, "scale": scale, "lw": lw, "layer": layer})

    def text(self, p, s, size=3.5, ha="left", va="center", rot=0, bold=False, layer="TEXT", italic=False):
        self.items.append({"type": "text", "p": p, "s": str(s), "size": size, "ha": ha, "va": va,
                           "rot": rot, "bold": bold, "layer": layer, "italic": italic})

    def rect(self, x, y, w, h, lw=0.35, ls="-"):
        self.poly([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], lw=lw, ls=ls, close=True)

    # -------- 标注辅助 --------
    def arrow(self, p1, p2, size=2.0, lw=0.25):
        self.line(p1, p2, lw=lw)
        ang = math.atan2(p2[1] - p1[1], p2[0] - p1[0])
        for da in (-0.42, 0.42):
            self.line(p2, (p2[0] - size * math.cos(ang + da), p2[1] - size * math.sin(ang + da)), lw=lw)

    def dim_h(self, x1, x2, y, text, offset=0, text_side=1, size=2.8):
        yy = y + offset
        self.line((x1, y), (x1, yy + (2.0 if text_side > 0 else -2.0)), lw=0.2)
        self.line((x2, y), (x2, yy + (2.0 if text_side > 0 else -2.0)), lw=0.2)
        self.arrow((x1, yy), (x2, yy), size=1.8, lw=0.2)
        self.arrow((x2, yy), (x1, yy), size=1.8, lw=0.2)
        self.text(((x1 + x2) / 2, yy + text_side * 2.6), text, size=size, ha="center", va="center")

    def dim_v(self, y1, y2, x, text, offset=0, text_side=1, size=2.8):
        xx = x + offset
        self.line((x, y1), (xx + (2.0 if text_side > 0 else -2.0), y1), lw=0.2)
        self.line((x, y2), (xx + (2.0 if text_side > 0 else -2.0), y2), lw=0.2)
        self.arrow((xx, y1), (xx, y2), size=1.8, lw=0.2)
        self.arrow((xx, y2), (xx, y1), size=1.8, lw=0.2)
        self.text((xx + text_side * 2.6, (y1 + y2) / 2), text, size=size, ha="center", va="bottom" if text_side > 0 else "top",
                  rot=90)

    def balloon(self, target, center, label, r=3.2, size=2.8):
        self.circle(center, r, lw=0.3)
        self.text(center, label, size=size, ha="center", va="center")
        dx, dy = center[0] - target[0], center[1] - target[1]
        length = math.hypot(dx, dy)
        if length > r:
            start = (center[0] - dx / length * r, center[1] - dy / length * r)
            self.line(target, start, lw=0.25)
            self.circle(target, 0.8, lw=0.25)

    # -------- 输出 --------
    def render_pdf(self, path: str | Path, dpi: int = 300):
        fig = plt.figure(figsize=(self.width / 25.4, self.height / 25.4))
        ax = fig.add_axes([0, 0, 1, 1])
        ax.set_xlim(0, self.width)
        ax.set_ylim(0, self.height)
        ax.set_aspect("equal")
        ax.axis("off")
        self._draw_mpl(ax)
        fig.savefig(path, format="pdf", dpi=dpi, facecolor="white")
        plt.close(fig)

    def render_png(self, path: str | Path, dpi: int = 220):
        fig = plt.figure(figsize=(self.width / 25.4, self.height / 25.4))
        ax = fig.add_axes([0, 0, 1, 1])
        ax.set_xlim(0, self.width)
        ax.set_ylim(0, self.height)
        ax.set_aspect("equal")
        ax.axis("off")
        self._draw_mpl(ax)
        fig.savefig(path, format="png", dpi=dpi, facecolor="white")
        plt.close(fig)

    def _draw_mpl(self, ax):
        for it in self.items:
            t = it["type"]
            if t == "line":
                ax.plot([it["p1"][0], it["p2"][0]], [it["p1"][1], it["p2"][1]],
                        color="black", lw=_pt(it["lw"]), ls=_mpl_ls(it["ls"]), solid_capstyle="butt")
            elif t == "poly":
                pts = it["pts"]
                if it["close"]:
                    pts = pts + [pts[0]]
                ax.plot([p[0] for p in pts], [p[1] for p in pts], color="black",
                        lw=_pt(it["lw"]), ls=_mpl_ls(it["ls"]), solid_capstyle="butt")
            elif t == "circle":
                ax.add_patch(Circle(it["c"], it["r"], fill=False, ec="black", lw=_pt(it["lw"]),
                                    ls=_mpl_ls(it["ls"])))
            elif t == "hatch":
                ax.add_patch(Polygon(it["pts"], closed=True, fill=False, ec="none",
                                     hatch=_mpl_hatch(it["pattern"]), lw=0))
            elif t == "text":
                ax.text(it["p"][0], it["p"][1], it["s"], fontsize=_pt(it["size"]),
                        ha=it["ha"], va=it["va"], rotation=it["rot"], color="black",
                        fontfamily="SimSun", fontweight="bold" if it["bold"] else "normal",
                        fontstyle="italic" if it["italic"] else "normal", zorder=5)
        ax.set_xlim(0, self.width)
        ax.set_ylim(0, self.height)

    def save_dxf(self, path: str | Path):
        doc = ezdxf.new("R2010", setup=True)
        doc.header["$INSUNITS"] = 4  # mm
        doc.header["$MEASUREMENT"] = 1
        doc.styles.add("CN", font="simsun.ttc")
        doc.styles.add("TNR", font="times.ttf")
        if "CENTER" not in doc.linetypes:
            doc.linetypes.add("CENTER", pattern=[20.0, 12.5, -2.5, 2.5, -2.5])
        msp = doc.modelspace()
        layer_map = {
            "0": (7, "CONTINUOUS", 25),
            "OUTLINE": (7, "CONTINUOUS", 50),
            "THIN": (7, "CONTINUOUS", 18),
            "CENTER": (7, "CENTER", 18),
            "HATCH": (7, "CONTINUOUS", 13),
            "TEXT": (7, "CONTINUOUS", 25),
        }
        for name, (color, ltype, lw) in layer_map.items():
            if name not in doc.layers:
                doc.layers.add(name, color=color, linetype=ltype, lineweight=lw)
        for it in self.items:
            t = it["type"]
            layer = it.get("layer", "0")
            if t == "line":
                msp.add_line(it["p1"], it["p2"], dxfattribs={"layer": layer, "lineweight": int(it["lw"] * 100)})
            elif t == "poly":
                pts = it["pts"]
                if it["close"]:
                    pts = pts + [pts[0]]
                msp.add_lwpolyline(pts, close=False, dxfattribs={"layer": layer, "lineweight": int(it["lw"] * 100)})
            elif t == "circle":
                msp.add_circle(it["c"], it["r"], dxfattribs={"layer": layer, "lineweight": int(it["lw"] * 100)})
            elif t == "hatch":
                hatch = msp.add_hatch(color=7, dxfattribs={"layer": layer})
                hatch.set_pattern_fill(it["pattern"], scale=it["scale"])
                hatch.paths.add_polyline_path(it["pts"], is_closed=True)
            elif t == "text":
                txt = msp.add_text(it["s"], dxfattribs={
                    "layer": layer,
                    "height": it["size"],
                    "style": "CN",
                    "rotation": it["rot"],
                })
                txt.set_placement(it["p"], align=_dxf_align(it["ha"], it["va"]))
        doc.saveas(path)


def _mpl_ls(ls: str):
    if ls == "-":
        return "-"
    if ls == "--":
        return (0, (6, 3))
    if ls == "-.":
        return (0, (8, 2, 1.5, 2))
    if ls == ":":
        return (0, (1, 2))
    return ls


def _mpl_hatch(pattern: str):
    return {"ANSI31": "////", "ANSI37": "xxxx", "ANSI32": "\\\\\\"}.get(pattern, "////")


def _dxf_align(ha: str, va: str):
    hmap = {"left": "LEFT", "center": "CENTER", "right": "RIGHT"}
    vmap = {"top": "TOP", "center": "MIDDLE", "bottom": "BOTTOM", "baseline": "BASE_LINE"}
    return getattr(TextEntityAlignment, f"{vmap.get(va,'MIDDLE')}_{hmap.get(ha,'LEFT')}")
