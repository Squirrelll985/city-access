# -*- coding: utf-8 -*-
"""浮法玻璃配料计算（650 t/d）  基础：100kg 玻璃液"""
import json, numpy as np, os

OUT = os.path.join(os.path.dirname(__file__), 'data_glass.json')

# ---------------- 设计玻璃组成 ----------------
GLASS = [('SiO2', 72.40), ('Al2O3', 1.05), ('Fe2O3', 0.10), ('CaO', 8.40),
         ('MgO', 3.90), ('Na2O', 13.85), ('SO3', 0.30)]
G = dict(GLASS)

# ---------------- 原料化学成分（干基，%） ----------------
RAW = {
    '精砂':   dict(SiO2=98.90, Al2O3=0.50, Fe2O3=0.035, CaO=0.05, MgO=0.02, Na2O=0.00, SO3=0.00, LOI=0.45, H2O=5.0),
    '硅砂':   dict(SiO2=96.80, Al2O3=1.90, Fe2O3=0.155, CaO=0.25, MgO=0.10, Na2O=0.00, SO3=0.00, LOI=0.75, H2O=6.0),
    '白云石': dict(SiO2=1.05,  Al2O3=0.28, Fe2O3=0.090, CaO=31.25, MgO=20.35, Na2O=0.00, SO3=0.00, LOI=46.90, H2O=1.0),
    '石灰石': dict(SiO2=1.10,  Al2O3=0.18, Fe2O3=0.070, CaO=54.65, MgO=0.55, Na2O=0.00, SO3=0.00, LOI=43.40, H2O=1.0),
    '纯碱':   dict(SiO2=0.00,  Al2O3=0.00, Fe2O3=0.003, CaO=0.00, MgO=0.00, Na2O=58.03, SO3=0.00, LOI=41.17, H2O=0.3),
    '芒硝':   dict(SiO2=0.00,  Al2O3=0.00, Fe2O3=0.005, CaO=0.00, MgO=0.00, Na2O=43.02, SO3=55.57, LOI=0.00, H2O=1.0),
}
for k, v in RAW.items():
    v['SUM'] = sum(v[o] for o, _ in GLASS)

CULLET_RATE = 0.20
SODA_VOL = 0.015
GLAUBER_SHARE = 0.045
DAILY = 650.0
DAYS = 350

names = list(RAW.keys())
A = np.zeros((7, 7)); b = np.zeros(7)
for r, (ox, _) in enumerate([('SiO2', 0), ('Al2O3', 0), ('CaO', 0), ('MgO', 0), ('Na2O', 0)]):
    A[r, 0] = G[ox] / 100.0
    for j, n in enumerate(names):
        coef = RAW[n][ox] / 100.0
        if n == '纯碱' and ox == 'Na2O':
            coef *= (1 - SODA_VOL)
        A[r, 1 + j] = coef
    b[r] = G[ox]
A[5, 0] = 1 - CULLET_RATE
for j in range(6):
    A[5, 1 + j] = -CULLET_RATE
s = GLAUBER_SHARE
A[6, 6] = RAW['芒硝']['Na2O'] / 100.0 * (1 - s)
A[6, 5] = -s * RAW['纯碱']['Na2O'] / 100.0 * (1 - SODA_VOL)

sol = np.linalg.solve(A, b)
c = sol[0]
x = {n: float(sol[1 + j]) for j, n in enumerate(names)}

fe = G['Fe2O3'] / 100 * c + sum(x[n] * RAW[n]['Fe2O3'] / 100 for n in names)
so3_in = x['芒硝'] * RAW['芒硝']['SO3'] / 100
raw_total = sum(x.values())
batch = c + raw_total
glass_from_raw = 100.0 - c
loss = raw_total - glass_from_raw
na2o = c * G['Na2O'] / 100 + x['纯碱'] * RAW['纯碱']['Na2O'] / 100 * (1 - SODA_VOL) + x['芒硝'] * RAW['芒硝']['Na2O'] / 100
soda_na2o = x['纯碱'] * RAW['纯碱']['Na2O'] / 100 * (1 - SODA_VOL)
sulf_na2o = x['芒硝'] * RAW['芒硝']['Na2O'] / 100
sulf_share = sulf_na2o / (soda_na2o + sulf_na2o)

# 氧化物平衡
bal = []
for ox, val in GLASS:
    cul = c * val / 100
    rw = 0.0
    for n in names:
        coef = RAW[n][ox] / 100
        if n == '纯碱' and ox == 'Na2O':
            coef *= (1 - SODA_VOL)
        rw += x[n] * coef
    bal.append(dict(ox=ox, design=val, cullet=cul, raw=rw, total=cul + rw, diff=cul + rw - val))

# 气体的量
co2 = x['纯碱'] * RAW['纯碱']['LOI'] / 100 + x['白云石'] * RAW['白云石']['LOI'] / 100 + x['石灰石'] * RAW['石灰石']['LOI'] / 100
h2o = x['精砂'] * RAW['精砂']['LOI'] / 100 + x['硅砂'] * RAW['硅砂']['LOI'] / 100
dust = x['纯碱'] * SODA_VOL
so3_gas = so3_in - G['SO3']
other = loss - co2 - h2o - dust - so3_gas

scale = DAILY * 1000 / 100.0
per = {}
for n in names:
    dry = x[n] * scale / 1000
    wet = dry / (1 - RAW[n]['H2O'] / 100)
    per[n] = dict(dry=dry, wet=wet, ratio=x[n] / raw_total * 100)
per['碎玻璃'] = dict(dry=c * scale / 1000, wet=c * scale / 1000 / 0.98, ratio=c / batch * 100)
per['配合料'] = dict(dry=batch * scale / 1000, wet=None, ratio=100.0)

# 生料浆/粉料水分对混合的影响：入混合机物料为干基计量，故以干基为准
res = dict(glass=dict(GLASS), raw={k: {kk: round(vv, 4) for kk, vv in v.items()} for k, v in RAW.items()},
           params=dict(cu=CULLET_RATE, soda_vol=SODA_VOL, glauber=GLAUBER_SHARE, daily=DAILY, days=DAYS),
           solve=dict(c=c, x=x, raw_total=raw_total, batch=batch, glass_from_raw=glass_from_raw, loss=loss,
                      yield_=glass_from_raw / raw_total * 100),
           scale=scale, fe=fe, so3_in=so3_in, so3_ret=G['SO3'] / so3_in * 100, na2o=na2o,
           sulf_share=sulf_share * 100, bal=bal, per=per,
           gas=dict(co2=co2, h2o=h2o, dust=dust, so3=so3_gas, other=other),
           annual=dict(glass=DAILY * DAYS / 10000, batch=batch * scale / 1000 * DAYS / 10000))
if __name__ == '__main__':
    print('碎玻璃 %.3f  生料 %.3f  配合料 %.3f kg/100kg玻璃液' % (c, raw_total, batch))
    for n in names:
        print('  %-4s 干基 %7.3f kg  湿基 %7.3f kg  配比 %5.2f%%  日耗干 %6.2f t  日耗湿 %6.2f t' % (
            n, x[n], x[n] / (1 - RAW[n]['H2O'] / 100), x[n] / raw_total * 100, per[n]['dry'], per[n]['wet']))
    print('碎玻璃 干基 %.3f kg, 占配合料 %.2f%%, 日耗 %.1f t' % (c, c / batch * 100, per['碎玻璃']['dry']))
    print('配合料 %.1f t/d, 玻璃液 %.2f%%, 烧失 %.3f kg' % (batch * scale / 1000, glass_from_raw / raw_total * 100, loss))
    print('Fe2O3 %.4f  Na2O %.4f  芒硝含率 %.2f%%  SO3带入 %.4f 残留率 %.1f%%' % (fe, na2o, sulf_share * 100, so3_in, G['SO3'] / so3_in * 100))
    for bb in bal:
        print('  %-6s 设计 %6.2f 碎玻璃 %7.4f 生料 %7.4f 合计 %7.4f 偏差 %+0.4f' % (bb['ox'], bb['design'], bb['cullet'], bb['raw'], bb['total'], bb['diff']))
    print('年产玻璃 %.2f 万t, 配合料 %.2f 万t' % (res['annual']['glass'], res['annual']['batch']))
    with open(OUT, 'w', encoding='utf-8') as f:
        json.dump(res, f, ensure_ascii=False, indent=1)
