"""数据库访问层。

默认使用 Python 标准库 sqlite3，无需安装额外服务即可运行；
若配置为 mysql，则通过 PyMySQL 连接，SQL 语句保持通用写法（占位符统一使用 ?）。
"""
import sqlite3
from contextlib import closing
from pathlib import Path

from flask import current_app, g


def _connect_sqlite(path):
    Path(path).parent.mkdir(parents=True, exist_ok=True)
    conn = sqlite3.connect(path)
    conn.row_factory = sqlite3.Row
    conn.execute("PRAGMA foreign_keys = ON")
    return conn


def _connect_mysql(cfg):
    import pymysql  # 仅在启用 MySQL 时导入

    conn = pymysql.connect(
        host=cfg["host"], port=cfg["port"], user=cfg["user"],
        password=cfg["password"], database=cfg["database"],
        charset=cfg["charset"], cursorclass=pymysql.cursors.DictCursor,
        autocommit=False,
    )
    return conn


def get_db():
    """取得当前请求的数据库连接（惰性创建，请求结束时关闭）。"""
    if "db" not in g:
        if current_app.config.get("DB_DRIVER") == "mysql":
            g.db = _connect_mysql(current_app.config["MYSQL_CONFIG"])
        else:
            g.db = _connect_sqlite(current_app.config["DATABASE"])
    return g.db


def close_db(exception=None):
    db = g.pop("db", None)
    if db is not None:
        db.close()


def init_app(app):
    app.teardown_appcontext(close_db)


def _sql(sql):
    """MySQL 使用 %s 作为占位符，此处统一转换，业务代码只写 ?。"""
    if current_app.config.get("DB_DRIVER") == "mysql":
        return sql.replace("?", "%s")
    return sql


def query(sql, args=(), one=False):
    with closing(get_db().cursor()) as cur:
        cur.execute(_sql(sql), args)
        rows = cur.fetchall()
    if rows and not isinstance(rows[0], sqlite3.Row):
        rows = [dict(r) for r in rows]
    return (rows[0] if rows else None) if one else rows


def execute(sql, args=(), commit=True):
    db = get_db()
    with closing(db.cursor()) as cur:
        cur.execute(_sql(sql), args)
        if commit:
            db.commit()
        return cur.lastrowid


def execute_many(sql, seq):
    db = get_db()
    with closing(db.cursor()) as cur:
        cur.executemany(_sql(sql), seq)
        db.commit()
        return cur.rowcount


def scalar(sql, args=()):
    row = query(sql, args, one=True)
    if row is None:
        return None
    if isinstance(row, dict):
        return next(iter(row.values()))
    return row[0]


def init_db():
    """依据结构脚本初始化新的教学数据库。"""
    db = get_db()
    if current_app.config.get("DB_DRIVER") == "mysql":
        raise RuntimeError("MySQL 环境请直接导入 sql/news_db.sql 初始化数据")

    schema = (Path(__file__).resolve().parent / "sql" / "schema.sql").read_text(encoding="utf-8")
    db.executescript(schema)
    db.commit()
