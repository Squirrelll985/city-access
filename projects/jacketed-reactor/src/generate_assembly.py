# -*- coding: utf-8 -*-
"""绘制 A2 搅拌反应器装配图（主视图 + 桨叶详图 + 明细表 + 管口表）。"""

from __future__ import annotations

import math
from pathlib import Path

from drawing_core import Drawing


# 图纸比例 1:15，图纸坐标 mm
S = 1.0 / 15.0
CX = 235.0
GROUND = 48.0
SUPPORT_H = 800.0 * S
BOTTOM = GROUND + SUPPORT_H                 # 下封头最低点
BOTTOM_T = BOTTOM + 450.0 * S               # 下切线
TOP_T = BOTTOM_T + 2200.0 * S               # 上切线
TOP = TOP_T + 450.0 * S                     # 上封头顶点
R = 900.0 * S
JACKET_GAP = 50.0 * S
JACKET_TOP = BOTTOM_T + 1950.0 * S


def arc(cx, cy, rx, ry, a0, a1, n=48):
    return [(cx + rx * math.cos(a0 + (a1 - a0) * i / n), cy + ry * math.sin(a0 + (a1 - a0) * i / n))
            for i in range(n + 1)]


def _nozzle_v(d: Drawing, x, y, w, h, fw, label, note=None):
    d.line((x - w / 2, y), (x - w / 2, y + h), lw=0.4)
    d.line((x + w / 2, y), (x + w / 2, y + h), lw=0.4)
    d.line((x - fw / 2, y + h), (x + fw / 2, y + h), lw=0.45)
    d.line((x - fw / 2, y + h + 1.4), (x + fw / 2, y + h + 1.4), lw=0.45)
    d.line((x - fw / 2, y + h), (x - fw / 2, y + h + 1.4), lw=0.3)
    d.line((x + fw / 2, y + h), (x + fw / 2, y + h + 1.4), lw=0.3)
    d.text((x + fw / 2 + 2, y + h + 0.5), label, size=2.5, ha="left", va="center")
    if note:
        d.text((x + fw / 2 + 2, y + h - 3.0), note, size=2.1, ha="left", va="center")


def _nozzle_h(d: Drawing, x, y, w, length, fw, label, direction=1, note=None):
    d.line((x, y - w / 2), (x + direction * length, y - w / 2), lw=0.4)
    d.line((x, y + w / 2), (x + direction * length, y + w / 2), lw=0.4)
    xe = x + direction * length
    d.line((xe, y - fw / 2), (xe, y + fw / 2), lw=0.45)
    d.line((xe + direction * 1.4, y - fw / 2), (xe + direction * 1.4, y + fw / 2), lw=0.45)
    d.line((xe, y - fw / 2), (xe + direction * 1.4, y - fw / 2), lw=0.3)
    d.line((xe, y + fw / 2), (xe + direction * 1.4, y + fw / 2), lw=0.3)
    tx = xe + direction * 3.0
    d.text((tx, y + 2.2), label, size=2.4, ha="left" if direction > 0 else "right", va="center")
    if note:
        d.text((tx, y - 2.2), note, size=2.0, ha="left" if direction > 0 else "right", va="center")


def _table(d: Drawing, x, y, w, rows, col_w, row_h, title=None, font=2.35):
    n = len(rows)
    total_h = n * row_h
    if title:
        d.text((x + w / 2, y + total_h + 3.0), title, size=3.0, ha="center", va="bottom", bold=True)
    for i in range(n + 1):
        d.line((x, y + i * row_h), (x + w, y + i * row_h), lw=0.28)
    xx = x
    for cw in col_w:
        d.line((xx, y), (xx, y + total_h), lw=0.28)
        xx += cw
    d.line((x + w, y), (x + w, y + total_h), lw=0.28)
    for r, row in enumerate(rows):
        xx = x
        for c, cell in enumerate(row):
            d.text((xx + col_w[c] / 2, y + total_h - (r + 0.5) * row_h), str(cell), size=font,
                   ha="center", va="center")
            xx += col_w[c]


def _detail_impeller(d: Drawing):
    cx, cy, r = 82, 350, 30
    d.text((cx, cy + 42), "A 向（桨叶详图  1:10）", size=2.8, ha="center", va="bottom", bold=True)
    d.circle((cx, cy), r, lw=0.45)
    d.circle((cx, cy), 8.0, lw=0.4)
    d.circle((cx, cy), 2.0, lw=0.3)
    for k in range(6):
        a = math.radians(30 + 60 * k)
        # 矩形桨叶，宽度 120 mm -> 12 mm，长度 150 mm -> 15 mm
        p0 = (cx + 8 * math.cos(a), cy + 8 * math.sin(a))
        p1 = (cx + 24 * math.cos(a), cy + 24 * math.sin(a))
        nx, ny = -math.sin(a) * 6, math.cos(a) * 6
        d.poly([(p0[0] + nx, p0[1] + ny), (p1[0] + nx, p1[1] + ny),
                (p1[0] - nx, p1[1] - ny), (p0[0] - nx, p0[1] - ny)], lw=0.4, close=True)
    d.line((cx - 38, cy), (cx + 38, cy), lw=0.2, ls="-.")
    d.line((cx, cy - 38), (cx, cy + 38), lw=0.2, ls="-.")
    d.arrow((cx + 30, cy - 4), (cx + 30, cy + 4), size=1.5, lw=0.2)
    d.dim_h(cx - 30, cx + 30, cy - 34, "Φ600", offset=0, text_side=-1, size=2.4)
    d.text((cx + 36, cy + 4), "6 片，均布", size=2.2, ha="left", va="bottom")
    d.text((cx, cy - 44), "桨叶 150×120×8", size=2.2, ha="center", va="top")
    d.text((cx + 34, cy - 16), "轮毂", size=2.0, ha="left", va="center")


def build() -> Drawing:
    d = Drawing(594, 420, "搅拌反应器装配图")
    d.rect(8, 8, 578, 404, lw=0.6)
    d.rect(12, 12, 570, 396, lw=0.25)

    # 中心线
    d.line((CX, 38), (CX, 402), lw=0.18, ls="-.")

    # 下封头、筒体、上封头（内轮廓）
    bottom_arc = arc(CX, BOTTOM_T, R, 450 * S, math.pi, 2 * math.pi)
    top_arc = arc(CX, TOP_T, R, 450 * S, 0, math.pi)
    d.poly(bottom_arc, lw=0.55)
    d.line((CX - R, BOTTOM_T), (CX - R, TOP_T), lw=0.55)
    d.line((CX + R, BOTTOM_T), (CX + R, TOP_T), lw=0.55)
    d.poly(top_arc, lw=0.55)

    # 内筒壁厚（图面放大）与外轮廓
    t_shell = 2.0
    d.line((CX - R - t_shell, BOTTOM_T), (CX - R - t_shell, TOP_T), lw=0.45)
    d.line((CX + R + t_shell, BOTTOM_T), (CX + R + t_shell, TOP_T), lw=0.45)
    bottom_outer = arc(CX, BOTTOM_T, R + t_shell, 450 * S + t_shell, math.pi, 2 * math.pi)
    top_outer = arc(CX, TOP_T, R + t_shell, 450 * S + t_shell, 0, math.pi)
    d.poly(bottom_outer, lw=0.45)
    d.poly(top_outer, lw=0.45)
    # 封头壁厚剖面
    d.hatch(list(reversed(bottom_arc)) + bottom_outer, pattern="ANSI31", scale=0.7, lw=0.18)
    d.hatch(top_arc + list(reversed(top_outer)), pattern="ANSI31", scale=0.7, lw=0.18)
    # 筒体壁厚剖面
    d.hatch([(CX - R - t_shell, BOTTOM_T), (CX - R, BOTTOM_T), (CX - R, TOP_T), (CX - R - t_shell, TOP_T)],
            pattern="ANSI31", scale=0.7, lw=0.18)
    d.hatch([(CX + R, BOTTOM_T), (CX + R + t_shell, BOTTOM_T), (CX + R + t_shell, TOP_T), (CX + R, TOP_T)],
            pattern="ANSI31", scale=0.7, lw=0.18)

    # 夹套：内、外轮廓
    jr_in = R + t_shell + JACKET_GAP
    jr_out = jr_in + 2.0
    d.line((CX - jr_in, BOTTOM_T), (CX - jr_in, JACKET_TOP), lw=0.45)
    d.line((CX + jr_in, BOTTOM_T), (CX + jr_in, JACKET_TOP), lw=0.45)
    d.line((CX - jr_out, BOTTOM_T), (CX - jr_out, JACKET_TOP), lw=0.4)
    d.line((CX + jr_out, BOTTOM_T), (CX + jr_out, JACKET_TOP), lw=0.4)
    # 夹套下封头
    jb_in = arc(CX, BOTTOM_T, jr_in, 450 * S + JACKET_GAP, math.pi, 2 * math.pi)
    jb_out = arc(CX, BOTTOM_T, jr_out, 450 * S + JACKET_GAP + 2.0, math.pi, 2 * math.pi)
    d.poly(jb_in, lw=0.45)
    d.poly(jb_out, lw=0.4)
    d.hatch(list(reversed(jb_in)) + jb_out, pattern="ANSI37", scale=0.8, lw=0.18)
    # 夹套筒体剖面
    d.hatch([(CX - jr_out, BOTTOM_T), (CX - jr_in, BOTTOM_T), (CX - jr_in, JACKET_TOP), (CX - jr_out, JACKET_TOP)],
            pattern="ANSI37", scale=0.8, lw=0.18)
    d.hatch([(CX + jr_in, BOTTOM_T), (CX + jr_out, BOTTOM_T), (CX + jr_out, JACKET_TOP), (CX + jr_in, JACKET_TOP)],
            pattern="ANSI37", scale=0.8, lw=0.18)
    # 夹套顶部封板
    for sgn in (-1, 1):
        x_in = CX + sgn * (R + t_shell)
        x_out = CX + sgn * jr_out
        xa, xb = sorted((x_in, x_out))
        d.line((xa, JACKET_TOP), (xb, JACKET_TOP), lw=0.5)
        d.line((xa, JACKET_TOP - 1.5), (xb, JACKET_TOP - 1.5), lw=0.3)
        d.hatch([(xa, JACKET_TOP - 1.5), (xb, JACKET_TOP - 1.5),
                 (xb, JACKET_TOP), (xa, JACKET_TOP)], pattern="ANSI31", scale=0.7, lw=0.15)

    # 夹套螺旋导流板示意（剖面短线）
    for yy in [BOTTOM_T + 18 + i * 22 for i in range(6)]:
        d.line((CX - jr_in, yy), (CX - jr_out, yy + 6), lw=0.22, ls="--")
        d.line((CX + jr_in, yy), (CX + jr_out, yy + 6), lw=0.22, ls="--")

    # 支座
    for sx in (CX - 40, CX + 40):
        d.rect(sx - 4, GROUND, 8, SUPPORT_H, lw=0.45)
        d.rect(sx - 8, GROUND, 16, 3, lw=0.45)
        d.line((sx - 4, GROUND + 8), (sx + 4, GROUND + 14), lw=0.25)
        d.line((sx + 4, GROUND + 8), (sx - 4, GROUND + 14), lw=0.25)
    d.line((CX - 44, GROUND + SUPPORT_H - 2), (CX + 44, GROUND + SUPPORT_H - 2), lw=0.35)
    # 基础螺栓
    for sx in (CX - 40, CX + 40):
        d.line((sx - 3, GROUND - 2), (sx - 3, GROUND + 1), lw=0.35)
        d.line((sx + 3, GROUND - 2), (sx + 3, GROUND + 1), lw=0.35)

    # 搅拌轴
    shaft_r = 80.0 * S / 2.0
    d.line((CX - shaft_r, 171.3), (CX - shaft_r, TOP + 16), lw=0.5)
    d.line((CX + shaft_r, 171.3), (CX + shaft_r, TOP + 16), lw=0.5)
    d.line((CX - shaft_r, TOP + 16), (CX + shaft_r, TOP + 16), lw=0.45)

    # 桨叶
    imp_y = 171.3
    d.line((CX - 20, imp_y), (CX + 20, imp_y), lw=0.55)
    d.line((CX - 20, imp_y - 0.8), (CX - 20, imp_y + 0.8), lw=0.3)
    d.line((CX + 20, imp_y - 0.8), (CX + 20, imp_y + 0.8), lw=0.3)
    for bx in (-20, 20):
        d.poly([(CX + bx, imp_y - 3.2), (CX + bx + (2.5 if bx > 0 else -2.5), imp_y - 1.0),
                (CX + bx + (2.5 if bx > 0 else -2.5), imp_y + 1.0), (CX + bx, imp_y + 3.2)], lw=0.4, close=True)
    # 轮毂
    d.rect(CX - 4, imp_y - 5, 8, 10, lw=0.4)
    d.circle((CX, imp_y), 1.3, lw=0.3)

    # 挡板
    for bx in (CX - R + 3, CX + R - 3):
        d.line((bx, BOTTOM_T + 10), (bx, TOP_T - 6), lw=0.45)
        d.line((bx, BOTTOM_T + 10), (bx + (2 if bx < CX else -2), BOTTOM_T + 13), lw=0.3)
        d.line((bx, TOP_T - 6), (bx + (2 if bx < CX else -2), TOP_T - 3), lw=0.3)

    # 机械密封、轴承座、联轴器、减速机、电机
    d.rect(CX - 7, TOP + 2, 14, 12, lw=0.45)          # 密封座
    d.rect(CX - 5, TOP + 14, 10, 12, lw=0.45)         # 轴承座
    d.rect(CX - 3, TOP + 26, 6, 6, lw=0.4)            # 联轴器
    d.rect(CX - 8, TOP + 32, 16, 18, lw=0.45)         # 减速机
    d.rect(CX - 6, TOP + 50, 12, 20, lw=0.45)         # 电机
    d.text((CX, TOP + 41), "R", size=3.0, ha="center", va="center", bold=True)
    d.text((CX, TOP + 60), "M", size=3.2, ha="center", va="center", bold=True)
    # 电机散热筋
    for yy in [TOP + 53, TOP + 57, TOP + 61, TOP + 65]:
        d.line((CX - 6, yy), (CX + 6, yy), lw=0.2)
    # 机架
    d.line((CX - 10, TOP + 2), (CX - 10, TOP + 14), lw=0.35)
    d.line((CX + 10, TOP + 2), (CX + 10, TOP + 14), lw=0.35)

    d.text((150, 270), "主视图（全剖）  1:15", size=2.4, ha="left", va="center")

    # 管口
    def y_head(dx):
        return TOP_T + 450 * S * math.sqrt(max(0.0, 1 - (dx / R) ** 2))

    # 人孔 N3
    _nozzle_v(d, CX, TOP - 1, 30, 14, 38, "", None)
    d.line((CX - 15, TOP + 13), (CX + 15, TOP + 13), lw=0.3)
    for bx in [CX - 12, CX - 6, CX, CX + 6, CX + 12]:
        d.circle((bx, TOP + 13), 0.8, lw=0.25)
    d.text((CX + 22, TOP + 23), "N3", size=2.8, ha="left", va="center", bold=True)
    d.line((CX + 19, TOP + 22), (CX + 17, TOP + 13), lw=0.22)

    # 进料 N1
    _nozzle_v(d, CX - 28, y_head(-28) - 0.5, 5.3, 14, 9, "", None)
    d.text((CX - 54, TOP + 25), "N1", size=2.8, ha="left", va="center", bold=True)
    d.line((CX - 54, TOP + 24), (CX - 31, y_head(-28) + 13), lw=0.22)

    # 放空 N2
    _nozzle_v(d, CX + 28, y_head(28) - 0.5, 3.3, 12, 6, "", None)
    d.text((CX + 44, TOP + 25), "N2", size=2.8, ha="left", va="center", bold=True)
    d.line((CX + 47, TOP + 24), (CX + 30, y_head(28) + 11), lw=0.22)

    # 测温口 N4
    _nozzle_v(d, CX - 45, y_head(-45) - 0.5, 2.6, 8, 5, "", None)
    d.text((CX - 60, TOP + 12), "N4", size=2.6, ha="left", va="center", bold=True)
    d.line((CX - 63, TOP + 12), (CX - 47, y_head(-45) + 7), lw=0.22)

    # 备用口 N9
    _nozzle_v(d, CX + 45, y_head(45) - 0.5, 3.3, 9, 6, "", None)
    d.text((CX + 46, TOP + 12), "N9", size=2.6, ha="left", va="center", bold=True)
    d.line((CX + 48, TOP + 12), (CX + 47, y_head(45) + 8), lw=0.22)

    # 夹套出口 N5
    _nozzle_h(d, CX + jr_out, 250, 4.3, 14, 8, "N5", 1, None)
    # 夹套进口 N6
    _nozzle_h(d, CX - jr_out, 160, 4.3, 14, 8, "N6", -1, None)

    # 出料 N7
    _nozzle_v(d, CX, BOTTOM - 0.5, 5.3, 12, 9, "", None)
    d.text((CX + 7, BOTTOM - 6), "N7", size=2.7, ha="left", va="center", bold=True)
    d.line((CX + 6, BOTTOM - 6), (CX + 3, BOTTOM + 10), lw=0.22)

    # 排污 N8
    _nozzle_v(d, CX - 25, BOTTOM_T - 450 * S * math.sqrt(1 - (25 / R) ** 2) + 0.5, 3.3, 10, 6, "", None)
    d.text((CX - 44, BOTTOM - 6), "N8", size=2.5, ha="right", va="center", bold=True)
    d.line((CX - 46, BOTTOM - 6), (CX - 27, BOTTOM + 12), lw=0.22)

    # 夹套排净 N10
    _nozzle_v(d, CX - 35, BOTTOM_T - (450 * S + JACKET_GAP) * math.sqrt(1 - (35 / jr_in) ** 2) + 1.0, 2.6, 8, 5, "", None)
    d.text((CX - 45, BOTTOM + 8), "N10", size=2.4, ha="right", va="center", bold=True)
    d.line((CX - 49, BOTTOM + 8), (CX - 37, BOTTOM + 13), lw=0.22)

    # 尺寸标注
    d.dim_v(GROUND, TOP + 70, 365, "总高 4950", offset=0, text_side=1, size=2.7)
    d.dim_v(BOTTOM, TOP, 345, "3105", offset=0, text_side=1, size=2.6)
    d.dim_v(BOTTOM_T, TOP_T, 325, "2200", offset=0, text_side=1, size=2.6)
    d.dim_v(BOTTOM_T, JACKET_TOP, 164, "1950", offset=0, text_side=-1, size=2.4)
    d.dim_v(BOTTOM_T, imp_y, 148, "600", offset=0, text_side=-1, size=2.3)
    d.dim_v(BOTTOM_T, 246.2, 156, "1724", offset=0, text_side=-1, size=2.3)
    d.dim_v(GROUND, BOTTOM, 164, "800", offset=0, text_side=-1, size=2.3)
    d.dim_h(CX - R, CX + R, 82, "Φ1800", offset=0, text_side=-1, size=2.7)
    d.dim_h(CX - jr_out, CX + jr_out, 72, "Φ1924", offset=0, text_side=-1, size=2.5)
    d.dim_v(TOP_T, TOP, 310, "450", offset=0, text_side=1, size=2.2)
    d.dim_v(BOTTOM, BOTTOM_T, 310, "450", offset=0, text_side=1, size=2.2)
    # 液位线
    d.line((CX - R + 2, 246.2), (CX + R - 2, 246.2), lw=0.2, ls="-.")
    d.text((CX - R - 2, 248.0), "正常液位 1724", size=2.0, ha="right", va="bottom")

    # 局部放大引出
    d.text((CX + 42, imp_y - 5), "A", size=3.2, ha="center", va="center", bold=True)
    d.circle((CX + 42, imp_y - 5), 3.2, lw=0.3)
    d.line((CX + 21, imp_y - 3), (CX + 39, imp_y - 5), lw=0.3)

    # 件号气泡
    balloons = [
        ((CX - R - 1, 220), (150, 220), "1"),
        ((CX + 10, TOP - 3), (320, 306), "2"),
        ((CX + 20, BOTTOM + 8), (310, 112), "3"),
        ((CX + jr_out, 210), (335, 214), "4"),
        ((CX + 10, BOTTOM - 5), (320, 102), "5"),
        ((CX + 3, 230), (382, 238), "6"),
        ((CX + 18, imp_y), (382, 178), "7"),
        ((CX + 5, imp_y - 4), (392, 164), "8"),
        ((CX - R + 3, 200), (150, 200), "9"),
        ((CX + 2, TOP + 8), (320, 322), "10"),
        ((CX + 2, TOP + 20), (382, 340), "11"),
        ((CX + 2, TOP + 29), (320, 350), "12"),
        ((CX + 8, TOP + 40), (382, 366), "13"),
        ((CX + 6, TOP + 58), (320, 384), "14"),
        ((CX - 40, GROUND + 25), (160, 75), "15"),
        ((CX + jr_in, 180), (340, 196), "16"),
        ((CX + 14, TOP + 16), (392, 312), "17"),
    ]
    for target, center, label in balloons:
        d.balloon(target, center, label, r=3.2, size=2.5)

    # 桨叶详图
    _detail_impeller(d)

    # 管口表
    nozzle_rows = [
        ["编号", "名称", "规格", "用途"],
        ["N1", "进料口", "DN80", "均相液进料"],
        ["N2", "放空口", "DN50", "排空气"],
        ["N3", "人孔", "DN450", "检修、清洗"],
        ["N4", "测温口", "DN25", "Pt100 测温"],
        ["N5", "冷却水出口", "DN65", "夹套回水"],
        ["N6", "冷却水进口", "DN65", "夹套进水"],
        ["N7", "出料口", "DN80", "反应液出料"],
        ["N8", "排污口", "DN50", "排净、清洗"],
        ["N9", "备用口", "DN50", "备用"],
        ["N10", "夹套排净", "DN25", "夹套排净"],
    ]
    _table(d, 15, 56, 130, nozzle_rows, [10, 34, 18, 68], 10.5, "管口表（mm）", font=2.05)
    d.text((15, 50), "注：法兰按 HG/T 20592 PN16；人孔按 HG/T 21518 PN10。", size=1.75, ha="left", va="center")

    # 明细表
    parts = [
        ["序号", "名称", "数量", "材料", "备注"],
        ["1", "筒体", "1", "S30408", "δ=12"],
        ["2", "上封头", "1", "S30408", "δ=12"],
        ["3", "下封头", "1", "S30408", "δ=12"],
        ["4", "夹套筒体", "1", "S30408", "δ=8"],
        ["5", "夹套封头", "1", "S30408", "δ=8"],
        ["6", "搅拌轴", "1", "S30408", "Φ80"],
        ["7", "六直叶圆盘涡轮", "1", "S30408", "Φ600"],
        ["8", "轮毂", "1", "S30408", "—"],
        ["9", "挡板", "4", "S30408", "180×6"],
        ["10", "机械密封", "1", "组合件", "208-80"],
        ["11", "轴承座", "1", "HT200", "—"],
        ["12", "联轴器", "1", "组合件", "HL4"],
        ["13", "减速机", "1", "组合件", "R87 i=9.64"],
        ["14", "电机", "1", "组合件", "Y132M-4 7.5 kW"],
        ["15", "支座", "4", "Q235B", "∠80×8"],
        ["16", "螺旋导流板", "1", "S30408", "δ=4, p=80"],
        ["17", "接管及法兰", "1批", "S30408", "HG/T 20592"],
    ]
    _table(d, 398, 60, 186, parts, [12, 54, 14, 40, 66], 10.0, "明细表", font=2.05)

    # 技术要求
    req = [
        "技术要求",
        "1. 按 GB/T 150.1～150.4—2011 设计、制造、检验和验收。",
        "2. 设计压力：内筒 0.25 MPa，夹套 0.35 MPa；",
        "   设计温度：内筒 80 ℃，夹套 60 ℃。",
        "3. 主体材料 S30408，焊条 A102；A、B 类焊缝全焊透，",
        "   20% 射线检测，Ⅲ级合格。",
        "4. 内筒及封头 δn=12 mm，夹套 δn=8 mm；",
        "   壁厚附加量 1.3 mm，壁厚未按比例绘制。",
        "5. 液压试验：内筒 0.31 MPa，夹套 0.44 MPa；",
        "   试验水氯离子含量 ≤25 mg/L。",
        "6. 夹套设 3 道加强圈，间距 650 mm；",
        "   螺旋导流板 pitch 80 mm。",
        "7. 搅拌轴对筒体同轴度 ≤0.5 mm，桨叶端面跳动 ≤1.5 mm；",
        "   空载及负荷试运转 4 h，轴承温升 ≤40 ℃。",
        "8. 机械密封泄漏量 ≤5 mL/h，密封腔压力 0.1～0.2 MPa。",
        "9. 不锈钢表面不做涂装；碳钢件除锈后底漆两道、面漆一道。",
        "10. 未注尺寸公差按 GB/T 1804-m，未注焊缝高度等于较薄件厚度。",
    ]
    y0 = 398
    d.text((398, y0), req[0], size=3.2, ha="left", va="top", bold=True)
    for i, line in enumerate(req[1:], start=1):
        d.text((398, y0 - 6.0 * i), line, size=2.15, ha="left", va="top")

    # 标题栏
    tx, ty, tw, th = 390, 8, 194, 44
    d.rect(tx, ty, tw, th, lw=0.5)
    d.line((tx, ty + 30), (tx + tw, ty + 30), lw=0.3)
    d.line((tx, ty + 20), (tx + tw, ty + 20), lw=0.3)
    d.line((tx, ty + 10), (tx + tw, ty + 10), lw=0.3)
    d.line((tx + 70, ty), (tx + 70, ty + 20), lw=0.3)
    d.line((tx + 140, ty), (tx + 140, ty + 20), lw=0.3)
    d.text((tx + tw / 2, ty + 37), "贺州学院  食品工程原理课程设计", size=4.0, ha="center", va="center", bold=True)
    d.text((tx + tw / 2, ty + 25), "均相液体机械搅拌夹套冷却反应器装配图", size=3.5, ha="center", va="center", bold=True)
    d.text((tx + 3, ty + 15), "图号  R-101-00", size=2.5, ha="left", va="center")
    d.text((tx + 74, ty + 15), "比例  1:15", size=2.5, ha="left", va="center")
    d.text((tx + 144, ty + 15), "图幅  A2", size=2.5, ha="left", va="center")
    d.text((tx + 3, ty + 5), "设计  ________", size=2.4, ha="left", va="center")
    d.text((tx + 74, ty + 5), "制图  ________", size=2.4, ha="left", va="center")
    d.text((tx + 144, ty + 5), "审核  于巧玲", size=2.4, ha="left", va="center")

    # 附注
    d.text((18, 262), "附注：\n1. 本图为主视图，未表示保温层及平台。\n2. 夹套内螺旋导流板按展开示意，实际按展开图制作。\n3. 管口方位以本图为准，现场配管时不得随意改动。", size=2.1, ha="left", va="top")

    return d


def main():
    base = Path(__file__).resolve().parents[1]
    out = base.parent / "03_图纸"
    out.mkdir(parents=True, exist_ok=True)
    d = build()
    d.render_pdf(out / "搅拌反应器装配图-A2.pdf")
    d.render_png(out / "搅拌反应器装配图-A2.png", dpi=220)
    d.save_dxf(out / "搅拌反应器装配图-A2.dxf")
    print("Assembly drawing written:", out)


if __name__ == "__main__":
    main()
