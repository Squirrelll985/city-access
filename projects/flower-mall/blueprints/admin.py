# -*- coding: utf-8 -*-
"""管理端：登录、数据看板、商品/分类/订单/用户/评价/内容管理。"""
import math
from datetime import datetime, timedelta

from flask import (Blueprint, render_template, request, redirect, url_for,
                   flash, session, abort, current_app, jsonify)
from werkzeug.security import check_password_hash, generate_password_hash

import db as dbm
from config import ORDER_STATUS
from utils import admin_required, current_admin, save_upload, money

bp = Blueprint("admin", __name__, url_prefix="/admin")


@bp.route("/login", methods=["GET", "POST"])
def login():
    if current_admin():
        return redirect(url_for("admin.dashboard"))
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")
        row = dbm.query("SELECT * FROM admins WHERE username=?", (username,), one=True)
        if row and check_password_hash(row["password_hash"], password):
            session["admin_id"] = row["id"]
            dbm.execute("UPDATE admins SET last_login=datetime('now','localtime') WHERE id=?",
                        (row["id"],))
            return redirect(url_for("admin.dashboard"))
        flash("管理员账号或密码不正确", "danger")
    return render_template("admin/login.html")


@bp.route("/logout")
def logout():
    session.pop("admin_id", None)
    return redirect(url_for("admin.login"))


# ----------------------------------------------------------------------
# 数据看板
# ----------------------------------------------------------------------
@bp.route("/")
@admin_required
def dashboard():
    today = datetime.now().strftime("%Y-%m-%d")
    stat = {
        "sales": dbm.query(
            "SELECT IFNULL(SUM(total_amount),0) AS n FROM orders WHERE status IN (1,2,3)",
            one=True)["n"],
        "orders": dbm.query("SELECT COUNT(*) AS n FROM orders", one=True)["n"],
        "users": dbm.query("SELECT COUNT(*) AS n FROM users", one=True)["n"],
        "products": dbm.query("SELECT COUNT(*) AS n FROM products WHERE status=1", one=True)["n"],
        "today_orders": dbm.query(
            "SELECT COUNT(*) AS n FROM orders WHERE date(created_at)=?", (today,), one=True)["n"],
        "today_sales": dbm.query(
            """SELECT IFNULL(SUM(total_amount),0) AS n FROM orders
               WHERE date(created_at)=? AND status IN (1,2,3)""", (today,), one=True)["n"],
        "pending": dbm.query("SELECT COUNT(*) AS n FROM orders WHERE status=1", one=True)["n"],
        "stock_warn": dbm.query("SELECT COUNT(*) AS n FROM products WHERE stock<20", one=True)["n"],
    }

    days, labels, sales_series, order_series = [], [], [], []
    for i in range(6, -1, -1):
        d = (datetime.now() - timedelta(days=i)).strftime("%Y-%m-%d")
        labels.append(d[5:])
        row = dbm.query(
            """SELECT IFNULL(SUM(total_amount),0) AS s, COUNT(*) AS c FROM orders
               WHERE date(created_at)=? AND status IN (1,2,3)""", (d,), one=True)
        sales_series.append(round(row["s"], 2))
        order_series.append(row["c"])

    cat_rows = dbm.query(
        """SELECT c.name, IFNULL(SUM(i.subtotal),0) AS amount, IFNULL(SUM(i.quantity),0) AS qty
           FROM categories c
           LEFT JOIN products p ON p.category_id=c.id
           LEFT JOIN order_items i ON i.product_id=p.id
           LEFT JOIN orders o ON o.id=i.order_id AND o.status IN (1,2,3)
           GROUP BY c.id ORDER BY amount DESC""")
    cat_total = sum(r["amount"] for r in cat_rows) or 1

    recent = dbm.query(
        """SELECT o.*, u.nickname FROM orders o LEFT JOIN users u ON o.user_id=u.id
           ORDER BY o.id DESC LIMIT 8""")
    top_products = dbm.query(
        "SELECT * FROM products WHERE status=1 ORDER BY sales DESC LIMIT 5")
    low_stock = dbm.query(
        "SELECT * FROM products WHERE status=1 AND stock<25 ORDER BY stock ASC LIMIT 5")

    return render_template(
        "admin/dashboard.html", stat=stat, labels=labels, sales_series=sales_series,
        order_series=order_series, cat_rows=cat_rows, cat_total=cat_total,
        recent=recent, top_products=top_products, low_stock=low_stock,
        status_map=ORDER_STATUS)


# ----------------------------------------------------------------------
# 商品管理
# ----------------------------------------------------------------------
@bp.route("/products")
@admin_required
def products():
    keyword = request.args.get("keyword", "").strip()
    cat = request.args.get("category", "")
    where, args = ["1=1"], []
    if keyword:
        where.append("p.title LIKE ?")
        args.append(f"%{keyword}%")
    if cat:
        where.append("p.category_id=?")
        args.append(int(cat))
    where_sql = " AND ".join(where)
    total = dbm.query(f"SELECT COUNT(*) AS n FROM products p WHERE {where_sql}", tuple(args), one=True)["n"]
    page = max(int(request.args.get("page", 1) or 1), 1)
    size = current_app.config["ADMIN_PAGE_SIZE"]
    pages = max(math.ceil(total / size), 1)
    page = min(page, pages)
    rows = dbm.query(
        f"""SELECT p.*, c.name AS category_name FROM products p
            LEFT JOIN categories c ON p.category_id=c.id
            WHERE {where_sql} ORDER BY p.id DESC LIMIT ? OFFSET ?""",
        tuple(args) + (size, (page - 1) * size))
    categories = dbm.query("SELECT * FROM categories ORDER BY sort")
    return render_template("admin/products.html", products=rows, categories=categories,
                           total=total, page=page, pages=pages, keyword=keyword, cat=cat)


def _product_form_data():
    form = request.form
    return {
        "title": form.get("title", "").strip(),
        "subtitle": form.get("subtitle", "").strip(),
        "category_id": form.get("category_id", type=int),
        "price": form.get("price", type=float) or 0,
        "origin_price": form.get("origin_price", type=float) or 0,
        "stock": form.get("stock", type=int) or 0,
        "material": form.get("material", "").strip(),
        "packing": form.get("packing", "").strip(),
        "size_desc": form.get("size_desc", "").strip(),
        "flower_language": form.get("flower_language", "").strip(),
        "occasion": form.get("occasion", "").strip(),
        "detail": form.get("detail", "").strip(),
        "is_hot": 1 if form.get("is_hot") else 0,
        "is_new": 1 if form.get("is_new") else 0,
        "is_recommend": 1 if form.get("is_recommend") else 0,
        "status": 1 if form.get("status", "1") == "1" else 0,
    }


@bp.route("/product/add", methods=["GET", "POST"])
@admin_required
def product_add():
    categories = dbm.query("SELECT * FROM categories ORDER BY sort")
    if request.method == "POST":
        data = _product_form_data()
        if not data["title"] or not data["category_id"] or data["price"] <= 0:
            flash("商品名称、分类和价格不能为空", "danger")
            return render_template("admin/product_form.html", product=None,
                                   categories=categories, mode="add")
        main_image = save_upload(request.files.get("main_image"))
        if not main_image:
            flash("请上传商品主图", "danger")
            return render_template("admin/product_form.html", product=None,
                                   categories=categories, mode="add")
        gallery = []
        for f in request.files.getlist("gallery_files"):
            path = save_upload(f)
            if path:
                gallery.append(path)
        data["main_image"] = main_image
        data["gallery"] = ",".join(gallery)
        cols = ",".join(data.keys())
        marks = ",".join("?" * len(data))
        dbm.execute(
            f"INSERT INTO products ({cols}, sales, created_at) VALUES ({marks}, 0, datetime('now','localtime'))",
            tuple(data.values()))
        flash("商品已添加", "success")
        return redirect(url_for("admin.products"))
    return render_template("admin/product_form.html", product=None, categories=categories,
                           mode="add")


@bp.route("/product/<int:pid>/edit", methods=["GET", "POST"])
@admin_required
def product_edit(pid):
    product = dbm.query("SELECT * FROM products WHERE id=?", (pid,), one=True)
    if not product:
        abort(404)
    categories = dbm.query("SELECT * FROM categories ORDER BY sort")
    if request.method == "POST":
        data = _product_form_data()
        main_image = save_upload(request.files.get("main_image")) or product["main_image"]
        gallery = [g for g in (product["gallery"] or "").split(",") if g]
        new_files = [save_upload(f) for f in request.files.getlist("gallery_files")]
        new_files = [x for x in new_files if x]
        if new_files:
            gallery = new_files
        data["main_image"] = main_image
        data["gallery"] = ",".join(gallery)
        sets = ", ".join(f"{k}=?" for k in data.keys())
        dbm.execute(f"UPDATE products SET {sets} WHERE id=?", tuple(data.values()) + (pid,))
        flash("商品信息已更新", "success")
        return redirect(url_for("admin.products"))
    return render_template("admin/product_form.html", product=product, categories=categories,
                           mode="edit")


@bp.route("/product/<int:pid>/delete", methods=["POST"])
@admin_required
def product_delete(pid):
    dbm.execute("UPDATE products SET status=0 WHERE id=?", (pid,))
    flash("商品已下架", "info")
    return redirect(request.referrer or url_for("admin.products"))


@bp.route("/product/<int:pid>/restore", methods=["POST"])
@admin_required
def product_restore(pid):
    dbm.execute("UPDATE products SET status=1 WHERE id=?", (pid,))
    flash("商品已重新上架", "success")
    return redirect(request.referrer or url_for("admin.products"))


# ----------------------------------------------------------------------
# 分类管理
# ----------------------------------------------------------------------
@bp.route("/categories", methods=["GET", "POST"])
@admin_required
def categories():
    if request.method == "POST":
        name = request.form.get("name", "").strip()
        slug = request.form.get("slug", "").strip() or "cat%d" % int(datetime.now().timestamp())
        intro = request.form.get("intro", "").strip()
        sort = request.form.get("sort", 99, type=int)
        if name:
            dbm.execute(
                "INSERT INTO categories (name, slug, intro, cover, sort, is_active) VALUES (?,?,?,?,?,1)",
                (name, slug, intro, "/static/img/banners/cat-rose.jpg", sort))
            flash("分类已添加", "success")
        else:
            flash("分类名称不能为空", "danger")
        return redirect(url_for("admin.categories"))
    rows = dbm.query(
        """SELECT c.*, (SELECT COUNT(*) FROM products p WHERE p.category_id=c.id) AS cnt
           FROM categories c ORDER BY c.sort""")
    return render_template("admin/categories.html", categories=rows)


@bp.route("/category/<int:cid>/update", methods=["POST"])
@admin_required
def category_update(cid):
    name = request.form.get("name", "").strip()
    intro = request.form.get("intro", "").strip()
    sort = request.form.get("sort", 99, type=int)
    is_active = 1 if request.form.get("is_active") else 0
    dbm.execute("UPDATE categories SET name=?, intro=?, sort=?, is_active=? WHERE id=?",
                (name, intro, sort, is_active, cid))
    flash("分类已更新", "success")
    return redirect(url_for("admin.categories"))


@bp.route("/category/<int:cid>/delete", methods=["POST"])
@admin_required
def category_delete(cid):
    cnt = dbm.query("SELECT COUNT(*) AS n FROM products WHERE category_id=?", (cid,), one=True)["n"]
    if cnt:
        flash("该分类下还有商品，不能删除", "danger")
    else:
        dbm.execute("DELETE FROM categories WHERE id=?", (cid,))
        flash("分类已删除", "info")
    return redirect(url_for("admin.categories"))


# ----------------------------------------------------------------------
# 订单管理
# ----------------------------------------------------------------------
@bp.route("/orders")
@admin_required
def orders():
    status = request.args.get("status", "")
    keyword = request.args.get("keyword", "").strip()
    where, args = ["1=1"], []
    if status != "":
        where.append("o.status=?")
        args.append(int(status))
    if keyword:
        where.append("(o.order_no LIKE ? OR o.receiver LIKE ?)")
        args += [f"%{keyword}%"] * 2
    where_sql = " AND ".join(where)
    total = dbm.query(f"SELECT COUNT(*) AS n FROM orders o WHERE {where_sql}", tuple(args), one=True)["n"]
    page = max(int(request.args.get("page", 1) or 1), 1)
    size = current_app.config["ADMIN_PAGE_SIZE"]
    pages = max(math.ceil(total / size), 1)
    page = min(page, pages)
    rows = dbm.query(
        f"""SELECT o.*, u.nickname,
                   (SELECT COUNT(*) FROM order_items i WHERE i.order_id=o.id) AS item_count
            FROM orders o LEFT JOIN users u ON o.user_id=u.id
            WHERE {where_sql} ORDER BY o.id DESC LIMIT ? OFFSET ?""",
        tuple(args) + (size, (page - 1) * size))
    counts = {s: dbm.query("SELECT COUNT(*) AS n FROM orders WHERE status=?", (s,), one=True)["n"]
              for s in ORDER_STATUS}
    counts["all"] = dbm.query("SELECT COUNT(*) AS n FROM orders", one=True)["n"]
    return render_template("admin/orders.html", orders=rows, total=total, page=page, pages=pages,
                           status=status, keyword=keyword, counts=counts, status_map=ORDER_STATUS)


@bp.route("/order/<int:oid>")
@admin_required
def order_detail(oid):
    order = dbm.query(
        """SELECT o.*, u.nickname, u.username FROM orders o
           LEFT JOIN users u ON o.user_id=u.id WHERE o.id=?""", (oid,), one=True)
    if not order:
        abort(404)
    items = dbm.query("SELECT * FROM order_items WHERE order_id=?", (oid,))
    return render_template("admin/order_detail.html", order=order, items=items,
                           status_map=ORDER_STATUS)


@bp.route("/order/<int:oid>/ship", methods=["POST"])
@admin_required
def order_ship(oid):
    dbm.execute(
        "UPDATE orders SET status=2, ship_time=datetime('now','localtime') WHERE id=? AND status=1",
        (oid,))
    flash("已标记为发货", "success")
    return redirect(request.referrer or url_for("admin.orders"))


@bp.route("/order/<int:oid>/close", methods=["POST"])
@admin_required
def order_close(oid):
    dbm.execute(
        "UPDATE orders SET status=4, cancel_time=datetime('now','localtime') WHERE id=? AND status IN (0,1)",
        (oid,))
    flash("订单已关闭", "info")
    return redirect(request.referrer or url_for("admin.orders"))


# ----------------------------------------------------------------------
# 用户管理
# ----------------------------------------------------------------------
@bp.route("/users")
@admin_required
def users():
    keyword = request.args.get("keyword", "").strip()
    where, args = ["1=1"], []
    if keyword:
        where.append("(username LIKE ? OR nickname LIKE ? OR phone LIKE ?)")
        args += [f"%{keyword}%"] * 3
    rows = dbm.query(
        f"""SELECT u.*,
                   (SELECT COUNT(*) FROM orders o WHERE o.user_id=u.id) AS order_count,
                   (SELECT IFNULL(SUM(total_amount),0) FROM orders o
                    WHERE o.user_id=u.id AND o.status IN (1,2,3)) AS amount
            FROM users u WHERE {' AND '.join(where)} ORDER BY u.id""", tuple(args))
    return render_template("admin/users.html", users=rows, keyword=keyword)


@bp.route("/user/<int:uid>/toggle", methods=["POST"])
@admin_required
def user_toggle(uid):
    row = dbm.query("SELECT status FROM users WHERE id=?", (uid,), one=True)
    if row:
        dbm.execute("UPDATE users SET status=? WHERE id=?", (0 if row["status"] else 1, uid))
        flash("用户状态已更新", "success")
    return redirect(request.referrer or url_for("admin.users"))


@bp.route("/user/<int:uid>/reset", methods=["POST"])
@admin_required
def user_reset(uid):
    dbm.execute("UPDATE users SET password_hash=? WHERE id=?",
                (generate_password_hash("123456"), uid))
    flash("密码已重置为 123456", "success")
    return redirect(request.referrer or url_for("admin.users"))


# ----------------------------------------------------------------------
# 评价管理
# ----------------------------------------------------------------------
@bp.route("/reviews")
@admin_required
def reviews():
    rows = dbm.query(
        """SELECT r.*, u.nickname, p.title AS product_title, p.main_image
           FROM reviews r LEFT JOIN users u ON r.user_id=u.id
           LEFT JOIN products p ON r.product_id=p.id
           ORDER BY r.id DESC""")
    return render_template("admin/reviews.html", reviews=rows)


@bp.route("/review/<int:rid>/toggle", methods=["POST"])
@admin_required
def review_toggle(rid):
    row = dbm.query("SELECT is_show FROM reviews WHERE id=?", (rid,), one=True)
    if row:
        dbm.execute("UPDATE reviews SET is_show=? WHERE id=?", (0 if row["is_show"] else 1, rid))
    return redirect(request.referrer or url_for("admin.reviews"))


@bp.route("/review/<int:rid>/reply", methods=["POST"])
@admin_required
def review_reply(rid):
    reply = request.form.get("reply", "").strip()[:200]
    dbm.execute("UPDATE reviews SET reply=? WHERE id=?", (reply, rid))
    flash("回复已保存", "success")
    return redirect(url_for("admin.reviews"))


# ----------------------------------------------------------------------
# 轮播图与文章
# ----------------------------------------------------------------------
@bp.route("/banners", methods=["GET", "POST"])
@admin_required
def banners():
    if request.method == "POST":
        image = save_upload(request.files.get("image"))
        if image:
            dbm.execute(
                "INSERT INTO banners (title, subtitle, image, link, sort, is_active) VALUES (?,?,?,?,?,1)",
                (request.form.get("title", ""), request.form.get("subtitle", ""), image,
                 request.form.get("link", "/product/list"),
                 request.form.get("sort", 9, type=int)))
            flash("轮播图已添加", "success")
        else:
            flash("请选择要上传的图片", "danger")
        return redirect(url_for("admin.banners"))
    rows = dbm.query("SELECT * FROM banners ORDER BY sort")
    return render_template("admin/banners.html", banners=rows)


@bp.route("/banner/<int:bid>/delete", methods=["POST"])
@admin_required
def banner_delete(bid):
    dbm.execute("DELETE FROM banners WHERE id=?", (bid,))
    flash("轮播图已删除", "info")
    return redirect(url_for("admin.banners"))


@bp.route("/articles")
@admin_required
def articles():
    rows = dbm.query("SELECT * FROM articles ORDER BY id DESC")
    return render_template("admin/articles.html", articles=rows)


@bp.route("/article/add", methods=["GET", "POST"])
@admin_required
def article_add():
    if request.method == "POST":
        cover = save_upload(request.files.get("cover")) or "/static/img/banners/art-1.jpg"
        dbm.execute(
            """INSERT INTO articles (title, summary, content, cover, author, views, is_active,
                    created_at) VALUES (?,?,?,?,?,0,1,datetime('now','localtime'))""",
            (request.form.get("title", "").strip(), request.form.get("summary", "").strip(),
             request.form.get("content", "").strip(), cover,
             request.form.get("author", "花间集编辑部")))
        flash("文章已发布", "success")
        return redirect(url_for("admin.articles"))
    return render_template("admin/article_form.html", article=None)


@bp.route("/article/<int:aid>/edit", methods=["GET", "POST"])
@admin_required
def article_edit(aid):
    article = dbm.query("SELECT * FROM articles WHERE id=?", (aid,), one=True)
    if not article:
        abort(404)
    if request.method == "POST":
        cover = save_upload(request.files.get("cover")) or article["cover"]
        dbm.execute(
            "UPDATE articles SET title=?, summary=?, content=?, cover=?, author=? WHERE id=?",
            (request.form.get("title", "").strip(), request.form.get("summary", "").strip(),
             request.form.get("content", "").strip(), cover,
             request.form.get("author", "花间集编辑部"), aid))
        flash("文章已更新", "success")
        return redirect(url_for("admin.articles"))
    return render_template("admin/article_form.html", article=article)


@bp.route("/article/<int:aid>/delete", methods=["POST"])
@admin_required
def article_delete(aid):
    dbm.execute("DELETE FROM articles WHERE id=?", (aid,))
    flash("文章已删除", "info")
    return redirect(url_for("admin.articles"))
