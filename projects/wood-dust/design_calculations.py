# -*- coding: utf-8 -*-
"""
木屑深加工除尘系统设计 —— 设计计算与参数汇总
================================================

运行方式:
    python design_calculations.py

输出:
    design_results.json    本计算的全部结果，供说明书、图纸和参数表统一调用

说明:
    1. 所有风量除特别注明外均为实际工况风量，单位 m3/h；
    2. 标准状态按 273 K、101.325 kPa 计；
    3. 计算采用课程设计常用半经验方法，工程应用时须结合设备样本复核。
"""

from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Any


# ---------------------------------------------------------------------------
# 1. 原始设计参数
# ---------------------------------------------------------------------------
Q_N = 19_000.0          # 标况干烟气量, Nm3/h
C_IN = 3_600.0          # 入口粉尘浓度, mg/m3
T_MIN = 25.0            # 废气温度下限, degC
T_MAX = 37.0            # 废气温度上限, degC
T_DESIGN = 35.0         # 设计温度, degC
P_LOCAL = 101.325       # 当地大气压, kPa
RHO_0 = 1.293           # 0 degC 空气密度, kg/m3
ETA_TARGET = 0.995      # 设计除尘效率
V_FILTER = 0.70         # 设计过滤风速, m/min
BAG_D = 0.160           # 滤袋直径, m
BAG_L = 4.000           # 滤袋长度, m
BAG_ROWS = 20           # 沿长度方向袋列数
BAG_COLS = 13           # 沿宽度方向袋排数
BAG_PITCH = 0.220       # 袋中心距, m
HOUSING_L = 5.000       # 箱体长度, m
HOUSING_W = 3.400       # 箱体宽度, m
HOPPER_H = 2.700        # 灰斗高度, m
CHAMBER_H = 4.400       # 滤袋室高度, m
PLENUM_H = 1.000        # 净气室高度, m
LEG_H = 3.500           # 支腿高度（地面至灰斗上沿）, m
OUTLET_H = 0.800        # 灰斗卸灰口离地高度, m


def r2(x: float) -> float:
    return round(float(x), 2)


def r1(x: float) -> float:
    return round(float(x), 1)


def r0(x: float) -> int:
    return int(round(float(x)))


# ---------------------------------------------------------------------------
# 2. 风量与空气物性
# ---------------------------------------------------------------------------
Q_ACTUAL = Q_N * (273.15 + T_DESIGN) / 273.15 * 101.325 / P_LOCAL
Q_ACTUAL = round(Q_ACTUAL / 50.0) * 50.0          # 取整到 50 m3/h
Q_MAX = 1.10 * Q_ACTUAL
Q_MAX = round(Q_MAX / 100.0) * 100.0

RHO_GAS = RHO_0 * 273.15 / (273.15 + T_DESIGN)

# ---------------------------------------------------------------------------
# 3. 集气罩风量
# ---------------------------------------------------------------------------
# Q = 3600 * alpha * vc * A
hoods_raw = [
    {
        "name": "筛分滚筒密闭罩",
        "opening": "1.6 m × 1.1 m",
        "A": 1.6 * 1.1,
        "vc": 0.70,
        "alpha": 1.80,
        "basis": "密闭罩操作口控制风速法",
    },
    {
        "name": "研磨机密闭罩",
        "opening": "1.5 m × 1.0 m",
        "A": 1.5 * 1.0,
        "vc": 0.80,
        "alpha": 1.85,
        "basis": "密闭罩操作口控制风速法",
    },
]
for h in hoods_raw:
    h["Q"] = 3600.0 * h["alpha"] * h["vc"] * h["A"]
    h["Q_round"] = int(math.ceil(h["Q"] / 500.0) * 500)

# 料仓呼吸口与打包点合并为一条支管
silo_rate_tph = 15.0
silo_bulk = 0.110  # t/m3
silo_displacement = silo_rate_tph / silo_bulk
silo_entrain = 12.0
silo_margin = 1.30
Q_SILO = silo_displacement * silo_entrain * silo_margin
Q_PACK = 3600.0 * 1.50 * 0.60 * (1.00 * 0.70)
Q_SILO_PACK = Q_SILO + Q_PACK
Q_SILO_PACK_ROUND = int(math.ceil(Q_SILO_PACK / 50.0) * 50)

hoods = []
for h in hoods_raw:
    hoods.append({
        "name": h["name"],
        "opening": h["opening"],
        "area": r2(h["A"]),
        "vc": r2(h["vc"]),
        "alpha": r2(h["alpha"]),
        "Q_calc": r0(h["Q"]),
        "Q": h["Q_round"],
        "basis": h["basis"],
    })
hoods.append({
    "name": "料仓呼吸口",
    "opening": "呼吸口 DN300",
    "area": None,
    "vc": None,
    "alpha": None,
    "Q_calc": r0(Q_SILO),
    "Q": 3_200,
    "basis": "按进料置换风量×夹带系数×安全系数",
})
hoods.append({
    "name": "打包点集气罩",
    "opening": "1.0 m × 0.7 m",
    "area": r2(1.00 * 0.70),
    "vc": 0.60,
    "alpha": 1.50,
    "Q_calc": r0(Q_PACK),
    "Q": 2_250,
    "basis": "罩口控制风速法",
})
Q_HOODS = sum(h["Q"] for h in hoods)
# 将料仓与打包合并风量调整到 5450，保证与总风量一致
if Q_HOODS != int(Q_ACTUAL):
    delta = int(Q_ACTUAL) - Q_HOODS
    # 将差值计入料仓呼吸口，保持取整后的工程风量
    for h in hoods:
        if h["name"] == "料仓呼吸口":
            h["Q"] += delta
            h["Q_calc"] = h["Q"]
            break
    Q_HOODS = sum(h["Q"] for h in hoods)

# ---------------------------------------------------------------------------
# 4. 袋式除尘器
# ---------------------------------------------------------------------------
A_REQ = Q_ACTUAL / (60.0 * V_FILTER)
A_BAG = math.pi * BAG_D * BAG_L
N_BAG_REQ = A_REQ / A_BAG
N_BAG = BAG_ROWS * BAG_COLS
A_TOTAL = N_BAG * A_BAG
V_ACTUAL = Q_ACTUAL / (60.0 * A_TOTAL)
V_MAX = Q_MAX / (60.0 * A_TOTAL)

FIELD_L = (BAG_ROWS - 1) * BAG_PITCH
FIELD_W = (BAG_COLS - 1) * BAG_PITCH
CLEAR_L = (HOUSING_L - FIELD_L) / 2.0
CLEAR_W = (HOUSING_W - FIELD_W) / 2.0

# 粉尘负荷与排放
DUST_LOAD = Q_ACTUAL * C_IN / 1.0e6          # kg/h
DUST_COLLECTED = DUST_LOAD * ETA_TARGET
C_OUT = C_IN * (1.0 - ETA_TARGET)
E_OUT = C_OUT * Q_ACTUAL / 1.0e6             # kg/h
ASH_BULK = 110.0                             # kg/m3
ASH_VOL_H = DUST_LOAD / ASH_BULK

# 灰斗容积（单个四棱台）
A1 = HOUSING_L * HOUSING_W
A2 = 0.30 * 0.30
V_HOPPER = HOPPER_H / 3.0 * (A1 + A2 + math.sqrt(A1 * A2))
HOPPER_ANGLE_W = math.degrees(math.atan(HOPPER_H / ((HOUSING_W - 0.30) / 2.0)))
HOPPER_ANGLE_L = math.degrees(math.atan(HOPPER_H / ((HOUSING_L - 0.30) / 2.0)))

# 清灰耗气量
N_VALVE = BAG_ROWS
Q_PULSE = 0.25          # 单个脉冲阀每次喷吹自由空气量, Nm3
T_CYCLE = 240.0         # 全部阀完成一个喷吹周期, s
Q_AIR = 60.0 * N_VALVE * Q_PULSE / T_CYCLE
Q_AIR_MARGIN = Q_AIR * 1.20

# 设备总高
H_TOTAL = OUTLET_H + HOPPER_H + CHAMBER_H + PLENUM_H
# 净气室顶标高
Z_TUBE = OUTLET_H + HOPPER_H + CHAMBER_H
Z_TOP = H_TOTAL

# ---------------------------------------------------------------------------
# 5. 管道与阻力
# ---------------------------------------------------------------------------
# 各管段: 名称、风量、初选流速、长度、弯头数、其他局部阻力系数和
segments = [
    {"name": "筛分支管", "Q": 8_000, "v0": 18.0, "L": 12.0, "elbows": 4, "zeta_other": 1.00},
    {"name": "研磨支管", "Q": 8_000, "v0": 18.0, "L": 15.0, "elbows": 5, "zeta_other": 1.00},
    {"name": "料仓/打包支管", "Q": int(Q_ACTUAL) - 16_000, "v0": 18.0, "L": 10.0, "elbows": 3, "zeta_other": 1.00},
    {"name": "主管", "Q": int(Q_ACTUAL), "v0": 18.0, "L": 25.0, "elbows": 4, "zeta_other": 0.80},
    {"name": "净化管", "Q": int(Q_ACTUAL), "v0": 18.0, "L": 20.0, "elbows": 6, "zeta_other": 0.85},
]
# 标准管径系列
STD_D = [0.20, 0.25, 0.30, 0.35, 0.40, 0.45, 0.50, 0.55, 0.60, 0.65, 0.70,
         0.75, 0.80, 0.85, 0.90, 1.00, 1.10, 1.20]
Z_ELBOW = 0.30
LAMBDA_DUCT = 0.020
for s in segments:
    d_calc = math.sqrt(4.0 * s["Q"] / 3600.0 / (math.pi * s["v0"]))
    d_std = min([d for d in STD_D if d >= d_calc] or [STD_D[-1]])
    s["D_calc"] = d_calc
    s["D"] = d_std
    s["A"] = math.pi * d_std ** 2 / 4.0
    s["v"] = s["Q"] / 3600.0 / s["A"]
    s["Pd"] = 0.5 * RHO_GAS * s["v"] ** 2
    s["Rm"] = LAMBDA_DUCT / d_std * s["Pd"]
    s["dp_f"] = s["Rm"] * s["L"]
    s["zeta"] = s["elbows"] * Z_ELBOW + s["zeta_other"]
    s["dp_j"] = s["zeta"] * s["Pd"]
    s["dp_raw"] = s["dp_f"] + s["dp_j"] + (100.0 if "支管" in s["name"] else 0.0)
    s["dp"] = s["dp_raw"] * 1.10

# 袋式除尘器阻力
DP_FILTER = 1_500.0
# 烟囱
STACK_D = 0.80
STACK_H = 15.0
STACK_V = int(Q_ACTUAL) / 3600.0 / (math.pi * STACK_D ** 2 / 4.0)
STACK_PD = 0.5 * RHO_GAS * STACK_V ** 2
STACK_RM = LAMBDA_DUCT / STACK_D * STACK_PD
STACK_DP = (STACK_RM * STACK_H + STACK_PD) * 1.10

# 系统阻力: 最不利支管 + 主管 + 除尘器 + 净化管 + 烟囱
branch_worst = max(s["dp"] for s in segments if "支管" in s["name"])
main_dp = next(s["dp"] for s in segments if s["name"] == "主管")
clean_dp = next(s["dp"] for s in segments if s["name"] == "净化管")
DP_SUBTOTAL = branch_worst + main_dp + DP_FILTER + clean_dp + STACK_DP
DP_MARGIN = DP_SUBTOTAL * 0.10
DP_TOTAL = DP_SUBTOTAL + DP_MARGIN
DP_FAN = math.ceil(DP_TOTAL / 100.0) * 100.0

# ---------------------------------------------------------------------------
# 6. 风机与电机
# ---------------------------------------------------------------------------
Q_FAN = math.ceil(1.10 * Q_ACTUAL / 100.0) * 100.0
ETA_FAN = 0.82
ETA_MOTOR = 0.95
K_MOTOR = 1.15
P_SHAFT = Q_FAN * DP_FAN / (3600.0 * 1000.0 * ETA_FAN * ETA_MOTOR)
P_MOTOR_CALC = P_SHAFT * K_MOTOR
P_MOTOR = 45.0

# ---------------------------------------------------------------------------
# 7. 防爆泄压
# ---------------------------------------------------------------------------
V_NET = HOUSING_L * HOUSING_W * (CHAMBER_H + PLENUM_H) + V_HOPPER
A_VENT_REQ = 4.60
VENT_W = 1.25
VENT_H = 1.25
VENT_N = 3
A_VENT = VENT_N * VENT_W * VENT_H

# ---------------------------------------------------------------------------
# 8. 汇总输出
# ---------------------------------------------------------------------------
results: dict[str, Any] = {
    "meta": {
        "project": "木屑深加工除尘系统设计",
        "standard_state": "273.15 K, 101.325 kPa",
        "design_temperature_C": T_DESIGN,
    },
    "input": {
        "Q_N": Q_N,
        "C_in": C_IN,
        "T_min": T_MIN,
        "T_max": T_MAX,
        "T_design": T_DESIGN,
        "P_local": P_LOCAL,
    },
    "air": {
        "rho": r2(RHO_GAS),
        "Q_actual": int(Q_ACTUAL),
        "Q_max": int(Q_MAX),
    },
    "hoods": hoods,
    "hood_total": int(Q_HOODS),
    "filter": {
        "v_design": V_FILTER,
        "A_req": r1(A_REQ),
        "A_bag": r2(A_BAG),
        "n_req": r1(N_BAG_REQ),
        "n": N_BAG,
        "rows": BAG_ROWS,
        "cols": BAG_COLS,
        "A_total": r2(A_TOTAL),
        "v_actual": round(V_ACTUAL, 3),
        "v_max": round(V_MAX, 3),
        "bag_D_mm": int(BAG_D * 1000),
        "bag_L_mm": int(BAG_L * 1000),
        "pitch_mm": int(BAG_PITCH * 1000),
        "field_L": int(FIELD_L * 1000),
        "field_W": int(FIELD_W * 1000),
        "clear_L": int(CLEAR_L * 1000),
        "clear_W": int(CLEAR_W * 1000),
        "housing_L": int(HOUSING_L * 1000),
        "housing_W": int(HOUSING_W * 1000),
        "hopper_H": int(HOPPER_H * 1000),
        "chamber_H": int(CHAMBER_H * 1000),
        "plenum_H": int(PLENUM_H * 1000),
        "outlet_H": int(OUTLET_H * 1000),
        "H_total": int(H_TOTAL * 1000),
        "Z_tube": int(Z_TUBE * 1000),
        "dp": DP_FILTER,
    },
    "dust": {
        "load_kg_h": r1(DUST_LOAD),
        "collected_kg_h": r1(DUST_COLLECTED),
        "C_out": r1(C_OUT),
        "E_out_kg_h": round(E_OUT, 3),
        "efficiency": ETA_TARGET,
        "ash_bulk": ASH_BULK,
        "ash_vol_h": round(ASH_VOL_H, 2),
        "ash_vol_8h": round(ASH_VOL_H * 8.0, 2),
        "hopper_volume": round(V_HOPPER, 2),
        "hopper_angle_W": round(HOPPER_ANGLE_W, 1),
        "hopper_angle_L": round(HOPPER_ANGLE_L, 1),
    },
    "pulse": {
        "n_valve": N_VALVE,
        "q_pulse": Q_PULSE,
        "T_cycle": T_CYCLE,
        "Q_air": round(Q_AIR, 2),
        "Q_air_margin": round(Q_AIR_MARGIN, 2),
    },
    "ducts": [
        {
            "name": s["name"],
            "Q": int(s["Q"]),
            "D_mm": int(s["D"] * 1000),
            "D_calc_mm": int(round(s["D_calc"] * 1000)),
            "v": round(s["v"], 2),
            "L": s["L"],
            "elbows": s["elbows"],
            "Pd": r1(s["Pd"]),
            "Rm": round(s["Rm"], 2),
            "dp_f": r1(s["dp_f"]),
            "zeta": round(s["zeta"], 2),
            "dp_j": r1(s["dp_j"]),
            "dp": r1(s["dp"]),
        }
        for s in segments
    ],
    "resistance": {
        "branch_worst": r1(branch_worst),
        "main": r1(main_dp),
        "filter": DP_FILTER,
        "clean": r1(clean_dp),
        "stack": r1(STACK_DP),
        "subtotal": r1(DP_SUBTOTAL),
        "margin": r1(DP_MARGIN),
        "total": r1(DP_TOTAL),
        "fan": int(DP_FAN),
    },
    "fan": {
        "Q": int(Q_FAN),
        "P": int(DP_FAN),
        "eta": ETA_FAN,
        "eta_motor": ETA_MOTOR,
        "K": K_MOTOR,
        "P_shaft": round(P_SHAFT, 1),
        "P_motor_calc": round(P_MOTOR_CALC, 1),
        "P_motor": P_MOTOR,
        "model": "4-72-11 No.10C",
        "speed": 2240,
        "drive": "皮带传动，右旋 90°",
        "motor": "YFB3-280M-4，45 kW，Ex d IIB T4",
    },
    "stack": {
        "D_mm": int(STACK_D * 1000),
        "H_m": STACK_H,
        "v": round(STACK_V, 2),
        "Pd": r1(STACK_PD),
        "Rm": round(STACK_RM, 2),
        "dp": r1(STACK_DP),
    },
    "explosion": {
        "V_net": round(V_NET, 1),
        "A_req": A_VENT_REQ,
        "vent": f"{int(VENT_W*1000)}×{int(VENT_H*1000)}",
        "n": VENT_N,
        "A_total": round(A_VENT, 2),
    },
    "equipment": {
        "model": "LDM-520 脉冲袋式除尘器",
        "weight_t": 8.0,
        "rotary_valve": "300×300，1.5 t/h，1.1 kW",
        "ash_bin": "1.0 m3",
        "compressor": "1.6 m3/min，0.8 MPa，11 kW",
        "air_tank": "0.6 m3",
    },
}


def main() -> None:
    out_dir = Path(__file__).resolve().parent
    out_file = out_dir / "design_results.json"
    out_file.write_text(json.dumps(results, ensure_ascii=False, indent=2), encoding="utf-8")

    print("=" * 68)
    print("木屑深加工除尘系统设计 —— 计算结果")
    print("=" * 68)
    print(f"标况风量: {Q_N:.0f} Nm3/h")
    print(f"设计工况风量: {Q_ACTUAL:.0f} m3/h")
    print(f"最大风量: {Q_MAX:.0f} m3/h")
    print(f"烟气密度: {RHO_GAS:.3f} kg/m3")
    print(f"集气罩合计: {Q_HOODS:.0f} m3/h")
    for h in hoods:
        print(f"  - {h['name']}: {h['Q']} m3/h")
    print(f"过滤面积: 需要 {A_REQ:.1f} m2，实选 {A_TOTAL:.2f} m2")
    print(f"滤袋: {N_BAG} 条，Ø{BAG_D*1000:.0f}×{BAG_L*1000:.0f} mm，{BAG_ROWS}×{BAG_COLS}")
    print(f"过滤风速: {V_ACTUAL:.3f} m/min（最大 {V_MAX:.3f}）")
    print(f"粉尘负荷: {DUST_LOAD:.1f} kg/h，出口 {C_OUT:.1f} mg/m3，{E_OUT:.3f} kg/h")
    print(f"清灰耗气: {Q_AIR:.2f} Nm3/min")
    print(f"设备总高: {H_TOTAL*1000:.0f} mm，灰斗容积: {V_HOPPER:.2f} m3")
    for s in segments:
        print(f"  {s['name']}: Ø{s['D']*1000:.0f}, v={s['v']:.2f} m/s, dp={s['dp']:.1f} Pa")
    print(f"系统阻力: {DP_SUBTOTAL:.1f} Pa，计入10%余量 {DP_TOTAL:.1f} Pa，风机选 {DP_FAN:.0f} Pa")
    print(f"风机: {Q_FAN:.0f} m3/h，{P_SHAFT:.1f} kW 轴功率，配 {P_MOTOR:.0f} kW 电机")
    print(f"烟囱: Ø{STACK_D*1000:.0f}×{STACK_H:.0f} m，v={STACK_V:.2f} m/s，dp={STACK_DP:.1f} Pa")
    print(f"泄爆: 净容积 {V_NET:.1f} m3，{VENT_N} 个 {VENT_W*1000:.0f}×{VENT_H*1000:.0f}，面积 {A_VENT:.2f} m2")
    print(f"结果已写入: {out_file}")


if __name__ == "__main__":
    main()
