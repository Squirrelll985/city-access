"""
PyCharm 入口（无需 Blender）：
  python main.py simulate
  python main.py simulate --config config/pure_simulation.json

可选 Blender 烘焙（需本机安装 Blender）：
  python main.py bake

后处理：
  python main.py analyze
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

from src import analysis
from src import runner
from src import pure_sph_coupling


def _root() -> Path:
    return Path(__file__).resolve().parent


def cmd_bake(args: argparse.Namespace) -> int:
    raw = (getattr(args, "config", None) or "").strip()
    cfg = Path(raw) if raw else None
    return runner.run_simulation(cfg)


def cmd_simulate(args: argparse.Namespace) -> int:
    root = _root()
    raw = (getattr(args, "config", None) or "").strip()
    cfg = Path(raw) if raw else root / "config" / "pure_simulation.json"
    if not cfg.is_file():
        print(f"未找到配置: {cfg}", file=sys.stderr)
        return 1
    return pure_sph_coupling.run_from_json(cfg, root)


def cmd_analyze(args: argparse.Namespace) -> int:
    root = _root()
    out = root / "output"
    traj = out / "rigid_trajectory.csv"
    if not traj.is_file():
        print(f"未找到 {traj}，请先运行: python main.py bake", file=sys.stderr)
        return 1
    png = out / "rigid_trajectory_z.png"
    analysis.plot_trajectory(traj, png)
    print(f"已生成: {png}")
    return 0


def main() -> int:
    parser = argparse.ArgumentParser(description="流体-刚体耦合：纯 Python 仿真 / 可选 Blender")
    sub = parser.add_subparsers(dest="command")

    p_sim = sub.add_parser("simulate", help="纯 PyCharm：2D SPH+刚体，导出 CSV 与快照图")
    p_sim.add_argument("--config", type=str, default="", help="pure_simulation.json 路径")
    p_sim.set_defaults(func=cmd_simulate)

    p_bake = sub.add_parser("bake", help="后台调用 Blender 烘焙并导出 CSV（需安装 Blender）")
    p_bake.add_argument("--config", type=str, default="", help="simulation.json 路径")
    p_bake.set_defaults(func=cmd_bake)

    p_an = sub.add_parser("analyze", help="读取 output/*.csv 绘图")
    p_an.set_defaults(func=cmd_analyze)

    args = parser.parse_args()
    if not args.command:
        parser.print_help()
        return 1
    return int(args.func(args))


if __name__ == "__main__":
    raise SystemExit(main())
