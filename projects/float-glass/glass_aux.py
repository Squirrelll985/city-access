# -*- coding: utf-8 -*-
"""原料贮仓与设备选型辅助计算"""
import json, os, math

HERE = os.path.dirname(os.path.abspath(__file__))
D = json.load(open(os.path.join(HERE, 'data_glass.json'), encoding='utf-8'))
PER = D['per']

STORE = {'精砂': 5, '硅砂': 5, '白云石': 7, '石灰石': 7, '纯碱': 7, '芒硝': 20, '碎玻璃': 3}
RHO = {'精砂': 1.45, '硅砂': 1.42, '白云石': 1.55, '石灰石': 1.50, '纯碱': 0.95, '芒硝': 1.20, '碎玻璃': 1.35}
PHI = 0.85
vol = {}
silo = {}
for n, t in STORE.items():
    q = PER[n]['wet']
    v = q * t / RHO[n] / PHI
    vol[n] = v
    # 选型：圆形钢板仓，直径按标准系列
    for dia in (4.0, 5.0, 6.0, 7.0, 8.0, 9.0, 10.0, 12.0):
        h = v / (math.pi * dia ** 2 / 4)
        if h <= 1.6 * dia:
            break
    silo[n] = 'Φ%d m 钢板仓，有效高 %.1f m' % (dia, h)

# 破碎筛分
crusher_t = (PER['白云石']['wet'] + PER['石灰石']['wet']) * 1.25 / 6
# 混合机
hour = PER['配合料']['dry'] / 24
batch_t = 4.5 * 1.35 * 0.55
out = 4.5 * 1.35 * 0.55 * 12

aux = dict(store_days=STORE, rho=RHO, phi=PHI, vol=vol, silo=silo,
           crusher_t=crusher_t, mix_hour=hour, mix_batch=batch_t, mix_out=out,
           mix_load=hour / out * 100)
json.dump(aux, open(os.path.join(HERE, 'data_aux.json'), 'w', encoding='utf-8'), ensure_ascii=False, indent=1)
print('破碎处理能力 %.1f t/h, 混合机小时产量 %.1f t/h, 单批 %.2f t, 负荷率 %.0f%%' % (crusher_t, hour, batch_t, hour / out * 100))
for n in STORE:
    print('%-4s 日耗湿 %7.2f t  储存 %2d d  容积 %6.1f m3  %s' % (n, PER[n]['wet'], STORE[n], vol[n], silo[n]))
