"""项目配置文件。

所有可变参数集中在此，便于部署时通过环境变量覆盖。
"""
import os
import secrets
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent


class Config(object):
    # 会话签名密钥，生产环境务必通过环境变量注入
    SECRET_KEY = os.environ.get("NEWS_SECRET_KEY") or secrets.token_hex(32)

    # 数据库：默认使用 SQLite，便于答辩演示时零配置运行；
    # 若安装 MySQL，可将 DB_DRIVER 设为 mysql 并填写下方连接信息。
    DB_DRIVER = os.environ.get("NEWS_DB_DRIVER", "sqlite")
    DATABASE = os.environ.get("NEWS_DATABASE", str(BASE_DIR / "data" / "news.db"))
    MYSQL_CONFIG = {
        "host": os.environ.get("MYSQL_HOST", "127.0.0.1"),
        "port": int(os.environ.get("MYSQL_PORT", 3306)),
        "user": os.environ.get("MYSQL_USER", "root"),
        "password": os.environ.get("MYSQL_PASSWORD", ""),
        "database": os.environ.get("MYSQL_DATABASE", "news_site"),
        "charset": "utf8mb4",
    }

    # 文件上传
    UPLOAD_FOLDER = str(BASE_DIR / "static" / "uploads")
    ALLOWED_EXTENSIONS = {"png", "jpg", "jpeg", "gif", "webp"}
    MAX_CONTENT_LENGTH = 5 * 1024 * 1024  # 单次请求最大 5MB

    # 分页
    PAGE_SIZE = 8
    ADMIN_PAGE_SIZE = 10

    # 站点信息
    SITE_NAME = "计算机科学与技术专业新闻网站"
    SITE_SUBTITLE = "沈阳理工大学 · 国际工程学院"
    COLLEGE = "国际工程学院"
    MAJOR = "计算机科学与技术"
    COPYRIGHT_YEAR = "2026"

    # 会话 Cookie 安全属性
    SESSION_COOKIE_HTTPONLY = True
    SESSION_COOKIE_SAMESITE = "Lax"
