# -*- coding: utf-8 -*-
"""绘制 A3 工艺流程图（单线图）。"""

from __future__ import annotations

from pathlib import Path

from drawing_core import Drawing


def _pipe(d: Drawing, pts, lw=0.45, ls="-", arrow=True, size=2.2):
    d.poly(pts, lw=lw, ls=ls)
    if arrow and len(pts) >= 2:
        p1, p2 = pts[-2], pts[-1]
        d.arrow((p1[0] * 0.88 + p2[0] * 0.12, p1[1] * 0.88 + p2[1] * 0.12), p2, size=size, lw=lw)


def _instrument(d: Drawing, c, tag, sub, r=5.2):
    d.circle(c, r, lw=0.35)
    d.line((c[0] - r, c[1]), (c[0] + r, c[1]), lw=0.18)
    d.text((c[0], c[1] + 1.8), tag, size=2.35, ha="center", va="center")
    d.text((c[0], c[1] - 1.9), sub, size=2.15, ha="center", va="center")


def _valve(d: Drawing, c, label):
    x, y = c
    d.poly([(x - 4, y + 3), (x + 4, y - 3), (x + 4, y + 3), (x - 4, y - 3)], lw=0.35, close=True)
    d.line((x, y + 3), (x, y + 7), lw=0.3)
    d.circle((x, y + 9.3), 2.1, lw=0.3)
    d.text((x + 6, y + 7.5), label, size=2.3, ha="left", va="center")


def _pump(d: Drawing, x, y, label):
    d.circle((x, y), 5.6, lw=0.4)
    d.poly([(x - 2.4, y - 2.3), (x + 3.0, y), (x - 2.4, y + 2.3)], lw=0.35, close=True)
    d.line((x, y - 5.6), (x, y - 8.2), lw=0.3)
    d.line((x - 5.5, y - 8.2), (x + 5.5, y - 8.2), lw=0.4)
    d.text((x, y - 11.4), label, size=2.6, ha="center", va="center")


def _tank(d: Drawing, x, y, w, h, tag, level=True):
    d.rect(x, y + 3, w, h - 6, lw=0.4)
    d.poly([(x, y + 3), (x + w / 2, y + 8), (x + w, y + 3)], lw=0.4)
    d.poly([(x, y + h - 3), (x + w / 2, y + h - 8), (x + w, y + h - 3)], lw=0.4)
    d.line((x + 4, y + 3), (x + 4, y - 3), lw=0.4)
    d.line((x + w - 4, y + 3), (x + w - 4, y - 3), lw=0.4)
    d.text((x + w / 2, y + h / 2 + 2), tag, size=3.5, ha="center", va="center", bold=True)
    if level:
        d.line((x - 4, y + 7), (x - 4, y + h - 6), lw=0.2, ls="-.")
        d.line((x - 7, y + 7), (x - 1.5, y + 7), lw=0.3)
        d.line((x - 7, y + h - 6), (x - 1.5, y + h - 6), lw=0.3)


def _reactor(d: Drawing, cx, y0):
    w = 58.0
    h = 92.0
    x = cx - w / 2
    # 支腿与下封头
    d.line((x + 12, y0), (x + 12, y0 + 10), lw=0.45)
    d.line((x + w - 12, y0), (x + w - 12, y0 + 10), lw=0.45)
    d.line((x + 7, y0), (x + w - 7, y0), lw=0.45)
    d.poly([(x, y0 + 10), (cx, y0 + 18), (x + w, y0 + 10)], lw=0.5)
    # 筒体
    d.line((x, y0 + 10), (x, y0 + 10 + h), lw=0.5)
    d.line((x + w, y0 + 10), (x + w, y0 + 10 + h), lw=0.5)
    # 夹套
    d.line((x - 3, y0 + 16), (x - 3, y0 + 10 + h - 6), lw=0.4)
    d.line((x + w + 3, y0 + 16), (x + w + 3, y0 + 10 + h - 6), lw=0.4)
    d.poly([(x - 3, y0 + 16), (cx, y0 + 22), (x + w + 3, y0 + 16)], lw=0.4)
    d.line((x - 3, y0 + 10 + h - 6), (x + w + 3, y0 + 10 + h - 6), lw=0.4)
    # 上封头
    d.poly([(x, y0 + 10 + h), (cx, y0 + 18 + h), (x + w, y0 + 10 + h)], lw=0.5)
    # 搅拌轴、桨叶
    d.line((cx, y0 + 36), (cx, y0 + 10 + h - 2), lw=0.55, ls="--")
    d.line((cx - 15, y0 + 36), (cx + 15, y0 + 36), lw=0.55)
    d.line((cx - 15, y0 + 36), (cx - 15, y0 + 42), lw=0.35)
    d.line((cx + 15, y0 + 36), (cx + 15, y0 + 42), lw=0.35)
    d.circle((cx, y0 + 36), 1.8, lw=0.3)
    # 减速机、电机
    d.rect(cx - 8, y0 + 18 + h + 2, 16, 11, lw=0.4)
    d.rect(cx - 5, y0 + 18 + h + 13, 10, 9, lw=0.4)
    d.text((cx, y0 + 18 + h + 7.5), "M", size=3.3, ha="center", va="center", bold=True)
    d.text((cx, y0 + 24 + h + 16), "R-101", size=4.0, ha="center", va="bottom", bold=True)
    # 进料、放空接管
    d.line((cx - 20, y0 + 10 + h - 1), (cx - 20, y0 + 18 + h + 2), lw=0.4)
    d.line((cx - 24, y0 + 18 + h + 2), (cx - 16, y0 + 18 + h + 2), lw=0.4)
    d.line((cx + 20, y0 + 10 + h - 2), (cx + 20, y0 + 18 + h + 7), lw=0.3)
    d.line((cx + 16, y0 + 18 + h + 7), (cx + 24, y0 + 18 + h + 7), lw=0.3)
    # 夹套接管
    d.line((x - 3, y0 + 45), (x - 14, y0 + 45), lw=0.4)
    d.line((x + w + 3, y0 + 74), (x + w + 14, y0 + 74), lw=0.4)
    # 液位
    d.line((x + 2, y0 + 70), (x + w - 2, y0 + 70), lw=0.2, ls="-.")
    d.text((x + w - 2, y0 + 72), "L", size=2.2, ha="right", va="bottom")


def build() -> Drawing:
    d = Drawing(420, 297, "工艺流程图")
    d.rect(8, 8, 404, 281, lw=0.6)
    d.rect(12, 12, 396, 273, lw=0.25)

    # 设备（下半部为标题栏预留）
    _tank(d, 30, 196, 42, 52, "T-101")
    _tank(d, 346, 196, 42, 52, "T-102", level=False)
    _pump(d, 104, 164, "P-101")
    _pump(d, 300, 136, "P-103")
    _pump(d, 348, 72, "P-102")
    _reactor(d, 212, 136)

    # 进料：T-101 → P-101 → FIC-101 → R-101 顶部
    _pipe(d, [(51, 196), (51, 174), (104, 174)], lw=0.5)
    _pipe(d, [(109.6, 164), (150, 164), (150, 244), (192, 244), (192, 254)], lw=0.5)
    _valve(d, (128, 164), "FIC\n101")
    _instrument(d, (168, 178), "FT", "101", r=4.8)
    d.line((168, 173.2), (168, 164), lw=0.22, ls="-.")

    # 出料：R-101 → P-103 → T-102
    _pipe(d, [(212, 154), (212, 136), (294.4, 136)], lw=0.5)
    _pipe(d, [(305.6, 136), (330, 136), (330, 148), (367, 148), (367, 196)], lw=0.5)

    # 冷却水：0.3 MPa 管网 → P-102 → FT-102 → TCV-101 → 夹套下进口
    _pipe(d, [(404, 72), (353.6, 72)], lw=0.45)
    _pipe(d, [(342.4, 72), (330, 72), (330, 104), (300, 104), (168, 104), (168, 181), (178, 181)], lw=0.45)
    _valve(d, (300, 104), "TCV\n101")
    _instrument(d, (278, 88), "FT", "102", r=4.8)
    d.line((273.2, 88), (268, 88), lw=0.22, ls="-.")
    _pipe(d, [(262, 88), (255, 88)], lw=0.2, ls="-.", arrow=False)

    # 夹套出口 → 回水
    _pipe(d, [(244, 210), (270, 210), (270, 266), (404, 266)], lw=0.45)
    _instrument(d, (322, 266), "TI", "102", r=4.8)

    # 放空
    _pipe(d, [(232, 252), (232, 278)], lw=0.35)

    # 仪表
    _instrument(d, (162, 232), "TI", "101", r=5.2)
    d.line((167.2, 232), (196, 232), lw=0.22, ls="-.")
    _instrument(d, (256, 184), "PI", "101", r=4.8)
    d.line((251.2, 184), (244, 184), lw=0.22, ls="-.")
    _instrument(d, (86, 224), "LI", "101", r=4.8)
    d.line((81.2, 224), (72, 224), lw=0.22, ls="-.")
    _instrument(d, (338, 158), "TIC", "101", r=5.2)
    d.poly([(338, 163.2), (338, 174), (316, 174), (316, 150), (300, 150), (300, 113)], lw=0.22, ls="-.")
    d.poly([(338, 152.8), (338, 140), (326, 140), (326, 120), (300, 120)], lw=0.22, ls="-.")

    # 物流标注
    d.text((112, 184), "进料 16.67 t/h\n17.54 m³/h  50 ℃", size=2.55, ha="left", va="bottom")
    d.text((334, 186), "出料 16.67 t/h\n17.54 m³/h  50 ℃", size=2.55, ha="left", va="bottom")
    d.text((334, 88), "冷却水 10.33 m³/h\n20 ℃ → 30 ℃", size=2.55, ha="left", va="bottom")
    d.text((253, 170), "Q = 120 kW", size=2.9, ha="left", va="bottom", bold=True)
    d.text((390, 65), "0.3 MPa\n自来水", size=2.4, ha="right", va="top")

    # 图例、说明
    lx, ly = 20, 18
    d.rect(lx, ly, 102, 24, lw=0.3)
    d.text((lx + 3, ly + 19.5), "图例", size=2.8, ha="left", va="center", bold=True)
    d.line((lx + 5, ly + 14), (lx + 22, ly + 14), lw=0.5)
    d.text((lx + 26, ly + 14), "工艺物料", size=2.25, ha="left", va="center")
    d.line((lx + 5, ly + 8.5), (lx + 22, ly + 8.5), lw=0.45, ls="--")
    d.text((lx + 26, ly + 8.5), "冷却水", size=2.25, ha="left", va="center")
    d.line((lx + 60, ly + 14), (lx + 77, ly + 14), lw=0.25, ls="-.")
    d.text((lx + 81, ly + 14), "仪表信号", size=2.25, ha="left", va="center")
    d.circle((lx + 66, ly + 8.5), 2.0, lw=0.3)
    d.text((lx + 71, ly + 8.5), "仪表位号", size=2.25, ha="left", va="center")

    d.text((132, 40), "说明：\n1. 本图为工艺流程图，未按比例绘制。\n2. R-101 操作温度 50 ℃，平均停留时间 15 min。\n3. 冷却水由厂区 0.3 MPa 管网供水，经 TCV-101 调节。", size=2.25, ha="left", va="top")

    # 标题栏（右下，设备与管线均在其上方）
    tx, ty, tw, th = 222, 8, 186, 38
    d.rect(tx, ty, tw, th, lw=0.5)
    d.line((tx, ty + 28), (tx + tw, ty + 28), lw=0.3)
    d.line((tx, ty + 19), (tx + tw, ty + 19), lw=0.3)
    d.line((tx, ty + 9.5), (tx + tw, ty + 9.5), lw=0.3)
    d.line((tx + 68, ty), (tx + 68, ty + 19), lw=0.3)
    d.line((tx + 128, ty), (tx + 128, ty + 19), lw=0.3)
    d.text((tx + tw / 2, ty + 33), "贺州学院  食品工程原理课程设计", size=3.9, ha="center", va="center", bold=True)
    d.text((tx + tw / 2, ty + 23.5), "均相液体机械搅拌夹套冷却反应器工艺流程图（单线图）", size=3.1, ha="center", va="center", bold=True)
    d.text((tx + 3, ty + 14), "图号  R-101-01", size=2.4, ha="left", va="center")
    d.text((tx + 72, ty + 14), "比例  NTS", size=2.4, ha="left", va="center")
    d.text((tx + 132, ty + 14), "日期  2026.11", size=2.4, ha="left", va="center")
    d.text((tx + 3, ty + 5), "设计  ________", size=2.4, ha="left", va="center")
    d.text((tx + 72, ty + 5), "制图  ________", size=2.4, ha="left", va="center")
    d.text((tx + 132, ty + 5), "审核  于巧玲", size=2.4, ha="left", va="center")

    return d


def main():
    base = Path(__file__).resolve().parents[1]
    out = base.parent / "03_图纸"
    out.mkdir(parents=True, exist_ok=True)
    d = build()
    d.render_pdf(out / "工艺流程图-A3.pdf")
    d.render_png(out / "工艺流程图-A3.png", dpi=220)
    d.save_dxf(out / "工艺流程图-A3.dxf")
    print("PFD written:", out)


if __name__ == "__main__":
    main()
