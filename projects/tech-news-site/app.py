"""应用入口：创建 Flask 应用、注册蓝图、注入模板变量与过滤器。

本地运行：python app.py
初始化数据：flask --app app init-db
"""
import re

from flask import Flask, render_template, session

from config import Config
from db import init_app as init_db_app
from utils import check_csrf, get_csrf_token, load_current_user, page_url, query

TAG_PATTERN = re.compile(r"<[^>]+>")


def _format_dt(value, fmt="%Y-%m-%d %H:%M"):
    if not value:
        return ""
    return value[:16].replace("T", " ")


def _format_date(value):
    if not value:
        return ""
    return value[:10]


def _mmdd(value):
    return value[5:10] if value else ""


def _strip_tags(text):
    return TAG_PATTERN.sub("", text or "").replace("&nbsp;", " ").strip()


def create_app(config_object=Config):
    app = Flask(__name__)
    app.config.from_object(config_object)
    app.json.ensure_ascii = False

    init_db_app(app)

    from blueprints.admin import admin_bp
    from blueprints.auth import auth_bp
    from blueprints.front import front_bp

    app.register_blueprint(front_bp)
    app.register_blueprint(auth_bp)
    app.register_blueprint(admin_bp, url_prefix="/admin")

    @app.before_request
    def _before():
        check_csrf()

    @app.context_processor
    def inject_globals():
        from datetime import datetime

        categories = query("SELECT * FROM categories ORDER BY sort_order, id")
        links = query("SELECT * FROM links WHERE is_active = 1 ORDER BY sort_order, id")
        weekdays = "一二三四五六日"
        today = datetime.now().strftime("%Y年%m月%d日") + " 星期" + weekdays[datetime.now().weekday()]
        return {
            "nav_categories": categories,
            "friend_links": links,
            "current_user": load_current_user(),
            "csrf_token": get_csrf_token(),
            "page_url": page_url,
            "today": today,
            "site": app.config,
        }

    app.jinja_env.filters["dt"] = _format_dt
    app.jinja_env.filters["date"] = _format_date
    app.jinja_env.filters["mmdd"] = _mmdd
    app.jinja_env.filters["strip_tags"] = _strip_tags

    @app.errorhandler(403)
    def forbidden(error):
        return render_template("error.html", code=403, message="没有访问该页面的权限"), 403

    @app.errorhandler(404)
    def not_found(error):
        return render_template("error.html", code=404, message="页面不存在或已被删除"), 404

    @app.errorhandler(500)
    def server_error(error):
        return render_template("error.html", code=500, message="服务器内部错误，请稍后再试"), 500

    @app.cli.command("init-db")
    def init_db_command():
        from db import init_db

        init_db()
        print("数据库初始化完成")

    return app


app = create_app()

if __name__ == "__main__":
    app.run(host="127.0.0.1", port=5000, debug=False)
