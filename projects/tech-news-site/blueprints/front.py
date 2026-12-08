"""前台页面：首页、栏目列表、新闻详情、搜索、留言板与关于页面。"""
from datetime import datetime

from flask import (Blueprint, abort, flash, redirect, render_template, request,
                   session, url_for)

from db import execute, query, scalar
from utils import build_pagination

front_bp = Blueprint("front", __name__)

NEWS_FIELDS = ("n.id, n.title, n.summary, n.cover, n.views, n.created_at, n.is_top, "
               "n.is_recommend, n.source, n.author_id, c.name AS category_name, "
               "c.slug AS category_slug")
SEARCH_ORDERS = {"latest": "n.created_at DESC", "popular": "n.views DESC, n.created_at DESC"}


def fetch_news(where="", params=(), order="n.created_at DESC", limit=10, offset=0):
    sql = ("SELECT " + NEWS_FIELDS +
           " FROM news n JOIN categories c ON n.category_id = c.id"
           " WHERE n.status = 1 " + where +
           " ORDER BY " + order + ", n.id DESC LIMIT ? OFFSET ?")
    return query(sql, tuple(params) + (limit, offset))


def count_news(where="", params=()):
    return scalar("SELECT COUNT(*) FROM news n WHERE n.status = 1 " + where, tuple(params))


def category_by_slug(slug):
    row = query("SELECT * FROM categories WHERE slug = ?", (slug,), one=True)
    if row is None:
        abort(404)
    return row


@front_bp.route("/")
def index():
    headline = fetch_news("AND n.is_top = 1", (), "n.is_top DESC, n.created_at DESC", 1)
    headline = headline[0] if headline else None
    recommend = fetch_news("AND n.is_recommend = 1", (), "n.created_at DESC", 6)
    if headline:
        recommend = [n for n in recommend if n["id"] != headline["id"]]
        latest = fetch_news("AND n.id <> ?", (headline["id"],), "n.created_at DESC", 7)
    else:
        latest = fetch_news(limit=7)
    slides = ([headline] if headline else []) + recommend[:2]

    notices = fetch_news("AND c.slug = 'tzgg'", (), "n.created_at DESC", 5)
    academic = fetch_news("AND c.slug = 'xshd'", (), "n.created_at DESC", 4)
    jobs = fetch_news("AND c.slug = 'zsjy'", (), "n.created_at DESC", 4)
    students = fetch_news("AND c.slug = 'xsgz'", (), "n.created_at DESC", 4)

    stats = {
        "news": scalar("SELECT COUNT(*) FROM news WHERE status = 1"),
        "views": scalar("SELECT COALESCE(SUM(views), 0) FROM news"),
        "messages": scalar("SELECT COUNT(*) FROM messages WHERE status = 1"),
        "users": scalar("SELECT COUNT(*) FROM users WHERE status = 1"),
    }
    return render_template("index.html", headline=headline, latest=latest,
                           recommend=recommend[:4], slides=slides, notices=notices,
                           academic=academic, jobs=jobs, students=students, stats=stats)


@front_bp.route("/category/<slug>")
def category(slug):
    cat = category_by_slug(slug)
    page = request.args.get("page", 1, type=int)
    where = "AND n.category_id = ?"
    total = count_news(where, (cat["id"],))
    pager = build_pagination(total, page, 8)
    items = fetch_news(where, (cat["id"],), limit=pager["per_page"], offset=pager["offset"])
    hot = fetch_news(order="n.views DESC", limit=5)
    return render_template("list.html", items=items, pager=pager, current=cat, hot=hot,
                           keyword=None)


@front_bp.route("/news/<int:nid>")
def detail(nid):
    news = query(
        "SELECT n.*, c.name AS category_name, c.slug AS category_slug, u.real_name AS author"
        " FROM news n JOIN categories c ON n.category_id = c.id"
        " LEFT JOIN users u ON n.author_id = u.id"
        " WHERE n.id = ? AND n.status = 1", (nid,), one=True)
    if news is None:
        abort(404)

    execute("UPDATE news SET views = views + 1 WHERE id = ?", (nid,))

    prev_news = query(
        "SELECT id, title FROM news WHERE status = 1 AND category_id = ? AND created_at < ?"
        " ORDER BY created_at DESC LIMIT 1", (news["category_id"], news["created_at"]), one=True)
    next_news = query(
        "SELECT id, title FROM news WHERE status = 1 AND category_id = ? AND created_at > ?"
        " ORDER BY created_at ASC LIMIT 1", (news["category_id"], news["created_at"]), one=True)
    related = fetch_news("AND n.category_id = ? AND n.id <> ?", (news["category_id"], nid),
                         "n.views DESC", 4)
    hot = fetch_news(order="n.views DESC", limit=5)
    return render_template("detail.html", news=news, prev_news=prev_news, next_news=next_news,
                           related=related, hot=hot)


@front_bp.route("/search")
def search():
    keyword = (request.args.get("q") or "").strip()[:100]
    category_filter = request.args.get("category", type=int)
    sort = request.args.get("sort", "latest")
    sort = sort if sort in SEARCH_ORDERS else "latest"
    page = request.args.get("page", 1, type=int)
    categories = query("SELECT id, name FROM categories ORDER BY sort_order, id")
    if category_filter not in {row["id"] for row in categories}:
        category_filter = None
    where, params = [], []
    if keyword:
        literal = keyword.replace("!", "!!").replace("%", "!%").replace("_", "!_")
        like = f"%{literal}%"
        where.append("AND (n.title LIKE ? ESCAPE '!' OR n.summary LIKE ? ESCAPE '!' OR n.content LIKE ? ESCAPE '!')")
        params.extend([like] * 3)
    if category_filter is not None:
        where.append("AND n.category_id = ?")
        params.append(category_filter)
    conditions = " ".join(where)
    total = count_news(conditions, params) if where else 0
    pager = build_pagination(total, page, 8)
    items = fetch_news(conditions, params, order=SEARCH_ORDERS[sort],
                       limit=pager["per_page"], offset=pager["offset"]) if total else []
    hot = fetch_news(order="n.views DESC", limit=5)
    return render_template("list.html", items=items, pager=pager, current=None, hot=hot,
                           keyword=keyword, categories=categories, category_filter=category_filter, sort=sort)


@front_bp.route("/message", methods=["GET", "POST"])
def message():
    if request.method == "POST":
        nickname = (request.form.get("nickname") or "").strip()
        email = (request.form.get("email") or "").strip()
        content = (request.form.get("content") or "").strip()

        last = session.get("last_message_at", 0)
        now_ts = int(datetime.now().timestamp())
        if now_ts - last < 60:
            flash("留言提交过于频繁，请稍后再试", "warning")
            return redirect(url_for("front.message"))
        if not nickname or len(nickname) > 20:
            flash("请填写昵称（不超过20个字符）", "warning")
            return redirect(url_for("front.message"))
        if len(content) < 5 or len(content) > 500:
            flash("留言内容需在5至500字之间", "warning")
            return redirect(url_for("front.message"))
        if email and ("@" not in email or len(email) > 50):
            flash("邮箱格式不正确", "warning")
            return redirect(url_for("front.message"))

        execute(
            "INSERT INTO messages (nickname, email, content, status, ip, created_at)"
            " VALUES (?, ?, ?, 0, ?, ?)",
            (nickname, email, content, request.remote_addr or "",
             datetime.now().strftime("%Y-%m-%d %H:%M:%S")))
        session["last_message_at"] = now_ts
        flash("留言已提交，审核通过后将显示在页面中", "success")
        return redirect(url_for("front.message"))

    page = request.args.get("page", 1, type=int)
    total = scalar("SELECT COUNT(*) FROM messages WHERE status = 1")
    pager = build_pagination(total, page, 6)
    messages = query(
        "SELECT * FROM messages WHERE status = 1 ORDER BY created_at DESC LIMIT ? OFFSET ?",
        (pager["per_page"], pager["offset"]))
    return render_template("message.html", messages=messages, pager=pager)


@front_bp.route("/about")
def about():
    return render_template("about.html")
