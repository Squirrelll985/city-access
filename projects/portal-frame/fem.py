# -*- coding: utf-8 -*-
"""3D portal-frame light-weight steel building: FE model, solver, results.

Units: m, N, kg, s.
"""
import math
import numpy as np
from scipy.linalg import eigh, cho_factor, cho_solve

G = 9.81
RHO = 7850.0
EMOD = 2.06e11
NU = 0.3
GSH = EMOD / (2.0 * (1.0 + NU))


# --------------------------------------------------------------------------- #
# sections
# --------------------------------------------------------------------------- #
def isec(h, b, tw, tf, tag=""):
    """Welded H section, args in mm."""
    h = h * 1e-3; b = b * 1e-3; tw = tw * 1e-3; tf = tf * 1e-3
    A = 2.0 * b * tf + (h - 2.0 * tf) * tw
    Iy = b * h ** 3 / 12.0 - (b - tw) * (h - 2.0 * tf) ** 3 / 12.0
    Iz = 2.0 * tf * b ** 3 / 12.0 + (h - 2.0 * tf) * tw ** 3 / 12.0
    J = (2.0 * b * tf ** 3 + max(h - 2.0 * tf, 1e-6) * tw ** 3) / 3.0
    return dict(kind="I", tag=tag, h=h, b=b, tw=tw, tf=tf, A=A, Iy=Iy, Iz=Iz, J=J,
                Istr=Iy, Iweak=Iz, Wstr=Iy / (h / 2.0), Wweak=Iz / (b / 2.0),
                g=A * RHO * G)


def csec(h, b, c, t, tag=""):
    """Cold-formed C purlin, args in mm (approx. as thin-walled)."""
    h = h * 1e-3; b = b * 1e-3; c = c * 1e-3; t = t * 1e-3
    A = t * (h + 2.0 * b + 2.0 * c)
    Iy = t * h ** 3 / 12.0 + 2.0 * (t * b * (h / 2.0) ** 2) + 2.0 * (t * c * (h / 2.0 - c / 2.0) ** 2)
    Iz = (h * t ** 3 / 12.0) + 2.0 * (b * t ** 3 / 12.0 + b * t * (b / 2.0) ** 2) \
         + 2.0 * (c * t ** 3 / 12.0 + c * t * (b - c / 2.0) ** 2)
    J = t ** 3 * (h + 2.0 * b + 2.0 * c) / 3.0
    return dict(kind="C", tag=tag, h=h, b=b, A=A, Iy=Iy, Iz=Iz, J=J,
                Istr=Iy, Iweak=Iz, Wstr=Iy / (h / 2.0), Wweak=Iz / (b / 2.0),
                g=A * RHO * G)


def lsec(a, tag=""):
    """Equal-leg angle, a in mm, thickness t in mm."""
    a0, t = a[0] * 1e-3, a[1] * 1e-3
    A = (2.0 * a0 - t) * t
    I = t * a0 ** 3 / 12.0 + (a0 - t) * t ** 3 / 12.0 + (a0 - t) * t * (a0 / 2.0 - t / 2.0) ** 2
    J = (2.0 * a0 - t) * t ** 3 / 3.0
    return dict(kind="L", tag=tag, A=A, Iy=I, Iz=I, J=J,
                Istr=I, Iweak=I, Wstr=I / (a0 / 2.0), Wweak=I / (a0 / 2.0), g=A * RHO * G)


# --------------------------------------------------------------------------- #
# element matrices
# --------------------------------------------------------------------------- #
def k_beam_local(L, A, Iy, Iz, J, E=EMOD, Gs=GSH):
    k = np.zeros((12, 12))
    a = E * A / L
    k[0, 0] = a; k[0, 6] = -a; k[6, 0] = -a; k[6, 6] = a
    tz = 12.0 * E * Iz / L ** 3
    tz2 = 6.0 * E * Iz / L ** 2
    tz3 = 4.0 * E * Iz / L
    tz4 = 2.0 * E * Iz / L
    idx = [1, 5, 7, 11]
    k[np.ix_(idx, idx)] += np.array([[tz, tz2, -tz, tz2],
                                     [tz2, tz3, -tz2, tz4],
                                     [-tz, -tz2, tz, -tz2],
                                     [tz2, tz4, -tz2, tz3]])
    ty = 12.0 * E * Iy / L ** 3
    ty2 = 6.0 * E * Iy / L ** 2
    ty3 = 4.0 * E * Iy / L
    ty4 = 2.0 * E * Iy / L
    idx = [2, 4, 8, 10]
    k[np.ix_(idx, idx)] += np.array([[ty, -ty2, -ty, -ty2],
                                     [-ty2, ty3, ty2, ty4],
                                     [-ty, ty2, ty, ty2],
                                     [-ty2, ty4, ty2, ty3]])
    g = Gs * J / L
    k[3, 3] = g; k[3, 9] = -g; k[9, 3] = -g; k[9, 9] = g
    return k


def kg_beam_local(L, P):
    """Geometric stiffness, P positive = tension."""
    kg = np.zeros((12, 12))
    c = P / L
    kg[1, 1] = 6 / 5.; kg[1, 5] = L / 10.; kg[1, 7] = -6 / 5.; kg[1, 11] = L / 10.
    kg[5, 1] = L / 10.; kg[5, 5] = 2 * L * L / 15.; kg[5, 7] = -L / 10.; kg[5, 11] = -L * L / 30.
    kg[7, 1] = -6 / 5.; kg[7, 5] = -L / 10.; kg[7, 7] = 6 / 5.; kg[7, 11] = -L / 10.
    kg[11, 1] = L / 10.; kg[11, 5] = -L * L / 30.; kg[11, 7] = -L / 10.; kg[11, 11] = 2 * L * L / 15.
    kg[2, 2] = 6 / 5.; kg[2, 4] = -L / 10.; kg[2, 8] = -6 / 5.; kg[2, 10] = -L / 10.
    kg[4, 2] = -L / 10.; kg[4, 4] = 2 * L * L / 15.; kg[4, 8] = L / 10.; kg[4, 10] = -L * L / 30.
    kg[8, 2] = -6 / 5.; kg[8, 4] = L / 10.; kg[8, 8] = 6 / 5.; kg[8, 10] = L / 10.
    kg[10, 2] = -L / 10.; kg[10, 4] = -L * L / 30.; kg[10, 8] = L / 10.; kg[10, 10] = 2 * L * L / 15.
    return kg * c


def feq_local(L, qy, qz, qx=0.0):
    """Consistent nodal load vector for uniform local load (qx, qy, qz)."""
    f = np.zeros(12)
    if qx != 0.0:
        f[0] += qx * L / 2.0
        f[6] += qx * L / 2.0
    if qz != 0.0:
        f[2] += qz * L / 2.0
        f[4] += qz * L * L / 12.0
        f[8] += qz * L / 2.0
        f[10] += -qz * L * L / 12.0
    if qy != 0.0:
        f[1] += qy * L / 2.0
        f[5] += -qy * L * L / 12.0
        f[7] += qy * L / 2.0
        f[11] += qy * L * L / 12.0
    return f


# --------------------------------------------------------------------------- #
# model
# --------------------------------------------------------------------------- #
class Model:
    def __init__(self):
        self.xyz = []
        self.elems = []          # dict(n1,n2,kind,sec,role,L,ex,ey,ez)
        self.nd = 0

    def node(self, x, y, z):
        self.xyz.append((float(x), float(y), float(z)))
        return len(self.xyz) - 1

    def _axes(self, n1, n2):
        p1 = np.array(self.xyz[n1]); p2 = np.array(self.xyz[n2])
        d = p2 - p1
        L = float(np.linalg.norm(d))
        ex = d / L
        if abs(ex[1]) > 0.9:
            ref = np.array([0.0, 0.0, 1.0])
        else:
            ref = np.array([0.0, 1.0, 0.0])
        ez = ref - np.dot(ref, ex) * ex
        ez = ez / np.linalg.norm(ez)
        ey = np.cross(ez, ex)
        ey = ey / np.linalg.norm(ey)
        return L, ex, ey, ez

    def beam(self, n1, n2, sec, role="raf", tag=""):
        L, ex, ey, ez = self._axes(n1, n2)
        if role == "col":
            Iy_el, Iz_el = sec["Iweak"], sec["Istr"]
            Wy_el, Wz_el = sec["Wweak"], sec["Wstr"]
        else:
            Iy_el, Iz_el = sec["Istr"], sec["Iweak"]
            Wy_el, Wz_el = sec["Wstr"], sec["Wweak"]
        self.elems.append(dict(n1=n1, n2=n2, kind="beam", sec=sec, role=role, tag=tag,
                               L=L, ex=ex, ey=ey, ez=ez,
                               Iy=Iy_el, Iz=Iz_el, Wy=Wy_el, Wz=Wz_el))
        return len(self.elems) - 1

    def link(self, n1, n2, sec, tag=""):
        L, ex, ey, ez = self._axes(n1, n2)
        self.elems.append(dict(n1=n1, n2=n2, kind="link", sec=sec, role="link", tag=tag,
                               L=L, ex=ex, ey=ey, ez=ez, Iy=0, Iz=0, Wy=0, Wz=0))
        return len(self.elems) - 1

    # -- assembly ---------------------------------------------------------- #
    def dof(self, i):
        return slice(6 * i, 6 * i + 6)

    def assemble_K(self):
        n = 6 * len(self.xyz)
        K = np.zeros((n, n))
        for e in self.elems:
            g = np.zeros((12, 12))
            if e["kind"] == "beam":
                kl = k_beam_local(e["L"], e["sec"]["A"], e["Iy"], e["Iz"], e["sec"]["J"])
            else:
                kl = np.zeros((12, 12))
                a = EMOD * e["sec"]["A"] / e["L"]
                kl[0, 0] = a; kl[0, 6] = -a; kl[6, 0] = -a; kl[6, 6] = a
            R = np.array([e["ex"], e["ey"], e["ez"]])
            T = np.zeros((12, 12))
            for b in range(4):
                T[3 * b:3 * b + 3, 3 * b:3 * b + 3] = R
            g = T.T @ kl @ T
            i1, i2 = e["n1"], e["n2"]
            K[6 * i1:6 * i1 + 6, 6 * i1:6 * i1 + 6] += g[:6, :6]
            K[6 * i1:6 * i1 + 6, 6 * i2:6 * i2 + 6] += g[:6, 6:]
            K[6 * i2:6 * i2 + 6, 6 * i1:6 * i1 + 6] += g[6:, :6]
            K[6 * i2:6 * i2 + 6, 6 * i2:6 * i2 + 6] += g[6:, 6:]
        return K

    def assemble_M(self):
        n = 6 * len(self.xyz)
        M = np.zeros((n, n))
        for e in self.elems:
            m = RHO * e["sec"]["A"] * e["L"] * (0.5 if e["kind"] == "link" else 0.5)
            for nd in (e["n1"], e["n2"]):
                M[6 * nd, 6 * nd] += m
                M[6 * nd + 1, 6 * nd + 1] += m
                M[6 * nd + 2, 6 * nd + 2] += m
                # small rotary inertia keeps M positive definite
                ri = m * 0.004
                M[6 * nd + 3, 6 * nd + 3] += ri
                M[6 * nd + 4, 6 * nd + 4] += ri
                M[6 * nd + 5, 6 * nd + 5] += ri
        return M


# --------------------------------------------------------------------------- #
# building generator
# --------------------------------------------------------------------------- #
def build_building(cfg):
    L = cfg["L"]; H = cfg["H"]; nb = cfg["nbays"]; bay = cfg["bay"]
    slope = 1.0 / 15.0
    rise = L / 2.0 * slope
    hslope = math.hypot(L / 2.0, rise)
    nseg = max(4, int(round(hslope / cfg["purlin"])))
    dx = (L / 2.0) / nseg
    dy = rise / nseg
    nfr = nb + 1

    m = Model()
    sec = cfg["sec"]

    frames = []          # per frame dict: cols, left rafter nodes, right rafter nodes
    for f in range(nfr):
        z = f * bay
        colL = [m.node(0.0, k * H / 4.0, z) for k in range(5)]
        colR = [m.node(L, k * H / 4.0, z) for k in range(5)]
        ridge = m.node(L / 2.0, H + rise, z)
        rafL = [colL[4]] + [m.node(k * dx, H + k * dy, z) for k in range(1, nseg)] + [ridge]
        rafR = [colR[4]] + [m.node(L - k * dx, H + k * dy, z) for k in range(1, nseg)] + [ridge]
        frames.append(dict(colL=colL, colR=colR, rafL=rafL, rafR=rafR, ridge=ridge))

    # ---- frame members ----
    for f, fr in enumerate(frames):
        for k in range(4):
            m.beam(fr["colL"][k], fr["colL"][k + 1], sec["col"], "col", "col")
            m.beam(fr["colR"][k], fr["colR"][k + 1], sec["col"], "col", "col")
        for k in range(nseg):
            s = sec["raf1"] if k < 2 else (sec["raf2"])
            m.beam(fr["rafL"][k], fr["rafL"][k + 1], s, "raf", "raf")
            m.beam(fr["rafR"][k], fr["rafR"][k + 1], s, "raf", "raf")

    # ---- purlins / eave struts ----
    ds = hslope / nseg
    purlin_lines = []    # list of (side, k, width_trib)
    for k in range(nseg + 1):
        w = ds / 2.0 if k == 0 else ds
        purlin_lines.append(("L", k, w))
        if 0 < k < nseg:
            purlin_lines.append(("R", k, w))
    for side, k, w in purlin_lines:
        for f in range(nb):
            if side == "L":
                a = frames[f]["rafL"][k]; b = frames[f + 1]["rafL"][k]
            else:
                a = frames[f]["rafR"][k]; b = frames[f + 1]["rafR"][k]
            e = m.beam(a, b, sec["pur"], "raf", "pur")
            m.elems[e]["wtrib"] = w
    # ridge purlin between the two slopes is included via k=nseg on side L

    # ---- wall girts: out-of-plane restraint of the columns ----
    for side in ("colL", "colR"):
        for k in (1, 2, 3):
            for bay_i in range(nb):
                a = frames[bay_i][side][k]
                b = frames[bay_i + 1][side][k]
                m.beam(a, b, sec["girt"], "raf", "girt")

    # ---- eave struts along the columns tops (already purlin k=0) ----

    # ---- wind columns on gable frames ----
    wind_nodes = []
    wind_records = []
    for f in (0, nfr - 1):
        fr = frames[f]
        for side_key, raf in (("L", fr["rafL"]), ("R", fr["rafR"])):
            kk = max(1, nseg // 2)
            top = raf[kk]
            xt, yt, zt = m.xyz[top]
            chain = [m.node(xt, yt * j / 3.0, zt) for j in range(3)]
            for j in range(2):
                m.beam(chain[j], chain[j + 1], sec["windcol"], "raf", "windcol")
            m.beam(chain[2], top, sec["windcol"], "raf", "windcol")
            wind_nodes.append(chain[0])
            wind_records.append((f, chain))

    # ---- bracing ----
    for b in (0, nb // 2, nb - 1):
        f1, f2 = b, b + 1
        for side in ("L", "R"):
            c1 = frames[f1]["colL"] if side == "L" else frames[f1]["colR"]
            c2 = frames[f2]["colL"] if side == "L" else frames[f2]["colR"]
            m.link(c1[0], c2[4], sec["br"], "wallbrace")
            m.link(c1[4], c2[0], sec["br"], "wallbrace")
    # roof-plane bracing in every bay (the profiled sheet acts as a diaphragm)
    for b in range(nb):
        f1, f2 = b, b + 1
        for side in ("L", "R"):
            ra = frames[f1]["rafL"] if side == "L" else frames[f1]["rafR"]
            rb = frames[f2]["rafL"] if side == "L" else frames[f2]["rafR"]
            ks = [0, 2, 4] if nseg >= 6 else [0, 2]
            for k in ks:
                if k + 2 <= nseg:
                    m.link(ra[k], rb[k + 2], sec["br"], "roofbrace")
                    m.link(ra[k + 2], rb[k], sec["br"], "roofbrace")

    # gable bracing: tie the wind columns back to the corner columns
    for f, chain in wind_records:
        for nd in (chain[1], chain[2]):
            for corner in (frames[f]["colL"][1], frames[f]["colR"][1]):
                m.link(nd, corner, sec["br"], "gablebrace")

    # fixed dofs: all column bases + wind column bases
    fixed = []
    for f, fr in enumerate(frames):
        for nd in (fr["colL"][0], fr["colR"][0]):
            fixed += [6 * nd + i for i in range(6)]
    for nd in wind_nodes:
        fixed += [6 * nd + i for i in range(6)]
    # gable wall panels restrain the wind columns laterally
    for f, chain in wind_records:
        for nd in (chain[1], chain[2]):
            fixed += [6 * nd, 6 * nd + 2]

    meta = dict(frames=frames, purlin_lines=purlin_lines, nseg=nseg, dx=dx, dy=dy,
                rise=rise, hslope=hslope, fixed=fixed, wind_nodes=wind_nodes,
                purlin_elem_widths={})
    for i, e in enumerate(m.elems):
        if e["tag"] == "pur":
            meta["purlin_elem_widths"][i] = e.get("wtrib", dx)
    return m, meta


# --------------------------------------------------------------------------- #
# load cases
# --------------------------------------------------------------------------- #
def apply_dist(model, loads, eid, q_global):
    """q_global: (3,) load per unit length in global coords."""
    e = model.elems[eid]
    R = np.array([e["ex"], e["ey"], e["ez"]])
    q = R @ np.array(q_global, dtype=float)
    loads[eid] = loads.get(eid, np.zeros(3)).copy() + q


def load_vector(model, loads, extra_nodal=None):
    n = 6 * len(model.xyz)
    F = np.zeros(n)
    for eid, q in loads.items():
        e = model.elems[eid]
        f = feq_local(e["L"], q[1], q[2], q[0])
        R = np.array([e["ex"], e["ey"], e["ez"]])
        T = np.zeros((12, 12))
        for b in range(4):
            T[3 * b:3 * b + 3, 3 * b:3 * b + 3] = R
        fg = T.T @ f
        i1, i2 = e["n1"], e["n2"]
        F[6 * i1:6 * i1 + 6] += fg[:6]
        F[6 * i2:6 * i2 + 6] += fg[6:]
    if extra_nodal:
        for nd, (fx, fy, fz) in extra_nodal.items():
            F[6 * nd] += fx; F[6 * nd + 1] += fy; F[6 * nd + 2] += fz
    return F


def element_forces(model, u, loads):
    out = []
    for i, e in enumerate(model.elems):
        R = np.array([e["ex"], e["ey"], e["ez"]])
        T = np.zeros((12, 12))
        for b in range(4):
            T[3 * b:3 * b + 3, 3 * b:3 * b + 3] = R
        ue = np.zeros(12)
        ue[:6] = u[6 * e["n1"]:6 * e["n1"] + 6]
        ue[6:] = u[6 * e["n2"]:6 * e["n2"] + 6]
        ul = T @ ue
        feq = feq_local(e["L"], 0.0, 0.0)
        if i in loads:
            feq = feq_local(e["L"], loads[i][1], loads[i][2], loads[i][0])
        if e["kind"] == "beam":
            kl = k_beam_local(e["L"], e["sec"]["A"], e["Iy"], e["Iz"], e["sec"]["J"])
        else:
            kl = np.zeros((12, 12))
            a = EMOD * e["sec"]["A"] / e["L"]
            kl[0, 0] = a; kl[0, 6] = -a; kl[6, 0] = -a; kl[6, 6] = a
        f = kl @ ul - feq
        N = 0.5 * (f[6] - f[0])
        out.append(dict(N=N, My1=f[4], Mz1=f[5], My2=f[10], Mz2=f[11],
                        Vz1=f[2], Vz2=f[8], Vy1=f[1], Vy2=f[7]))
    return out


def stress_of(e, ef):
    if e["kind"] != "beam":
        return abs(ef["N"]) / e["sec"]["A"]
    A = e["sec"]["A"]
    s = 0.0
    for My, Mz in ((ef["My1"], ef["Mz1"]), (ef["My2"], ef["Mz2"])):
        s = max(s, abs(ef["N"]) / A + abs(My) / e["Wy"] + abs(Mz) / e["Wz"])
    return s
