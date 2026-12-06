"""
调用本机已安装的 Blender 可执行文件，在后台执行 `blender_scripts/run_simulation.py`。
"""

from __future__ import annotations

import os
import subprocess
import sys
from pathlib import Path


def _project_root() -> Path:
    return Path(__file__).resolve().parent.parent


def default_blender_paths() -> list[Path]:
    """Windows 常见安装路径（可设置环境变量 BLENDER 覆盖）。"""
    env = os.environ.get("BLENDER", "").strip()
    if env:
        return [Path(env)]
    program_files = os.environ.get("ProgramFiles", r"C:\Program Files")
    program_files_x86 = os.environ.get("ProgramFiles(x86)", r"C:\Program Files (x86)")
    candidates: list[Path] = []
    for base in (program_files, program_files_x86, r"D:\Program Files"):
        blender_dir = Path(base) / "Blender Foundation"
        if not blender_dir.is_dir():
            continue
        for child in sorted(blender_dir.iterdir(), reverse=True):
            exe = child / "blender.exe"
            if exe.is_file():
                candidates.append(exe)
    return candidates


def find_blender_exe() -> Path | None:
    for p in default_blender_paths():
        if p.is_file():
            return p
    return None


def run_simulation(config_path: Path | None = None) -> int:
    root = _project_root()
    cfg = Path(config_path) if config_path else root / "config" / "simulation.json"
    if not cfg.is_file():
        raise FileNotFoundError(f"未找到配置文件: {cfg}")

    script = root / "blender_scripts" / "run_simulation.py"
    if not script.is_file():
        raise FileNotFoundError(f"未找到 Blender 脚本: {script}")

    blender = find_blender_exe()
    if blender is None:
        print(
            "未检测到 Blender。请安装 Blender 3.6 LTS（推荐）或设置环境变量 BLENDER 为 blender.exe 完整路径。",
            file=sys.stderr,
        )
        return 2

    env = os.environ.copy()
    env["BF_COUPLING_CONFIG"] = str(cfg.resolve())

    cmd = [
        str(blender),
        "--background",
        "--python",
        str(script.resolve()),
    ]
    print("执行:", " ".join(cmd))
    proc = subprocess.run(cmd, cwd=str(root), env=env)
    return int(proc.returncode)
