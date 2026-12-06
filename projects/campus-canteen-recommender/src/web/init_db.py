# -*- coding: utf-8 -*-
"""
初始化 MySQL 数据库：建库、建表、导入 CSV 数据、创建默认账号。
用法：python src/web/init_db.py
"""
import csv
import os
import sys

import pymysql
from werkzeug.security import generate_password_hash

WEB_DIR = os.path.dirname(os.path.abspath(__file__))
BASE = os.path.dirname(os.path.dirname(WEB_DIR))
PROC = os.path.join(BASE, "data", "processed")

sys.path.insert(0, WEB_DIR)
from config import MYSQL_DB, MYSQL_HOST, MYSQL_PASSWORD, MYSQL_PORT, MYSQL_USER  # noqa: E402

SCHEMA_SQL = """
CREATE TABLE IF NOT EXISTS sys_users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('admin','student','canteen_manager') NOT NULL,
    display_name VARCHAR(100) NOT NULL,
    linked_user_id VARCHAR(20) DEFAULT NULL,
    canteen VARCHAR(50) DEFAULT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS student_profiles (
    user_id VARCHAR(20) PRIMARY KEY,
    department VARCHAR(100),
    prefer_taste VARCHAR(20),
    prefer_category VARCHAR(50),
    budget DECIMAL(10,2),
    health_goal VARCHAR(20)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS dishes (
    dish_id VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    canteen VARCHAR(50) NOT NULL,
    category VARCHAR(50) NOT NULL,
    price DECIMAL(10,2) NOT NULL,
    calorie INT DEFAULT 0,
    protein INT DEFAULT 0,
    taste VARCHAR(20),
    nutrition VARCHAR(20),
    avg_score DECIMAL(4,2) DEFAULT 0,
    month_sales INT DEFAULT 0,
    status TINYINT NOT NULL DEFAULT 1
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS ratings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(20) NOT NULL,
    dish_id VARCHAR(20) NOT NULL,
    score DECIMAL(4,2) NOT NULL,
    ts BIGINT DEFAULT NULL,
    UNIQUE KEY uk_user_dish (user_id, dish_id),
    KEY idx_dish (dish_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
"""


def read_csv(path):
    with open(path, encoding="utf-8-sig", newline="") as f:
        return list(csv.DictReader(f))


def create_database():
    conn = pymysql.connect(
        host=MYSQL_HOST, port=MYSQL_PORT, user=MYSQL_USER,
        password=MYSQL_PASSWORD, charset="utf8mb4",
    )
    with conn.cursor() as cur:
        cur.execute(
            f"CREATE DATABASE IF NOT EXISTS `{MYSQL_DB}` "
            "DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci"
        )
    conn.commit()
    conn.close()


def init_schema(conn):
    for stmt in SCHEMA_SQL.strip().split(";"):
        stmt = stmt.strip()
        if stmt:
            with conn.cursor() as cur:
                cur.execute(stmt)
    conn.commit()


def seed_dishes(conn):
    rows = read_csv(os.path.join(PROC, "menu_clean.csv"))
    with conn.cursor() as cur:
        cur.execute("DELETE FROM dishes")
        cur.executemany(
            "INSERT INTO dishes (dish_id,name,canteen,category,price,calorie,protein,"
            "taste,nutrition,avg_score,month_sales,status) "
            "VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,1)",
            [
                (
                    r["dish_id"], r["name"], r["canteen"], r["category"],
                    float(r["price"]), int(float(r["calorie"])), int(float(r["protein"])),
                    r["taste"], r["nutrition"], float(r["avg_score"]), int(float(r["month_sales"])),
                )
                for r in rows
            ],
        )
    conn.commit()
    print(f"  导入菜品 {len(rows)} 条")


def seed_profiles(conn):
    rows = read_csv(os.path.join(PROC, "users_clean.csv"))
    with conn.cursor() as cur:
        cur.execute("DELETE FROM student_profiles")
        cur.executemany(
            "INSERT INTO student_profiles "
            "(user_id,department,prefer_taste,prefer_category,budget,health_goal) "
            "VALUES (%s,%s,%s,%s,%s,%s)",
            [
                (
                    r["user_id"], r["department"], r["prefer_taste"],
                    r["prefer_category"], float(r["budget"]), r["health_goal"],
                )
                for r in rows
            ],
        )
    conn.commit()
    print(f"  导入学生档案 {len(rows)} 条")


def seed_ratings(conn):
    rows = read_csv(os.path.join(PROC, "ratings_clean.csv"))
    with conn.cursor() as cur:
        cur.execute("DELETE FROM ratings")
        batch = []
        for r in rows:
            batch.append((r["user_id"], r["dish_id"], float(r["score"]), int(r["timestamp"])))
            if len(batch) >= 500:
                cur.executemany(
                    "INSERT INTO ratings (user_id,dish_id,score,ts) VALUES (%s,%s,%s,%s)",
                    batch,
                )
                batch = []
        if batch:
            cur.executemany(
                "INSERT INTO ratings (user_id,dish_id,score,ts) VALUES (%s,%s,%s,%s)",
                batch,
            )
    conn.commit()
    print(f"  导入评分 {len(rows)} 条")


def seed_users(conn):
    profiles = read_csv(os.path.join(PROC, "users_clean.csv"))
    users = [
        ("admin", "admin123", "admin", "系统管理员", None, None),
        ("manager_yi", "manager123", "canteen_manager", "一食堂管理员", None, "一食堂"),
        ("manager_er", "manager123", "canteen_manager", "二食堂管理员", None, "二食堂"),
        ("manager_san", "manager123", "canteen_manager", "三食堂管理员", None, "三食堂"),
        ("manager_jg", "manager123", "canteen_manager", "教工食堂管理员", None, "教工食堂"),
        ("manager_qz", "manager123", "canteen_manager", "清真食堂管理员", None, "清真食堂"),
    ]
    for i, p in enumerate(profiles[:20]):
        student_no = f"2024{i + 1:06d}"
        users.append((
            student_no, "123456", "student", f"学生{p['user_id']}", p["user_id"], None,
        ))

    with conn.cursor() as cur:
        cur.execute("DELETE FROM sys_users")
        cur.executemany(
            "INSERT INTO sys_users "
            "(username,password_hash,role,display_name,linked_user_id,canteen,status) "
            "VALUES (%s,%s,%s,%s,%s,%s,1)",
            [
                (u, generate_password_hash(p), r, d, l, c)
                for u, p, r, d, l, c in users
            ],
        )
    conn.commit()
    print(f"  创建系统账号 {len(users)} 个")
    print("  默认账号：admin/admin123 | manager_yi/manager123 | 2024000001/123456")


def main():
    print(">>> 初始化 MySQL 数据库...")
    create_database()
    conn = pymysql.connect(
        host=MYSQL_HOST, port=MYSQL_PORT, user=MYSQL_USER,
        password=MYSQL_PASSWORD, database=MYSQL_DB, charset="utf8mb4",
    )
    try:
        print(">>> 创建表结构...")
        init_schema(conn)
        print(">>> 导入数据...")
        seed_dishes(conn)
        seed_profiles(conn)
        seed_ratings(conn)
        seed_users(conn)
        print(f">>> 数据库 `{MYSQL_DB}` 初始化完成！")
    finally:
        conn.close()


if __name__ == "__main__":
    main()
