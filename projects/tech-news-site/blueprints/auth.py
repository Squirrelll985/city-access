"""用户模块：注册、登录、退出与个人资料。"""
import re
from datetime import datetime

from flask import (Blueprint, flash, redirect, render_template, request,
                   session, url_for)

from db import execute, query
from utils import (login_required, make_password_hash, verify_password)

auth_bp = Blueprint("auth", __name__)

USERNAME_RE = re.compile(r"^[A-Za-z0-9_]{4,20}$")
MAX_FAIL = 5
LOCK_SECONDS = 300


@auth_bp.route("/login", methods=["GET", "POST"])
def login():
    next_url = request.args.get("next") or request.form.get("next") or ""

    if request.method == "POST":
        username = (request.form.get("username") or "").strip()
        password = request.form.get("password") or ""
        fail = session.get("login_fail", {})
        record = fail.get(username, {"count": 0, "time": 0})
        now_ts = int(datetime.now().timestamp())

        if record["count"] >= MAX_FAIL and now_ts - record["time"] < LOCK_SECONDS:
            flash("密码错误次数过多，请5分钟后再试", "danger")
            return render_template("login.html", next_url=next_url)

        user = query("SELECT * FROM users WHERE username = ?", (username,), one=True)
        if user is None or not verify_password(password, user["password_hash"]):
            record["count"] = record["count"] + 1 if now_ts - record["time"] < LOCK_SECONDS else 1
            record["time"] = now_ts
            fail[username] = record
            session["login_fail"] = fail
            flash("用户名或密码不正确", "warning")
            return render_template("login.html", next_url=next_url)

        if user["status"] != 1:
            flash("该账号已被停用，请联系管理员", "danger")
            return render_template("login.html", next_url=next_url)

        if user["role"] not in ("admin", "editor", "user"):
            flash("账号角色异常，无法登录", "danger")
            return render_template("login.html", next_url=next_url)

        session.clear()
        session["user_id"] = user["id"]
        session["role"] = user["role"]
        session["username"] = user["username"]
        session.permanent = False
        execute("UPDATE users SET last_login = ? WHERE id = ?",
                (datetime.now().strftime("%Y-%m-%d %H:%M:%S"), user["id"]))

        if user["role"] in ("admin", "editor"):
            return redirect(url_for("admin.dashboard"))
        if next_url.startswith("/"):
            return redirect(next_url)
        return redirect(url_for("front.index"))

    return render_template("login.html", next_url=next_url)


@auth_bp.route("/register", methods=["GET", "POST"])
def register():
    if request.method == "POST":
        username = (request.form.get("username") or "").strip()
        password = request.form.get("password") or ""
        confirm = request.form.get("confirm") or ""
        real_name = (request.form.get("real_name") or "").strip()
        email = (request.form.get("email") or "").strip()

        if not USERNAME_RE.match(username):
            flash("用户名需为4至20位字母、数字或下划线", "warning")
        elif len(password) < 6 or len(password) > 32:
            flash("密码长度需在6至32位之间", "warning")
        elif password != confirm:
            flash("两次输入的密码不一致", "warning")
        elif email and ("@" not in email or len(email) > 50):
            flash("邮箱格式不正确", "warning")
        elif query("SELECT id FROM users WHERE username = ?", (username,), one=True):
            flash("该用户名已被注册", "warning")
        else:
            execute(
                "INSERT INTO users (username, password_hash, real_name, email, phone, role,"
                " status, created_at) VALUES (?, ?, ?, ?, '', 'user', 1, ?)",
                (username, make_password_hash(password), real_name, email,
                 datetime.now().strftime("%Y-%m-%d %H:%M:%S")))
            flash("注册成功，请使用新账号登录", "success")
            return redirect(url_for("auth.login"))

    return render_template("register.html")


@auth_bp.route("/logout")
def logout():
    session.clear()
    flash("您已安全退出", "success")
    return redirect(url_for("front.index"))


@auth_bp.route("/profile", methods=["GET", "POST"])
@login_required
def profile():
    user = query("SELECT * FROM users WHERE id = ?", (session["user_id"],), one=True)
    if request.method == "POST":
        action = request.form.get("action", "info")
        if action == "password":
            old = request.form.get("old_password") or ""
            new = request.form.get("new_password") or ""
            confirm = request.form.get("confirm_password") or ""
            if not verify_password(old, user["password_hash"]):
                flash("原密码不正确", "warning")
            elif len(new) < 6:
                flash("新密码长度不能少于6位", "warning")
            elif new != confirm:
                flash("两次输入的新密码不一致", "warning")
            else:
                execute("UPDATE users SET password_hash = ? WHERE id = ?",
                        (make_password_hash(new), user["id"]))
                flash("密码修改成功，请牢记新密码", "success")
        else:
            real_name = (request.form.get("real_name") or "").strip()
            email = (request.form.get("email") or "").strip()
            phone = (request.form.get("phone") or "").strip()
            execute("UPDATE users SET real_name = ?, email = ?, phone = ? WHERE id = ?",
                    (real_name, email, phone, user["id"]))
            flash("个人资料已更新", "success")
        return redirect(url_for("auth.profile"))

    my_messages = query(
        "SELECT * FROM messages WHERE email = ? OR nickname = ? ORDER BY created_at DESC LIMIT 5",
        (user["email"], user["real_name"]))
    return render_template("profile.html", user=user, my_messages=my_messages)
