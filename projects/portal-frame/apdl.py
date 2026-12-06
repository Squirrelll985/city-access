# -*- coding: utf-8 -*-
"""Emit an APDL command stream that reproduces the FE model of one report."""
import numpy as np


def _f(v, nd=4):
    return ("%." + str(nd) + "f") % v


def generate(r):
    cfg = r["cfg"]
    m = r["model"]
    sec = cfg["sec"]
    nseg = r["meta"]["nseg"]
    per_frame = 9 + 2 * nseg
    L = []
    A = L.append

    A("FINISH")
    A("/CLEAR,NOSTART")
    A("/PREP7")
    A("/TITLE, 门式刚架轻型房屋结构有限元分析  %d 号方案" % cfg["no"])
    A("!")
    A("! ================= 1  基本参数 =================")
    A("SPAN  = %s        ! 跨度 (m)" % _f(cfg["L"], 2))
    A("HEAVE = %s        ! 檐口高度 (m)" % _f(cfg["H"], 2))
    A("BAY   = 6.00       ! 柱距 (m)")
    A("NBAY  = 7          ! 柱距数")
    A("PURL  = 1.50       ! 檩距 (m)")
    A("SLOPE = 1.0/15.0   ! 屋面坡度")
    A("RISE  = SPAN/2*SLOPE")
    A("NSEG  = %d          ! 单侧斜梁单元数" % nseg)
    A("NF    = %d         ! 每榀刚架节点数" % per_frame)
    A("!")
    A("! ================= 2  单元与材料 ===============")
    A("ET,1,BEAM188       ! 刚架梁柱、檩条、抗风柱")
    A("KEYOPT,1,3,2       ! 二次形函数")
    A("ET,2,LINK180       ! 柱间支撑、屋面支撑")
    A("MP,EX,1,2.06E11")
    A("MP,PRXY,1,0.3")
    A("MP,DENS,1,7850")
    A("!")

    def sec_i(n, name, dim):
        h, b, tw, tf = dim
        A("SECTYPE,%d,BEAM,I,%s" % (n, name))
        A("SECDATA,%s,%s,%s,%s" % (_f(h / 1000.0, 3), _f(b / 1000.0, 3),
                                  _f(tw / 1000.0, 3), _f(tf / 1000.0, 3)))

    sec_i(1, "COLUMN", cfg["dim"]["col"])
    sec_i(2, "RAFT-END", cfg["dim"]["raf1"])
    sec_i(3, "RAFT-MID", cfg["dim"]["raf2"])
    sec_i(4, "WINDCOL", cfg["dim"].get("windcol", (200, 200, 6, 8)))
    pu = sec["pur"]
    A("SECTYPE,5,BEAM,ASEC,PURLIN-C250")
    A("SECDATA,%s,%s,0,%s" % (_f(pu["A"], 6), _f(pu["Iy"], 9), _f(pu["Iz"], 9)))
    br = sec["br"]
    A("SECTYPE,6,BEAM,ASEC,BRACE-L63")
    A("SECDATA,%s,%s,0,%s" % (_f(br["A"], 6), _f(br["Iy"], 9), _f(br["Iz"], 9)))
    gi = sec["girt"]
    A("SECTYPE,7,BEAM,ASEC,GIRT-C200")
    A("SECDATA,%s,%s,0,%s" % (_f(gi["A"], 6), _f(gi["Iy"], 9), _f(gi["Iz"], 9)))
    A("!")

    # ---------------- nodes: one frame in a *DO loop ----------------
    A("! ================= 3  节点 =====================")
    A("! 每榀刚架 %d 个节点：1-5 左柱、6-10 右柱、11 屋脊、12-%d 左斜梁、%d-%d 右斜梁" % (per_frame, 10 + nseg, 11 + nseg, per_frame))
    A("*DO,I,1,8")
    A("B=(I-1)*NF")
    for j in range(per_frame):
        x, y, z = m.xyz[j]
        A("N,B+%d,%s,%s,(I-1)*BAY" % (j + 1, _f(x), _f(y)))
    A("*ENDDO")
    A("!")
    A("! 山墙抗风柱节点")
    for i in range(8 * per_frame, len(m.xyz)):
        x, y, z = m.xyz[i]
        A("N,%d,%s,%s,%s" % (i + 1, _f(x), _f(y), _f(z)))
    A("!")

    # ---------------- elements ----------------
    A("! ================= 4  单元 =====================")
    A("*DO,I,1,8")
    A("B=(I-1)*NF")
    last = None
    frame_elems = m.elems[:2 * nseg + 8]
    for e in frame_elems:
        typ = 1
        sn = 1 if e["tag"] == "col" else (2 if e["sec"]["tag"] == "raf1" else 3)
        if (typ, sn) != last:
            A("TYPE,%d $ SECNUM,%d" % (typ, sn))
            last = (typ, sn)
        A("E,B+%d,B+%d" % (e["n1"] + 1, e["n2"] + 1))
    A("*ENDDO")
    A("!")
    A("! 檩条（沿纵向连接各榀刚架，间距 1.5 m）")
    A("TYPE,1 $ SECNUM,5")
    for i, e in enumerate(m.elems):
        if e["tag"] == "pur":
            A("E,%d,%d" % (e["n1"] + 1, e["n2"] + 1))
    A("!")
    A("! 山墙抗风柱")
    A("TYPE,1 $ SECNUM,4")
    for e in m.elems:
        if e["tag"] == "windcol":
            A("E,%d,%d" % (e["n1"] + 1, e["n2"] + 1))
    A("!")
    A("! 墙梁（柱的平面外约束，间距 2.1 m）")
    A("TYPE,1 $ SECNUM,7")
    for e in m.elems:
        if e["tag"] == "girt":
            A("E,%d,%d" % (e["n1"] + 1, e["n2"] + 1))
    A("!")
    A("! 柱间支撑与屋面横向支撑")
    A("TYPE,2 $ SECNUM,6")
    for e in m.elems:
        if e["kind"] == "link":
            A("E,%d,%d" % (e["n1"] + 1, e["n2"] + 1))
    A("!")

    # ---------------- BC ----------------
    A("! ================= 5  约束 =====================")
    A("NSEL,S,LOC,Y,-0.001,0.001")
    A("D,ALL,UX,0 $ D,ALL,UY,0 $ D,ALL,UZ,0")
    A("D,ALL,ROTX,0 $ D,ALL,ROTY,0 $ D,ALL,ROTZ,0")
    A("ALLSEL,ALL")
    A("!")

    # ---------------- loads ----------------
    w0 = cfg["w0"]
    s0 = cfg["s0"]
    p_dead = 0.40 * 1.5 * 1e3
    p_live = 0.50 * 1.5 * 1e3
    p_snow = s0 * 1.0 * 1.5 * 1e3
    w_wind = 0.8 * w0 * 6.0 * 1e3
    w_lee = 0.5 * w0 * 6.0 * 1e3
    r_up = 0.6 * w0 * 1.5 * 1e3
    r_lee = 0.5 * w0 * 1.5 * 1e3

    A("! ================= 6  荷载工况 =================")
    A("/SOLU")
    A("ANTYPE,0")
    A("ACEL,0,-9.81,0                 ! 自重")
    A("!")
    A("! ---- 工况1  恒载 D ----")
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,-1,%s" % _f(cfg["L"] / 2))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-p_dead, 1))
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,%s,%s" % (_f(cfg["L"] / 2 - 0.01), _f(cfg["L"] + 1)))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-p_dead, 1))
    A("ALLSEL,ALL")
    A("SOLVE $ LCWRITE,1")
    A("!")
    A("! ---- 工况2  活载 L ----")
    A("ESEL,S,SEC,,5")
    A("SFBEAM,ALL,2,PRES,%s" % _f(-p_live, 1))
    A("ALLSEL,ALL")
    A("SOLVE $ LCWRITE,2")
    A("!")
    A("! ---- 工况3  雪载 S ----")
    A("ESEL,S,SEC,,5")
    A("SFBEAM,ALL,2,PRES,%s" % _f(-p_snow, 1))
    A("ALLSEL,ALL")
    A("SOLVE $ LCWRITE,3")
    A("!")
    A("! ---- 工况4  左风 W1 ----")
    A("ESEL,S,SEC,,1 $ ESEL,R,CENT,X,-0.1,0.1")
    A("SFBEAM,ALL,1,PRES,%s" % _f(w_wind, 1))
    A("ESEL,S,SEC,,1 $ ESEL,R,CENT,X,%s,%s" % (_f(cfg["L"] - 0.1), _f(cfg["L"] + 0.1)))
    A("SFBEAM,ALL,1,PRES,%s" % _f(w_lee, 1))
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,-1,%s" % _f(cfg["L"] / 2))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-r_up, 1))
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,%s,%s" % (_f(cfg["L"] / 2 - 0.01), _f(cfg["L"] + 1)))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-r_lee, 1))
    A("ALLSEL,ALL")
    A("SOLVE $ LCWRITE,4")
    A("!")
    A("! ---- 工况5  右风 W2 ----")
    A("ESEL,S,SEC,,1 $ ESEL,R,CENT,X,-0.1,0.1")
    A("SFBEAM,ALL,1,PRES,%s" % _f(-w_lee, 1))
    A("ESEL,S,SEC,,1 $ ESEL,R,CENT,X,%s,%s" % (_f(cfg["L"] - 0.1), _f(cfg["L"] + 0.1)))
    A("SFBEAM,ALL,1,PRES,%s" % _f(-w_wind, 1))
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,-1,%s" % _f(cfg["L"] / 2))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-r_lee, 1))
    A("ESEL,S,SEC,,5 $ ESEL,R,CENT,X,%s,%s" % (_f(cfg["L"] / 2 - 0.01), _f(cfg["L"] + 1)))
    A("SFBEAM,ALL,2,PRES,%s" % _f(-r_up, 1))
    A("ALLSEL,ALL")
    A("SOLVE $ LCWRITE,5")
    A("!")
    A("! ---- 工况6  地震 E（等效侧力，T1=%s s）----" % _f(r["T1"], 3))
    A("SFEDELE,ALL,ALL,ALL")
    for nd, f in r["eq_pairs"]:
        A("F,%d,FX,%s" % (nd + 1, _f(f, 1)))
    A("SOLVE $ LCWRITE,6")
    A("!")
    A("! ================= 7  荷载组合 ===================")
    A("LCDEF,1,1 $ LCDEF,2,2 $ LCDEF,3,3 $ LCDEF,4,4 $ LCDEF,5,5 $ LCDEF,6,6")
    A("LCASE,1 $ LCFACT,1,1.3 $ LCFACT,2,1.5 $ LCOPER,ADD")
    A("!  其余组合按表 4 的系数，用 LCFACT + LCOPER 依次叠加")
    A("!")

    # ---------------- modal & buckle ----------------
    A("! ================= 8  模态分析 =================")
    A("SFEDELE,ALL,ALL,ALL")
    A("ANTYPE,2")
    A("MODOPT,LANB,6")
    A("EQSLV,SPAR")
    A("MXPAND,6,,,YES")
    A("PSTRES,ON")
    A("SOLVE")
    A("FINISH")
    A("!")
    A("! ================= 9  特征值屈曲 ===============")
    A("/SOLU")
    A("ANTYPE,1")
    A("BUCOPT,LANB,3")
    A("MXPAND,3,,,YES")
    A("SOLVE")
    A("FINISH")
    A("!")
    A("! ================= 10  后处理 ==================")
    A("/POST1")
    A("SET,1,1")
    A("PLNSOL,U,SUM,2,1")
    A("PLNSOL,S,EQV,2,1")
    A("ETABLE,NI,SMISC,1")
    A("ETABLE,MI,SMISC,6")
    A("PRETAB,NI,MI")
    A("PLLS,MI,MI,1,1")
    A("SET,LIST")
    A("FINISH")
    return "\n".join(L)
