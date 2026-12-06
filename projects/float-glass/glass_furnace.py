# -*- coding: utf-8 -*-
"""650 t/d 浮法玻璃熔窑设计计算"""
import json, os, math

OUT = os.path.join(os.path.dirname(__file__), 'data_furnace.json')

P = 650.0
Q_SPEC = 9620.0
OIL = dict(C=85.0, H=12.2, O=1.75, N=0.40, S=0.45, A=0.10, W=0.10)
ALPHA = 1.10
T_AIR = 950.0
T_FUEL = 100.0
T_GAS_OUT = 1450.0
T_STACK = 450.0

Qnet = 339 * OIL['C'] + 1030 * OIL['H'] - 109 * (OIL['O'] - OIL['S']) - 25 * OIL['W']
L0 = 0.0889 * OIL['C'] + 0.2667 * OIL['H'] - 0.0333 * (OIL['O'] - OIL['S'])
VRO2 = 0.01866 * (OIL['C'] + 0.375 * OIL['S'])
VN2 = 0.008 * OIL['N'] + 0.79 * L0
VH2O = 0.111 * OIL['H'] + 0.0124 * OIL['W'] + 0.0161 * L0
V0 = VRO2 + VN2 + VH2O
La = ALPHA * L0
Va = V0 + (ALPHA - 1) * L0

glass_h = P * 1000 / 24
B_h = glass_h * Q_SPEC / Qnet          # kg/h
B_d = B_h * 24 / 1000

melt_rate = 1.75
A_melt = P / melt_rate
W = 11.5
Lm = round(A_melt / W, 2)
area_melt = W * Lm
depth = 1.15
neck_w, neck_l, neck_d = 6.4, 5.0, 1.35
A_cool = A_melt * 0.28
cool_l, cool_w = 12.0, round(A_cool / 12.0, 2)
A_cool = round(cool_l * cool_w, 2)
n_pairs = 6
port_pitch = Lm / n_pairs
port_w, port_h = 1.7, 0.55
port_area = port_w * port_h
crown_rise = W / 8.0
crown_th = 0.40
V_regen_spec = 4.5
V_regen = area_melt * V_regen_spec
cham_l, cham_w, cham_h = 3.9, 5.7, 6.3
V_cham_real = cham_l * cham_w * cham_h
V_regen_real = V_cham_real * 2 * n_pairs
spec_area = 12.5
F_regen = V_regen_real * spec_area

air_heat = La * 1.32 * T_AIR
fuel_heat = 1.9 * T_FUEL
gas_heat_1450 = 2120.0
gas_heat_stack = 640.0
Q_in_gross = Qnet + air_heat + fuel_heat
cp_gas = lambda t: 1.30 + 0.00014 * t
t_li = 2500.0
for _ in range(200):
    t_li = Q_in_gross / (Va * cp_gas(t_li))
t_actual = t_li * 0.62

Q_fuel_h = B_h * Qnet / 1000
Q_air_h = B_h * air_heat / 1000
Q_fuel_sens_h = B_h * fuel_heat / 1000
Q_glass_h = glass_h * 1.20 * 1200 / 1000
Q_form_h = glass_h * 1900 / 1000
batch_h = 758.0 * 1000 / 24
water_h = batch_h * 0.04 * 2450 / 1000
Q_gas_h = B_h * Va * gas_heat_1450 / 1000

surf = [('熔化部池壁', 2 * (Lm + W) * depth, 7.5),
        ('熔化部大碹', Lm * W, 3.2),
        ('熔化部胸墙', 2 * Lm * 0.95, 4.2),
        ('熔化部池底', Lm * W, 1.4),
        ('卡脖及冷却部', (2 * (neck_l + neck_w) + 2 * (cool_l + cool_w)) * 1.35 + A_cool + neck_l * neck_w, 3.0),
        ('蓄热室', 2 * n_pairs * (2 * (cham_l + cham_w) * 7.6 + cham_l * cham_w), 1.35)]
Q_surf = sum(a * q for _, a, q in surf) * 3600 / 1000
Q_hole = Q_fuel_h * 0.05
Q_rev = Q_fuel_h * 0.025
Q_inc = Q_fuel_h * 0.01
Q_in_total = Q_fuel_h + Q_air_h + Q_fuel_sens_h
Q_out_known = Q_glass_h + Q_form_h + water_h + Q_gas_h + Q_surf + Q_hole + Q_rev + Q_inc
Q_other = Q_in_total - Q_out_known
items_in = [('燃料燃烧热', Q_fuel_h), ('空气带入显热', Q_air_h), ('燃料显热', Q_fuel_sens_h)]
items_out = [('玻璃液带走显热', Q_glass_h), ('玻璃形成热', Q_form_h), ('配合料水分蒸发', water_h),
             ('烟气带走热', Q_gas_h), ('窑体表面散热', Q_surf), ('孔口辐射及逸气', Q_hole),
             ('换向损失', Q_rev), ('化学不完全燃烧', Q_inc), ('其他热损失', Q_other)]
q_area = Q_in_total * 1000 / area_melt
area_total = area_melt + A_cool + neck_l * neck_w


def march(layers, t_in, q):
    t = t_in
    temps = [t]
    for d, l0, lk in layers:
        t_out = max(t - q * d / (l0 + lk * t), 0.0)
        for _ in range(200):
            lam = l0 + lk * max((t + t_out) / 2, 0.0)
            t_new = max(t - q * d / lam, 0.0)
            if abs(t_new - t_out) < 1e-9:
                t_out = t_new
                break
            t_out = t_new
        t = t_out
        temps.append(t)
    return temps


def wall(layers, t_in, h=9.5, t_amb=30.0):
    lo, hi = 0.0, 6000.0
    for _ in range(100):
        q = (lo + hi) / 2
        temps = march(layers, t_in, q)
        res = q - h * (temps[-1] - t_amb)
        if res > 0:
            hi = q
        else:
            lo = q
    return q, temps


LAY = [('硅砖', 0.230, 1.55, 0.00035), ('轻质硅砖', 0.115, 0.42, 0.00030), ('硅酸铝纤维板', 0.050, 0.105, 0.00010)]
q_std, temps_std = wall([(d, l0, lk) for _, d, l0, lk in LAY], 1450.0)

BASE = [(0.230, 1.55, 0.00035), (0.115, 0.42, 0.00030)]


def solve_th(target=60.0):
    lo, hi = 0.01, 1.20
    for _ in range(80):
        mid = (lo + hi) / 2
        q, tt = wall(BASE + [(mid, 0.055, 0.00006)], 1450.0)
        if tt[-1] > target:
            lo = mid
        else:
            hi = mid
    mid = (lo + hi) / 2
    q, tt = wall(BASE + [(mid, 0.055, 0.00006)], 1450.0)
    return mid, q, tt


th_needed, q_need, temps_need = solve_th(60.0)
q_ins, temps_ins = wall(BASE + [(0.300, 0.055, 0.00006)], 1450.0)
chest_area = 2 * cool_l * 1.0 + 2 * neck_l * 1.0
Q_chest = q_need * chest_area / 1000

Q_regen_in = B_h * Va * gas_heat_1450 / 3600
Q_regen_out = B_h * Va * gas_heat_stack / 3600
Q_air_need = B_h * La * 1.32 * T_AIR / 3600
dT_lm = ((T_GAS_OUT - T_AIR) - (T_STACK - 30)) / math.log((T_GAS_OUT - T_AIR) / (T_STACK - 30))
K_regen = Q_air_need * 1000 / (F_regen * dT_lm)

data = dict(P=P, Q_SPEC=Q_SPEC, oil=OIL, alpha=ALPHA, Qnet=Qnet, L0=L0, La=La, V0=V0, Va=Va,
            VRO2=VRO2, VN2=VN2, VH2O=VH2O, B_h=B_h, B_d=B_d, glass_h=glass_h, t_li=t_li, t_actual=t_actual,
            size=dict(melt_rate=melt_rate, A_melt=A_melt, W=W, Lm=Lm, area_melt=area_melt, depth=depth,
                      neck_w=neck_w, neck_l=neck_l, neck_d=neck_d, A_cool=A_cool, cool_l=cool_l, cool_w=cool_w,
                      n_pairs=n_pairs, port_pitch=port_pitch, port_w=port_w, port_h=port_h, port_area=port_area,
                      crown_rise=crown_rise, crown_th=crown_th, area_total=area_total,
                      V_regen=V_regen_real, V_cham=V_cham_real, cham_l=cham_l, cham_w=cham_w, cham_h=cham_h,
                      F_regen=F_regen, spec_area=spec_area),
            heat=dict(air_heat=air_heat, fuel_heat=fuel_heat, gas_heat_1450=gas_heat_1450,
                      gas_heat_stack=gas_heat_stack, Q_in_gross=Q_in_gross, Q_fuel_h=Q_fuel_h, Q_air_h=Q_air_h,
                      Q_fuel_sens_h=Q_fuel_sens_h, Q_glass_h=Q_glass_h, Q_form_h=Q_form_h, water_h=water_h,
                      Q_gas_h=Q_gas_h, Q_surf=Q_surf, Q_hole=Q_hole, Q_rev=Q_rev, Q_inc=Q_inc, Q_other=Q_other,
                      Q_in_total=Q_in_total, items_in=items_in, items_out=items_out, q_area=q_area, surf=surf),
            wall=dict(layers=LAY, q_std=q_std, temps_std=temps_std, q_ins=q_ins, temps_ins=temps_ins,
                      th_needed=th_needed, q_need=q_need, temps_need=temps_need, chest_area=chest_area,
                      Q_chest=Q_chest),
            regen=dict(Q_regen_in=Q_regen_in, Q_regen_out=Q_regen_out, Q_air_need=Q_air_need, K=K_regen, dT_lm=dT_lm))

if __name__ == '__main__':
    print('Qnet %.0f  L0 %.3f  Va %.3f  V0 %.3f' % (Qnet, L0, Va, V0))
    print('油耗 %.0f kg/h (%.1f t/d), 玻璃 %.0f kg/h' % (B_h, B_d, glass_h))
    print('熔窑 %.2f×%.2f = %.1f m2, 冷却部 %.1f m2, 总 %.1f' % (Lm, W, area_melt, A_cool, area_total))
    print('小炉 %d 对, 间距 %.2f m, 火焰覆盖 %.1f%%' % (n_pairs, port_pitch, n_pairs * port_w / Lm * 100))
    print('蓄热室 V %.0f m3 (%.0f /室), F %.0f m2' % (V_regen_real, V_cham_real, F_regen))
    print('理论燃烧温度 %.0f, 实际 %.0f' % (t_li, t_actual))
    print('热负荷 %.0f kJ/(m2·h) = %.2f MW/m2' % (q_area, q_area / 3600 / 1000))
    print('收入 %.1f MJ/h; 其他 %.1f (%.2f%%)' % (Q_in_total, Q_other, Q_other / Q_in_total * 100))
    print('烟气 %.0f Nm3/h, 空气 %.0f Nm3/h' % (B_h * Va, B_h * La))
    for n, v in items_out:
        print('  %-12s %9.1f MJ/h  %5.2f%%' % (n, v, v / Q_in_total * 100))
    for n, a, q in surf:
        print('  %-10s A=%7.1f m2  q=%4.1f kW/m2  Q=%7.2f MW' % (n, a, q, a * q / 1000))
    print('胸墙常规: q=%.0f W/m2, 温度 %s' % (q_std, [round(t, 1) for t in temps_std]))
    print('60℃: 需 %.0f mm 微孔板, q=%.0f W/m2, 温度 %s' % (th_needed * 1000, q_need, [round(t, 1) for t in temps_need]))
    print('300mm 微孔板: q=%.0f, 外壁 %.1f℃' % (q_ins, temps_ins[-1]))
    print('澄清区胸墙 %.1f m2, 散热 %.1f kW' % (chest_area, Q_chest))
    print('蓄热室 K=%.1f W/(m2·K), dT=%.0f' % (K_regen, dT_lm))
    with open(OUT, 'w', encoding='utf-8') as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
