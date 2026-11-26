# -*- coding: utf-8 -*-
"""程序入口：创建 Flask 应用、注册蓝图、初始化数据库。"""
import os
from datetime import timedelta

from flask import Flask, render_template

from config import Config
import db as dbm
import utils
from blueprints import auth, shop, admin


def create_app(config_class=Config):
    app = Flask(__name__, static_folder="static", template_folder="templates")
    app.config.from_object(config_class)
    app.permanent_session_lifetime = timedelta(days=7)
    os.makedirs(os.path.join(app.config["UPLOAD_FOLDER"]), exist_ok=True)

    dbm.register(app)
    if not os.path.exists(app.config["DATABASE"]):
        dbm.init_db(app)

    app.register_blueprint(auth.bp)
    app.register_blueprint(shop.bp)
    app.register_blueprint(admin.bp)
    utils.register_template_helpers(app)

    @app.errorhandler(500)
    def server_error(e):  # pragma: no cover
        return render_template("500.html"), 500

    return app


app = create_app()


if __name__ == "__main__":
    if os.environ.get("RESET_DB") == "1":
        path = app.config["DATABASE"]
        if os.path.exists(path):
            os.remove(path)
        dbm.init_db(app)
        print("数据库已重建:", path)
    print("花间集鲜花商城已启动：http://127.0.0.1:5000")
    app.run(host="127.0.0.1", port=5000, debug=False)
