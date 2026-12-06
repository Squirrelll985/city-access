# -*- coding: utf-8 -*-
import pymysql
from pymysql.cursors import DictCursor

from config import MYSQL_DB, MYSQL_HOST, MYSQL_PASSWORD, MYSQL_PORT, MYSQL_USER


def get_connection(db=None, autocommit=False):
    return pymysql.connect(
        host=MYSQL_HOST,
        port=MYSQL_PORT,
        user=MYSQL_USER,
        password=MYSQL_PASSWORD,
        database=db or MYSQL_DB,
        charset="utf8mb4",
        cursorclass=DictCursor,
        autocommit=autocommit,
    )


def get_db():
    return get_connection()


def query_one(sql, args=None):
    with get_db() as conn:
        with conn.cursor() as cur:
            cur.execute(sql, args or ())
            return cur.fetchone()


def query_all(sql, args=None):
    with get_db() as conn:
        with conn.cursor() as cur:
            cur.execute(sql, args or ())
            return cur.fetchall()


def execute(sql, args=None):
    with get_db() as conn:
        with conn.cursor() as cur:
            cur.execute(sql, args or ())
        conn.commit()


def execute_many(sql, rows):
    with get_db() as conn:
        with conn.cursor() as cur:
            cur.execute(sql, rows)
        conn.commit()


def executemany(sql, rows):
    with get_db() as conn:
        with conn.cursor() as cur:
            cur.executemany(sql, rows)
        conn.commit()
