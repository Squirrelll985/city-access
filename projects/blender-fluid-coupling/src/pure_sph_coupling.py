"""
纯 Python 2D 弱可压 SPH 流体 + 圆刚体耦合（无需 Blender）。
适用于 PyCharm 直接运行、课程/论文演示与参数扫描。
"""

from __future__ import annotations

import csv
import json
import math
from pathlib import Path
from typing import Any

import numpy as np


def _poly6_w(r2: float, h: float) -> float:
    h2 = h * h
    t = h2 - r2
    if t <= 0.0:
        return 0.0
    # 2D 归一化
    c = 4.0 / (math.pi * h**8)
    return c * t**3


def _poly6_dw_dr_over_r(r: float, r2: float, h: float) -> float:
    """(1/r) * dW/dr，用于粘度项。"""
    if r <= 1e-12 or r >= h:
        return 0.0
    h2 = h * h
    t = h2 - r2
    c = -24.0 / (math.pi * h**8)
    return c * t * t


def _spiky_grad(rij: np.ndarray, h: float) -> np.ndarray:
    r = float(np.linalg.norm(rij))
    if r <= 1e-12 or r >= h:
        return np.zeros(2, dtype=np.float64)
    t = h - r
    # 2D Spiky 梯度系数
    fac = -30.0 / (math.pi * h**5) * (t * t) / r
    return fac * rij


class PureSPHRigid2D:
    def __init__(self, cfg: dict[str, Any]) -> None:
        dom = cfg["domain"]
        self.Lx = float(dom["Lx"])
        self.Ly = float(dom["Ly"])

        sp = cfg["sph"]
        self.dx = float(sp["dx"])
        self.h = float(sp["h_factor"]) * self.dx
        self.rho0 = float(sp["rho0"])
        self.k = float(sp["k_pressure"])
        self.mu = float(sp["mu"])
        self.g = float(sp["g"])
        self.damping = float(sp["damping"])
        self.substeps = max(1, int(sp.get("substeps", 1)))

        fi = cfg["fluid_init"]
        self._init_particles_rect(
            float(fi["x0"]),
            float(fi["x1"]),
            float(fi["y0"]),
            float(fi["y1"]),
        )

        rg = cfg["rigid"]
        self.rb_x = float(rg["x"])
        self.rb_y = float(rg["y"])
        self.rb_vx = float(rg["vx"])
        self.rb_vy = float(rg["vy"])
        self.rb_r = float(rg["radius"])
        self.rb_m = max(float(rg["mass"]), 1e-6)
        self.rb_e = float(rg.get("restitution", 0.1))
        self.rb_mu_t = float(rg.get("friction_tangent", 0.0))

        sm = cfg["simulation"]
        self.dt = float(sm["dt"])
        self.total_steps = int(sm["steps"])
        self.log_every = max(1, int(sm.get("log_every", 20)))

        # 邻居搜索网格
        self._cell = self.h * 1.05
        self._nx = max(3, int(self.Lx / self._cell) + 2)
        self._ny = max(3, int(self.Ly / self._cell) + 2)

    def _init_particles_rect(self, x0: float, x1: float, y0: float, y1: float) -> None:
        xs = np.arange(x0, x1 + 1e-9, self.dx)
        ys = np.arange(y0, y1 + 1e-9, self.dx)
        pts = np.array([(x, y) for y in ys for x in xs], dtype=np.float64)
        n = pts.shape[0]
        self.n = n
        self.pos = pts.copy()
        self.vel = np.zeros((n, 2), dtype=np.float64)
        vol = self.dx * self.dx
        self.m = np.full(n, self.rho0 * vol, dtype=np.float64)

    def _cell_index(self, p: np.ndarray) -> tuple[int, int]:
        cx = int(p[0] / self._cell)
        cy = int(p[1] / self._cell)
        cx = max(0, min(self._nx - 1, cx))
        cy = max(0, min(self._ny - 1, cy))
        return cx, cy

    def _neighbors(
        self,
        pos: np.ndarray,
    ) -> list[list[int]]:
        buckets: dict[int, list[int]] = {}
        for i in range(self.n):
            cx, cy = self._cell_index(pos[i])
            key = cx + cy * self._nx
            buckets.setdefault(key, []).append(i)
        neigh: list[list[int]] = [[] for _ in range(self.n)]
        for i in range(self.n):
            cx, cy = self._cell_index(pos[i])
            for ddx in (-1, 0, 1):
                for ddy in (-1, 0, 1):
                    k = (cx + ddx) + (cy + ddy) * self._nx
                    for j in buckets.get(k, ()):
                        if j <= i:
                            continue
                        d2 = float(np.sum((pos[i] - pos[j]) ** 2))
                        if d2 < (self.h * self.h + 1e-12):
                            neigh[i].append(j)
                            neigh[j].append(i)
        return neigh

    def _density_pressure(
        self,
        pos: np.ndarray,
        neigh: list[list[int]],
    ) -> tuple[np.ndarray, np.ndarray]:
        rho = np.zeros(self.n, dtype=np.float64)
        h2 = self.h * self.h
        w0 = _poly6_w(0.0, self.h)
        for i in range(self.n):
            s = self.m[i] * w0
            for j in neigh[i]:
                d2 = float(np.sum((pos[i] - pos[j]) ** 2))
                if d2 < h2:
                    s += self.m[j] * _poly6_w(d2, self.h)
            rho[i] = max(s, 1e-6)
        p = self.k * (np.power(rho / self.rho0, 3.0) - 1.0)
        p = np.maximum(p, 0.0)
        return rho, p

    def _forces(
        self,
        pos: np.ndarray,
        vel: np.ndarray,
        rho: np.ndarray,
        p: np.ndarray,
        neigh: list[list[int]],
    ) -> np.ndarray:
        acc = np.zeros((self.n, 2), dtype=np.float64)
        acc[:, 1] = -self.g
        h2 = self.h * self.h
        for i in range(self.n):
            dpi = p[i] / (rho[i] * rho[i])
            for j in neigh[i]:
                if j < i:
                    continue
                rij = pos[i] - pos[j]
                r2 = float(np.dot(rij, rij))
                if r2 >= h2 or r2 < 1e-16:
                    continue
                r = math.sqrt(r2)
                dpj = p[j] / (rho[j] * rho[j])
                pref = dpi + dpj
                gw = _spiky_grad(rij, self.h)
                acc[i] += -self.m[j] * pref * gw
                acc[j] += self.m[i] * pref * gw
                lap = _poly6_dw_dr_over_r(r, r2, self.h)
                rho_ij = 0.5 * (rho[i] + rho[j])
                visc = self.mu * lap * (vel[j] - vel[i]) / max(rho_ij, 1e-6)
                acc[i] += self.m[j] * visc
                acc[j] -= self.m[i] * visc
        return acc

    def _wall_forces(self, pos: np.ndarray, vel: np.ndarray) -> np.ndarray:
        acc = np.zeros((self.n, 2), dtype=np.float64)
        margin = 2.5 * self.dx
        k_wall = 1.2e5
        # 左/下/右/上界面惩罚
        for i in range(self.n):
            x, y = pos[i]
            if x < margin:
                acc[i, 0] += k_wall * (margin - x)
            if y < margin:
                acc[i, 1] += k_wall * (margin - y)
            if x > self.Lx - margin:
                acc[i, 0] -= k_wall * (x - (self.Lx - margin))
            if y > self.Ly - margin:
                acc[i, 1] -= k_wall * (y - (self.Ly - margin))
        return acc

    def _rigid_fluid_couple(
        self,
        pos: np.ndarray,
        vel: np.ndarray,
        rb_pos: np.ndarray,
        rb_vel: np.ndarray,
    ) -> tuple[np.ndarray, np.ndarray]:
        """罚函数：粒子进入刚体补偿半径内则受法向推力；反作用力累加到刚体。"""
        kpen = 8.0e4
        damp = 900.0
        acc_part = np.zeros((self.n, 2), dtype=np.float64)
        f_sum = np.zeros(2, dtype=np.float64)
        r_eff = self.rb_r + 0.45 * self.h
        for i in range(self.n):
            d = pos[i] - rb_pos
            dist = float(np.linalg.norm(d))
            if dist < 1e-10:
                nvec = np.array([1.0, 0.0])
            else:
                nvec = d / dist
            if dist < r_eff:
                overlap = r_eff - dist
                fn = kpen * overlap
                acc_part[i] += (fn / self.m[i]) * nvec
                vrel_n = float(np.dot(vel[i] - rb_vel, nvec))
                if vrel_n < 0:
                    acc_part[i] -= (damp * vrel_n / self.m[i]) * nvec
                # 流体对刚体的反作用力（用于积分刚体）
                f_sum += fn * nvec
        return acc_part, f_sum

    def _integrate_fluid(
        self,
        pos: np.ndarray,
        vel: np.ndarray,
        acc: np.ndarray,
        dt: float,
    ) -> None:
        vel[:] += dt * acc
        vel *= self.damping
        pos[:] += dt * vel

    def _integrate_rigid(
        self,
        rb_pos: np.ndarray,
        rb_vel: np.ndarray,
        f_ext: np.ndarray,
        dt: float,
    ) -> None:
        gvec = np.array([0.0, -self.g], dtype=np.float64)
        a = f_ext / self.rb_m + gvec
        rb_vel[:] += dt * a
        rb_pos[:] += dt * rb_vel
        # 地面/墙面碰撞（带摩擦）
        x, y = rb_pos
        if y - self.rb_r < 1e-4:
            rb_pos[1] = self.rb_r
            if rb_vel[1] < 0:
                rb_vel[1] *= -self.rb_e
            rb_vel[0] *= 1.0 - self.rb_mu_t
        if x - self.rb_r < 1e-4:
            rb_pos[0] = self.rb_r
            rb_vel[0] = max(0.0, -self.rb_e * rb_vel[0])
        if x + self.rb_r > self.Lx - 1e-4:
            rb_pos[0] = self.Lx - self.rb_r
            rb_vel[0] = min(0.0, -self.rb_e * rb_vel[0])
        if y + self.rb_r > self.Ly - 1e-4:
            rb_pos[1] = self.Ly - self.rb_r
            rb_vel[1] = min(0.0, -self.rb_e * rb_vel[1])

    def step(self) -> None:
        dt = self.dt / self.substeps
        rb_pos = np.array([self.rb_x, self.rb_y], dtype=np.float64)
        rb_vel = np.array([self.rb_vx, self.rb_vy], dtype=np.float64)
        pos = self.pos
        vel = self.vel
        for _ in range(self.substeps):
            neigh = self._neighbors(pos)
            rho, p = self._density_pressure(pos, neigh)
            acc_f = self._forces(pos, vel, rho, p, neigh)
            acc_f += self._wall_forces(pos, vel)
            acc_couple, f_rb = self._rigid_fluid_couple(pos, vel, rb_pos, rb_vel)
            acc_f += acc_couple
            self._integrate_fluid(pos, vel, acc_f, dt)
            self._integrate_rigid(rb_pos, rb_vel, f_rb, dt)
        self.rb_x, self.rb_y = float(rb_pos[0]), float(rb_pos[1])
        self.rb_vx, self.rb_vy = float(rb_vel[0]), float(rb_vel[1])

    def run_and_export(self, root: Path, cfg: dict[str, Any]) -> Path:
        out = cfg.get("output", {})
        out_dir = root / out.get("directory", "output")
        out_dir.mkdir(parents=True, exist_ok=True)
        csv_path = out_dir / out.get("trajectory_csv", "rigid_trajectory.csv")
        snapshot_steps = set(out.get("snapshot_steps", []))
        if any(type(step) is not int or not 0 <= step <= self.total_steps for step in snapshot_steps):
            raise ValueError("snapshot_steps 必须是仿真范围内的整数步数")

        with csv_path.open("w", newline="", encoding="utf-8") as f:
            w = csv.writer(f)
            w.writerow(["frame", "px", "py", "pz", "vx", "vy", "vz"])
            for step in range(self.total_steps + 1):
                if step in snapshot_steps:
                    self._render_snapshot(out_dir / f"coupling-step-{step:04d}.png", step)
                if step % self.log_every == 0:
                    frame = step // self.log_every
                    w.writerow(
                        [
                            frame,
                            self.rb_x,
                            self.rb_y,
                            0.0,
                            self.rb_vx,
                            self.rb_vy,
                            0.0,
                        ]
                    )
                if step < self.total_steps:
                    self.step()

        snap = self._render_snapshot(out_dir / out.get("snapshot_png", "pure_coupling_snapshot.png"), self.total_steps)
        print(f"已导出轨迹: {csv_path}")
        print(f"已导出快照: {snap}")
        return csv_path

    def _render_snapshot(self, png_path: Path, step: int) -> Path:
        import matplotlib

        matplotlib.use("Agg")
        import matplotlib.pyplot as plt

        fig, ax = plt.subplots(figsize=(9.4, 4.7), layout="constrained")
        fig.set_facecolor("#ffffff")
        ax.set_facecolor("#f1f6f8")
        ax.set_axisbelow(True)
        ax.scatter(self.pos[:, 0], self.pos[:, 1], s=11, c="#167baf", alpha=0.74, linewidths=0, label="Fluid particles")
        circ = plt.Circle((self.rb_x, self.rb_y), self.rb_r, color="#b94d39", ec="#712817", lw=1.4, label="Rigid disk")
        ax.add_patch(circ)
        ax.set_xlim(0, self.Lx)
        ax.set_ylim(0, self.Ly)
        ax.set_aspect("equal")
        ax.set_xlabel("X (m)")
        ax.set_ylabel("Y (m)")
        ax.set_title(f"2D fluid–rigid coupling  |  step {step}", loc="left", fontsize=16, color="#172f42")
        ax.grid(True, color="#b9cbd6", alpha=0.55)
        ax.legend(loc="upper right", framealpha=0.95)
        png_path.parent.mkdir(parents=True, exist_ok=True)
        fig.savefig(png_path, dpi=160)
        plt.close(fig)
        return png_path


def load_pure_config(path: Path) -> dict[str, Any]:
    with path.open(encoding="utf-8") as f:
        return json.load(f)


def run_from_json(config_path: Path, project_root: Path) -> int:
    cfg = load_pure_config(config_path)
    sim = PureSPHRigid2D(cfg)
    sim.run_and_export(project_root, cfg)
    return 0
