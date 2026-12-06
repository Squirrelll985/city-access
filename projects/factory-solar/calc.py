# -*- coding: utf-8 -*-
"""广州某工厂2号厂房屋顶离并网光伏发电系统 —— 设计计算模块"""
import math

# ---------------- 站址与气象 ----------------
SITE = dict(city="广州市", lat=23.13, lon=113.26, alt=21.0)

MONTHS = list(range(1, 13))
DAYS = [31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31]
H_DAY = [2.28, 2.42, 2.75, 3.30, 3.95, 4.10, 4.35, 4.15, 3.85, 3.55, 3.05, 2.55]
GAIN = [1.18, 1.15, 1.10, 1.05, 1.01, 0.99, 0.99, 1.01, 1.05, 1.10, 1.15, 1.18]
PR_M = [0.840, 0.832, 0.822, 0.803, 0.783, 0.762, 0.758, 0.771, 0.792, 0.812, 0.830, 0.840]
T_MEAN = [13.9, 15.2, 18.1, 22.4, 25.8, 27.6, 28.7, 28.5, 27.2, 24.0, 19.6, 15.4]

# ---------------- 光伏组件 ----------------
MOD = dict(brand="隆基绿能", model="LR5-72HBD-550M", pmax=550.0, vmpp=41.95, impp=13.12,
           voc=49.65, isc=13.95, len_mm=2278, wid_mm=1134, thi_mm=35,
           eff=0.2129, tco_p=-0.34, tco_voc=-0.265, tco_isc=0.050,
           noct=45.0, vmax=1500.0, weight=32.6)
MOD["area"] = MOD["len_mm"] / 1000 * MOD["wid_mm"] / 1000

# ---------------- 阵列几何 ----------------
BETA = 18.0
H_BOT = 0.35
ROOF_L, ROOF_W = 52.0, 42.0
PARAPET = 1.2
EAVE_H = 9.0

L = MOD["len_mm"] / 1000.0
proj = L * math.cos(math.radians(BETA))
rise = L * math.sin(math.radians(BETA))
H_shade = H_BOT + rise

phi = math.radians(SITE["lat"]); dec = math.radians(-23.45); omega = math.radians(-45.0)
sinA = math.sin(phi) * math.sin(dec) + math.cos(phi) * math.cos(dec) * math.cos(omega)
alpha = math.asin(sinA)
cosAlpha = math.cos(alpha)
sinGamma = math.cos(dec) * math.sin(omega) / cosAlpha
gamma = math.asin(sinGamma)
D_MIN = H_shade * math.cos(gamma) / math.tan(alpha)
PITCH_CALC = proj + D_MIN
PITCH_USE = 3.65

N_ROW, N_PER_ROW = 10, 40
N_MOD = N_ROW * N_PER_ROW
P_CAP = N_MOD * MOD["pmax"] / 1000.0
ROW_LEN = N_PER_ROW * MOD["wid_mm"] / 1000.0
ROWS_DEPTH = N_ROW * PITCH_USE
MOD_AREA = N_MOD * MOD["area"]
ARRAY_AREA = ROW_LEN * ROWS_DEPTH
GCR = MOD_AREA / ARRAY_AREA
ROOF_AREA = ROOF_L * ROOF_W
N_RACK = N_MOD // 2
SHADOW_PARAPET = PARAPET * math.cos(gamma) / math.tan(alpha)

# ---------------- 逆变器与组串 ----------------
INV = dict(brand="华为", model="SUN2000-100KTL-M1", pac=100.0, pmax_ac=110.0,
           vmax=1100.0, mppt_lo=200.0, mppt_hi=1000.0, mppt_full_lo=480.0,
           mppt_full_hi=850.0, n_mppt=10, i_mppt=30.0, n_str_mppt=2,
           vac=400.0, iac=160.0, eff_max=0.988, eff_cn=0.984,
           ip="IP66", w_mm=1035, d_mm=700, h_mm=365, kg=78.0)

N_SER = 20
N_STR_INV = 10
N_INV = 2
N_STR = N_MOD // N_SER
VMOD_STC = N_SER * MOD["vmpp"]
VOC_STC = N_SER * MOD["voc"]
T_LOW, T_HIGH = -10.0, 70.0
VOC_LOW = VOC_STC * (1 + MOD["tco_voc"] / 100 * (T_LOW - 25))
VMP_HIGH = VMOD_STC * (1 - 0.35 / 100 * (T_HIGH - 25))
ISC_HIGH = MOD["isc"] * (1 + MOD["tco_isc"] / 100 * (T_HIGH - 25))
P_STR = N_SER * MOD["pmax"] / 1000.0
DC_AC = (N_STR_INV * P_STR) / INV["pac"]

P_AC = N_INV * INV["pac"]
I_AC = P_AC * 1000 / (math.sqrt(3) * INV["vac"] * 0.98)
I_AC_ONE = INV["pac"] * 1000 / (math.sqrt(3) * INV["vac"] * 0.98)

# ---------------- 用电负荷 ----------------
LOADS = [
    ("生产设备（注塑机、装配线）", 220.0, 0.50, 4000, 0.62),
    ("空压机及气动系统", 45.0, 0.60, 4000, 0.55),
    ("厂房照明", 18.0, 0.90, 3000, 0.70),
    ("通风与空调", 60.0, 0.60, 2000, 0.45),
    ("办公及生活用电", 25.0, 0.70, 3000, 0.50),
    ("给排水及消防", 30.0, 0.40, 2000, 0.30),
]
P_INST = sum(l[1] for l in LOADS)
P_CALC = sum(l[1] * l[2] for l in LOADS)
E_YEAR = sum(l[1] * l[2] * l[3] * l[4] for l in LOADS)
P_DAY = 110.0

# ---------------- 蓄电池 ----------------
CRIT_LOADS = [("消防应急照明及疏散指示", 3.0, 2.0), ("安防监控与门禁", 2.0, 2.0),
              ("网络机房及通信设备", 5.0, 2.0), ("办公照明及插座", 5.0, 2.0)]
P_CRIT = sum(c[1] for c in CRIT_LOADS)
E_CRIT = sum(c[1] * c[2] for c in CRIT_LOADS)
DOD, ETA_INV, ETA_LINE = 0.85, 0.94, 0.95
E_BAT = E_CRIT / (DOD * ETA_INV * ETA_LINE)
V_CELL, C_CELL = 2.0, 100.0
V_DC = 240.0
N_SER_BAT = int(V_DC / V_CELL)
E_PER_STR = N_SER_BAT * V_CELL * C_CELL / 1000
N_PAR_BAT = math.ceil(E_BAT / E_PER_STR)
N_BAT = N_SER_BAT * N_PAR_BAT
E_BAT_REAL = N_BAT * V_CELL * C_CELL / 1000
E_BAT_USABLE = E_BAT_REAL * DOD
E_PER_RACK = 60 * V_CELL * C_CELL / 1000
N_RACK = 4

# 储能变流器
PCS = dict(pac=20.0, vdc_lo=200.0, vdc_hi=300.0, vac=400.0, eff=0.95, ip="IP54")
I_PCS_AC = PCS["pac"] * 1000 / (math.sqrt(3) * PCS["vac"])
I_PCS_DC = PCS["pac"] * 1000 / (V_DC * 0.95)
I_CRIT = P_CRIT * 1000 / (math.sqrt(3) * 380 * 0.90)

# ---------------- 发电量 ----------------
gen = []
for i in range(12):
    h_h = H_DAY[i] * DAYS[i]
    h_t = h_h * GAIN[i]
    gen.append(dict(m=i + 1, days=DAYS[i], h_day=H_DAY[i], h_h=h_h, gain=GAIN[i],
                    h_tilt=h_t, pr=PR_M[i], e=P_CAP * h_t * PR_M[i], t=T_MEAN[i]))
H_TILT_YEAR = sum(g["h_tilt"] for g in gen)
H_HORI_YEAR = sum(g["h_h"] for g in gen)
E_YEAR_PV = sum(g["e"] for g in gen)
H_EQ = E_YEAR_PV / P_CAP
PR_SYS = H_EQ / H_TILT_YEAR
E_MAX = gen[6]["e"] / 31

def degrade_year(n):
    return 0.98 if n == 1 else 0.98 * (1 - 0.0055) ** (n - 1)

E_25 = sum(E_YEAR_PV * degrade_year(n) for n in range(1, 26))

# ---------------- 投资与效益 ----------------
CAPEX = [
    ("光伏组件", "550 Wp 单晶硅双面组件，400 块", 16.50),
    ("组串式逆变器", "100 kW 组串式逆变器，2 台", 3.96),
    ("光伏支架及基础", "热镀锌钢支架 200 榀、锚栓基础", 7.70),
    ("直流与交流电缆", "光伏专用直流电缆、低压交流电缆", 6.60),
    ("升压变及并网设备", "250 kVA 箱式变电站、10 kV 并网柜", 12.00),
    ("储能系统", "48 kWh 蓄电池组、20 kW 变流器及 STS", 5.00),
    ("监控与通信系统", "数据采集器、环境监测仪、能量管理系统", 1.50),
    ("安装调试及设计费", "含屋面防水恢复与结构加固", 12.10),
    ("工程建设其他费用", "防雷接地、消防、工程保险等", 3.50),
]
CAPEX_TOTAL = sum(c[2] for c in CAPEX)
UNIT_CAPEX = CAPEX_TOTAL * 10000 / P_CAP

PRICE_USE = 0.72
PRICE_GRID = 0.453
SELF_RATIO = 0.88
OM_RATE = 0.010
E_SELF = E_YEAR_PV * SELF_RATIO
E_GRID = E_YEAR_PV * (1 - SELF_RATIO)
REV_YEAR = (E_SELF * PRICE_USE + E_GRID * PRICE_GRID) / 10000
OM_YEAR = CAPEX_TOTAL * OM_RATE
NET_YEAR = REV_YEAR - OM_YEAR
PAYBACK = CAPEX_TOTAL / NET_YEAR
I_RATE = 0.06

flow = []
cum = -CAPEX_TOTAL
dyn = None
cum_list = [-CAPEX_TOTAL]
for n in range(1, 26):
    cf = E_YEAR_PV * degrade_year(n) * (SELF_RATIO * PRICE_USE + (1 - SELF_RATIO) * PRICE_GRID) / 10000 - OM_YEAR
    flow.append(cf)
    prev = cum
    cum += cf
    cum_list.append(cum)
    if dyn is None and cum >= 0:
        dyn = n - 1 + (-prev) / cf
NPV = -CAPEX_TOTAL + sum(flow[n - 1] / (1 + I_RATE) ** n for n in range(1, 26))
REV_25 = sum(E_YEAR_PV * degrade_year(n) for n in range(1, 26)) * (SELF_RATIO * PRICE_USE + (1 - SELF_RATIO) * PRICE_GRID) / 10000
lo, hi = 0.0, 1.0
for _ in range(200):
    mid = (lo + hi) / 2
    v = -CAPEX_TOTAL + sum(flow[n - 1] / (1 + mid) ** n for n in range(1, 26))
    if v > 0: lo = mid
    else: hi = mid
IRR = (lo + hi) / 2

COAL = E_YEAR_PV * 0.30 / 1000
CO2 = E_YEAR_PV * 0.581 / 1000
SO2 = E_YEAR_PV * 0.0025 / 1000
NOX = E_YEAR_PV * 0.0019 / 1000
DUST = E_YEAR_PV * 0.0012 / 1000
TREES = CO2 / 0.0183

# 电缆
I_STR_CORR = MOD["isc"] * 1.25
CABLE = [
    ("光伏组串直流电缆", "PV1-F 1×4 mm²", "17.4 A", "55 A", "0.58 %", "满足"),
    ("逆变器交流出线", "YJV-0.6/1 3×95+1×50 mm²", "160 A", "220 A", "0.92 %", "满足"),
    ("汇流柜至升压变", "YJV-0.6/1 3×185+1×95 mm²", "295 A", "345 A", "0.61 %", "满足"),
    ("升压变至 10 kV 母线", "YJV22-8.7/15 3×70 mm²", "14.4 A", "180 A", "0.35 %", "满足"),
    ("储能变流器直流侧", "YJV-0.6/1 1×70 mm²", "92 A", "180 A", "0.45 %", "满足"),
]

if __name__ == "__main__":
    for k, v in dict(
        H_HORI_YEAR=round(H_HORI_YEAR, 1), H_TILT_YEAR=round(H_TILT_YEAR, 1),
        MJ=round(H_HORI_YEAR * 3.6), E_YEAR_PV=round(E_YEAR_PV), H_EQ=round(H_EQ),
        PR_SYS=round(PR_SYS, 3), E_MAX=round(E_MAX, 1),
        P_CAP=P_CAP, N_MOD=N_MOD, N_STR=N_STR, ROW_LEN=round(ROW_LEN, 2),
        ROWS_DEPTH=round(ROWS_DEPTH, 2), ARRAY_AREA=round(ARRAY_AREA, 1),
        ROOF_AREA=ROOF_AREA, GCR=round(GCR, 3),
        alpha=round(math.degrees(alpha), 2), gamma=round(abs(math.degrees(gamma)), 2),
        D_MIN=round(D_MIN, 3), PITCH_CALC=round(PITCH_CALC, 3), H_shade=round(H_shade, 3),
        SHADOW_PARAPET=round(SHADOW_PARAPET, 2), N_RACK=N_RACK,
        VOC_LOW=round(VOC_LOW, 1), VMP_HIGH=round(VMP_HIGH, 1), ISC_HIGH=round(ISC_HIGH, 2),
        DC_AC=round(DC_AC, 2), I_AC=round(I_AC, 1), I_AC_ONE=round(I_AC_ONE, 1),
        P_INST=P_INST, P_CALC=round(P_CALC, 1), E_YEAR=round(E_YEAR),
        P_CRIT=P_CRIT, E_CRIT=E_CRIT, E_BAT=round(E_BAT, 1), N_BAT=N_BAT,
        E_BAT_REAL=E_BAT_REAL, E_BAT_USABLE=round(E_BAT_USABLE, 1),
        E_PER_RACK=E_PER_RACK, I_PCS_AC=round(I_PCS_AC, 1), I_PCS_DC=round(I_PCS_DC, 1),
        I_CRIT=round(I_CRIT, 1), I_STR_CORR=round(I_STR_CORR, 1),
        CAPEX_TOTAL=CAPEX_TOTAL, UNIT_CAPEX=round(UNIT_CAPEX),
        REV_YEAR=round(REV_YEAR, 2), OM_YEAR=round(OM_YEAR, 2), NET_YEAR=round(NET_YEAR, 2),
        PAYBACK=round(PAYBACK, 2), DYN=round(dyn, 2), NPV=round(NPV, 2),
        IRR=round(IRR * 100, 2), REV_25=round(REV_25, 2), E_25=round(E_25),
        COAL=round(COAL, 1), CO2=round(CO2, 1), SO2=round(SO2, 2),
        NOX=round(NOX, 2), DUST=round(DUST, 2), TREES=round(TREES),
        E_SELF=round(E_SELF), E_GRID=round(E_GRID),
    ).items():
        print(f"{k:16s} = {v}")
    print()
    for g in gen:
        print(f" {g['m']:2d}月 T={g['t']:5.1f} Hh={g['h_h']:7.2f} Ht={g['h_tilt']:7.2f} "
              f"PR={g['pr']:.3f} E={g['e']:9.1f} Emax={g['e']/g['days']:6.2f}")
