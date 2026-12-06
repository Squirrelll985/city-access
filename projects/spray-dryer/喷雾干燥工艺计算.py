# -*- coding: utf-8 -*-
"""食品添加剂喷雾干燥装置工艺计算"""

import math

F = 450.0
w1, w2 = 0.80, 0.02
rho_L, rho_P = 1100.0, 900.0
t_hot_in, t_hot_out = 300.0, 100.0
t_f, t_p = 20.0, 90.0
d_p = 125e-6
cp_s = 2.5
p_atom = 4.0
t0, phi0 = 15.0, 0.80

cp_w, r0, cv, ca = 4.187, 2490.0, 1.88, 1.01
P_atm = 101.325
sigma = 0.072


def p_sat(t):
    return 10 ** (8.07131 - 1730.63 / (233.426 + t)) * 0.133322


def humidity(t, phi):
    pw = phi * p_sat(t)
    return 0.622 * pw / (P_atm - pw)


def enthalpy(t, H):
    return (ca + cv * H) * t + r0 * H


def v_humid(t, H):
    return (0.7734 + 1.244 * H) * (t + 273.15) / 273.15


print("=" * 62)
print("食品添加剂喷雾干燥装置工艺计算")
print("=" * 62)

S = F * (1 - w1)
P = S / (1 - w2)
W = F - P
print("\n[物料衡算]")
print(f"  干物料        S  = {S:8.2f} kg/h")
print(f"  产品量        P  = {P:8.2f} kg/h")
print(f"  蒸发水量      W  = {W:8.2f} kg/h")

H0 = humidity(t0, phi0)
I0 = enthalpy(t0, H0)
I1 = enthalpy(t_hot_in, H0)
cp_F = w1 * cp_w + (1 - w1) * cp_s
cp_P = w2 * cp_w + (1 - w2) * cp_s
print("\n[空气状态]")
print(f"  ps(15C)          = {p_sat(t0):6.2f} kPa")
print(f"  含湿量        H0 = {H0:8.5f} kg/kg")
print(f"  焓值          I0 = {I0:8.2f} kJ/kg")
print(f"  热风焓        I1 = {I1:8.2f} kJ/kg")

Q_w = W * ((r0 + cv * t_hot_out) - cp_w * t_f)
Q_s = P * cp_P * t_p - S * cp_s * t_f
Q_eff = Q_w + Q_s
Q_loss = 0.05 * Q_eff
Q_tot = Q_eff + Q_loss

a = I1 - ca * t_hot_out - (cv * t_hot_out + r0) * H0
L = (P * cp_P * t_p - F * cp_F * t_f + Q_loss + (cv * t_hot_out + r0) * W) / a
H2 = H0 + W / L
I2 = enthalpy(t_hot_out, H2)
Q_air = L * (I1 - I0)

print("\n[热量衡算]")
print(f"  汽化水分      Q1 = {Q_w:10.1f} kJ/h")
print(f"  物料升温      Q2 = {Q_s:10.1f} kJ/h")
print(f"  热损失 5%     Q3 = {Q_loss:10.1f} kJ/h")
print(f"  总耗热        Q  = {Q_tot:10.1f} kJ/h")
print(f"  干空气用量    L  = {L:8.1f} kg/h")
print(f"  出口含湿量    H2 = {H2:8.5f} kg/kg")
print(f"  出口焓值      I2 = {I2:8.2f} kJ/kg")
print(f"  加热量           = {Q_air:10.0f} kJ/h = {Q_air / 3600:6.1f} kW")
print(f"  热效率           = {Q_eff / Q_air * 100:6.1f} %")
print(f"  单位热耗         = {Q_air / W:8.0f} kJ/kg水")
print(f"  新鲜空气         = {L * v_humid(t0, H0):8.0f} m3/h")
print(f"  热风 300C        = {L * v_humid(t_hot_in, H0):8.0f} m3/h")
print(f"  尾气 100C        = {L * v_humid(t_hot_out, H2):8.0f} m3/h")

t_m = 0.5 * (t_hot_in + t_hot_out)
V_m = L * v_humid(t_m, 0.5 * (H0 + H2))
u_g = 0.25
D_t = math.ceil(math.sqrt(4 * (V_m / 3600) / u_g / math.pi) * 10) / 10
A_t = math.pi * D_t ** 2 / 4
H1 = round(3.0 * D_t, 1)
h_cone = math.ceil((D_t / 2) / math.tan(math.radians(30)) * 100) / 100
V_cyl = A_t * H1
V_cone = A_t * h_cone / 3

print("\n[干燥塔]")
print(f"  平均气量         = {V_m:8.0f} m3/h   (200 C)")
print(f"  塔径          D  = {D_t:8.2f} m    (空塔气速 0.25 m/s)")
print(f"  截面积        A  = {A_t:8.3f} m2")
print(f"  圆柱段高      H1 = {H1:8.2f} m")
print(f"  锥体高           = {h_cone:8.2f} m    (60 度锥)")
print(f"  总高             = {H1 + h_cone:8.2f} m")
print(f"  圆柱段容积       = {V_cyl:8.2f} m3")
print(f"  全容积           = {V_cyl + V_cone:8.2f} m3")
print(f"  蒸发强度         = {W / V_cyl:8.2f} kg/(m3.h)")
print(f"  停留时间         = {(V_cyl + V_cone) / (V_m / 3600):8.1f} s")
print(f"  进口/出口气速    = {(L * v_humid(t_hot_in, H0) / 3600) / A_t:6.3f}"
      f" / {(L * v_humid(t_hot_out, H2) / 3600) / A_t:6.3f} m/s")

Qf = F / rho_L / 3600
u_th = math.sqrt(2 * p_atom * 1e6 / rho_L)
Cd = 0.35
A0 = Qf / (Cd * u_th)
d0 = round(math.sqrt(4 * A0 / math.pi) * 1000, 1)
A0 = math.pi * (d0 / 1000) ** 2 / 4
V_ratio = (rho_L * (1 - w1)) / (rho_P * (1 - w2))
d_d = d_p / V_ratio ** (1 / 3)
eta_atom = 6 * sigma / (d_d * p_atom * 1e6)

print("\n[雾化器]")
print(f"  料液流量      Qf = {Qf:10.6f} m3/s")
print(f"  理论流速      u  = {u_th:8.2f} m/s")
print(f"  喷孔直径      d0 = {d0:8.2f} mm")
print(f"  实际流速         = {Qf / A0:8.2f} m/s")
print(f"  体积比 Vp/Vd     = {V_ratio:8.4f}")
print(f"  雾滴直径      dd = {d_d * 1e6:8.1f} um")
print(f"  雾化效率      eta= {eta_atom * 100:8.4f} %")
print(f"  雾化功率         = {Qf * p_atom * 1e6:8.0f} W")

t_mid = 130.0
Q_steam = L * (ca + cv * H0) * (t_mid - t0)
Q_elec = L * (ca + cv * H0) * (t_hot_in - t_mid)
m_steam = Q_steam * 1.05 / 2108.0
dt1, dt2 = 151.83 - t0, 151.83 - t_mid
LMTD = (dt1 - dt2) / math.log(dt1 / dt2)
V2 = L * v_humid(t_hot_out, H2)
rho_ex = (1 + H2) / v_humid(t_hot_out, H2)
v_in = 20.0
D_c = round(math.sqrt((V2 / 3600 / v_in) / 0.125) * 20) / 20

print("\n[加热与辅助设备]")
print(f"  蒸汽段热负荷     = {Q_steam:10.0f} kJ/h = {Q_steam / 3600:6.1f} kW")
print(f"  电加热负荷       = {Q_elec:10.0f} kJ/h = {Q_elec / 3600:6.1f} kW")
print(f"  蒸汽消耗量       = {m_steam:8.1f} kg/h")
print(f"  对数平均温差     = {LMTD:8.2f} C")
print(f"  蒸汽加热器面积   = {Q_steam * 1000 / 3600 / (45 * LMTD):8.1f} m2")
print(f"  旋风分离器直径   = {D_c:8.2f} m    (进口 20 m/s)")
print(f"  旋风压降         = {6 * 0.5 * rho_ex * (V2 / 3600 / (0.125 * D_c ** 2)) ** 2:8.0f} Pa")
print(f"  袋滤面积         = {V2 / (60 * 1.2):8.1f} m2   (过滤风速 1.2 m/min)")
V0 = L * v_humid(t0, H0)
print(f"  送风机           = {V0 * 1.15:8.0f} m3/h, "
      f"{V0 * 1.15 * 1500 / (3600 * 1000 * 0.72 * 0.95):6.2f} kW")
print(f"  引风机           = {V2 * 1.15:8.0f} m3/h, "
      f"{V2 * 1.15 * 3200 / (3600 * 1000 * 0.72 * 0.95):6.2f} kW")
print(f"  料液泵轴功率     = {Qf * 4.3e6 / 0.75 / 1000:8.2f} kW")
print("\n计算完毕。")
