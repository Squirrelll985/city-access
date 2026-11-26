# -*- coding: utf-8 -*-
"""前台账号：注册、登录、退出。"""
import re

from flask import Blueprint, render_template, request, redirect, url_for, flash, session
from werkzeug.security import generate_password_hash, check_password_hash

import db as dbm
from utils import current_user

bp = Blueprint("auth", __name__)


@bp.route("/login", methods=["GET", "POST"])
def login():
    if current_user():
        return redirect(url_for("shop.index"))
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")
        row = dbm.query("SELECT * FROM users WHERE username=?", (username,), one=True)
        if row and row["status"] == 0:
            flash("该账号已被停用，请联系客服", "danger")
        elif row and check_password_hash(row["password_hash"], password):
            session["user_id"] = row["id"]
            session.permanent = True
            flash(f"欢迎回来，{row['nickname'] or row['username']}", "success")
            nxt = request.args.get("next") or url_for("shop.index")
            return redirect(nxt if nxt.startswith("/") else url_for("shop.index"))
        else:
            flash("账号或密码不正确", "danger")
    return render_template("login.html")


@bp.route("/register", methods=["GET", "POST"])
def register():
    if current_user():
        return redirect(url_for("shop.index"))
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        nickname = request.form.get("nickname", "").strip()
        phone = request.form.get("phone", "").strip()
        password = request.form.get("password", "")
        confirm = request.form.get("confirm", "")

        error = None
        if not re.match(r"^[A-Za-z][A-Za-z0-9_]{3,15}$", username):
            error = "账号需以字母开头，4 到 16 位，可包含字母、数字和下划线"
        elif len(password) < 6:
            error = "密码至少 6 位"
        elif password != confirm:
            error = "两次输入的密码不一致"
        elif not re.match(r"^1[3-9]\d{9}$", phone):
            error = "请输入正确的手机号"
        elif dbm.query("SELECT id FROM users WHERE username=?", (username,), one=True):
            error = "该账号已被注册"

        if error:
            flash(error, "danger")
            return render_template("register.html", form=request.form)
        dbm.execute(
            """INSERT INTO users (username, password_hash, nickname, phone, email, avatar,
                    gender, status, created_at)
               VALUES (?,?,?,?,?,?,?,1,datetime('now','localtime'))""",
            (username, generate_password_hash(password), nickname or username, phone,
             f"{username}@example.com", "/static/img/avatars/u1.jpg", "保密"),
        )
        flash("注册成功，请登录", "success")
        return redirect(url_for("auth.login"))
    return render_template("register.html", form={})


@bp.route("/logout")
def logout():
    session.pop("user_id", None)
    flash("已退出登录", "info")
    return redirect(url_for("shop.index"))
