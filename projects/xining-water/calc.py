# -*- coding: utf-8 -*-
"""西宁市城东区污水处理厂工程设计 —— 统一计算模型
所有说明书、图纸中的数值均取自本文件，保证全文一致。
"""
import json, math, os

D = {}

# ---------------------------------------------------------------- 基础资料
D['city'] = '青海省西宁市'
D['district'] = '城东区'
D['pop_service'] = 10.0e4          # 服务人口 人
D['quota'] = 100.0                 # 综合生活用水定额 L/(人·d)
D['coef_discharge'] = 0.8          # 排放系数
D['coef_collect'] = 1.00           # 收集率
D['ind_A'] = 1200.0                # 工业废水 A 厂 m3/d
D['ind_B'] = 800.0                 # 工业废水 B 厂 m3/d
D['ind_SS'] = 300.0
D['ind_BOD'] = 50.0
D['ind_NH'] = 1.2
D['ind_K'] = 1.2                   # 工业废水变化系数

# 生活污水量
Q_dom = D['pop_service'] * D['quota'] * D['coef_discharge'] * D['coef_collect'] / 1000.0   # m3/d
D['Q_dom'] = Q_dom                                        # 8000
D['Q_ind'] = D['ind_A'] + D['ind_B']                      # 2000
D['Q_unforeseen'] = (Q_dom + D['Q_ind']) * 0.10           # 1000
D['Q_avg'] = Q_dom + D['Q_ind'] + D['Q_unforeseen']       # 11000

# 总变化系数（内差）
def Kz(Lps):
    tbl = [(5, 2.7), (15, 2.4), (40, 2.1), (70, 2.0), (100, 1.9), (200, 1.8), (500, 1.6), (1000, 1.5)]
    if Lps >= 1000:
        return 1.5
    for i in range(len(tbl) - 1):
        x1, y1 = tbl[i]; x2, y2 = tbl[i + 1]
        if x1 <= Lps <= x2:
            return y1 + (y2 - y1) * (Lps - x1) / (x2 - x1)
    return 2.7

D['Q_dom_Lps'] = Q_dom * 1000 / 86400.0
D['Kz'] = round(Kz(D['Q_dom_Lps']), 2)                    # 1.92
Qmax = D['Kz'] * Q_dom + D['ind_K'] * D['Q_ind'] + D['Q_unforeseen']
D['Q_max'] = Qmax                                         # 18760
D['Q_max_h'] = Qmax / 24.0
D['Q_max_s'] = Qmax / 86400.0
D['Q_avg_h'] = D['Q_avg'] / 24.0
D['Q_avg_s'] = D['Q_avg'] / 86400.0

# ---------------------------------------------------------------- 水质
g_BOD, g_SS, g_TN, g_TP = 50.0, 50.0, 10.0, 0.9   # g/(人·d) 预测用
S_BOD_c = (D['pop_service'] * g_BOD + D['Q_ind'] * D['ind_BOD']) / D['Q_avg']
S_SS_c = (D['pop_service'] * g_SS + D['Q_ind'] * D['ind_SS']) / D['Q_avg']
S_TN_c = (D['pop_service'] * g_TN) / D['Q_avg']
S_TP_c = (D['pop_service'] * g_TP) / D['Q_avg']
D['S_BOD_calc'] = S_BOD_c
D['S_SS_calc'] = S_SS_c
D['S_TN_calc'] = S_TN_c
D['S_TP_calc'] = S_TP_c

D['in_COD'] = 400.0
D['in_BOD'] = 200.0
D['in_SS'] = 220.0
D['in_NH'] = 40.0
D['in_TN'] = 50.0
D['in_TP'] = 4.5
D['in_pH'] = '6.5~8.5'

D['out_COD'] = 50.0
D['out_BOD'] = 10.0
D['out_SS'] = 10.0
D['out_NH'] = 5.0
D['out_TN'] = 15.0
D['out_TP'] = 0.5
D['out_coli'] = 1000

for k, a, b in [('COD', 'in_COD', 'out_COD'), ('BOD', 'in_BOD', 'out_BOD'), ('SS', 'in_SS', 'out_SS'),
                ('NH', 'in_NH', 'out_NH'), ('TN', 'in_TN', 'out_TN'), ('TP', 'in_TP', 'out_TP')]:
    D['eta_' + k] = (D[a] - D[b]) / D[a] * 100.0

# ---------------------------------------------------------------- 1 粗格栅
g = {}
g['n'] = 2
g['Q1'] = D['Q_max_s'] / 2
g['e'] = 0.020; g['h'] = 0.50; g['v'] = 0.60; g['alpha'] = 60.0
g['S'] = 0.010; g['beta'] = 2.42; g['k'] = 3.0
g['n_bar'] = g['Q1'] * math.sqrt(math.sin(math.radians(g['alpha']))) / (g['e'] * g['h'] * g['v'])
g['n_bar_i'] = int(math.ceil(g['n_bar']))
g['B'] = g['S'] * (g['n_bar_i'] - 1) + g['e'] * g['n_bar_i']
g['xi'] = g['beta'] * (g['S'] / g['e']) ** (4 / 3)
g['h0'] = g['xi'] * g['v'] ** 2 / (2 * 9.81) * math.sin(math.radians(g['alpha']))
g['h1'] = g['k'] * g['h0']
g['h2'] = 0.30
g['H'] = g['h'] + g['h1'] + g['h2']
g['B1'] = g['B'] + 0.40
g['l1'] = (g['B1'] - g['B']) / (2 * math.tan(math.radians(20)))
g['l2'] = g['l1'] / 2
g['L'] = g['l1'] + g['l2'] + 0.5 + 1.0 + g['H'] / math.tan(math.radians(g['alpha']))
g['W1'] = 0.05
g['W'] = D['Q_max'] * g['W1'] / 1000.0
D['gross'] = g

# ---------------------------------------------------------------- 2 提升泵房
p = {}
p['Q1'] = D['Q_max_h']
p['n_work'] = 2; p['n_stand'] = 1
p['q_pump'] = math.ceil(p['Q1'] / p['n_work'] / 10.0) * 10.0     # m3/h
p['H_static'] = 8.18
p['H_loss'] = 1.50
p['H_free'] = 1.00
p['H_pump'] = p['H_static'] + p['H_loss'] + p['H_free']
p['t_ret'] = 5.0
p['V_sump'] = p['Q1'] * p['t_ret'] / 60.0
p['h_eff'] = 2.0
p['A_sump'] = p['V_sump'] / p['h_eff']
p['L_sump'], p['B_sump'] = 6.0, math.ceil(p['A_sump'] / 6.0 * 10) / 10.0
D['pump'] = p

# ---------------------------------------------------------------- 3 细格栅
fg = {}
fg['n'] = 2
fg['Q1'] = D['Q_max_s'] / 2
fg['e'] = 0.010; fg['h'] = 0.50; fg['v'] = 0.60; fg['alpha'] = 60.0
fg['S'] = 0.010; fg['beta'] = 2.42; fg['k'] = 3.0
fg['n_bar'] = fg['Q1'] * math.sqrt(math.sin(math.radians(60))) / (fg['e'] * fg['h'] * fg['v'])
fg['n_bar_i'] = int(math.ceil(fg['n_bar']))
fg['B'] = fg['S'] * (fg['n_bar_i'] - 1) + fg['e'] * fg['n_bar_i']
fg['xi'] = fg['beta'] * (fg['S'] / fg['e']) ** (4 / 3)
fg['h0'] = fg['xi'] * fg['v'] ** 2 / (2 * 9.81) * math.sin(math.radians(60))
fg['h1'] = fg['k'] * fg['h0']
fg['h2'] = 0.30
fg['H'] = fg['h'] + fg['h1'] + fg['h2']
fg['B1'] = fg['B'] + 0.40
fg['l1'] = (fg['B1'] - fg['B']) / (2 * math.tan(math.radians(20)))
fg['l2'] = fg['l1'] / 2
fg['L'] = fg['l1'] + fg['l2'] + 0.5 + 1.0 + fg['H'] / math.tan(math.radians(60))
fg['W1'] = 0.08
fg['W'] = D['Q_max'] * fg['W1'] / 1000.0
D['fine'] = fg

# ---------------------------------------------------------------- 4 曝气沉砂池
s = {}
s['n'] = 2
s['Q1'] = D['Q_max_s'] / 2
s['t'] = 2.0
s['H'] = 2.0
s['v_h'] = 0.06
s['A'] = s['Q1'] / s['v_h']
s['B'] = math.ceil(s['A'] / s['H'] * 10) / 10.0
s['A_real'] = s['B'] * s['H']
s['v_real'] = s['Q1'] / s['A_real']
s['L'] = max(60 * s['v_real'] * s['t'], 60 * s['v_h'] * s['t'])
s['L'] = math.ceil(s['L'] * 10) / 10.0
s['V'] = s['B'] * s['H'] * s['L']
s['t_real'] = s['V'] / s['Q1'] / 60.0
s['h1'] = 0.50
s['H_total'] = s['H'] + s['h1'] + 0.30
s['D_air'] = 0.15
s['q_air'] = 3600 * s['D_air'] * D['Q_max_s']
s['W1'] = 0.03
s['sand'] = D['Q_max'] * s['W1'] / 1000.0
s['sand_2d'] = s['sand'] * 2
s['hopper_up'] = 1.5; s['hopper_down'] = 0.5; s['hopper_h'] = 0.9
s['hopper_V'] = s['hopper_h'] / 3 * (s['hopper_up'] ** 2 + s['hopper_down'] ** 2 + s['hopper_up'] * s['hopper_down'])
D['grit'] = s

# ---------------------------------------------------------------- 5 A2/O
a = {}
a['Q'] = D['Q_avg']
a['S0'] = D['in_BOD']; a['Se'] = D['out_BOD']
a['Nk'] = D['in_NH']; a['Nte'] = D['out_NH']
a['Nt'] = D['in_TN']; a['Nte_TN'] = D['out_TN']
a['X'] = 4.0                      # MLSS g/L
a['f'] = 0.7                      # MLVSS/MLSS
a['Y'] = 0.60
a['Kd20'] = 0.05
a['theta_c'] = 20.0
a['tp'] = 1.5                     # 厌氧 HRT h
a['T_design'] = 10.0
a['Vp'] = a['Q'] * a['tp'] / 24.0

a['dXv'] = a['Y'] * a['Q'] * (a['S0'] - a['Se']) / 1000.0
a['Kde20'] = 0.05
a['Kde'] = a['Kde20'] * 1.08 ** (a['T_design'] - 20)
a['Vn'] = (0.001 * a['Q'] * (a['Nk'] - a['Nte']) - 0.12 * a['dXv']) / (a['Kde'] * a['X'])
a['Kd'] = a['Kd20'] * 1.04 ** (a['T_design'] - 20)
a['V0'] = a['Q'] * (a['S0'] - a['Se']) * a['theta_c'] * a['Y'] / (1000 * a['X'] * (1 + a['Kd20'] * a['theta_c']))
a['V'] = a['Vp'] + a['Vn'] + a['V0']
a['HRT'] = a['V'] / a['Q'] * 24
a['HRT_an'] = a['Vp'] / a['Q'] * 24
a['HRT_ax'] = a['Vn'] / a['Q'] * 24
a['HRT_ox'] = a['V0'] / a['Q'] * 24
a['Ls'] = a['Q'] * a['S0'] / (1000 * a['V'] * a['X'])
a['Lv'] = a['Q'] * a['S0'] / a['V'] / 1000
# 硝化校核
a['mu_N'] = 0.47 * math.exp(0.098 * (a['T_design'] - 15)) * (a['Nte'] / (1 + a['Nte'])) * (2.0 / (1 + 2.0))
a['theta_min'] = 1 / a['mu_N']
a['theta_req'] = 3 * a['theta_min']
# 回流比
a['R_in'] = 2.00
a['R'] = 1.00
a['eta_max'] = (a['R_in'] + a['R']) / (1 + a['R_in'] + a['R']) * 100
a['eta_N'] = (a['Nt'] - a['Nte_TN']) / a['Nt'] * 100
a['QR_in'] = a['R_in'] * a['Q']
a['QR'] = a['R'] * a['Q']
# 需氧量
aa, bb, cc = 1.47, 4.57, 1.42
t1 = aa * 0.001 * a['Q'] * (a['S0'] - a['Se'])
t2 = cc * a['dXv']
t3 = bb * (0.001 * a['Q'] * (a['Nk'] - a['Nte']) - 0.12 * a['dXv'])
t4 = 0.62 * bb * (0.001 * a['Q'] * (a['Nt'] - a['Nte_TN']) - 0.12 * a['dXv'])
a['O2_t1'], a['O2_t2'], a['O2_t3'], a['O2_t4'] = t1, t2, t3, t4
a['O2'] = t1 - t2 + t3 - t4
a['O2_h'] = a['O2'] / 24.0
# 标准需氧量
Cs20, Cs25 = 9.17, 8.38
alpha, beta_c, rho, C_res = 0.82, 0.95, 1.0, 2.0
Pb_local = 0.769e5            # 西宁海拔 2261 m 当地大气压 Pa
h_diff = 5.5
Pb = Pb_local + 9.8e3 * h_diff
EA = 0.20
Ot = 21 * (1 - EA) / (79 + 21 * (1 - EA))
Csb25 = Cs25 * (Pb / 2.026e5 + Ot / 42.0)
R0 = a['O2'] * Cs20 / (alpha * (beta_c * rho * Csb25 - C_res)) / 1.024 ** (25 - 20)
a['Pb'] = Pb; a['Ot'] = Ot * 100; a['Csb25'] = Csb25
a['R0'] = R0; a['R0_h'] = R0 / 24.0
a['EA'] = EA
a['Gs'] = R0 / (0.28 * EA)
a['Gs_h'] = a['Gs'] / 24.0
a['Gs_min'] = a['Gs_h'] / 60
# 池体尺寸
a['n_group'] = 2
a['H_eff'] = 6.0
a['h_free'] = 1.0
a['V_group'] = a['V'] / a['n_group']
a['A_group'] = a['V_group'] / a['H_eff']
a['B'] = 12.0
a['L'] = a['A_group'] / a['B']
a['L1'] = a['Vp'] / a['n_group'] / a['H_eff'] / a['B']
a['L2'] = a['Vn'] / a['n_group'] / a['H_eff'] / a['B']
a['L3'] = a['V0'] / a['n_group'] / a['H_eff'] / a['B']
a['L1_r'] = math.ceil(a['L1'] * 2) / 2
a['L2_r'] = math.ceil(a['L2'] * 2) / 2
a['L3_r'] = math.ceil(a['L3'] * 2) / 2
a['L_r'] = a['L1_r'] + a['L2_r'] + a['L3_r']
a['H_total'] = a['H_eff'] + a['h_free']
a['Vp_a'] = a['L1_r'] * a['B'] * a['H_eff'] * a['n_group']
a['Vn_a'] = a['L2_r'] * a['B'] * a['H_eff'] * a['n_group']
a['V0_a'] = a['L3_r'] * a['B'] * a['H_eff'] * a['n_group']
a['V_a'] = a['Vp_a'] + a['Vn_a'] + a['V0_a']
a['HRT_a'] = a['V_a'] / a['Q'] * 24
a['HRT_an_a'] = a['Vp_a'] / a['Q'] * 24
a['HRT_ax_a'] = a['Vn_a'] / a['Q'] * 24
a['HRT_ox_a'] = a['V0_a'] / a['Q'] * 24
a['Ls_a'] = a['Q'] * a['S0'] / (1000 * a['V_a'] * a['X'])
a['Lv_a'] = a['Q'] * a['S0'] / a['V_a'] / 1000
a['theta_c_a'] = a['V_a'] * a['X'] / a['dXv'] if a['dXv'] else 0
# 曝气器
a['n_disc'] = 1320
a['disc_air'] = a['Gs_h'] / a['n_disc']
a['disc_area'] = (a['L3_r'] * a['B'] * a['n_group']) / a['n_disc']
# 搅拌器/回流泵
a['n_mixer_an'] = 2
a['n_mixer_ax'] = 4
a['n_pump_in'] = 3
a['q_pump_in'] = a['QR_in'] / 24 / 2
a['n_pump_r'] = 3
a['q_pump_r'] = a['QR'] / 24 / 2
a['n_pump_w'] = 2
# 剩余污泥
a['dX'] = a['V'] * a['X'] / a['theta_c']
a['dX_kg'] = a['dX']
a['sludge_m3'] = a['dX'] / (1 - 0.992) / 1000.0
a['q_pump_w'] = a['sludge_m3'] / 12.0
D['ao'] = a

# ---------------------------------------------------------------- 6 二沉池
c = {}
c['n'] = 2
c['Q1'] = D['Q_max_h'] / c['n']
c['qs'] = 0.75
c['A_req'] = c['Q1'] / c['qs']
c['D_calc'] = math.sqrt(4 * c['A_req'] / math.pi)
c['D'] = 26.0
c['A'] = math.pi * c['D'] ** 2 / 4
c['qs_real'] = c['Q1'] / c['A']
c['h_eff'] = 2.8
c['V'] = c['A'] * c['h_eff']
c['t'] = c['V'] / c['Q1']
c['h1'] = 0.30; c['h3'] = 0.30; c['h4'] = 0.30
c['hopper_r_up'] = 2.0; c['hopper_h'] = 1.5; c['hopper_r_dn'] = 0.4
c['hopper_V'] = math.pi * c['hopper_h'] / 3 * (c['hopper_r_up'] ** 2 + c['hopper_r_dn'] ** 2 + c['hopper_r_up'] * c['hopper_r_dn'])
c['H_bank'] = c['h1'] + c['h_eff'] + c['h3'] + c['h4']
c['H_center'] = c['H_bank'] + c['hopper_h']
c['Xs'] = D['ao']['X']
c['solid_load'] = D['Q_max_h'] * (1 + D['ao']['R']) * c['Xs'] / c['n'] / c['A']
D['sec'] = c

# ---------------------------------------------------------------- 7 消毒接触池
d = {}
d['n'] = 2
d['t'] = 30.0
d['V'] = D['Q_max_h'] * d['t'] / 60.0
d['V1'] = d['V'] / d['n']
d['H'] = 2.5
d['n_corridor'] = 4
d['b'] = 1.5
d['L'] = d['V1'] / (d['H'] * d['b'] * d['n_corridor'])
d['L'] = math.ceil(d['L'] * 2) / 2
d['V1_real'] = d['H'] * d['b'] * d['n_corridor'] * d['L']
d['t_real'] = d['V1_real'] * d['n'] / D['Q_max_h'] * 60
d['B'] = d['n_corridor'] * d['b'] + (d['n_corridor'] - 1) * 0.3
d['H_total'] = d['H'] + 0.3
d['dose'] = 6.0
d['Cl'] = D['Q_max'] * d['dose'] / 1000.0
d['NaClO'] = d['Cl'] / 0.10
D['dis'] = d

# ---------------------------------------------------------------- 8 污泥浓缩池
t = {}
t['dX'] = D['ao']['dX']
t['n'] = 2
t['solid_load'] = 27.0
t['A_req'] = t['dX'] / t['solid_load']
t['D'] = math.ceil(math.sqrt(4 * t['A_req'] / t['n'] / math.pi) * 2) / 2
t['A'] = math.pi * t['D'] ** 2 / 4 * t['n']
t['load_real'] = t['dX'] / t['A']
t['V_in'] = t['dX'] / (1 - 0.992) / 1000.0
t['h_eff'] = 2.5
t['V'] = t['A'] * t['h_eff']
t['t'] = t['V'] / t['V_in'] * 24
t['V_out'] = t['dX'] / (1 - 0.97) / 1000.0
t['H_total'] = t['h_eff'] + 0.3 + 0.5
D['thick'] = t

# ---------------------------------------------------------------- 9 脱水
dw = {}
dw['n_work'] = 1; dw['n_stand'] = 1
dw['V_in'] = D['thick']['V_out']
dw['h_work'] = 8.0
dw['q_req'] = dw['V_in'] / dw['h_work']
dw['q_machine'] = 8.0
dw['cake'] = D['ao']['dX'] / (1 - 0.80) / 1000.0
dw['PAM'] = D['ao']['dX'] * 0.003
D['dewater'] = dw

# ---------------------------------------------------------------- 高程
e = {}
e['ground'] = 2204.50
e['flood'] = 2204.00
e['gw'] = 2202.00
e['pipe_in_bottom'] = 2198.00
e['pipe_in_DN'] = 800
e['pipe_in_fill'] = 0.65
e['w_in'] = e['pipe_in_bottom'] + e['pipe_in_DN'] / 1000 * e['pipe_in_fill']
e['h_gross'] = 0.10
e['w_after_gross'] = e['w_in'] - e['h_gross']
e['sump_top'] = e['w_after_gross']
e['sump_bottom'] = e['sump_top'] - D['pump']['h_eff']
e['h_lift'] = 8.18
e['w_fine_before'] = e['sump_top'] + e['h_lift']
e['h_fine'] = 0.12
e['w_fine_after'] = e['w_fine_before'] - e['h_fine']
e['h_grit'] = 0.15
e['w_grit_after'] = e['w_fine_after'] - e['h_grit']
e['h_ao'] = 0.35
e['w_ao_after'] = e['w_grit_after'] - e['h_ao']
e['h_sec_in'] = 0.03
e['w_sec'] = e['w_ao_after'] - e['h_sec_in']
e['h_sec'] = 0.30
e['w_sec_after'] = e['w_sec'] - e['h_sec']
e['h_dis_in'] = 0.05
e['w_dis'] = e['w_sec_after'] - e['h_dis_in']
e['h_dis'] = 0.20
e['w_dis_after'] = e['w_dis'] - e['h_dis']
e['h_out'] = 0.30
e['w_out'] = e['w_dis_after'] - e['h_out']
e['H_total_loss'] = e['w_fine_before'] - e['w_out']
e['free_above_flood'] = e['w_out'] - e['flood']
D['elev'] = e

# ---------------------------------------------------------------- 平面布置
L_plot, B_plot = 150.0, 110.0
D['plot'] = {'L': L_plot, 'B': B_plot, 'area': L_plot * B_plot}
D['road_w'] = 6.0
D['green_ratio'] = 0.32

# ---------------------------------------------------------------- 输出
def fmt(v, nd=2):
    if isinstance(v, float):
        s = ('%.' + str(nd) + 'f') % v
        return s
    return str(v)

if __name__ == '__main__':
    here = os.path.dirname(os.path.abspath(__file__))
    with open(os.path.join(here, 'data.json'), 'w', encoding='utf-8') as f:
        json.dump(D, f, ensure_ascii=False, indent=1)

    print('Q_dom=%.1f Q_ind=%.1f Q_unf=%.1f Q_avg=%.1f' % (Q_dom, D['Q_ind'], D['Q_unforeseen'], D['Q_avg']))
    print('Kz=%.2f  Qmax=%.0f  Qmax_h=%.2f  Qmax_s=%.4f' % (D['Kz'], Qmax, D['Q_max_h'], D['Q_max_s']))
    print('calc BOD=%.1f SS=%.1f TN=%.1f TP=%.2f' % (S_BOD_c, S_SS_c, S_TN_c, S_TP_c))
    print('--- 粗格栅 n=%.2f -> %d  B=%.2f xi=%.2f h0=%.4f h1=%.3f H=%.2f L=%.2f W=%.2f'
          % (g['n_bar'], g['n_bar_i'], g['B'], g['xi'], g['h0'], g['h1'], g['H'], g['L'], g['W']))
    print('--- 细格栅 n=%.2f -> %d  B=%.2f xi=%.2f h1=%.3f H=%.2f L=%.2f W=%.2f'
          % (fg['n_bar'], fg['n_bar_i'], fg['B'], fg['xi'], fg['h1'], fg['H'], fg['L'], fg['W']))
    print('--- 泵 q=%.0f H=%.1f V_sump=%.1f A=%.1f LxB=%.1fx%.1f' % (p['q_pump'], p['H_pump'], p['V_sump'], p['A_sump'], p['L_sump'], p['B_sump']))
    print('--- 沉砂池 B=%.1f A=%.2f v=%.3f L=%.1f V=%.1f t=%.2f q_air=%.0f sand=%.2f hopper=%.2f'
          % (s['B'], s['A_real'], s['v_real'], s['L'], s['V'], s['t_real'], s['q_air'], s['sand'], s['hopper_V']))
    print('--- A2O Vp=%.0f Vn=%.0f V0=%.0f V=%.0f HRT=%.2f (%.2f/%.2f/%.2f) Ls=%.4f Lv=%.3f'
          % (a['Vp'], a['Vn'], a['V0'], a['V'], a['HRT'], a['HRT_an'], a['HRT_ax'], a['HRT_ox'], a['Ls'], a['Lv']))
    print('    muN=%.4f thmin=%.2f threq=%.2f  O2=%.1f (%.1f kg/h)  R0=%.1f (%.1f kg/h) Gs=%.0f m3/h (%.1f m3/min)'
          % (a['mu_N'], a['theta_min'], a['theta_req'], a['O2'], a['O2_h'], R0, a['R0_h'], a['Gs_h'], a['Gs_min']))
    print('    Kde=%.5f Kd=%.5f dXv=%.1f  PB=%.3e Ot=%.2f Csb25=%.2f' % (a['Kde'], a['Kd'], a['dXv'], Pb, a['Ot'], Csb25))
    print('    L1=%.2f L2=%.2f L3=%.2f L=%.1f  dX=%.0f kg/d sludge=%.1f m3/d'
          % (a['L1'], a['L2'], a['L3'], a['L_r'], a['dX'], a['sludge_m3']))
    print('    Ls=%.4f Lv=%.3f | 实际 V=%.0f HRT=%.2f (%.2f/%.2f/%.2f) Ls=%.4f Lv=%.3f disc=%.2f m3/h %.3f m2'
          % (a['Ls'], a['Lv'], a['V_a'], a['HRT_a'], a['HRT_an_a'], a['HRT_ax_a'], a['HRT_ox_a'], a['Ls_a'], a['Lv_a'], a['disc_air'], a['disc_area']))
    print('    内回流泵 %.0f m3/h x2, 污泥回流泵 %.0f m3/h x2, 剩余污泥泵 %.1f m3/h' % (a['q_pump_in'], a['q_pump_r'], a['q_pump_w']))
    print('--- 二沉池 D=%.2f -> %.0f  A=%.1f qs=%.3f V=%.0f t=%.2f H=%.2f/%.2f solid=%.3f'
          % (c['D_calc'], c['D'], c['A'], c['qs_real'], c['V'], c['t'], c['H_bank'], c['H_center'], c['solid_load']))
    print('--- 消毒池 V=%.1f V1=%.1f L=%.1f B=%.1f t=%.1f Cl=%.1f NaClO=%.1f'
          % (d['V'], d['V1'], d['L'], d['B'], d['t_real'], d['Cl'], d['NaClO']))
    print('--- 浓缩池 A_req=%.1f D=%.1f A=%.1f load=%.1f V=%.1f t=%.1f Vin=%.1f Vout=%.1f'
          % (t['A_req'], t['D'], t['A'], t['load_real'], t['V'], t['t'], t['V_in'], t['V_out']))
    print('--- 脱水 q_req=%.2f cake=%.2f PAM=%.2f' % (dw['q_req'], dw['cake'], dw['PAM']))
    print('--- 高程: in_w=%.2f after_gross=%.2f fine=%.2f grit=%.2f ao=%.2f sec=%.2f dis=%.2f out=%.2f loss=%.2f free=%.2f'
          % (e['w_in'], e['w_after_gross'], e['w_fine_after'], e['w_grit_after'], e['w_ao_after'], e['w_sec'], e['w_dis'], e['w_out'], e['H_total_loss'], e['free_above_flood']))
    print('eta:', {k: round(v, 2) for k, v in D.items() if k.startswith('eta_')})
