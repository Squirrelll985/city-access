# -*- coding: utf-8 -*-
"""
船体加筋板架 强度 / 屈曲 / 模态 一键计算脚本
=================================================
用法（在装有 Abaqus 的电脑上）：
    abaqus cae noGUI=run_all.py

脚本会依次完成：
  1. 建立 5 个静力模型（基准 25mm 网格、40mm、18mm 网格、板厚 10mm、板厚 14mm）
  2. 建立 3 个屈曲模型（板厚 10/12/14mm，轴压 150 MPa）
  3. 提交计算，从 odb 中提取最大 Mises 应力、最大位移、跨中挠度、固有频率、屈曲特征值
  4. 导出应力云图、位移云图、网格图、边界条件图、屈曲模态、振型图到 figures/
  5. 把结果写入 results.json，并保存 stiffened_panel.cae

全部输出都在本脚本所在目录。运行时间约 5~15 分钟，取决于电脑。
"""
from __future__ import print_function

import json
import os
import re
import sys
import time
import traceback

import mesh
import regionToolset

from abaqus import *
from abaqusConstants import *
from odbAccess import openOdb

# ----------------------------------------------------------------------------
# 0. 基本参数（改这里就能换模型）
# ----------------------------------------------------------------------------
# Abaqus 用 noGUI= 执行脚本时没有 __file__，退回当前工作目录
try:
    ROOT = os.path.dirname(os.path.abspath(__file__))
except NameError:
    ROOT = os.getcwd()
FIG_DIR = os.path.join(ROOT, "figures")
CAE_PATH = os.path.join(ROOT, "stiffened_panel.cae")
RES_PATH = os.path.join(ROOT, "results.json")

L, B = 2400.0, 1800.0          # 板架长、宽 (mm)
T_BASE = 12.0                  # 基准板厚 (mm)
ST_H = 250.0                   # 纵骨高度 (mm)
N_STIFF = 3                    # 纵骨根数
SPACING = 450.0                # 纵骨间距 (mm)
Y0 = 450.0                     # 第一根纵骨的 y 坐标

E, NU = 206000.0, 0.3
RHO = 7.85e-9                  # t/mm^3
SY = 235.0                     # 屈服强度 MPa

P_LOAD = 0.05                  # 静水压力 MPa (=50 kPa)
SIGMA0 = 150.0                 # 屈曲工况轴压应力 MPa
N_EIG = 10                     # 提取阶数

MESH_BASE = 25.0
MESH_CASES = [40.0, 25.0, 18.0]
THICK_CASES = [10.0, 12.0, 14.0]

SOLVER = True                  # 改为 False 只建模不计算（调试用）
MAKE_FIGS = True               # 是否导出图片

# GUI 模式下 stdout 会被 CAE 吞掉，这里额外写一份 trace.log 方便排查
TRACE = open(os.path.join(ROOT, "trace.log"), "w")
try:
    import faulthandler
    faulthandler.enable(file=open(os.path.join(ROOT, "faulthandler.log"), "w"))
except Exception:
    pass


def log(msg):
    line = "[%s] %s" % (time.strftime("%H:%M:%S"), msg)
    print(line)
    try:
        TRACE.write(line + "\n")
        TRACE.flush()
    except Exception:
        pass
    sys.stdout.flush()


# ----------------------------------------------------------------------------
# 1. 建模
# ----------------------------------------------------------------------------
def build_model(name, t, mesh_size, kind):
    """kind = 'strength' 或 'buckle'"""
    if name in mdb.models.keys():
        del mdb.models[name]
    m = mdb.Model(name=name)

    log("  step: material")
    mat = m.Material(name="Q235")
    mat.Elastic(table=((E, NU),))
    mat.Density(table=((RHO,),))
    m.HomogeneousShellSection(
        name="SHELL", material="Q235", thicknessType=UNIFORM, thickness=t,
        poissonDefinition=DEFAULT, integrationRule=SIMPSON, numIntPts=5)

    # --- 几何：板 + 纵骨（平面壳，纵向 x，横向 y）---
    log("  step: sketch")
    sk = m.ConstrainedSketch(name="__plate__", sheetSize=8000.0)
    sk.rectangle(point1=(0.0, 0.0), point2=(L, B))
    m.Part(name="Plate", dimensionality=THREE_D, type=DEFORMABLE_BODY).BaseShell(sketch=sk)
    del m.sketches["__plate__"]

    sk = m.ConstrainedSketch(name="__stiff__", sheetSize=8000.0)
    sk.rectangle(point1=(0.0, 0.0), point2=(L, ST_H))
    m.Part(name="Stiff", dimensionality=THREE_D, type=DEFORMABLE_BODY).BaseShell(sketch=sk)
    del m.sketches["__stiff__"]

    log("  step: sections-mesh")
    et1 = mesh.ElemType(elemCode=S4R, elemLibrary=STANDARD, hourglassControl=DEFAULT)
    et2 = mesh.ElemType(elemCode=S3, elemLibrary=STANDARD)
    for pname in ("Plate", "Stiff"):
        p = m.parts[pname]
        p.Set(faces=p.faces, name="ALL")
        p.SectionAssignment(region=p.sets["ALL"], sectionName="SHELL", offset=0.0,
                            offsetType=MIDDLE_SURFACE, offsetField="",
                            thicknessAssignment=FROM_SECTION)
        p.seedPart(size=mesh_size, deviationFactor=0.1, minSizeFactor=0.1)
        p.setElementType(regions=(p.faces,), elemTypes=(et1, et2))
        p.generateMesh()

    log("  step: assembly")
    # --- 装配：3 根纵骨立起来贴在板中面上 ---
    a = m.rootAssembly
    a.DatumCsysByDefault(CARTESIAN)
    a.Instance(name="Plate-1", part=m.parts["Plate"], dependent=ON)
    for i in range(N_STIFF):
        iname = "Stiff-%d" % (i + 1)
        a.Instance(name=iname, part=m.parts["Stiff"], dependent=ON)
        a.rotate(instanceList=(iname,), axisPoint=(0.0, 0.0, 0.0),
                 axisDirection=(1.0, 0.0, 0.0), angle=90.0)
        a.translate(instanceList=(iname,), vector=(0.0, Y0 + i * SPACING, 0.0))

    plate = a.instances["Plate-1"]

    log("  step: tie")
    # --- Tie：板做主面，纵骨根部边做从面 ---
    top_surf = a.Surface(name="PLATE_FACE",
                         side1Faces=[plate.faces.findAt(((0.5 * L, 0.5 * B, 0.0),))])
    for i in range(N_STIFF):
        iname = "Stiff-%d" % (i + 1)
        y = Y0 + i * SPACING
        e = a.instances[iname].edges.findAt(((0.5 * L, y, 0.0),))
        m.Tie(name="TIE-%s" % (i + 1), main=top_surf,
              secondary=regionToolset.Region(edges=e),
              positionToleranceMethod=SPECIFIED, positionTolerance=2.0,
              adjust=ON, tieRotations=ON, thickness=ON)

    log("  step: bc")
    # --- 边界条件：四边（板边 + 纵骨端边）简支 ---
    a.Set(name="SS_PLATE",
          edges=plate.edges.findAt(((0.5 * L, 0.0, 0.0),), ((0.5 * L, B, 0.0),),
                                   ((0.0, 0.5 * B, 0.0),), ((L, 0.5 * B, 0.0),)))
    m.DisplacementBC(name="SS_U3", createStepName="Initial",
                     region=a.sets["SS_PLATE"], u1=UNSET, u2=UNSET, u3=SET)
    for i in range(N_STIFF):
        y = Y0 + i * SPACING
        sname = "SS_ST_%d" % (i + 1)
        a.Set(name=sname,
              edges=a.instances["Stiff-%d" % (i + 1)].edges.findAt(
                  ((0.0, y, 0.5 * ST_H),), ((L, y, 0.5 * ST_H),)))
        m.DisplacementBC(name="SS_U3_%d" % (i + 1), createStepName="Initial",
                         region=a.sets[sname], u1=UNSET, u2=UNSET, u3=SET)

    a.Set(name="V00", vertices=plate.vertices.findAt(((0.0, 0.0, 0.0),)))
    a.Set(name="VLB", vertices=plate.vertices.findAt(((L, B, 0.0),)))

    log("  step: steps")
    if kind == "strength":
        m.DisplacementBC(name="PIN", createStepName="Initial", region=a.sets["V00"],
                         u1=SET, u2=SET, u3=UNSET)
        m.DisplacementBC(name="PIN2", createStepName="Initial", region=a.sets["VLB"],
                         u1=UNSET, u2=SET, u3=UNSET)
        m.StaticStep(name="Step-1", previous="Initial", nlgeom=ON,
                     maxNumInc=100, initialInc=0.1, minInc=1e-5, maxInc=0.5)
        m.Pressure(name="PRESSURE", createStepName="Step-1", region=top_surf,
                   magnitude=P_LOAD, amplitude=UNSET, distributionType=UNIFORM)
        m.FrequencyStep(name="Step-2", previous="Step-1", numEigen=N_EIG,
                        eigensolver=LANCZOS)
    else:
        a.Set(name="FIX_PLATE", edges=plate.edges.findAt(((0.0, 0.5 * B, 0.0),)))
        m.DisplacementBC(name="FIX_U1", createStepName="Initial",
                         region=a.sets["FIX_PLATE"], u1=SET, u2=UNSET, u3=UNSET)
        for i in range(N_STIFF):
            y = Y0 + i * SPACING
            fname = "FIX_ST_%d" % (i + 1)
            a.Set(name=fname,
                  edges=a.instances["Stiff-%d" % (i + 1)].edges.findAt(((0.0, y, 0.5 * ST_H),)))
            m.DisplacementBC(name="FIX_U1_%d" % (i + 1), createStepName="Initial",
                             region=a.sets[fname], u1=SET, u2=UNSET, u3=UNSET)
        m.DisplacementBC(name="PIN2", createStepName="Initial", region=a.sets["V00"],
                         u1=UNSET, u2=SET, u3=UNSET)
        m.BuckleStep(name="Step-1", previous="Initial", numEigen=N_EIG,
                     vectors=20, maxIterations=300)
        # 加载边按刚性端板处理：施加轴向位移，使平均压应力正好等于 SIGMA0
        # （位移加载在特征值屈曲里等价于力加载，但端部分配更均匀、也更稳）
        delta = SIGMA0 * L / E
        a.Set(name="LOAD_PLATE", edges=plate.edges.findAt(((L, 0.5 * B, 0.0),)))
        m.DisplacementBC(name="LOAD_U1", createStepName="Step-1",
                         region=a.sets["LOAD_PLATE"], u1=-delta, u2=UNSET, u3=UNSET)
        for i in range(N_STIFF):
            y = Y0 + i * SPACING
            lname = "LOAD_ST_%d" % (i + 1)
            a.Set(name=lname,
                  edges=a.instances["Stiff-%d" % (i + 1)].edges.findAt(((L, y, 0.5 * ST_H),)))
            m.DisplacementBC(name="LOAD_U1_%d" % (i + 1), createStepName="Step-1",
                             region=a.sets[lname], u1=-delta, u2=UNSET, u3=UNSET)
    return m


def run_job(model_name, job_name):
    for ext in (".odb", ".lck", ".dat", ".msg", ".sta", ".prt", ".sim", ".com"):
        f = os.path.join(ROOT, job_name + ext)
        if os.path.exists(f):
            try:
                os.remove(f)
            except Exception:
                pass
    j = mdb.Job(name=job_name, model=model_name, type=ANALYSIS,
                description="stiffened panel", numCpus=1, numDomains=1,
                multiprocessingMode=DEFAULT, nodalOutputPrecision=SINGLE)
    j.writeInput(consistencyChecking=OFF)
    j.submit(consistencyChecking=OFF)
    j.waitForCompletion()
    return j.status


# ----------------------------------------------------------------------------
# 2. 从 odb 提数
# ----------------------------------------------------------------------------
def _mode_list(step, want="freq"):
    out = []
    for fr in step.frames:
        if fr.frameId == 0:
            continue
        val = None
        try:
            if want == "freq":
                val = fr.frequency
            else:
                val = fr.eigenValue
        except Exception:
            val = None
        if val is None:
            desc = getattr(fr, "description", "") or ""
            if want == "freq":
                mm = re.search(r"Freq\s*=\s*([-+0-9.Ee]+)", desc)
                if mm:
                    val = float(mm.group(1))
                else:
                    mm = re.search(r"(?:EigenValue|Value)\s*=\s*([-+0-9.Ee]+)", desc)
                    if mm:
                        import math
                        val = math.sqrt(abs(float(mm.group(1)))) / (2.0 * math.pi)
            else:
                mm = re.search(r"EigenValue\s*=\s*([-+0-9.Ee]+)", desc)
                if mm:
                    val = float(mm.group(1))
        if val is not None:
            out.append(float(val))
    return out


def post_static(odb_path):
    odb = openOdb(path=odb_path, readOnly=True)
    try:
        inst = odb.rootAssembly.instances["PLATE-1"]
        res = {"elem": 0, "node": 0}
        for k in odb.rootAssembly.instances.keys():
            res["elem"] += len(odb.rootAssembly.instances[k].elements)
            res["node"] += len(odb.rootAssembly.instances[k].nodes)

        step = odb.steps["Step-1"]
        fr = step.frames[-1]
        sfield = fr.fieldOutputs["S"].getScalarField(invariant=MISES)
        mx, mx_node = -1.0, 0
        for v in sfield.values:
            if v.data > mx:
                mx, mx_node = v.data, v.nodeLabel
        res["maxm"] = float(mx)

        # 节点上的 Mises（积分点结果没法按节点标签查，临时取节点外推值）
        try:
            s_nodal = fr.fieldOutputs["S"].getSubset(position=NODAL).getScalarField(invariant=MISES)
        except Exception:
            s_nodal = fr.fieldOutputs["S"].getSubset(position=ELEMENT_NODAL).getScalarField(invariant=MISES)

        ufield = fr.fieldOutputs["U"]
        umag = ufield.getScalarField(invariant=MAGNITUDE)
        mu = -1.0
        for v in umag.values:
            if v.data > mu:
                mu = v.data
        res["maxu"] = float(mu)

        # 板中心节点的 u3
        tgt = (0.5 * L, 0.5 * B)
        best, bl = 1e30, None
        for n in inst.nodes:
            c = n.coordinates
            d2 = (c[0] - tgt[0]) ** 2 + (c[1] - tgt[1]) ** 2
            if d2 < best:
                best, bl = d2, n.label
        u3map = {}
        for v in ufield.values:
            try:
                if v.instance.name.upper() == "PLATE-1":
                    u3map[v.nodeLabel] = v.data[2]
            except Exception:
                pass
        res["w_center"] = float(abs(u3map.get(bl, 0.0)))

        # 板格中心节点和纵骨跨中腹板上节点的 Mises（写报告要用）
        smap = {}
        for v in s_nodal.values:
            try:
                if v.instance.name.upper() == "PLATE-1":
                    smap[v.nodeLabel] = float(v.data)
            except Exception:
                pass
        res["s_center"] = float(smap.get(bl, 0.0))

        # 纵骨跨中腹板中部节点的应力
        for i in range(N_STIFF):
            iname = "STIFF-%d" % (i + 1)
            try:
                si = odb.rootAssembly.instances[iname]
            except KeyError:
                continue
            if i != 1:
                continue
            bd, bn = 1e30, None
            for n in si.nodes:
                c = n.coordinates
                d2 = (c[0] - 0.5 * L) ** 2 + (c[2] - 0.5 * ST_H) ** 2
                if d2 < bd:
                    bd, bn = d2, n.label
            for v in s_nodal.values:
                try:
                    if v.instance.name.upper() == iname and v.nodeLabel == bn:
                        res["s_stiff"] = float(v.data)
                        break
                except Exception:
                    pass

        # 最大应力位置
        for n in inst.nodes:
            if n.label == mx_node:
                res["maxm_xyz"] = [float(x) for x in n.coordinates]
                break

        # 最大应力所在实例
        try:
            for v in sfield.values:
                if v.nodeLabel == mx_node and v.data == mx:
                    res["maxm_inst"] = v.instance.name
                    break
        except Exception:
            pass

        if "Step-2" in odb.steps.keys():
            res["freq"] = _mode_list(odb.steps["Step-2"], "freq")
    finally:
        odb.close()
    return res


def post_buckle(odb_path):
    odb = openOdb(path=odb_path, readOnly=True)
    try:
        step = odb.steps["Step-1"]
        lam = _mode_list(step, "buckle")
        out = {"lam": lam}
        return out
    finally:
        odb.close()


# ----------------------------------------------------------------------------
# 3. 出图
# ----------------------------------------------------------------------------
def _vp():
    return session.viewports["Viewport: 1"]


def shot_odb(odb_path, png, step_idx=0, frame=-1, var=("S", "Mises"), deformed=True):
    vp = _vp()
    odb = session.openOdb(name=odb_path)
    vp.setValues(displayedObject=odb)
    try:
        if deformed:
            vp.odbDisplay.display.setValues(plotState=(CONTOURS_ON_DEF,))
        else:
            vp.odbDisplay.display.setValues(plotState=(CONTOURS_ON_UNDEF,))
        vp.odbDisplay.setFrame(step=step_idx, frame=frame)
        if var[0] == "S":
            vp.odbDisplay.setPrimaryVariable(variableLabel="S", outputPosition=INTEGRATION_POINT,
                                             refinement=(INVARIANT, "Mises"))
        else:
            vp.odbDisplay.setPrimaryVariable(variableLabel="U", outputPosition=NODAL,
                                             refinement=(INVARIANT, "Magnitude"))
        vp.odbDisplay.contourOptions.setValues(numIntervals=12)
        vp.viewportAnnotationOptions.setValues(triad=OFF)
    except Exception:
        log("  warning: display options partially failed")
        traceback.print_exc()
    try:
        vp.view.setValues(session.views["Iso"])
        vp.view.fitView()
    except Exception:
        pass
    _print_png(png)
    vp.setValues(displayedObject=None)


def shot_model(model_name, png, what="mesh"):
    vp = _vp()
    vp.setValues(displayedObject=mdb.models[model_name].rootAssembly)
    ad = vp.assemblyDisplay
    try:
        ad.setValues(mesh=OFF, loads=OFF, bcs=OFF)
    except Exception:
        log("  warning: reset display failed")
    if what == "mesh":
        try:
            ad.setValues(mesh=ON)
        except Exception:
            log("  warning: mesh display failed")
    elif what == "bc":
        try:
            ad.setValues(loads=ON, bcs=ON)
        except Exception:
            log("  warning: bc display failed")
    try:
        vp.view.setValues(session.views["Iso"])
        vp.view.fitView()
    except Exception:
        pass
    _print_png(png)


def _print_png(png):
    session.printOptions.setValues(vpBackground=OFF, reduceColors=False)
    session.pngOptions.setValues(imageSize=(1800, 1350))
    session.printToFile(fileName=png, format=PNG, canvasObjects=(_vp(),))


# ----------------------------------------------------------------------------
# 4. 主流程
# ----------------------------------------------------------------------------
def main():
    os.chdir(ROOT)
    if not os.path.isdir(FIG_DIR):
        os.makedirs(FIG_DIR)

    results = {
        "model": {"L": L, "B": B, "t": T_BASE, "stiff_h": ST_H, "stiff_t": T_BASE,
                  "n_stiff": N_STIFF, "spacing": SPACING, "E": E, "nu": NU,
                  "rho": RHO, "sy": SY, "p": P_LOAD, "sigma0": SIGMA0,
                  "n_eig": N_EIG, "mesh": MESH_BASE},
        "strength": [], "buckle": []}

    cases = []
    for h in MESH_CASES:
        cases.append(("S_t%02d_h%02d" % (T_BASE, h), T_BASE, h, "strength", h))
    for t in THICK_CASES:
        if t != T_BASE:
            cases.append(("S_t%02d_h%02d" % (t, MESH_BASE), t, MESH_BASE, "strength", t))
    for t in THICK_CASES:
        cases.append(("B_t%02d_h%02d" % (t, MESH_BASE), t, MESH_BASE, "buckle", t))

    made = []
    for name, t, h, kind, tag in cases:
        log("building model %s (t=%.0f, mesh=%.0f)" % (name, t, h))
        build_model(name, t, h, kind)
        made.append((name, t, h, kind, tag))

    mdb.saveAs(pathName=CAE_PATH)
    log("cae saved: %s" % CAE_PATH)

    if SOLVER and os.environ.get("ABQ_SKIP_SOLVE", "") != "1":
        for name, t, h, kind, tag in made:
            log("solving %s ..." % name)
            t0 = time.time()
            try:
                st = run_job(name, "J_" + name)
                log("  %s finished in %.1f s" % (st, time.time() - t0))
            except Exception:
                log("  JOB FAILED: %s" % name)
                traceback.print_exc()

    # ---- 提数 ----
    for name, t, h, kind, tag in made:
        odb_path = os.path.join(ROOT, "J_" + name + ".odb")
        if not os.path.exists(odb_path):
            log("no odb for %s, skip" % name)
            continue
        try:
            if kind == "strength":
                r = post_static(odb_path)
                r["t"] = t
                r["h"] = h
                results["strength"].append(r)
                log("  %s: maxMises=%.1f MPa, maxU=%.2f mm, w_center=%.2f mm, f1=%.2f Hz"
                    % (name, r["maxm"], r["maxu"], r["w_center"],
                       r.get("freq", [0])[0] if r.get("freq") else 0))
            else:
                r = post_buckle(odb_path)
                r["t"] = t
                r["h"] = h
                results["buckle"].append(r)
                log("  %s: lambda1=%.3f" % (name, r["lam"][0] if r["lam"] else 0))
        except Exception:
            log("postprocess failed: %s" % name)
            log(traceback.format_exc())

    with open(RES_PATH, "w") as f:
        json.dump(results, f, indent=2, sort_keys=True)
    log("results written: %s" % RES_PATH)

    # ---- 出图 ----
    if MAKE_FIGS:
        base = os.path.join(ROOT, "J_S_t12_h25.odb")
        try:
            shot_model("S_t12_h25", os.path.join(FIG_DIR, "fig2_mesh"), "mesh")
            shot_model("S_t12_h25", os.path.join(FIG_DIR, "fig3_bc"), "bc")
        except Exception:
            log("model view figures failed")
            traceback.print_exc()
        if os.path.exists(base):
            for png, kw in [
                ("fig4_stress", dict(var=("S", "Mises"), deformed=True)),
                ("fig5_disp", dict(var=("U", "Mag"), deformed=True)),
            ]:
                try:
                    shot_odb(base, os.path.join(FIG_DIR, png), step_idx=0, frame=-1, **kw)
                except Exception:
                    log("figure failed: %s" % png)
                    traceback.print_exc()
        buck = os.path.join(ROOT, "J_B_t12_h25.odb")
        if os.path.exists(buck):
            for i, png in ((1, "fig7_buckle1"), (2, "fig8_buckle2")):
                try:
                    shot_odb(buck, os.path.join(FIG_DIR, png), step_idx=0, frame=i,
                             var=("U", "Mag"), deformed=True)
                except Exception:
                    log("figure failed: %s" % png)
                    traceback.print_exc()
        freq_odb = base
        if os.path.exists(freq_odb):
            for i, png in ((1, "fig9_mode1"), (2, "fig10_mode2")):
                try:
                    shot_odb(freq_odb, os.path.join(FIG_DIR, png), step_idx=1, frame=i,
                             var=("U", "Mag"), deformed=True)
                except Exception:
                    log("figure failed: %s" % png)
                    traceback.print_exc()

    log("ALL DONE. results.json + figures/ + stiffened_panel.cae")
    log("next: 把 results.json 和 figures 一起发回，报告里的数字会自动更新")


if __name__ == "__main__":
    code = 0
    try:
        main()
    except Exception:
        traceback.print_exc()
        code = 1
    finally:
        sys.stdout.flush()
        # GUI 模式下脚本跑完要主动退出，否则窗口一直挂着
        os._exit(code)
