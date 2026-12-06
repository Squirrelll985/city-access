"""
在 Blender 内执行：流体域 + 初始液体体元 + 刚体障碍物（流体 Effector）耦合场景构建、
刚体烘焙为关键帧、流体 Mantaflow 烘焙，并导出轨迹 CSV / 可选保存 .blend。

运行方式：由 PyCharm 调用 `src.runner.run_simulation()`，勿直接用系统 Python 解释本文件。
环境变量：BF_COUPLING_CONFIG = simulation.json 绝对路径。
"""

from __future__ import annotations

import csv
import json
import os
import sys
from pathlib import Path

import bpy
import mathutils


def _script_project_root() -> Path:
    return Path(__file__).resolve().parent.parent


def load_config() -> dict:
    raw = os.environ.get("BF_COUPLING_CONFIG", "").strip()
    if not raw:
        sys.stderr.write("缺少环境变量 BF_COUPLING_CONFIG\n")
        sys.exit(1)
    path = Path(raw)
    if not path.is_file():
        sys.stderr.write(f"配置文件不存在: {path}\n")
        sys.exit(1)
    with path.open(encoding="utf-8") as f:
        return json.load(f)


def reset_scene() -> None:
    bpy.ops.wm.read_factory_settings(use_empty=True)
    bpy.context.preferences.edit.use_global_undo = False


def ensure_fluid_modifier(obj: bpy.types.Object, name: str = "Fluid") -> bpy.types.FluidModifier:
    for m in obj.modifiers:
        if m.type == "FLUID":
            return m
    return obj.modifiers.new(name=name, type="FLUID")


def add_domain(cfg: dict) -> bpy.types.Object:
    d = cfg["domain"]
    size = d["size"]
    loc = d["location"]
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc)
    dom = bpy.context.active_object
    dom.name = "FluidDomain"
    dom.scale = (size[0] * 0.5, size[1] * 0.5, size[2] * 0.5)
    bpy.ops.object.transform_apply(scale=True)

    mod = ensure_fluid_modifier(dom)
    mod.fluid_type = "DOMAIN"
    ds = mod.domain_settings
    ds.domain_type = "LIQUID"
    ds.resolution_max = int(d.get("resolution_max", 64))
    if hasattr(ds, "use_adaptive_timesteps"):
        ds.use_adaptive_timesteps = bool(d.get("use_adaptive_steps", True))
    if hasattr(ds, "time_scale"):
        ds.time_scale = float(d.get("time_scale", 1.0))

    fm = cfg.get("fluid_material", {})
    for attr, key, default in (
        ("viscosity_base", "viscosity_base", 1.0),
        ("density", "density", 1000.0),
    ):
        if hasattr(ds, attr):
            setattr(ds, attr, float(fm.get(key, default)))
    return dom


def add_initial_fluid(cfg: dict) -> bpy.types.Object | None:
    fi = cfg.get("fluid_initial", {})
    if not fi.get("use_flow_object", True):
        return None
    size = fi["size"]
    loc = fi["location"]
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=loc)
    flow = bpy.context.active_object
    flow.name = "FluidInitial"
    flow.scale = (size[0] * 0.5, size[1] * 0.5, size[2] * 0.5)
    bpy.ops.object.transform_apply(scale=True)

    mod = ensure_fluid_modifier(flow)
    mod.fluid_type = "FLOW"
    fs = mod.flow_settings
    fs.flow_type = "LIQUID"
    # 初始体积一次性“几何体”发射，适合溃坝类初始液池
    if hasattr(fs, "flow_behavior"):
        try:
            fs.flow_behavior = "GEOMETRY"
        except TypeError:
            fs.flow_behavior = "INFLOW"
    if hasattr(fs, "use_initial_velocity"):
        fs.use_initial_velocity = False
    return flow


def add_ground() -> bpy.types.Object:
    bpy.ops.mesh.primitive_cube_add(size=1.0, location=(0.0, 0.0, -0.05))
    g = bpy.context.active_object
    g.name = "Ground"
    g.scale = (5.0, 2.0, 0.05)
    bpy.ops.object.transform_apply(scale=True)
    bpy.ops.rigidbody.object_add(type="PASSIVE")
    rb = g.rigid_body
    rb.friction = 0.6
    rb.collision_shape = "BOX"
    rb.restitution = 0.0
    return g


def add_rigid_obstacle(cfg: dict) -> bpy.types.Object:
    ro = cfg["rigid_obstacle"]
    loc = tuple(ro["location"])
    typ = ro.get("type", "UV_SPHERE")
    if typ == "UV_SPHERE":
        r = float(ro.get("radius", 0.12))
        bpy.ops.mesh.primitive_uv_sphere_add(radius=r, location=loc)
    else:
        bpy.ops.mesh.primitive_cube_add(size=float(ro.get("radius", 0.2)) * 2, location=loc)
    obj = bpy.context.active_object
    obj.name = "RigidObstacle"

    mod = ensure_fluid_modifier(obj)
    mod.fluid_type = "EFFECTOR"
    es = mod.effector_settings
    # 障碍物：尽量设为碰撞体（不同 Blender 小版本枚举略有差异，失败则沿用默认）
    for candidate in ("COLLISION", "SURFACE", "GEOMETRY"):
        if not hasattr(es, "effector_type"):
            break
        try:
            es.effector_type = candidate
            break
        except (TypeError, AttributeError):
            continue
    if hasattr(es, "surface_distance"):
        es.surface_distance = 0.0

    bpy.ops.rigidbody.object_add(type="ACTIVE")
    rb = obj.rigid_body
    rb.mass = float(ro.get("mass", 1.0))
    rb.friction = float(ro.get("friction", 0.5))
    rb.restitution = float(ro.get("restitution", 0.1))
    rb.collision_shape = "CONVEX_HULL" if typ == "UV_SPHERE" else "BOX"
    if hasattr(rb, "linear_damping"):
        rb.linear_damping = float(ro.get("linear_damping", 0.02))
    if hasattr(rb, "angular_damping"):
        rb.angular_damping = float(ro.get("angular_damping", 0.05))
    return obj


def apply_scene_timing(cfg: dict) -> None:
    scene = bpy.context.scene
    scene.frame_start = int(cfg.get("frame_start", 1))
    scene.frame_end = int(cfg.get("frame_end", 120))
    scene.render.fps = int(cfg.get("fps", 24))
    g = cfg.get("gravity", [0.0, 0.0, -9.81])
    scene.gravity = mathutils.Vector(g)
    if bpy.context.scene.rigidbody_world is None:
        bpy.ops.rigidbody.world_add()
    rw = bpy.context.scene.rigidbody_world
    rw.gravity = mathutils.Vector(g)


def bake_rigid_body_keyframes(frame_start: int, frame_end: int, obstacle: bpy.types.Object) -> None:
    bpy.ops.object.select_all(action="DESELECT")
    obstacle.select_set(True)
    bpy.context.view_layer.objects.active = obstacle
    try:
        bpy.ops.rigidbody.bake_to_keyframes(frame_start=frame_start, frame_end=frame_end, step=1)
    except Exception as e:
        sys.stderr.write(f"刚体烘焙关键帧失败（可改为仅流体）：{e}\n")


def bake_fluid() -> None:
    # Blender 3.6: fluid.bake_all；部分版本为 bake_data
    try:
        bpy.ops.fluid.bake_all()
    except RuntimeError:
        try:
            bpy.ops.fluid.bake_data()
        except Exception as e:
            sys.stderr.write(f"流体烘焙失败: {e}\n")
            raise


def export_trajectory(
    obstacle: bpy.types.Object,
    frame_start: int,
    frame_end: int,
    csv_path: Path,
) -> None:
    scene = bpy.context.scene
    csv_path.parent.mkdir(parents=True, exist_ok=True)
    with csv_path.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["frame", "px", "py", "pz", "vx", "vy", "vz"])
        prev = None
        for fr in range(frame_start, frame_end + 1):
            scene.frame_set(fr)
            bpy.context.view_layer.update()
            loc = obstacle.matrix_world.translation.copy()
            if prev is None:
                vx = vy = vz = 0.0
            else:
                vx = (loc.x - prev.x) * scene.render.fps
                vy = (loc.y - prev.y) * scene.render.fps
                vz = (loc.z - prev.z) * scene.render.fps
            w.writerow([fr, loc.x, loc.y, loc.z, vx, vy, vz])
            prev = loc.copy()


def export_frame_stats(
    obstacle: bpy.types.Object,
    frame_start: int,
    frame_end: int,
    csv_path: Path,
) -> None:
    """简单能量代理：用刚体线速度平方和近似动能趋势（质量未乘入，仅作敏感性分析用）。"""
    scene = bpy.context.scene
    csv_path.parent.mkdir(parents=True, exist_ok=True)
    with csv_path.open("w", newline="", encoding="utf-8") as f:
        w = csv.writer(f)
        w.writerow(["frame", "speed_sq"])
        prev = None
        for fr in range(frame_start, frame_end + 1):
            scene.frame_set(fr)
            bpy.context.view_layer.update()
            loc = obstacle.matrix_world.translation.copy()
            if prev is None:
                spd = 0.0
            else:
                d = loc - prev
                v = d * scene.render.fps
                spd = float(v.dot(v))
            w.writerow([fr, spd])
            prev = loc.copy()


def save_blend_if_needed(cfg: dict, root: Path) -> None:
    out = cfg.get("output", {})
    if not out.get("export_blend", False):
        return
    name = out.get("blend_filename", "coupling_result.blend")
    out_dir = root / out.get("directory", "output")
    out_dir.mkdir(parents=True, exist_ok=True)
    blend_path = out_dir / name
    bpy.ops.wm.save_as_mainfile(filepath=str(blend_path))


def main() -> None:
    cfg = load_config()
    root = _script_project_root()
    out = cfg.get("output", {})
    out_dir = root / out.get("directory", "output")
    out_dir.mkdir(parents=True, exist_ok=True)

    reset_scene()
    apply_scene_timing(cfg)
    add_ground()
    add_domain(cfg)
    add_initial_fluid(cfg)
    obstacle = add_rigid_obstacle(cfg)

    fs = int(cfg.get("frame_start", 1))
    fe = int(cfg.get("frame_end", 120))

    # 先刚体烘焙为关键帧，再流体烘焙，便于障碍物轨迹参与流体
    bake_rigid_body_keyframes(fs, fe, obstacle)
    try:
        bake_fluid()
    except Exception:
        sys.stderr.write("流体烘焙跳过或失败时，仍会尝试导出刚体轨迹。\n")

    traj = out_dir / out.get("trajectory_csv", "rigid_trajectory.csv")
    stats = out_dir / out.get("frame_stats_csv", "frame_stats.csv")
    export_trajectory(obstacle, fs, fe, traj)
    export_frame_stats(obstacle, fs, fe, stats)
    save_blend_if_needed(cfg, root)
    print(f"完成。轨迹: {traj}")


if __name__ == "__main__":
    main()
