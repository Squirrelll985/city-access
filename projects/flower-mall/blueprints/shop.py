# -*- coding: utf-8 -*-
"""前台商城：首页、商品、购物车、下单、个人中心。"""
import math

from flask import (Blueprint, render_template, request, redirect, url_for,
                   flash, session, jsonify, abort, current_app)
from werkzeug.security import check_password_hash

import db as dbm
from config import ORDER_STATUS
from utils import (login_required, current_user, cart_detail, add_to_cart,
                   set_cart_qty, clear_cart, make_order_no, cart_count)

bp = Blueprint("shop", __name__)

SORT_MAP = {
    "default": "p.is_recommend DESC, p.sales DESC, p.id DESC",
    "sales": "p.sales DESC, p.id DESC",
    "new": "p.created_at DESC, p.id DESC",
    "price_asc": "p.price ASC",
    "price_desc": "p.price DESC",
}


def _page_args(**extra):
    """把当前查询条件整理成翻页链接需要携带的参数。"""
    args = {
        "category": request.args.get("category", ""),
        "keyword": request.args.get("keyword", ""),
        "sort": request.args.get("sort", "default"),
        "price": request.args.get("price", ""),
        "occasion": request.args.get("occasion", ""),
    }
    args.update(extra)
    return {k: v for k, v in args.items() if v}


# ----------------------------------------------------------------------
# 首页
# ----------------------------------------------------------------------
@bp.route("/")
def index():
    banners = dbm.query("SELECT * FROM banners WHERE is_active=1 ORDER BY sort")
    categories = dbm.query("SELECT * FROM categories WHERE is_active=1 ORDER BY sort")
    recommend = dbm.query(
        "SELECT * FROM products WHERE status=1 AND is_recommend=1 ORDER BY sales DESC LIMIT 4"
    )
    hot = dbm.query("SELECT * FROM products WHERE status=1 AND is_hot=1 ORDER BY sales DESC LIMIT 4")
    newest = dbm.query("SELECT * FROM products WHERE status=1 ORDER BY created_at DESC LIMIT 8")
    articles = dbm.query("SELECT * FROM articles WHERE is_active=1 ORDER BY created_at DESC LIMIT 3")
    occasions = dbm.query(
        """SELECT occasion, COUNT(*) AS cnt FROM products WHERE status=1
           GROUP BY occasion ORDER BY cnt DESC LIMIT 6"""
    )
    return render_template(
        "index.html", banners=banners, categories=categories, recommend=recommend,
        hot=hot, newest=newest, articles=articles, occasions=occasions,
    )


# ----------------------------------------------------------------------
# 商品列表
# ----------------------------------------------------------------------
@bp.route("/product/list")
def product_list():
    category_slug = request.args.get("category", "").strip()
    keyword = request.args.get("keyword", "").strip()
    sort = request.args.get("sort", "default")
    price_range = request.args.get("price", "").strip()
    occasion = request.args.get("occasion", "").strip()

    where, args = ["p.status=1"], []
    if category_slug:
        where.append("c.slug=?")
        args.append(category_slug)
    if keyword:
        where.append("(p.title LIKE ? OR p.subtitle LIKE ? OR p.material LIKE ? OR p.occasion LIKE ?)")
        args += [f"%{keyword}%"] * 4
    if occasion:
        where.append("p.occasion LIKE ?")
        args.append(f"%{occasion}%")
    if price_range:
        try:
            low, high = [float(x) for x in price_range.split("-")]
            where.append("p.price >= ? AND p.price < ?")
            args += [low, high]
        except ValueError:
            price_range = ""

    where_sql = " AND ".join(where)
    total = dbm.query(
        f"SELECT COUNT(*) AS n FROM products p JOIN categories c ON p.category_id=c.id WHERE {where_sql}",
        tuple(args), one=True)["n"]

    page = max(int(request.args.get("page", 1) or 1), 1)
    size = current_app.config["PAGE_SIZE"]
    pages = max(math.ceil(total / size), 1)
    page = min(page, pages)

    rows = dbm.query(
        f"""SELECT p.*, c.name AS category_name, c.slug AS category_slug
            FROM products p JOIN categories c ON p.category_id=c.id
            WHERE {where_sql} ORDER BY {SORT_MAP.get(sort, SORT_MAP['default'])}
            LIMIT ? OFFSET ?""",
        tuple(args) + (size, (page - 1) * size),
    )
    categories = dbm.query(
        """SELECT c.*, (SELECT COUNT(*) FROM products p WHERE p.category_id=c.id AND p.status=1) AS cnt
           FROM categories c WHERE c.is_active=1 ORDER BY c.sort""")
    current_cat = next((c for c in categories if c["slug"] == category_slug), None)
    hot_words = ["玫瑰", "向日葵", "母亲节", "百合", "郁金香", "干花"]
    return render_template(
        "list.html", products=rows, categories=categories, total=total, page=page,
        pages=pages, sort=sort, keyword=keyword, category_slug=category_slug,
        current_cat=current_cat, price_range=price_range, occasion=occasion,
        query_args=_page_args(**{"page": None}), hot_words=hot_words,
    )


# ----------------------------------------------------------------------
# 商品详情
# ----------------------------------------------------------------------
@bp.route("/product/<int:pid>")
def product_detail(pid):
    product = dbm.query(
        """SELECT p.*, c.name AS category_name, c.slug AS category_slug
           FROM products p JOIN categories c ON p.category_id=c.id
           WHERE p.id=? AND p.status=1""", (pid,), one=True)
    if not product:
        abort(404)
    gallery = [g for g in (product["gallery"] or "").split(",") if g]
    images = [product["main_image"]] + gallery[:3]
    reviews = dbm.query(
        """SELECT r.*, u.nickname, u.username FROM reviews r
           JOIN users u ON r.user_id=u.id
           WHERE r.product_id=? AND r.is_show=1 ORDER BY r.created_at DESC LIMIT 6""",
        (pid,))
    stat = dbm.query(
        "SELECT COUNT(*) AS n, IFNULL(AVG(rating),5) AS avg FROM reviews WHERE product_id=? AND is_show=1",
        (pid,), one=True)
    related = dbm.query(
        """SELECT * FROM products WHERE category_id=? AND id<>? AND status=1
           ORDER BY sales DESC LIMIT 4""", (product["category_id"], pid))
    is_fav = False
    user = current_user()
    if user:
        is_fav = bool(dbm.query(
            "SELECT id FROM favorites WHERE user_id=? AND product_id=?", (user["id"], pid), one=True))
    return render_template(
        "detail.html", product=product, images=images, reviews=reviews, stat=stat,
        related=related, is_fav=is_fav, gallery=gallery)


# ----------------------------------------------------------------------
# 购物车
# ----------------------------------------------------------------------
@bp.route("/cart")
def cart():
    items, total, shipping, payable = cart_detail()
    recommend = dbm.query("SELECT * FROM products WHERE status=1 ORDER BY sales DESC LIMIT 4")
    return render_template("cart.html", items=items, total=total, shipping=shipping,
                           payable=payable, recommend=recommend)


@bp.route("/cart/add", methods=["POST"])
def cart_add():
    pid = request.form.get("product_id", type=int)
    qty = request.form.get("quantity", 1, type=int)
    product = dbm.query("SELECT * FROM products WHERE id=? AND status=1", (pid,), one=True)
    if not product:
        if request.headers.get("X-Requested-With") == "XMLHttpRequest":
            return jsonify(ok=False, msg="商品不存在")
        flash("商品不存在或已下架", "danger")
        return redirect(url_for("shop.product_list"))
    qty = max(1, min(qty or 1, product["stock"] or 1))
    add_to_cart(pid, qty)
    if request.headers.get("X-Requested-With") == "XMLHttpRequest":
        return jsonify(ok=True, msg="已加入购物车", count=cart_count())
    flash(f"《{product['title']}》已加入购物车", "success")
    return redirect(request.form.get("next") or url_for("shop.cart"))


@bp.route("/cart/update", methods=["POST"])
def cart_update():
    pid = request.form.get("product_id", type=int)
    qty = request.form.get("quantity", type=int)
    set_cart_qty(pid, qty)
    items, total, shipping, payable = cart_detail()
    subtotal = next((i["subtotal"] for i in items if i["product"]["id"] == pid), 0)
    return jsonify(ok=True, count=cart_count(), subtotal="%.2f" % subtotal,
                   total="%.2f" % total, shipping="%.2f" % shipping,
                   payable="%.2f" % payable)


@bp.route("/cart/remove", methods=["POST"])
def cart_remove():
    pid = request.form.get("product_id", type=int)
    set_cart_qty(pid, 0)
    if request.headers.get("X-Requested-With") == "XMLHttpRequest":
        items, total, shipping, payable = cart_detail()
        return jsonify(ok=True, count=cart_count(), total="%.2f" % total,
                       shipping="%.2f" % shipping, payable="%.2f" % payable)
    return redirect(url_for("shop.cart"))


# ----------------------------------------------------------------------
# 结算与下单
# ----------------------------------------------------------------------
@bp.route("/checkout", methods=["GET", "POST"])
@login_required
def checkout():
    user = current_user()
    items, total, shipping, payable = cart_detail()
    if not items:
        flash("购物车是空的，先去挑一束花吧", "warning")
        return redirect(url_for("shop.cart"))
    addresses = dbm.query(
        "SELECT * FROM addresses WHERE user_id=? ORDER BY is_default DESC, id DESC", (user["id"],))

    if request.method == "POST":
        addr_id = request.form.get("address_id", type=int)
        addr = dbm.query("SELECT * FROM addresses WHERE id=? AND user_id=?",
                         (addr_id, user["id"]), one=True) if addr_id else None
        if not addr:
            flash("请选择收货地址", "danger")
            return redirect(url_for("shop.checkout"))
        remark = request.form.get("remark", "").strip()[:120]
        pay_method = request.form.get("pay_method", "在线支付")
        order_no = make_order_no()
        oid = dbm.execute(
            """INSERT INTO orders (order_no, user_id, total_amount, shipping_fee, status,
                    receiver, phone, province, city, district, detail, remark, pay_method,
                    created_at) VALUES (?,?,?,?,0,?,?,?,?,?,?,?,?,datetime('now','localtime'))""",
            (order_no, user["id"], payable, shipping, addr["receiver"], addr["phone"],
             addr["province"], addr["city"], addr["district"], addr["detail"], remark, pay_method))
        for it in items:
            p = it["product"]
            dbm.execute(
                """INSERT INTO order_items (order_id, product_id, title, image, price,
                        quantity, subtotal) VALUES (?,?,?,?,?,?,?)""",
                (oid, p["id"], p["title"], p["main_image"], p["price"], it["qty"], it["subtotal"]))
            dbm.execute("UPDATE products SET sales=sales+?, stock=MAX(stock-?,0) WHERE id=?",
                        (it["qty"], it["qty"], p["id"]))
        clear_cart()
        return redirect(url_for("shop.pay", order_no=order_no))

    default_addr = next((a for a in addresses if a["is_default"]), addresses[0] if addresses else None)
    return render_template("checkout.html", items=items, total=total, shipping=shipping,
                           payable=payable, addresses=addresses, default_addr=default_addr)


@bp.route("/order/pay/<order_no>", methods=["GET", "POST"])
@login_required
def pay(order_no):
    user = current_user()
    order = dbm.query("SELECT * FROM orders WHERE order_no=? AND user_id=?",
                      (order_no, user["id"]), one=True)
    if not order:
        abort(404)
    if request.method == "POST":
        if order["status"] == 0:
            dbm.execute(
                "UPDATE orders SET status=1, pay_time=datetime('now','localtime') WHERE id=?",
                (order["id"],))
            flash("支付成功，我们会尽快为您安排花艺师", "success")
        return redirect(url_for("shop.order_detail", order_no=order_no))
    return render_template("pay.html", order=order)


@bp.route("/user/orders")
@login_required
def orders():
    user = current_user()
    status = request.args.get("status", "")
    where, args = ["o.user_id=?"], [user["id"]]
    if status != "":
        where.append("o.status=?")
        args.append(int(status))
    rows = dbm.query(
        f"""SELECT o.*, (SELECT COUNT(*) FROM order_items i WHERE i.order_id=o.id) AS item_count
            FROM orders o WHERE {' AND '.join(where)} ORDER BY o.id DESC""", tuple(args))
    order_list = []
    for o in rows:
        items = dbm.query("SELECT * FROM order_items WHERE order_id=?", (o["id"],))
        order_list.append({"order": o, "items": items})
    counts = {s: dbm.query("SELECT COUNT(*) AS n FROM orders WHERE user_id=? AND status=?",
                           (user["id"], s), one=True)["n"] for s in ORDER_STATUS}
    counts["all"] = dbm.query("SELECT COUNT(*) AS n FROM orders WHERE user_id=?",
                              (user["id"],), one=True)["n"]
    return render_template("orders.html", order_list=order_list, status=status, counts=counts)


@bp.route("/user/order/<order_no>")
@login_required
def order_detail(order_no):
    user = current_user()
    order = dbm.query("SELECT * FROM orders WHERE order_no=? AND user_id=?",
                      (order_no, user["id"]), one=True)
    if not order:
        abort(404)
    items = dbm.query("SELECT * FROM order_items WHERE order_id=?", (order["id"],))
    review_map = {}
    for r in dbm.query("SELECT product_id FROM reviews WHERE order_id=?", (order["id"],)):
        review_map[r["product_id"]] = True
    return render_template("order_detail.html", order=order, items=items,
                           review_map=review_map, status_map=ORDER_STATUS)


@bp.route("/user/order/<order_no>/cancel", methods=["POST"])
@login_required
def order_cancel(order_no):
    user = current_user()
    order = dbm.query("SELECT * FROM orders WHERE order_no=? AND user_id=?",
                      (order_no, user["id"]), one=True)
    if order and order["status"] in (0, 1):
        dbm.execute(
            "UPDATE orders SET status=4, cancel_time=datetime('now','localtime') WHERE id=?",
            (order["id"],))
        for it in dbm.query("SELECT * FROM order_items WHERE order_id=?", (order["id"],)):
            dbm.execute("UPDATE products SET stock=stock+?, sales=MAX(sales-?,0) WHERE id=?",
                        (it["quantity"], it["quantity"], it["product_id"]))
        flash("订单已取消", "info")
    else:
        flash("当前状态下不能取消订单", "warning")
    return redirect(request.referrer or url_for("shop.orders"))


@bp.route("/user/order/<order_no>/confirm", methods=["POST"])
@login_required
def order_confirm(order_no):
    user = current_user()
    order = dbm.query("SELECT * FROM orders WHERE order_no=? AND user_id=?",
                      (order_no, user["id"]), one=True)
    if order and order["status"] == 2:
        dbm.execute(
            "UPDATE orders SET status=3, finish_time=datetime('now','localtime') WHERE id=?",
            (order["id"],))
        flash("已确认收货，感谢您的信任", "success")
    return redirect(request.referrer or url_for("shop.orders"))


@bp.route("/user/order/<order_no>/review", methods=["POST"])
@login_required
def order_review(order_no):
    user = current_user()
    order = dbm.query("SELECT * FROM orders WHERE order_no=? AND user_id=?",
                      (order_no, user["id"]), one=True)
    if not order or order["status"] != 3:
        flash("订单尚未完成，暂时不能评价", "warning")
        return redirect(url_for("shop.orders"))
    pid = request.form.get("product_id", type=int)
    rating = max(1, min(request.form.get("rating", 5, type=int), 5))
    content = request.form.get("content", "").strip()[:300]
    if not content:
        flash("请写几句评价内容", "warning")
        return redirect(url_for("shop.order_detail", order_no=order_no))
    if dbm.query("SELECT id FROM reviews WHERE order_id=? AND product_id=?",
                 (order["id"], pid), one=True):
        flash("这件商品已经评价过了", "info")
    else:
        dbm.execute(
            """INSERT INTO reviews (product_id, user_id, order_id, rating, content, is_show,
                    created_at) VALUES (?,?,?,?,?,1,datetime('now','localtime'))""",
            (pid, user["id"], order["id"], rating, content))
        flash("评价已提交，谢谢您的反馈", "success")
    return redirect(url_for("shop.order_detail", order_no=order_no))


# ----------------------------------------------------------------------
# 个人中心
# ----------------------------------------------------------------------
@bp.route("/user/profile", methods=["GET", "POST"])
@login_required
def profile():
    user = current_user()
    if request.method == "POST":
        nickname = request.form.get("nickname", "").strip()[:20]
        phone = request.form.get("phone", "").strip()
        email = request.form.get("email", "").strip()
        gender = request.form.get("gender", "保密")
        dbm.execute("UPDATE users SET nickname=?, phone=?, email=?, gender=? WHERE id=?",
                    (nickname or user["username"], phone, email, gender, user["id"]))
        flash("资料已保存", "success")
        return redirect(url_for("shop.profile"))
    stat = {
        "orders": dbm.query("SELECT COUNT(*) AS n FROM orders WHERE user_id=?", (user["id"],), one=True)["n"],
        "favorites": dbm.query("SELECT COUNT(*) AS n FROM favorites WHERE user_id=?", (user["id"],), one=True)["n"],
        "reviews": dbm.query("SELECT COUNT(*) AS n FROM reviews WHERE user_id=?", (user["id"],), one=True)["n"],
    }
    return render_template("profile.html", user=user, stat=stat)


@bp.route("/user/address", methods=["GET", "POST"])
@login_required
def address():
    user = current_user()
    if request.method == "POST":
        fields = {k: request.form.get(k, "").strip() for k in
                  ("receiver", "phone", "province", "city", "district", "detail")}
        if not all(fields.values()):
            flash("请把地址信息填写完整", "danger")
        else:
            is_default = 1 if request.form.get("is_default") else 0
            if is_default:
                dbm.execute("UPDATE addresses SET is_default=0 WHERE user_id=?", (user["id"],))
            dbm.execute(
                """INSERT INTO addresses (user_id, receiver, phone, province, city, district,
                        detail, is_default, created_at)
                   VALUES (?,?,?,?,?,?,?,?,datetime('now','localtime'))""",
                (user["id"], fields["receiver"], fields["phone"], fields["province"],
                 fields["city"], fields["district"], fields["detail"], is_default))
            flash("收货地址已保存", "success")
        return redirect(url_for("shop.address"))
    rows = dbm.query("SELECT * FROM addresses WHERE user_id=? ORDER BY is_default DESC, id DESC",
                     (user["id"],))
    return render_template("address.html", addresses=rows)


@bp.route("/user/address/<int:aid>/delete", methods=["POST"])
@login_required
def address_delete(aid):
    user = current_user()
    dbm.execute("DELETE FROM addresses WHERE id=? AND user_id=?", (aid, user["id"]))
    flash("地址已删除", "info")
    return redirect(url_for("shop.address"))


@bp.route("/user/address/<int:aid>/default", methods=["POST"])
@login_required
def address_default(aid):
    user = current_user()
    dbm.execute("UPDATE addresses SET is_default=0 WHERE user_id=?", (user["id"],))
    dbm.execute("UPDATE addresses SET is_default=1 WHERE id=? AND user_id=?", (aid, user["id"]))
    return redirect(url_for("shop.address"))


@bp.route("/user/favorites")
@login_required
def favorites():
    user = current_user()
    rows = dbm.query(
        """SELECT p.*, c.name AS category_name FROM favorites f
           JOIN products p ON f.product_id=p.id JOIN categories c ON p.category_id=c.id
           WHERE f.user_id=? ORDER BY f.id DESC""", (user["id"],))
    return render_template("favorites.html", products=rows)


@bp.route("/favorite/toggle", methods=["POST"])
@login_required
def favorite_toggle():
    user = current_user()
    pid = request.form.get("product_id", type=int)
    row = dbm.query("SELECT id FROM favorites WHERE user_id=? AND product_id=?",
                    (user["id"], pid), one=True)
    if row:
        dbm.execute("DELETE FROM favorites WHERE id=?", (row["id"],))
        active = False
    else:
        dbm.execute(
            "INSERT INTO favorites (user_id, product_id, created_at) VALUES (?,?,datetime('now','localtime'))",
            (user["id"], pid))
        active = True
    return jsonify(ok=True, active=active)


# ----------------------------------------------------------------------
# 内容页
# ----------------------------------------------------------------------
@bp.route("/articles")
def articles():
    rows = dbm.query("SELECT * FROM articles WHERE is_active=1 ORDER BY created_at DESC")
    return render_template("articles.html", articles=rows)


@bp.route("/article/<int:aid>")
def article(aid):
    row = dbm.query("SELECT * FROM articles WHERE id=? AND is_active=1", (aid,), one=True)
    if not row:
        abort(404)
    dbm.execute("UPDATE articles SET views=views+1 WHERE id=?", (aid,))
    others = dbm.query("SELECT * FROM articles WHERE id<>? AND is_active=1 ORDER BY created_at DESC LIMIT 3",
                       (aid,))
    return render_template("article.html", article=row, others=others)


@bp.route("/about")
def about():
    return render_template("about.html")


@bp.route("/story")
def story():
    rows = dbm.query("SELECT * FROM articles WHERE is_active=1 ORDER BY created_at DESC")
    return render_template("articles.html", articles=rows, story_mode=True)


# ----------------------------------------------------------------------
# 错误页
# ----------------------------------------------------------------------
@bp.app_errorhandler(404)
def not_found(e):
    return render_template("404.html"), 404
