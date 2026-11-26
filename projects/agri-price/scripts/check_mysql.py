# -*- coding: utf-8 -*-
"""MySQL 连通性检查：打印版本、数据库与已建表。"""

from __future__ import annotations

import sys
from pathlib import Path

import pymysql

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from shared.config import get_settings  # noqa: E402


def main() -> int:
    cfg = get_settings().mysql
    try:
        conn = pymysql.connect(
            host=cfg.host,
            port=cfg.port,
            user=cfg.user,
            password=cfg.password,
            database=cfg.database,
            charset="utf8mb4",
            connect_timeout=5,
        )
    except Exception as exc:  # noqa: BLE001
        print(f"MySQL 连接失败: {exc}", file=sys.stderr)
        return 1

    try:
        with conn.cursor() as cur:
            cur.execute("SELECT VERSION(), DATABASE()")
            version, database = cur.fetchone()
            cur.execute("SHOW TABLES")
            tables = [row[0] for row in cur.fetchall()]
        print(f"MySQL OK: version={version} database={database}")
        print(f"表({len(tables)}): {', '.join(tables) if tables else '(空)'}")
        return 0
    finally:
        conn.close()


if __name__ == "__main__":
    raise SystemExit(main())
