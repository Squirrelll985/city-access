# -*- coding: utf-8 -*-
import os
import secrets

MYSQL_HOST = os.getenv("MYSQL_HOST", "127.0.0.1")
MYSQL_PORT = int(os.getenv("MYSQL_PORT", "3306"))
MYSQL_USER = os.getenv("MYSQL_USER", "root")
MYSQL_PASSWORD = os.getenv("MYSQL_PASSWORD", "")
MYSQL_DB = os.getenv("MYSQL_DB", "campus_canteen")
SECRET_KEY = os.getenv("SECRET_KEY") or secrets.token_hex(32)

ROLE_ADMIN = "admin"
ROLE_STUDENT = "student"
ROLE_CANTEEN_MANAGER = "canteen_manager"

ROLE_LABELS = {
    ROLE_ADMIN: "系统管理员",
    ROLE_STUDENT: "学生用户",
    ROLE_CANTEEN_MANAGER: "食堂管理员",
}
