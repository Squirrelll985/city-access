# -*- coding: utf-8 -*-
"""Lumped-parameter duty-cycle simulation equivalent to the AMESim model."""
import json, math, os
import numpy as np
import pandas as pd
import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

plt.rcParams["font.family"] = "Microsoft YaHei"
plt.rcParams["axes.unicode_minus"] = False
plt.rcParams["pdf.fonttype"] = 42

os.makedirs("sim", exist_ok=True)
D = json.load(open("scripts/design_data.json", encoding="utf-8"))
cl, cu = D["cyl_lift"], D["cyl_unload"]
pump = D["pump"]; conv = D["motor_conv"]; sieve = D["motor_sieve"]

# ---- parameters ----
Ab = cl["A_bore_cm2"] * 1e-4        # m2
Ar = cl["A_rod_cm2"] * 1e-4
Aub = cu["A_bore_cm2"] * 1e-4
Aur = cu["A_rod_cm2"] * 1e-4
p_lift_load = cl["load_total"] / cl["n"] / Ab / 1e6      # MPa
p_unload_load = cu["load_total"] / cu["n"] / Aub / 1e6
Q_lift = cl["Q_ext_total_lpm"]
Q_unload = cu["Q_ext_total_lpm"]
Q_conv = conv["Q_lpm"]
Q_sieve = sieve["Q_lpm"]
Q_pump_max = pump["Qe_lpm"]
p_comp = pump["p_MPa"]
p_relief = pump["p_relief_MPa"]
V_conv = conv["V_cc"]; V_sieve = sieve["V_cc"]
eta_v_conv, eta_v_sieve = conv["eta_v"], sieve["eta_v"]
eta_m_conv, eta_m_sieve = conv["eta_m"], sieve["eta_m"]
T_conv, T_sieve = conv["T_Nm"], sieve["T_Nm"]
p_conv_load = 2 * math.pi * T_conv / (V_conv * 1e-6 * eta_m_conv) / 1e6
p_sieve_load = 2 * math.pi * T_sieve / (V_sieve * 1e-6 * eta_m_sieve) / 1e6

dt = 0.01
t = np.arange(0, 65 + dt, dt)
n = len(t)
Qp = np.zeros(n); Qr = np.zeros(n); ps = np.zeros(n)
lift_pos = np.zeros(n); lift_vel = np.zeros(n)
unload_pos = np.zeros(n); unload_vel = np.zeros(n)
conv_rpm = np.zeros(n); sieve_rpm = np.zeros(n)
P_hyd = np.zeros(n); P_shaft = np.zeros(n)
T_oil = np.zeros(n)

pos_l = 0.0; pos_u = 0.0
rpm_c = 0.0; rpm_s = 0.0
p_state = 2.0
Tstate = 40.0
C_oil = 120 * 0.87 * 1.9  # kJ/K
k_cool = 0.828 / 30 + 3.0 / 25  # kW/K
Q_heat_fixed = 2.52

for i, tt in enumerate(t):
    # ---- command schedule ----
    lift_up = 1.0 <= tt < 7.25
    lift_dn = 27.0 <= tt < 33.25
    conv_on = (5.0 <= tt < 33.25) or (36.0 <= tt < 51.0)
    sieve_on = 5.0 <= tt < 33.25
    unload_ext = 36.0 <= tt < 48.5
    unload_ret = 51.0 <= tt < 63.5

    # ---- branch flows (L/min) ----
    ql = 0.0
    if lift_up and pos_l < 0.250 - 1e-6:
        ql = Q_lift
        lift_vel[i] = ql / 2 / 60000 / Ab
        pos_l = min(0.250, pos_l + lift_vel[i] * dt)
    elif lift_dn and pos_l > 1e-6:
        ql = Q_lift * Ar / Ab
        lift_vel[i] = -ql / 2 / 60000 / Ar
        pos_l = max(0.0, pos_l + lift_vel[i] * dt)
    lift_pos[i] = pos_l

    qu = 0.0
    if unload_ext and pos_u < 0.500 - 1e-6:
        qu = Q_unload
        unload_vel[i] = qu / 2 / 60000 / Aub
        pos_u = min(0.500, pos_u + unload_vel[i] * dt)
    elif unload_ret and pos_u > 1e-6:
        qu = Q_unload * Aur / Aub
        unload_vel[i] = -qu / 2 / 60000 / Aur
        pos_u = max(0.0, pos_u + unload_vel[i] * dt)
    unload_pos[i] = pos_u

    qc = Q_conv if conv_on else 0.0
    qs = Q_sieve if sieve_on else 0.0
    demand = ql + qu + qc + qs

    # ---- load pressures ----
    pl = p_lift_load + (0.8 if ql > 0 else 0.0)
    pu = p_unload_load + (0.8 if qu > 0 else 0.0)
    pc = p_conv_load + (0.9 if qc > 0 else 0.0)
    psv = p_sieve_load + (0.9 if qs > 0 else 0.0)
    p_target = max(pl if ql > 0 else 0, pu if qu > 0 else 0,
                   pc if qc > 0 else 0, psv if qs > 0 else 0, 2.0) + 0.45
    p_target = min(p_target, p_relief)

    # ---- pump pressure compensator / relief ----
    if demand <= Q_pump_max:
        q_pump = demand
        q_relief = 0.0
        p_target = min(p_target, p_comp)
    else:
        # pressure rises until compensator/relief limits flow
        q_pump = Q_pump_max
        q_relief = max(0.0, demand - q_pump)
        p_target = min(p_relief, max(p_comp, p_target))

    # first-order pressure and flow dynamics
    p_state += (p_target - p_state) * min(1.0, dt / 0.06)
    ps[i] = p_state
    Qp[i] = q_pump
    Qr[i] = q_relief

    # motor speed dynamics
    n_c_target = qc * 1000 / V_conv * eta_v_conv
    n_s_target = qs * 1000 / V_sieve * eta_v_sieve
    rpm_c += (n_c_target - rpm_c) * min(1.0, dt / 0.25)
    rpm_s += (n_s_target - rpm_s) * min(1.0, dt / 0.25)
    conv_rpm[i] = rpm_c
    sieve_rpm[i] = rpm_s

    # power
    P_hyd[i] = ps[i] * Qp[i] / 60.0
    P_shaft[i] = P_hyd[i] / pump["eta_m"] if Qp[i] > 0.1 else 0.0

    # temperature (1 h equivalent, accelerated in 60 s loop)
    Q_heat = Q_heat_fixed if demand > 1 else 0.35
    Tstate += (Q_heat - k_cool * (Tstate - 40.0)) * dt / C_oil
    T_oil[i] = Tstate

# ---- summary ----
summary = {
    "p_max_MPa": float(ps.max()),
    "p_mean_MPa": float(ps[t > 5].mean()),
    "Q_max_lpm": float(Qp.max()),
    "Q_relief_max_lpm": float(Qr.max()),
    "P_max_kW": float(P_shaft.max()),
    "P_mean_kW": float(P_shaft[t > 5].mean()),
    "energy_kJ_per_cycle": float(np.trapezoid(P_shaft, t)),
    "lift_time_s": float(7.25 - 1.0),
    "unload_time_s": float(48.5 - 36.0),
    "conv_speed_rpm": float(conv_rpm[(t >= 15) & (t < 25)].mean()),
    "sieve_speed_rpm": float(sieve_rpm[(t >= 15) & (t < 25)].mean()),
    "T_oil_end_C": float(T_oil[-1]),
    "relief_opens": bool(Qr.max() > 0.2),
}
json.dump(summary, open("sim/simulation_summary.json", "w", encoding="utf-8"), ensure_ascii=False, indent=2)

th = np.arange(0, 3601, 1.0)
T_ss = 40 + Q_heat_fixed / k_cool
tau = C_oil / k_cool
T_1h = 40 + (T_ss - 40) * (1 - np.exp(-th / tau))
pd.DataFrame({"time_s": th, "T_oil_C": T_1h}).to_csv("sim/thermal_1h.csv", index=False, encoding="utf-8-sig")
summary["T_oil_1h_C"] = float(T_1h[-1])
json.dump(summary, open("sim/simulation_summary.json", "w", encoding="utf-8"), ensure_ascii=False, indent=2)

df = pd.DataFrame({
    "time_s": t, "p_supply_MPa": ps, "Q_pump_lpm": Qp, "Q_relief_lpm": Qr,
    "P_hyd_kW": P_hyd, "P_shaft_kW": P_shaft,
    "lift_pos_mm": lift_pos * 1000, "lift_vel_m_s": lift_vel,
    "unload_pos_mm": unload_pos * 1000, "unload_vel_m_s": unload_vel,
    "conv_rpm": conv_rpm, "sieve_rpm": sieve_rpm, "T_oil_C": T_oil,
})
df.to_csv("sim/results.csv", index=False, encoding="utf-8-sig")
print(json.dumps(summary, ensure_ascii=False, indent=2))
