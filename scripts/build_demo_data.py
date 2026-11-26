"""重新生成示范城区数据：python scripts/build_demo_data.py"""
from __future__ import annotations

import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))

from core.citygen import save_city  # noqa: E402

if __name__ == "__main__":
    save_city()
