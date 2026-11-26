# -*- coding: utf-8 -*-
"""公共工具：登录校验、购物车、上传与格式化。"""
import os
import random
import uuid
from datetime import datetime
from functools import wraps

from flask import session, redirect, url_for, flash, request, current_app, g

import db as dbm


# ----------------------------------------------------------------------
# 登录态
# ----------------------------------------------------------------------
def current_user():
    if "user" in g:
        return g.user
    uid = session.get("user_id")
    g.user = dbm.query("SELECT * FROM users WHERE id=? AND status=1", (uid,), one=True) if uid else None
    return g.user


def current_admin():
    if "admin" in g:
        return g.admin
    aid = session.get("admin_id")
    g.admin = dbm.query("SELECT * FROM admins WHERE id=?", (aid,), one=True) if aid else None
    return g.admin


def login_required(view):
    @wraps(view)
    def wrapper(*args, **kwargs):
        if not current_user():
            flash("请先登录后再继续操作", "warning")
            return redirect(url_for("auth.login", next=request.full_path))
        return view(*args, **kwargs)

    return wrapper


def admin_required(view):
    @wraps(view)
    def wrapper(*args, **kwargs):
        if not current_admin():
            return redirect(url_for("admin.login"))
        return view(*args, **kwargs)

    return wrapper


# ----------------------------------------------------------------------
# 购物车（存放在 session 中，登录与未登录都可使用）
# ----------------------------------------------------------------------
def get_cart():
    cart = session.get("cart")
    if not isinstance(cart, dict):
        cart = {}
        session["cart"] = cart
    return cart


def add_to_cart(pid, qty=1):
    cart = get_cart()
    key = str(pid)
    cart[key] = min(int(cart.get(key, 0)) + int(qty), 99)
    session["cart"] = cart
    return cart


def set_cart_qty(pid, qty):
    cart = get_cart()
    key = str(pid)
    qty = int(qty)
    if qty <= 0:
        cart.pop(key, None)
    else:
        cart[key] = min(qty, 99)
    session["cart"] = cart


def clear_cart():
    session["cart"] = {}


def cart_count():
    return sum(int(v) for v in get_cart().values())


def cart_detail():
    """返回购物车条目、商品金额、运费与应付金额。"""
    cart = get_cart()
    if not cart:
        return [], 0.0, 0.0, 0.0
    ids = [int(k) for k in cart.keys()]
    marks = ",".join("?" * len(ids))
    rows = dbm.query(
        f"SELECT * FROM products WHERE id IN ({marks}) AND status=1", tuple(ids)
    )
    items, total = [], 0.0
    for row in rows:
        qty = int(cart.get(str(row["id"]), 0))
        if qty <= 0:
            continue
        subtotal = round(row["price"] * qty, 2)
        total += subtotal
        items.append({"product": row, "qty": qty, "subtotal": subtotal})
    total = round(total, 2)
    free_line = float(current_app.config["FREE_SHIPPING"])
    shipping = 0.0 if total >= free_line or total == 0 else float(current_app.config["SHIPPING_FEE"])
    return items, total, shipping, round(total + shipping, 2)


# ----------------------------------------------------------------------
# 订单号与上传
# ----------------------------------------------------------------------
def make_order_no():
    return "HJ" + datetime.now().strftime("%Y%m%d%H%M%S") + "%03d" % random.randint(0, 999)


def allowed_file(filename):
    ext = filename.rsplit(".", 1)[-1].lower() if "." in filename else ""
    return ext in current_app.config["ALLOWED_EXTENSIONS"]


def save_upload(file_storage):
    """保存后台上传的图片，返回可直接访问的相对路径。"""
    if not file_storage or not file_storage.filename:
        return None
    if not allowed_file(file_storage.filename):
        return None
    ext = file_storage.filename.rsplit(".", 1)[-1].lower()
    name = uuid.uuid4().hex + "." + ext
    folder = current_app.config["UPLOAD_FOLDER"]
    os.makedirs(folder, exist_ok=True)
    file_storage.save(os.path.join(folder, name))
    return "/static/uploads/" + name


# ----------------------------------------------------------------------
# 模板过滤器
# ----------------------------------------------------------------------
def money(value):
    try:
        return "%.2f" % float(value)
    except (TypeError, ValueError):
        return "0.00"


def short_date(value, fmt="%Y-%m-%d"):
    if not value:
        return ""
    try:
        return datetime.strptime(str(value)[:19], "%Y-%m-%d %H:%M:%S").strftime(fmt)
    except ValueError:
        return str(value)[:10]


def status_text(code):
    from config import ORDER_STATUS

    return ORDER_STATUS.get(int(code), "未知")


def register_template_helpers(app):
    app.jinja_env.filters["money"] = money
    app.jinja_env.filters["date"] = short_date
    app.jinja_env.filters["status_text"] = status_text

    @app.context_processor
    def inject_globals():
        from flask import request as req

        try:
            nav_categories = dbm.query(
                """SELECT c.*, (SELECT COUNT(*) FROM products p
                                WHERE p.category_id=c.id AND p.status=1) AS cnt
                   FROM categories c WHERE c.is_active=1 ORDER BY c.sort""")
        except Exception:  # 数据库尚未建表时不影响页面渲染
            nav_categories = []
        return {
            "nav_categories": nav_categories,
            "current_admin": current_admin(),
            "current_user": current_user(),
            "cart_count": cart_count(),
            "shop_name": app.config["SHOP_NAME"],
            "shop_slogan": app.config["SHOP_SLOGAN"],
            "shop_phone": app.config["SHOP_PHONE"],
            "shop_address": app.config["SHOP_ADDRESS"],
            "free_shipping": app.config["FREE_SHIPPING"],
            "shipping_fee": app.config["SHIPPING_FEE"],
            "active_path": req.path,
            "now_year": datetime.now().year,
        }
