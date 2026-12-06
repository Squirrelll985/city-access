# -*- coding: utf-8 -*-
"""One design case: parameters -> FE model -> static / modal / buckling results."""
import math
import numpy as np
from scipy.linalg import eigh, cho_factor, cho_solve
import fem

CASES = [
    dict(no=28, loc="怀来县", grade="Q235B", L=18.0, H=8.4),
    dict(no=29, loc="怀来县", grade="Q235B", L=21.0, H=6.0),
    dict(no=30, loc="怀来县", grade="Q235B", L=21.0, H=8.4),
    dict(no=31, loc="怀来县", grade="Q355B", L=15.0, H=4.8),
    dict(no=32, loc="怀来县", grade="Q355B", L=15.0, H=6.0),
    dict(no=33, loc="怀来县", grade="Q355B", L=18.0, H=6.0),
    dict(no=34, loc="怀来县", grade="Q355B", L=18.0, H=8.4),
    dict(no=36, loc="怀来县", grade="Q355B", L=21.0, H=8.4),
    dict(no=37, loc="崇礼区", grade="Q235B", L=15.0, H=4.8),
    dict(no=39, loc="崇礼区", grade="Q235B", L=18.0, H=6.0),
]

LOC = {
    "怀来县": dict(w0=0.50, s0=0.30),
    "崇礼区": dict(w0=0.55, s0=0.35),
    "蔚县": dict(w0=0.50, s0=0.30),
    "张家口": dict(w0=0.55, s0=0.30),
}

STEEL = {"Q235B": dict(fy=235.0, f=215.0, fv=125.0), "Q355B": dict(fy=355.0, f=305.0, fv=180.0)}

SECLIB = {
    ("Q235B", 15.0): dict(col=(400, 200, 8, 12), raf1=(450, 200, 8, 12), raf2=(350, 180, 6, 8)),
    ("Q235B", 18.0): dict(col=(500, 200, 8, 12), raf1=(550, 200, 8, 12), raf2=(400, 180, 6, 8)),
    ("Q235B", 21.0): dict(col=(550, 220, 10, 14), raf1=(600, 220, 10, 14), raf2=(450, 200, 8, 10)),
    ("Q355B", 15.0): dict(col=(350, 180, 6, 10), raf1=(400, 180, 6, 10), raf2=(300, 150, 6, 8)),
    ("Q355B", 18.0): dict(col=(450, 200, 8, 12), raf1=(500, 200, 8, 12), raf2=(350, 180, 6, 8)),
    ("Q355B", 21.0): dict(col=(500, 220, 8, 12), raf1=(550, 220, 8, 12), raf2=(400, 200, 8, 10)),
}

COMBOS = [
    ("组合1", {"D": 1.3, "L": 1.5}),
    ("组合2", {"D": 1.3, "S": 1.5}),
    ("组合3", {"D": 1.3, "W1": 1.5}),
    ("组合4", {"D": 1.3, "W2": 1.5}),
    ("组合5", {"D": 1.3, "L": 1.5, "W1": 0.9}),
    ("组合6", {"D": 1.3, "S": 1.5, "W2": 0.9}),
    ("组合7", {"D": 1.0, "W1": 1.5}),
    ("组合8", {"D": 1.35, "L": 0.98}),
    ("组合9", {"D": 1.2, "L": 0.6, "E": 1.3}),
    ("组合10", {"D": 1.2, "L": 0.6, "E": -1.3}),
]
COMBO_DESC = {
    "组合1": "1.3 恒 + 1.5 活", "组合2": "1.3 恒 + 1.5 雪",
    "组合3": "1.3 恒 + 1.5 左风", "组合4": "1.3 恒 + 1.5 右风",
    "组合5": "1.3 恒 + 1.5 活 + 0.9 左风", "组合6": "1.3 恒 + 1.5 雪 + 0.9 右风",
    "组合7": "1.0 恒 + 1.5 左风", "组合8": "1.35 恒 + 0.98 活",
    "组合9": "1.2 恒 + 0.6 活 + 1.3 地震", "组合10": "1.2 恒 + 0.6 活 − 1.3 地震",
}


def _scale(dim, k):
    h, b, tw, tf = dim
    kt = k ** 0.5
    return (max(300, int(round(h * k / 50.0) * 50)), max(150, int(round(b * k / 10.0) * 10)),
            max(6, int(round(tw * kt / 2.0) * 2)), max(6, int(round(tf * kt / 2.0) * 2)))


def make_config(c, scale=1.0):
    cfg = dict(c)
    loc = LOC[c["loc"]]
    cfg.update(w0=loc["w0"], s0=loc["s0"])
    cfg["bay"] = 6.0
    cfg["nbays"] = 7
    cfg["purlin"] = 1.5
    cfg["nfr"] = 8
    cfg["length"] = 42.0
    cfg["scale"] = scale
    s = SECLIB[(c["grade"], c["L"])]
    cfg["dim"] = dict(col=_scale(s["col"], scale), raf1=_scale(s["raf1"], scale),
                      raf2=_scale(s["raf2"], scale), windcol=(200, 200, 6, 8))
    cfg["sec"] = dict(
        col=fem.isec(*cfg["dim"]["col"], tag="col"),
        raf1=fem.isec(*cfg["dim"]["raf1"], tag="raf1"),
        raf2=fem.isec(*cfg["dim"]["raf2"], tag="raf2"),
        pur=fem.csec(250, 75, 20, 3, tag="pur"),
        br=fem.lsec((63, 5), tag="br"),
        windcol=fem.isec(200, 200, 6, 8, tag="windcol"),
        girt=fem.csec(200, 70, 20, 2.5, tag="girt"),
    )
    cfg["steel"] = STEEL[c["grade"]]
    return cfg


def run(c, verbose=True, scale=1.0):
    cfg = make_config(c, scale)
    L, H = cfg["L"], cfg["H"]
    model, meta = fem.build_building(cfg)
    K = model.assemble_K()
    M = model.assemble_M()
    fixed = np.array(sorted(set(meta["fixed"])))
    n = K.shape[0]
    free = np.setdiff1d(np.arange(n), fixed)

    Kff = K[np.ix_(free, free)]
    Mff = M[np.ix_(free, free)]
    cf = cho_factor(Kff, lower=True)

    def solve(F):
        u = np.zeros(n)
        u[free] = cho_solve(cf, F[free])
        return u

    # ---------------- load cases ----------------
    dead_p = 0.40e3
    live_p = 0.50e3
    snow_p = cfg["s0"] * 1.0e3
    w0 = cfg["w0"] * 1e3
    mu_z = 1.0
    bay = cfg["bay"]

    pur_elems = [i for i, e in enumerate(model.elems) if e["tag"] == "pur"]
    colL_elems = [i for i, e in enumerate(model.elems) if e["tag"] == "col" and
                  abs(model.xyz[model.elems[i]["n1"]][0]) < 1e-6]
    colR_elems = [i for i, e in enumerate(model.elems) if e["tag"] == "col" and
                  abs(model.xyz[model.elems[i]["n1"]][0] - L) < 1e-6]
    left_pur = [i for i in pur_elems if model.xyz[model.elems[i]["n1"]][0] <= L / 2 + 1e-6]
    right_pur = [i for i in pur_elems if model.xyz[model.elems[i]["n1"]][0] > L / 2 + 1e-6]

    loads = {}
    for i, e in enumerate(model.elems):
        fem.apply_dist(model, loads, i, (0.0, -fem.RHO * e["sec"]["A"] * fem.G, 0.0))

    def add_roof(dic, p, elems):
        for i in elems:
            w = model.elems[i].get("wtrib", 1.5)
            fem.apply_dist(model, dic, i, (0.0, p * w, 0.0))

    def add_wall(dic, p, elems):
        for i in elems:
            fem.apply_dist(model, dic, i, (p, 0.0, 0.0))

    def merge(a, b):
        out = {k: v.copy() for k, v in a.items()}
        for k, v in b.items():
            out[k] = out.get(k, np.zeros(3)) + v
        return out

    Dadd = {}; add_roof(Dadd, -dead_p, pur_elems)
    Ladd = {}; add_roof(Ladd, -live_p, pur_elems)
    Sadd = {}; add_roof(Sadd, -snow_p, pur_elems)
    D = merge(loads, Dadd)
    Lc = merge(loads, Ladd)
    S = merge(loads, Sadd)

    # +X wind: pressure on the x=0 wall, suction on the x=L wall (both act in +X)
    W1add = {}
    add_wall(W1add, 0.8 * mu_z * w0 * bay, colL_elems)
    add_wall(W1add, 0.5 * mu_z * w0 * bay, colR_elems)
    add_roof(W1add, -0.6 * mu_z * w0, left_pur)
    add_roof(W1add, -0.5 * mu_z * w0, right_pur)

    W2add = {}
    add_wall(W2add, -0.5 * mu_z * w0 * bay, colL_elems)
    add_wall(W2add, -0.8 * mu_z * w0 * bay, colR_elems)
    add_roof(W2add, -0.5 * mu_z * w0, left_pur)
    add_roof(W2add, -0.6 * mu_z * w0, right_pur)
    W1 = merge(loads, W1add)
    W2 = merge(loads, W2add)

    cases = dict(D=fem.load_vector(model, D), L=fem.load_vector(model, Lc),
                 S=fem.load_vector(model, S), W1=fem.load_vector(model, W1),
                 W2=fem.load_vector(model, W2))
    U, EF = {}, {}
    loadmap = dict(D=D, L=Lc, S=S, W1=W1, W2=W2)
    for k, F in cases.items():
        u = solve(F)
        U[k] = u
        EF[k] = fem.element_forces(model, u, loadmap[k])

    # ---------------- modal ----------------
    nev = 6
    vals, vecs = eigh(Kff, Mff, subset_by_index=[0, nev - 1])
    vals = np.maximum(vals, 0.0)
    T = 2 * np.pi / np.maximum(np.sqrt(vals), 1e-12)
    phis = []
    for j in range(nev):
        p = np.zeros(n); p[free] = vecs[:, j]
        phis.append(p)

    mvec = np.diag(M)
    tot_m = mvec.sum() / 3.0
    rx = np.zeros(n); rx[0::6] = 1.0
    parts = []
    for j in range(nev):
        p = phis[j]
        mp = float(p @ (M @ p))
        gam = float(p @ (M @ rx)) / mp
        parts.append(gam * gam * mp / tot_m)

    T1 = float(T[0])
    amax, Tg, gam_s = 0.08, 0.45, 0.9
    if T1 < 0.1:
        a1 = (0.45 + 5.5 * T1) * amax
    elif T1 <= Tg:
        a1 = amax
    elif T1 <= 5 * Tg:
        a1 = (Tg / T1) ** gam_s * amax
    else:
        a1 = (0.2 ** gam_s - 0.02 * (T1 - 5 * Tg)) * amax
    Gtot = tot_m * fem.G
    Vb = a1 * 0.85 * Gtot

    eave_nodes = []
    for fr in meta["frames"]:
        eave_nodes += [fr["colL"][4], fr["colR"][4]]
    em = np.array([mvec[6 * nd] for nd in eave_nodes])
    em = em / em.sum()
    extra = {nd: (float(f), 0.0, 0.0) for nd, f in zip(eave_nodes, em * Vb)}
    eq_pairs = [(nd, float(f)) for nd, f in zip(eave_nodes, em * Vb)]
    cases["E"] = fem.load_vector(model, dict(loads), extra)
    U["E"] = solve(cases["E"])
    EF["E"] = fem.element_forces(model, U["E"], dict(loads))

    # ---------------- combinations ----------------
    combo_res = []
    for name, fac in COMBOS:
        u = np.zeros(n)
        for k, f in fac.items():
            u = u + f * U[k]
        ef = []
        for i in range(len(model.elems)):
            d = dict(N=0.0, My1=0.0, Mz1=0.0, My2=0.0, Mz2=0.0, Vz1=0.0, Vz2=0.0, Vy1=0.0, Vy2=0.0)
            for k, f in fac.items():
                src = EF[k][i]
                for key in d:
                    d[key] += f * src[key]
            ef.append(d)
        sigma = np.array([fem.stress_of(model.elems[i], ef[i]) for i in range(len(model.elems))])
        combo_res.append(dict(name=name, u=u, ef=ef, sigma=sigma, fac=fac))

    fdes = cfg["steel"]["f"] * 1e6
    ratios = [float(np.max(cr["sigma"]) / fdes) for cr in combo_res]
    imax = int(np.argmax(ratios))
    ctrl = combo_res[imax]

    def umag(u):
        return np.sqrt(u[0::6] ** 2 + u[1::6] ** 2 + u[2::6] ** 2)

    disp = {cr["name"]: float(np.max(umag(cr["u"]))) for cr in combo_res}
    disp["E"] = float(np.max(umag(U["E"])))
    disp["W1"] = float(np.max(umag(U["W1"])))

    def driftX(u):
        return float(max(abs(u[6 * nd]) for nd in eave_nodes))
    driftW = driftX(U["W1"]); driftE = driftX(U["E"])

    u1 = combo_res[0]["u"]
    defl = 0.0
    for fr in meta["frames"]:
        d = -u1[6 * fr["rafL"][-1] + 1] - 0.5 * (-u1[6 * fr["colL"][4] + 1] - u1[6 * fr["colR"][4] + 1])
        defl = max(defl, d)

    # ---------------- buckling ----------------
    Kg = np.zeros((n, n))
    for i, e in enumerate(model.elems):
        if e["kind"] != "beam":
            continue
        kgl = fem.kg_beam_local(e["L"], ctrl["ef"][i]["N"])
        R = np.array([e["ex"], e["ey"], e["ez"]])
        Tt = np.zeros((12, 12))
        for b in range(4):
            Tt[3 * b:3 * b + 3, 3 * b:3 * b + 3] = R
        g = Tt.T @ kgl @ Tt
        i1, i2 = e["n1"], e["n2"]
        Kg[6 * i1:6 * i1 + 6, 6 * i1:6 * i1 + 6] += g[:6, :6]
        Kg[6 * i1:6 * i1 + 6, 6 * i2:6 * i2 + 6] += g[:6, 6:]
        Kg[6 * i2:6 * i2 + 6, 6 * i1:6 * i1 + 6] += g[6:, :6]
        Kg[6 * i2:6 * i2 + 6, 6 * i2:6 * i2 + 6] += g[6:, 6:]
    A = -Kg[np.ix_(free, free)]
    mu, vec = eigh(A, Kff)
    order = np.argsort(-mu)
    lam, bvecs = [], []
    for j in order:
        if mu[j] > 1e-12:
            lam.append(1.0 / mu[j])
            p = np.zeros(n); p[free] = vec[:, j]
            bvecs.append(p)
        if len(lam) >= 3:
            break

    if verbose:
        print("%2d L=%4.1f H=%4.1f %-5s T1=%.3fs maxU=%.2fmm ratio=%.3f lam=%.1f" %
              (cfg["no"], L, H, cfg["grade"], T1, max(disp.values()) * 1e3,
               max(ratios), lam[0] if lam else -1), flush=True)

    return dict(cfg=cfg, model=model, meta=meta, K=K, M=M, free=free, fixed=fixed,
                cases=cases, U=U, EF=EF, combos=combo_res, ratios=ratios, ctrl=ctrl,
                imax=imax, T=T, phis=phis, parts=parts, T1=T1, a1=a1, Vb=Vb,
                Gtot=Gtot, lam=lam, bvecs=bvecs, disp=disp, driftW=driftW,
                driftE=driftE, defl=defl, fdes=fdes, mvec=mvec, tot_m=tot_m,
                eave_nodes=eave_nodes, dead_p=dead_p, live_p=live_p, snow_p=snow_p,
                w0=w0, mu_z=mu_z, case_loads=dict(D=D, L=Lc, S=S, W1=W1, W2=W2),
                case_extra=dict(D=Dadd, L=Ladd, S=Sadd, W1=W1add, W2=W2add),
                eq_pairs=eq_pairs)
