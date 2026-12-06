# -*- coding: utf-8 -*-
"""均相液体机械搅拌夹套冷却反应器工艺与结构计算。

设计规模：年处理 12 万吨均相液体
运行制度：300 d/a，24 h/d
所有长度单位除注明外均为 m，压力为 MPa(g)，功率为 kW。
"""

from __future__ import annotations

import json
import math
from pathlib import Path
from typing import Any


# ----------------------------- 设计输入 -----------------------------
INPUT: dict[str, Any] = {
    "annual_capacity_t": 120_000.0,
    "operating_days": 300.0,
    "hours_per_day": 24.0,
    "reaction_temperature_C": 50.0,
    "residence_time_min": 15.0,
    "heat_duty_kW": 120.0,
    "rho": 950.0,                 # kg/m3
    "cp": 1050.0,                 # J/(kg.K)
    "lambda": 0.65,               # W/(m.K)
    "mu": 0.0275,                 # Pa.s
    "cooling_inlet_C": 20.0,
    "cooling_outlet_C": 30.0,
    "cooling_inlet_pressure_MPa": 0.30,
    "water_rho": 1000.0,
    "water_cp": 4180.0,
    "water_lambda": 0.60,
    "water_mu": 0.001,
    "D": 1.80,
    "H": 2.20,
    "impeller_d_ratio": 1.0 / 3.0,
    "impeller_speed_rpm": 150.0,
    "power_number": 5.0,
    "transmission_efficiency": 0.90,
    "seal_efficiency": 0.98,
    "motor_margin": 1.10,
    "jacket_gap": 0.050,
    "baffle_pitch": 0.080,
    "baffle_thickness": 0.004,
    "jacket_height": 1.95,
    "shell_thickness": 0.012,
    "jacket_thickness": 0.008,
    "design_pressure_inner": 0.25,
    "design_pressure_jacket": 0.35,
    "allowable_stress": 137.0,     # MPa, S30408 at <=100 C
    "weld_efficiency": 0.85,
    "corrosion_allowance": 1.0,    # mm
    "steel_negative_deviation": 0.3,  # mm
    "shaft_diameter": 0.080,
    "shaft_overhang": 2.00,
    "impeller_mass": 25.0,
    "steel_density": 7930.0,
    "steel_E": 193_000.0,          # MPa
}


def _round(value: float, ndigits: int = 4) -> float:
    return float(f"{value:.{ndigits}f}")


def calculate(inp: dict[str, Any] | None = None) -> dict[str, Any]:
    p = dict(INPUT)
    if inp:
        p.update(inp)

    # ---------- 1. 物料衡算与容积 ----------
    annual_hours = p["operating_days"] * p["hours_per_day"]
    mass_flow_kg_h = p["annual_capacity_t"] * 1000.0 / annual_hours
    mass_flow_kg_s = mass_flow_kg_h / 3600.0
    vol_flow_m3_h = mass_flow_kg_h / p["rho"]
    vol_flow_m3_s = vol_flow_m3_h / 3600.0
    residence_h = p["residence_time_min"] / 60.0
    working_volume = vol_flow_m3_h * residence_h

    D = p["D"]
    H = p["H"]
    nominal_volume = math.pi / 4.0 * D**2 * H
    fill_factor = working_volume / nominal_volume
    liquid_height = 4.0 * working_volume / (math.pi * D**2)
    actual_residence_min = working_volume / vol_flow_m3_h * 60.0

    # ---------- 2. 搅拌器 ----------
    d = D * p["impeller_d_ratio"]
    n = p["impeller_speed_rpm"] / 60.0
    tip_speed = math.pi * d * n
    Re = p["rho"] * n * d**2 / p["mu"]
    power_W = p["power_number"] * p["rho"] * n**3 * d**5
    power_kW = power_W / 1000.0
    power_per_volume = power_W / working_volume
    motor_power_calc = power_kW / (p["transmission_efficiency"] * p["seal_efficiency"]) * p["motor_margin"]
    motor_power_sel = 7.5 if motor_power_calc <= 7.5 else math.ceil(motor_power_calc / 1.5) * 1.5
    torque_Nm = 9550.0 * power_kW / p["impeller_speed_rpm"]
    shaft_power_kW = power_kW / (p["transmission_efficiency"] * p["seal_efficiency"])

    # ---------- 3. 夹套传热 ----------
    Q_W = p["heat_duty_kW"] * 1000.0
    dT_water = p["cooling_outlet_C"] - p["cooling_inlet_C"]
    cooling_mass_kg_s = Q_W / (p["water_cp"] * dT_water)
    cooling_vol_m3_h = cooling_mass_kg_s / p["water_rho"] * 3600.0
    dT1 = p["reaction_temperature_C"] - p["cooling_inlet_C"]
    dT2 = p["reaction_temperature_C"] - p["cooling_outlet_C"]
    lmtd = (dT1 - dT2) / math.log(dT1 / dT2)
    F_t = 1.0
    dT_m = F_t * lmtd

    Pr = p["cp"] * p["mu"] / p["lambda"]
    mu_wall = 0.032
    viscosity_correction = (p["mu"] / mu_wall) ** 0.14
    Nu_i = 0.36 * Re**0.67 * Pr ** (1.0 / 3.0) * viscosity_correction
    h_i = Nu_i * p["lambda"] / D

    gap = p["jacket_gap"]
    channel_width = p["baffle_pitch"] - p["baffle_thickness"]
    channel_area = channel_width * gap
    v_jacket = cooling_mass_kg_s / p["water_rho"] / channel_area
    d_e = 2.0 * channel_width * gap / (channel_width + gap)
    Re_jacket = p["water_rho"] * v_jacket * d_e / p["water_mu"]
    Pr_jacket = p["water_cp"] * p["water_mu"] / p["water_lambda"]
    Nu_jacket = 0.023 * Re_jacket**0.8 * Pr_jacket**0.4
    h_o = Nu_jacket * p["water_lambda"] / d_e

    U = 1.0 / (1.0 / h_i + 1.0 / h_o)
    area_required = Q_W / (U * dT_m)

    shell_OD = D + 2.0 * p["shell_thickness"]
    jacket_height = p["jacket_height"]
    area_cylinder = math.pi * shell_OD * jacket_height
    area_head = 1.084 * shell_OD**2
    area_actual = area_cylinder + area_head
    area_margin = (area_actual - area_required) / area_required

    # 夹套阻力（螺旋通道）
    turns = jacket_height / p["baffle_pitch"]
    mean_jacket_dia = D + 2.0 * p["shell_thickness"] + gap
    channel_length = turns * math.pi * mean_jacket_dia
    friction_factor = 0.3164 / Re_jacket**0.25
    dp_friction = friction_factor * channel_length / d_e * p["water_rho"] * v_jacket**2 / 2.0
    dp_local = 8.0 * p["water_rho"] * v_jacket**2 / 2.0
    dp_jacket = dp_friction + dp_local

    # 冷却水泵
    pump_flow = cooling_vol_m3_h * 1.15
    pump_head = dp_jacket / (p["water_rho"] * 9.81) + 3.0 + 5.0
    pump_head_sel = 15.0
    pump_flow_sel = 12.5
    pump_efficiency = 0.55
    pump_shaft_kW = p["water_rho"] * 9.81 * (pump_flow_sel / 3600.0) * pump_head_sel / pump_efficiency / 1000.0
    pump_motor_kW = 2.2

    # ---------- 4. 结构尺寸 ----------
    head_depth = D / 4.0
    jacket_ID = D + 2.0 * p["shell_thickness"] + 2.0 * gap
    jacket_OD = jacket_ID + 2.0 * p["jacket_thickness"]
    impeller_clearance = 0.60
    baffle_width = D / 10.0
    baffle_number = 4
    baffle_thickness = 0.006
    shaft_length_inside = H + head_depth
    overall_height = H + 2.0 * head_depth + 0.80 + 0.65 + 0.40  # 筒体+两封头+支座+机架+减速机+电机

    # ---------- 5. 强度 ----------
    delta_inner = p["design_pressure_inner"] * D / (
        2.0 * p["allowable_stress"] * p["weld_efficiency"] - p["design_pressure_inner"]
    ) * 1000.0
    delta_inner_design = delta_inner + p["corrosion_allowance"] + p["steel_negative_deviation"]
    delta_head = p["design_pressure_inner"] * D / (
        2.0 * p["allowable_stress"] * p["weld_efficiency"] - 0.5 * p["design_pressure_inner"]
    ) * 1000.0
    delta_head_design = delta_head + p["corrosion_allowance"] + p["steel_negative_deviation"]
    delta_jacket = p["design_pressure_jacket"] * jacket_ID / (
        2.0 * p["allowable_stress"] * p["weld_efficiency"] - p["design_pressure_jacket"]
    ) * 1000.0
    delta_jacket_design = delta_jacket + p["corrosion_allowance"] + p["steel_negative_deviation"]

    # 外压校核（设置 3 道加强圈，等效长度 0.65 m）
    effective_length = 0.65
    delta_e = p["shell_thickness"] * 1000.0 - p["corrosion_allowance"] - p["steel_negative_deviation"]
    Do_mm = D * 1000.0 + 2.0 * p["shell_thickness"] * 1000.0
    Do_de = Do_mm / delta_e
    Le_Do = effective_length / (Do_mm / 1000.0)
    A_value = 0.00118
    B_value = 82.0
    p_allow_external = 4.0 * B_value / (3.0 * Do_de)
    external_ok = p_allow_external > p["design_pressure_jacket"]

    # 内压试验
    test_pressure_inner = 1.25 * p["design_pressure_inner"]
    test_pressure_jacket = 1.25 * p["design_pressure_jacket"]
    sigma_test_inner = test_pressure_inner * (D * 1000.0 + delta_e) / (2.0 * delta_e * p["weld_efficiency"])
    sigma_test_jacket = test_pressure_jacket * (jacket_ID * 1000.0 + 6.7) / (2.0 * 6.7 * p["weld_efficiency"])

    # 搅拌轴
    ds = p["shaft_diameter"]
    shaft_I = math.pi * ds**4 / 64.0
    shaft_mass = p["steel_density"] * math.pi * (ds / 2.0) ** 2 * p["shaft_overhang"]
    equiv_mass = p["impeller_mass"] + 0.24 * shaft_mass
    shaft_k = 3.0 * p["steel_E"] * 1e6 * shaft_I / p["shaft_overhang"]**3
    omega_c = math.sqrt(shaft_k / equiv_mass)
    critical_rpm = omega_c * 60.0 / (2.0 * math.pi)
    speed_ratio = p["impeller_speed_rpm"] / critical_rpm
    bending_moment = 3000.0
    sigma_bending = 32.0 * bending_moment / (math.pi * ds**3) / 1e6
    tau_torsion = 16.0 * torque_Nm / (math.pi * ds**3) / 1e6
    sigma_eq = math.sqrt(sigma_bending**2 + 3.0 * tau_torsion**2)

    # ---------- 6. 质量与支座 ----------
    area_shell = math.pi * shell_OD * H
    area_heads = 2.0 * 3.51
    mass_shell = (area_shell + area_heads) * p["shell_thickness"] * p["steel_density"]
    area_jacket = math.pi * jacket_OD * jacket_height + 3.70
    mass_jacket = area_jacket * p["jacket_thickness"] * p["steel_density"]
    mass_liquid = working_volume * p["rho"]
    mass_agitator = shaft_mass + p["impeller_mass"] + 60.0
    mass_drive = 260.0
    mass_total = mass_shell + mass_jacket + mass_liquid + mass_agitator + mass_drive + 300.0
    leg_load = mass_total * 9.81 / 4.0 / 1000.0

    # ---------- 7. 接管 ----------
    def nozzle_diameter(flow_m3_s: float, velocity: float) -> float:
        return math.sqrt(4.0 * flow_m3_s / (math.pi * velocity)) * 1000.0

    feed_nozzle_calc = nozzle_diameter(vol_flow_m3_s, 1.0)
    cw_nozzle_calc = nozzle_diameter(cooling_mass_kg_s / p["water_rho"], 1.0)

    results: dict[str, Any] = {
        "input": p,
        "basis": {
            "annual_hours": annual_hours,
            "mass_flow_kg_h": mass_flow_kg_h,
            "mass_flow_kg_s": mass_flow_kg_s,
            "vol_flow_m3_h": vol_flow_m3_h,
            "vol_flow_m3_s": vol_flow_m3_s,
            "residence_min": p["residence_time_min"],
            "working_volume_m3": working_volume,
            "nominal_volume_m3": nominal_volume,
            "fill_factor": fill_factor,
            "liquid_height_m": liquid_height,
            "actual_residence_min": actual_residence_min,
        },
        "agitator": {
            "d_m": d,
            "d_over_D": d / D,
            "speed_rpm": p["impeller_speed_rpm"],
            "speed_rps": n,
            "tip_speed_m_s": tip_speed,
            "Re": Re,
            "Np": p["power_number"],
            "power_kW": power_kW,
            "shaft_power_kW": shaft_power_kW,
            "power_per_volume_W_m3": power_per_volume,
            "motor_calc_kW": motor_power_calc,
            "motor_sel_kW": motor_power_sel,
            "torque_Nm": torque_Nm,
            "clearance_m": impeller_clearance,
        },
        "heat": {
            "Q_kW": p["heat_duty_kW"],
            "cooling_mass_kg_s": cooling_mass_kg_s,
            "cooling_vol_m3_h": cooling_vol_m3_h,
            "dT1_K": dT1,
            "dT2_K": dT2,
            "lmtd_K": lmtd,
            "F_t": F_t,
            "dT_m_K": dT_m,
            "Pr": Pr,
            "viscosity_correction": viscosity_correction,
            "Nu_i": Nu_i,
            "h_i_W_m2K": h_i,
            "channel_width_m": channel_width,
            "channel_area_m2": channel_area,
            "v_jacket_m_s": v_jacket,
            "d_e_m": d_e,
            "Re_jacket": Re_jacket,
            "Pr_jacket": Pr_jacket,
            "Nu_jacket": Nu_jacket,
            "h_o_W_m2K": h_o,
            "U_W_m2K": U,
            "area_required_m2": area_required,
            "area_cylinder_m2": area_cylinder,
            "area_head_m2": area_head,
            "area_actual_m2": area_actual,
            "area_margin": area_margin,
            "turns": turns,
            "channel_length_m": channel_length,
            "dp_friction_Pa": dp_friction,
            "dp_local_Pa": dp_local,
            "dp_jacket_Pa": dp_jacket,
        },
        "structure": {
            "D_m": D,
            "H_m": H,
            "shell_OD_m": shell_OD,
            "head_depth_m": head_depth,
            "jacket_ID_m": jacket_ID,
            "jacket_OD_m": jacket_OD,
            "jacket_height_m": jacket_height,
            "jacket_gap_m": gap,
            "baffle_pitch_m": p["baffle_pitch"],
            "baffle_width_m": baffle_width,
            "baffle_number": baffle_number,
            "baffle_thickness_m": baffle_thickness,
            "shaft_length_inside_m": shaft_length_inside,
            "overall_height_m": overall_height,
            "shell_thickness_mm": p["shell_thickness"] * 1000.0,
            "jacket_thickness_mm": p["jacket_thickness"] * 1000.0,
        },
        "mechanical": {
            "delta_inner_mm": delta_inner,
            "delta_inner_design_mm": delta_inner_design,
            "delta_head_mm": delta_head,
            "delta_head_design_mm": delta_head_design,
            "delta_jacket_mm": delta_jacket,
            "delta_jacket_design_mm": delta_jacket_design,
            "Do_de": Do_de,
            "Le_Do": Le_Do,
            "A_value": A_value,
            "B_value": B_value,
            "p_allow_external_MPa": p_allow_external,
            "external_ok": external_ok,
            "test_pressure_inner_MPa": test_pressure_inner,
            "test_pressure_jacket_MPa": test_pressure_jacket,
            "sigma_test_inner_MPa": sigma_test_inner,
            "sigma_test_jacket_MPa": sigma_test_jacket,
            "critical_rpm": critical_rpm,
            "speed_ratio": speed_ratio,
            "sigma_bending_MPa": sigma_bending,
            "tau_torsion_MPa": tau_torsion,
            "sigma_eq_MPa": sigma_eq,
            "mass_total_kg": mass_total,
            "leg_load_kN": leg_load,
        },
        "pump": {
            "pump_flow_m3_h": pump_flow,
            "pump_head_m": pump_head,
            "pump_flow_sel_m3_h": pump_flow_sel,
            "pump_head_sel_m": pump_head_sel,
            "pump_shaft_kW": pump_shaft_kW,
            "pump_motor_kW": pump_motor_kW,
        },
        "nozzle": {
            "feed_calc_mm": feed_nozzle_calc,
            "cw_calc_mm": cw_nozzle_calc,
        },
    }
    return results


def main() -> None:
    data = calculate()
    out_dir = Path(__file__).resolve().parents[1] / "data"
    out_dir.mkdir(parents=True, exist_ok=True)
    with open(out_dir / "design_results.json", "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=2)

    b = data["basis"]
    a = data["agitator"]
    h = data["heat"]
    m = data["mechanical"]
    print("==== 设计计算摘要 ====")
    print(f"小时处理量: {b['mass_flow_kg_h']:.1f} kg/h")
    print(f"体积流量: {b['vol_flow_m3_h']:.2f} m3/h")
    print(f"有效容积: {b['working_volume_m3']:.3f} m3")
    print(f"公称容积: {b['nominal_volume_m3']:.3f} m3, 装填系数 {b['fill_factor']:.3f}")
    print(f"搅拌功率: {a['power_kW']:.2f} kW, 电机 {a['motor_sel_kW']:.1f} kW")
    print(f"总传热系数: {h['U_W_m2K']:.1f} W/(m2.K), 需要面积 {h['area_required_m2']:.2f} m2")
    print(f"实际面积: {h['area_actual_m2']:.2f} m2, 裕量 {h['area_margin']*100:.1f}%")
    print(f"夹套压降: {h['dp_jacket_Pa']/1000:.1f} kPa")
    print(f"外压许用: {m['p_allow_external_MPa']:.2f} MPa, 临界转速 {m['critical_rpm']:.0f} rpm")
    print(f"设备总质量: {m['mass_total_kg']/1000:.2f} t")


if __name__ == "__main__":
    main()
