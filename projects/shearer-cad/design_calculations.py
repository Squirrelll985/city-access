# -*- coding: utf-8 -*-
"""
MG330/730-WD 滚筒采煤机截割部设计计算
=====================================
本程序按课程设计说明书中的计算顺序，完成运动学、齿轮强度、轴、轴承、
联接及截割滚筒的校核，并将结果输出为 JSON 与 CSV，供说明书和图纸引用。

运行环境：Python 3.10+，仅使用标准库。
作者：课程设计计算脚本
日期：2026-11
"""

from __future__ import annotations

import csv
import json
import math
from dataclasses import dataclass, asdict
from pathlib import Path

# ---------------------------------------------------------------------------
# 1. 设计输入
# ---------------------------------------------------------------------------
P_MOTOR = 330.0          # 单侧截割电机额定功率, kW
N_MOTOR = 1470.0         # 电机额定转速, r/min
U_MOTOR = 1140.0         # 供电电压, V
N_DRUM_TARGET = 55.3     # 样本滚筒转速, r/min
DRUM_D = 1.250           # 滚筒直径, m
DRUM_B = 0.800           # 滚筒截深, m
CUTTING_H = 1.4          # 设计采高, m
COAL_DENSITY = 1.35      # 煤的容重, t/m3
PICK_COUNT = 42          # 截齿总数
PICK_CONTACT = 7         # 同时参与截割的截齿数（估算）

# 齿轮参数
Z1, Z2 = 25, 63
MN1 = 5.0
BETA1_DEG = 12.1
Z3, Z4 = 19, 60
MN2 = 8.0
BETA2_DEG = 11.95
ZS, ZP, ZR = 27, 18, 63
MP = 8.0
N_PLANET = 3

B1, B2 = 110.0, 105.0
B3, B4 = 150.0, 145.0
BS, BP, BR = 140.0, 135.0, 130.0

# 效率
ETA_GEAR = 0.97          # 每对圆柱齿轮（含轴承）
ETA_PLANET = 0.97        # 行星级（含轴承）
ETA_SHAFT_BRG = 0.99     # 滚筒主轴轴承
ETA_TOTAL = ETA_GEAR ** 2 * ETA_PLANET * ETA_SHAFT_BRG

# 材料与许用应力
SIGMA_HLIM = 1500.0      # 20CrMnTi 渗碳淬火接触疲劳极限, MPa
SIGMA_FLIM = 850.0       # 弯曲疲劳极限, MPa
S_H = 1.10
S_F = 1.40
SIGMA_HP = SIGMA_HLIM / S_H
SIGMA_FP = SIGMA_FLIM / S_F

# 载荷系数
KA = 1.25
KV = 1.05
KHB = 1.10
KFB = 1.08
KHA = 1.10
KFA = 1.10

ZE = 189.8               # sqrt(MPa)
ZH = 2.45
ZEPS = 0.88
YEPS = 0.70
YF1 = 2.65
YF2 = 2.28


def rad(deg: float) -> float:
    return math.radians(deg)


def round_up(value: float, base: float) -> float:
    """按 base 向上圆整。"""
    return math.ceil(value / base) * base


# ---------------------------------------------------------------------------
# 2. 运动学与功率流
# ---------------------------------------------------------------------------
T_MOTOR = 9550.0 * P_MOTOR / N_MOTOR

I1 = Z2 / Z1
I2 = Z4 / Z3
I_PLANET = 1.0 + ZR / ZS
I_FIXED = I1 * I2
I_TOTAL = I_FIXED * I_PLANET
N_DRUM = N_MOTOR / I_TOTAL
N2 = N_MOTOR / I1
N3 = N2 / I2
N_CARRIER = N_DRUM

T2 = T_MOTOR * I1 * ETA_GEAR
T3 = T2 * I2 * ETA_GEAR
T_DRUM = T3 * I_PLANET * ETA_PLANET * ETA_SHAFT_BRG

# 齿轮几何
D1 = MN1 * Z1 / math.cos(rad(BETA1_DEG))
D2 = MN1 * Z2 / math.cos(rad(BETA1_DEG))
A1 = (D1 + D2) / 2.0
D3 = MN2 * Z3 / math.cos(rad(BETA2_DEG))
D4 = MN2 * Z4 / math.cos(rad(BETA2_DEG))
A2 = (D3 + D4) / 2.0
DS = MP * ZS
DP = MP * ZP
DR = MP * ZR
AP = (DS + DP) / 2.0

# 切向力
FT1 = 2.0 * T_MOTOR * 1000.0 / D1
FT2 = 2.0 * T2 * 1000.0 / D3
FT_SUN_TOTAL = 2.0 * T3 * 1000.0 / DS
LOAD_SHARE = 1.15
FT_PLANET_DESIGN = FT_SUN_TOTAL / N_PLANET * LOAD_SHARE

# 轴向力
FA1 = FT1 * math.tan(rad(BETA1_DEG))
FA2 = FT2 * math.tan(rad(BETA2_DEG))

# 圆周速度
V1 = math.pi * D1 * N_MOTOR / 60000.0
V2 = math.pi * D3 * N2 / 60000.0
V_DRUM_TIP = math.pi * DRUM_D * N_DRUM / 60.0


# ---------------------------------------------------------------------------
# 3. 齿轮强度（ISO 6336 简化）
# ---------------------------------------------------------------------------
def contact_stress(ft: float, b: float, d1: float, u: float) -> float:
    term = ft / (b * d1) * (u + 1.0) / u
    kv = math.sqrt(KA * KV * KHB * KHA)
    return ZE * ZH * ZEPS * math.sqrt(term) * kv


def bending_stress(ft: float, b: float, mn: float, yf: float) -> float:
    k = KA * KV * KFB * KFA
    return ft / (b * mn) * yf * YEPS * k


SH1 = contact_stress(FT1, B1, D1, I1)
SF1 = bending_stress(FT1, B1, MN1, YF1)
SH2 = contact_stress(FT2, B3, D3, I2)
SF2 = bending_stress(FT2, B3, MN2, YF1)
SH_P = contact_stress(FT_PLANET_DESIGN, BS, DS, ZR / ZS)
SF_P = bending_stress(FT_PLANET_DESIGN, BS, MP, YF1)


# ---------------------------------------------------------------------------
# 4. 轴与轴承
# ---------------------------------------------------------------------------
TAU_ALLOW = 35.0  # MPa, 40Cr 调质
D_INPUT_MIN = (16.0 * T_MOTOR * 1000.0 / (math.pi * TAU_ALLOW)) ** (1.0 / 3.0)
D_INT_MIN = (16.0 * T2 * 1000.0 / (math.pi * TAU_ALLOW)) ** (1.0 / 3.0)
D_CARRIER_MIN = (16.0 * T3 * 1000.0 / (math.pi * 40.0)) ** (1.0 / 3.0)

# 输入轴：跨距 240 mm，齿轮居中
L_IN = 240.0
FR1 = FT1 * math.tan(rad(20.0)) / math.cos(rad(BETA1_DEG))
M_IN = math.sqrt((FT1 * L_IN / 4.0) ** 2 + (FR1 * L_IN / 4.0) ** 2) / 1e6  # kN*m
D_IN_BRG = 110.0
SIG_IN = 32.0 * M_IN * 1e6 / (math.pi * D_IN_BRG ** 3)
TAU_IN = 16.0 * T_MOTOR * 1000.0 / (math.pi * D_IN_BRG ** 3)
SEQ_IN = math.sqrt(SIG_IN ** 2 + 3.0 * TAU_IN ** 2)

# 中间轴：跨距 320 mm，两齿轮同向受载的偏保守组合
L_INT = 320.0
X2, X3 = 100.0, 220.0
R1I = (FT2 * (L_INT - X2) + FT2 * (L_INT - X3)) / L_INT  # 占位，实际用 FT1/FT2
R1I = (FT1 * (L_INT - X2) + FT2 * (L_INT - X3)) / L_INT
R2I = FT1 + FT2 - R1I
M_INT = max(R1I * X2, R2I * (L_INT - X3)) / 1e6  # kN*m
D_INT_BRG = 130.0
SIG_INT = 32.0 * M_INT * 1e6 / (math.pi * D_INT_BRG ** 3)
TAU_INT = 16.0 * T2 * 1000.0 / (math.pi * D_INT_BRG ** 3)
SEQ_INT = math.sqrt(SIG_INT ** 2 + 3.0 * TAU_INT ** 2)

# 滚筒主轴：悬臂 250 mm
L_DRUM_ARM = 250.0
FT_DRUM = T_DRUM * 1000.0 / (DRUM_D / 2.0 * 1000.0)
M_DRUM = FT_DRUM * L_DRUM_ARM / 1e6  # kN*m
D_DRUM_SHAFT = 240.0
SIG_DRUM = 32.0 * M_DRUM * 1e6 / (math.pi * D_DRUM_SHAFT ** 3)
TAU_DRUM = 16.0 * T_DRUM * 1000.0 / (math.pi * D_DRUM_SHAFT ** 3)
SEQ_DRUM = math.sqrt(SIG_DRUM ** 2 + 3.0 * TAU_DRUM ** 2)


def bearing_life(c_kN: float, p_kN: float, n_rpm: float, exponent: float = 3.0) -> float:
    if p_kN <= 0:
        return float("inf")
    return (c_kN / p_kN) ** exponent * 1e6 / (60.0 * n_rpm)


# 轴承当量动载荷
FR_IN = FT1 / 2.0 / 1000.0  # kN
P_IN_NU = FR_IN
P_IN_BALL = 0.56 * FR_IN + 1.5 * FA1 / 1000.0
L_IN_NU = bearing_life(275.0, P_IN_NU, N_MOTOR, 10 / 3)
L_IN_BALL = bearing_life(200.0, P_IN_BALL, N_MOTOR, 3.0)

FR_INT = max(R1I, R2I) / 1000.0
P_INT_NU = FR_INT
P_INT_BALL = 0.56 * FR_INT + 1.5 * FA2 / 1000.0
L_INT_NU = bearing_life(380.0, P_INT_NU, N2, 10 / 3)
L_INT_BALL = bearing_life(400.0, P_INT_BALL, N2, 3.0)

N_PLANET_REL = abs((N3 - N_CARRIER) * ZS / ZP)
P_PLANET_BRG = FT_PLANET_DESIGN / 2.0 / 1000.0
L_PLANET = bearing_life(190.0, P_PLANET_BRG, N_PLANET_REL, 10 / 3)

P_DRUM_BRG = FT_DRUM / 1000.0
L_DRUM_BRG = bearing_life(1120.0, P_DRUM_BRG, N_DRUM, 10 / 3)


# ---------------------------------------------------------------------------
# 5. 键、花键、滚筒与发热
# ---------------------------------------------------------------------------
KEY_IN = dict(d=90.0, b=25.0, h=14.0, l=80.0, T=T_MOTOR)
KEY_INT = dict(d=120.0, b=32.0, h=18.0, l=100.0, T=T2)
KEY_IN_PRESS = 4.0 * KEY_IN["T"] * 1000.0 / (KEY_IN["d"] * KEY_IN["h"] * KEY_IN["l"])
KEY_INT_PRESS = 4.0 * KEY_INT["T"] * 1000.0 / (KEY_INT["d"] * KEY_INT["h"] * KEY_INT["l"])

SPLINE_M, SPLINE_Z, SPLINE_L = 6.0, 42, 120.0
SPLINE_D = SPLINE_M * SPLINE_Z
SPLINE_H = 0.8 * SPLINE_M
SPLINE_PRESS = 2.0 * T_DRUM * 1000.0 / (SPLINE_D * SPLINE_H * SPLINE_L * SPLINE_Z * 0.75)

P_LOSS = P_MOTOR * (1.0 - ETA_TOTAL)
OIL_FLOW = 40.0  # L/min
OIL_DT = 12.0    # K
OIL_HEAT = 900.0 * OIL_FLOW / 60000.0 * 2.0 * OIL_DT  # kW

PICK_AVG = FT_DRUM / PICK_CONTACT / 1000.0  # kN
PICK_PEAK = 1.5 * PICK_AVG
PICK_SHANK_D = 40.0
PICK_OVERHANG = 85.0
PICK_W = math.pi * PICK_SHANK_D ** 3 / 32.0
PICK_SIG = PICK_PEAK * 1000.0 * PICK_OVERHANG / PICK_W

PROD_RATE = 60.0 * 4.5 * CUTTING_H * DRUM_B * COAL_DENSITY
SPEC_ENERGY = 0.65
P_CUT_REQ = PROD_RATE * SPEC_ENERGY
P_MARGIN = P_MOTOR / P_CUT_REQ

# 调高油缸：重力矩与截割反力矩共同作用，动载系数 1.3
UNIT_MASS = 6800.0
CG_ARM = 1.25
CYL_ARM = 0.48
FT_ARM = 0.43
G_WEIGHT = UNIT_MASS * 9.81 / 1000.0  # kN
LIFT_MOMENT = G_WEIGHT * CG_ARM + FT_DRUM / 1000.0 * FT_ARM  # kN*m
LIFT_FORCE = LIFT_MOMENT / CYL_ARM
LIFT_FORCE_DESIGN = 1.3 * LIFT_FORCE
CYL_D = 125.0
CYL_P = 25.0
CYL_FORCE_EACH = CYL_P * math.pi * (CYL_D / 1000.0) ** 2 / 4.0 * 1000.0  # kN
CYL_FORCE_TOTAL = 2.0 * CYL_FORCE_EACH

# 铰点销轴
PIN_D = 180.0
PIN_FORCE = LIFT_FORCE_DESIGN
PIN_TAU = PIN_FORCE * 1000.0 / (2.0 * math.pi * (PIN_D / 2000.0) ** 2) / 1e6
PIN_M = PIN_FORCE * 0.12
PIN_W = math.pi * PIN_D ** 3 / 32.0
PIN_SIG = PIN_M * 1e6 / PIN_W


# ---------------------------------------------------------------------------
# 6. 结果汇总
# ---------------------------------------------------------------------------
def build_results() -> dict:
    return {
        "design_input": {
            "model": "MG330/730-WD",
            "motor_power_kW": P_MOTOR,
            "motor_speed_rpm": N_MOTOR,
            "voltage_V": U_MOTOR,
            "drum_diameter_mm": DRUM_D * 1000,
            "drum_width_mm": DRUM_B * 1000,
            "cutting_height_m": CUTTING_H,
            "pick_count": PICK_COUNT,
        },
        "kinematics": {
            "motor_torque_Nm": T_MOTOR,
            "i1": I1,
            "i2": I2,
            "i_planet": I_PLANET,
            "i_fixed": I_FIXED,
            "i_total": I_TOTAL,
            "n_drum_rpm": N_DRUM,
            "n2_rpm": N2,
            "n3_rpm": N3,
            "T2_Nm": T2,
            "T3_Nm": T3,
            "T_drum_Nm": T_DRUM,
            "eta_total": ETA_TOTAL,
            "drum_tip_speed_mps": V_DRUM_TIP,
        },
        "gears": {
            "stage1": {
                "z1": Z1, "z2": Z2, "mn": MN1, "beta_deg": BETA1_DEG,
                "d1_mm": D1, "d2_mm": D2, "a_mm": A1, "b_mm": B1,
                "Ft_N": FT1, "Fa_N": FA1, "v_mps": V1,
                "sigma_H_MPa": SH1, "sigma_F_MPa": SF1,
                "S_H": SIGMA_HP / SH1, "S_F": SIGMA_FP / SF1,
            },
            "stage2": {
                "z3": Z3, "z4": Z4, "mn": MN2, "beta_deg": BETA2_DEG,
                "d3_mm": D3, "d4_mm": D4, "a_mm": A2, "b_mm": B3,
                "Ft_N": FT2, "Fa_N": FA2, "v_mps": V2,
                "sigma_H_MPa": SH2, "sigma_F_MPa": SF2,
                "S_H": SIGMA_HP / SH2, "S_F": SIGMA_FP / SF2,
            },
            "planet": {
                "zs": ZS, "zp": ZP, "zr": ZR, "m": MP,
                "ds_mm": DS, "dp_mm": DP, "dr_mm": DR, "a_mm": AP,
                "Ft_total_N": FT_SUN_TOTAL, "Ft_design_N": FT_PLANET_DESIGN,
                "sigma_H_MPa": SH_P, "sigma_F_MPa": SF_P,
                "S_H": SIGMA_HP / SH_P, "S_F": SIGMA_FP / SF_P,
            },
        },
        "shafts": {
            "d_input_min_mm": D_INPUT_MIN,
            "d_int_min_mm": D_INT_MIN,
            "d_carrier_min_mm": D_CARRIER_MIN,
            "input": {"d_mm": D_IN_BRG, "M_kNm": M_IN, "sigma_b_MPa": SIG_IN,
                       "tau_MPa": TAU_IN, "sigma_e_MPa": SEQ_IN},
            "intermediate": {"d_mm": D_INT_BRG, "M_kNm": M_INT, "sigma_b_MPa": SIG_INT,
                              "tau_MPa": TAU_INT, "sigma_e_MPa": SEQ_INT},
            "drum": {"d_mm": D_DRUM_SHAFT, "M_kNm": M_DRUM, "sigma_b_MPa": SIG_DRUM,
                     "tau_MPa": TAU_DRUM, "sigma_e_MPa": SEQ_DRUM},
        },
        "bearings": {
            "input_NU222": {"C_kN": 275, "P_kN": P_IN_NU, "n_rpm": N_MOTOR,
                             "L10h": L_IN_NU},
            "input_6222": {"C_kN": 200, "P_kN": P_IN_BALL, "n_rpm": N_MOTOR,
                            "L10h": L_IN_BALL},
            "int_NU226": {"C_kN": 380, "P_kN": P_INT_NU, "n_rpm": N2,
                           "L10h": L_INT_NU},
            "int_6326": {"C_kN": 400, "P_kN": P_INT_BALL, "n_rpm": N2,
                          "L10h": L_INT_BALL},
            "planet_NU2214": {"C_kN": 190, "P_kN": P_PLANET_BRG, "n_rpm": N_PLANET_REL,
                               "L10h": L_PLANET},
            "drum_23048": {"C_kN": 1120, "P_kN": P_DRUM_BRG, "n_rpm": N_DRUM,
                            "L10h": L_DRUM_BRG},
        },
        "connections": {
            "key_input_MPa": KEY_IN_PRESS,
            "key_intermediate_MPa": KEY_INT_PRESS,
            "spline_MPa": SPLINE_PRESS,
        },
        "drum": {
            "Ft_kN": FT_DRUM / 1000.0,
            "pick_avg_kN": PICK_AVG,
            "pick_peak_kN": PICK_PEAK,
            "pick_sigma_MPa": PICK_SIG,
            "production_tph": PROD_RATE,
            "power_required_kW": P_CUT_REQ,
            "power_margin": P_MARGIN,
        },
        "thermal": {
            "loss_kW": P_LOSS,
            "oil_flow_Lmin": OIL_FLOW,
            "oil_dt_K": OIL_DT,
            "oil_heat_kW": OIL_HEAT,
        },
        "lifting": {
            "unit_mass_kg": UNIT_MASS,
            "moment_kNm": LIFT_MOMENT,
            "force_kN": LIFT_FORCE,
            "design_force_kN": LIFT_FORCE_DESIGN,
            "cyl_force_each_kN": CYL_FORCE_EACH,
            "cyl_force_total_kN": CYL_FORCE_TOTAL,
        },
        "pin": {
            "d_mm": PIN_D,
            "tau_MPa": PIN_TAU,
            "sigma_MPa": PIN_SIG,
        },
    }


def print_summary(r: dict) -> None:
    k = r["kinematics"]
    print("=" * 66)
    print("MG330/730-WD 截割部设计计算结果")
    print("=" * 66)
    print(f"电机转矩        T0 = {k['motor_torque_Nm']:.1f} N·m")
    print(f"总传动比        i  = {k['i_total']:.4f}")
    print(f"滚筒转速        n  = {k['n_drum_rpm']:.2f} r/min")
    print(f"滚筒转矩        T  = {k['T_drum_Nm']/1000:.2f} kN·m")
    print(f"总效率          η  = {k['eta_total']:.4f}")
    print(f"截割速度        v  = {k['drum_tip_speed_mps']:.3f} m/s")
    print("-" * 66)
    for name, g in r["gears"].items():
        print(f"{name:7s} σH={g['sigma_H_MPa']:7.1f} MPa  "
              f"σF={g['sigma_F_MPa']:6.1f} MPa  "
              f"SH={g['S_H']:.2f}  SF={g['S_F']:.2f}")
    print("-" * 66)
    for name, b in r["bearings"].items():
        print(f"{name:15s} P={b['P_kN']:7.2f} kN  L10h={b['L10h']:10.0f} h")
    print("-" * 66)
    print(f"滚筒切向力      Ft = {r['drum']['Ft_kN']:.2f} kN")
    print(f"单齿平均/峰值   {r['drum']['pick_avg_kN']:.2f} / "
          f"{r['drum']['pick_peak_kN']:.2f} kN")
    print(f"截齿弯曲应力    {r['drum']['pick_sigma_MPa']:.1f} MPa")
    print(f"理论生产率      {r['drum']['production_tph']:.1f} t/h")
    print(f"截割功率需求    {r['drum']['power_required_kW']:.1f} kW "
          f"(余量 {r['drum']['power_margin']:.2f})")
    print(f"发热损失        {r['thermal']['loss_kW']:.2f} kW")
    print(f"调高油缸总推力  {r['lifting']['cyl_force_total_kN']:.1f} kN")
    print("=" * 66)


def export(r: dict, out_dir: Path) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    with open(out_dir / "design_results.json", "w", encoding="utf-8") as f:
        json.dump(r, f, ensure_ascii=False, indent=2)

    rows = [
        ("总传动比", "i", f"{r['kinematics']['i_total']:.4f}", "-"),
        ("滚筒转速", "n", f"{r['kinematics']['n_drum_rpm']:.2f}", "r/min"),
        ("滚筒转矩", "T", f"{r['kinematics']['T_drum_Nm']/1000:.2f}", "kN·m"),
        ("第一级接触应力", "σH1", f"{r['gears']['stage1']['sigma_H_MPa']:.1f}", "MPa"),
        ("第一级弯曲应力", "σF1", f"{r['gears']['stage1']['sigma_F_MPa']:.1f}", "MPa"),
        ("第二级接触应力", "σH2", f"{r['gears']['stage2']['sigma_H_MPa']:.1f}", "MPa"),
        ("第二级弯曲应力", "σF2", f"{r['gears']['stage2']['sigma_F_MPa']:.1f}", "MPa"),
        ("行星级接触应力", "σHp", f"{r['gears']['planet']['sigma_H_MPa']:.1f}", "MPa"),
        ("行星级弯曲应力", "σFp", f"{r['gears']['planet']['sigma_F_MPa']:.1f}", "MPa"),
        ("输入轴相当应力", "σe1", f"{r['shafts']['input']['sigma_e_MPa']:.1f}", "MPa"),
        ("中间轴相当应力", "σe2", f"{r['shafts']['intermediate']['sigma_e_MPa']:.1f}", "MPa"),
        ("滚筒轴相当应力", "σe3", f"{r['shafts']['drum']['sigma_e_MPa']:.1f}", "MPa"),
        ("截齿峰值弯曲应力", "σp", f"{r['drum']['pick_sigma_MPa']:.1f}", "MPa"),
    ]
    with open(out_dir / "calculation_summary.csv", "w", encoding="utf-8-sig", newline="") as f:
        w = csv.writer(f)
        w.writerow(["项目", "符号", "数值", "单位"])
        w.writerows(rows)


if __name__ == "__main__":
    results = build_results()
    print_summary(results)
    export(results, Path(__file__).resolve().parent / "output")
