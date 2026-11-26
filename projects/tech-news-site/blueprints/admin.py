"""后台管理：登录、概览、用户、栏目、新闻、留言、友情链接与账号设置。"""
from datetime import datetime

from flask import (Blueprint, flash, jsonify, redirect, render_template, request,
                   session, url_for)

from db import execute, query, scalar
from utils import (build_pagination, log_action, make_password_hash,
                   permission_required, save_image, verify_password)

admin_bp = Blueprint("admin", __name__)


def now_str():
    return datetime.now().strftime("%Y-%m-%d %H:%M:%S")


# 后台登录校验：管理员与编辑均可进入，用户管理、友情链接仅管理员可操作
admin_required = permission_required("admin", "editor")


@admin_bp.route("/login", methods=["GET", "POST"])
def login():
    if request.method == "POST":
        username = (request.form.get("username") or "").strip()
        password = request.form.get("password") or ""
        user = query("SELECT * FROM users WHERE username = ?", (username,), one=True)
        if user is None or not verify_password(password, user["password_hash"]):
            flash("账号或密码错误", "warning")
        elif user["status"] != 1:
            flash("账号已被停用", "danger")
        elif user["role"] not in ("admin", "editor"):
            flash("该账号没有后台管理权限", "danger")
        else:
            session.clear()
            session["user_id"] = user["id"]
            session["role"] = user["role"]
            session["username"] = user["username"]
            execute("UPDATE users SET last_login = ? WHERE id = ?", (now_str(), user["id"]))
            log_action(user["id"], "登录后台")
            return redirect(url_for("admin.dashboard"))
    if session.get("role") in ("admin", "editor"):
        return redirect(url_for("admin.dashboard"))
    return render_template("admin/login.html")


@admin_bp.route("/logout")
def logout():
    session.clear()
    flash("已退出后台", "success")
    return redirect(url_for("admin.login"))


@admin_bp.route("/")
@admin_required
def dashboard():
    stats = {
        "news": scalar("SELECT COUNT(*) FROM news WHERE status = 1"),
        "draft": scalar("SELECT COUNT(*) FROM news WHERE status = 0"),
        "users": scalar("SELECT COUNT(*) FROM users"),
        "messages": scalar("SELECT COUNT(*) FROM messages"),
        "pending": scalar("SELECT COUNT(*) FROM messages WHERE status = 0"),
        "views": scalar("SELECT COALESCE(SUM(views), 0) FROM news"),
    }
    recent_news = query(
        "SELECT n.id, n.title, n.views, n.created_at, n.status, c.name AS category_name"
        " FROM news n JOIN categories c ON n.category_id = c.id"
        " ORDER BY n.created_at DESC LIMIT 6")
    recent_messages = query(
        "SELECT * FROM messages ORDER BY created_at DESC LIMIT 4")
    categories = query(
        "SELECT c.name, COUNT(n.id) AS total FROM categories c"
        " LEFT JOIN news n ON n.category_id = c.id AND n.status = 1"
        " GROUP BY c.id ORDER BY c.sort_order")
    top_news = query(
        "SELECT id, title, views FROM news WHERE status = 1"
        " ORDER BY views DESC LIMIT 5")
    max_count = max([row["total"] for row in categories] + [1])
    return render_template("admin/dashboard.html", stats=stats, recent_news=recent_news,
                           recent_messages=recent_messages, categories=categories,
                           top_news=top_news, max_count=max_count)


# ---------------------------------------------------------------------------
# 系统用户管理
# ---------------------------------------------------------------------------
@admin_bp.route("/users")
@permission_required("admin")
def users():
    keyword = (request.args.get("q") or "").strip()
    role = request.args.get("role") or ""
    page = request.args.get("page", 1, type=int)

    where = " WHERE 1 = 1"
    params = []
    if keyword:
        where += " AND (username LIKE ? OR real_name LIKE ? OR email LIKE ?)"
        params += ["%" + keyword + "%"] * 3
    if role in ("admin", "editor", "user"):
        where += " AND role = ?"
        params.append(role)

    total = scalar("SELECT COUNT(*) FROM users" + where, tuple(params))
    pager = build_pagination(total, page, 10)
    rows = query("SELECT * FROM users" + where + " ORDER BY id LIMIT ? OFFSET ?",
                 tuple(params) + (pager["per_page"], pager["offset"]))
    return render_template("admin/users.html", users=rows, pager=pager,
                           keyword=keyword, role=role)


@admin_bp.route("/users/create", methods=["POST"])
@permission_required("admin")
def user_create():
    username = (request.form.get("username") or "").strip()
    password = request.form.get("password") or ""
    real_name = (request.form.get("real_name") or "").strip()
    role = request.form.get("role") or "user"
    if len(username) < 4 or len(password) < 6:
        flash("用户名不少于4位，密码不少于6位", "warning")
    elif query("SELECT id FROM users WHERE username = ?", (username,), one=True):
        flash("用户名已存在", "warning")
    else:
        execute(
            "INSERT INTO users (username, password_hash, real_name, email, phone, role, status,"
            " created_at) VALUES (?, ?, ?, '', '', ?, 1, ?)",
            (username, make_password_hash(password), real_name,
             role if role in ("admin", "editor", "user") else "user", now_str()))
        flash("用户创建成功", "success")
        log_action(session["user_id"], "创建用户 " + username)
    return redirect(url_for("admin.users"))


@admin_bp.route("/users/<int:uid>/status", methods=["POST"])
@permission_required("admin")
def user_status(uid):
    user = query("SELECT * FROM users WHERE id = ?", (uid,), one=True)
    if user is None:
        flash("用户不存在", "warning")
    elif user["id"] == session["user_id"]:
        flash("不能停用当前登录的账号", "warning")
    else:
        execute("UPDATE users SET status = ? WHERE id = ?", (0 if user["status"] == 1 else 1, uid))
        flash("账号状态已更新", "success")
    return redirect(request.referrer or url_for("admin.users"))


@admin_bp.route("/users/<int:uid>/reset", methods=["POST"])
@permission_required("admin")
def user_reset(uid):
    new_password = request.form.get("password") or "123456"
    execute("UPDATE users SET password_hash = ? WHERE id = ?",
            (make_password_hash(new_password), uid))
    flash("密码已重置为：" + new_password, "success")
    return redirect(request.referrer or url_for("admin.users"))


@admin_bp.route("/users/<int:uid>/delete", methods=["POST"])
@permission_required("admin")
def user_delete(uid):
    if uid == session["user_id"]:
        flash("不能删除当前登录的账号", "warning")
    else:
        execute("DELETE FROM users WHERE id = ?", (uid,))
        flash("用户已删除", "success")
    return redirect(url_for("admin.users"))


# ---------------------------------------------------------------------------
# 新闻类别管理
# ---------------------------------------------------------------------------
@admin_bp.route("/categories", methods=["GET", "POST"])
@admin_required
def categories():
    edit_id = request.args.get("edit", type=int)
    editing = None
    if edit_id:
        editing = query("SELECT * FROM categories WHERE id = ?", (edit_id,), one=True)

    if request.method == "POST":
        cid = request.form.get("id", type=int)
        name = (request.form.get("name") or "").strip()
        slug = (request.form.get("slug") or "").strip()
        description = (request.form.get("description") or "").strip()
        sort_order = request.form.get("sort_order", 0, type=int)

        if not name or not slug:
            flash("栏目名称与英文标识不能为空", "warning")
        elif query("SELECT id FROM categories WHERE slug = ? AND id <> ?",
                   (slug, cid or 0), one=True):
            flash("该英文标识已被占用", "warning")
        elif cid:
            execute("UPDATE categories SET name = ?, slug = ?, description = ?, sort_order = ?"
                    " WHERE id = ?", (name, slug, description, sort_order, cid))
            flash("栏目已更新", "success")
            return redirect(url_for("admin.categories"))
        else:
            execute("INSERT INTO categories (name, slug, description, sort_order, created_at)"
                    " VALUES (?, ?, ?, ?, ?)", (name, slug, description, sort_order, now_str()))
            flash("栏目已添加", "success")
            return redirect(url_for("admin.categories"))

    rows = query(
        "SELECT c.*, COUNT(n.id) AS total FROM categories c"
        " LEFT JOIN news n ON n.category_id = c.id"
        " GROUP BY c.id ORDER BY c.sort_order, c.id")
    return render_template("admin/categories.html", categories=rows, editing=editing)


@admin_bp.route("/categories/<int:cid>/delete", methods=["POST"])
@admin_required
def category_delete(cid):
    used = scalar("SELECT COUNT(*) FROM news WHERE category_id = ?", (cid,))
    if used:
        flash("该栏目下还有 " + str(used) + " 条新闻，无法删除", "warning")
    else:
        execute("DELETE FROM categories WHERE id = ?", (cid,))
        flash("栏目已删除", "success")
    return redirect(url_for("admin.categories"))


# ---------------------------------------------------------------------------
# 新闻管理
# ---------------------------------------------------------------------------
@admin_bp.route("/news")
@admin_required
def news_list():
    keyword = (request.args.get("q") or "").strip()
    cid = request.args.get("category", type=int)
    status = request.args.get("status")
    page = request.args.get("page", 1, type=int)

    where = " WHERE 1 = 1"
    params = []
    if keyword:
        where += " AND n.title LIKE ?"
        params.append("%" + keyword + "%")
    if cid:
        where += " AND n.category_id = ?"
        params.append(cid)
    if status in ("0", "1"):
        where += " AND n.status = ?"
        params.append(int(status))

    total = scalar("SELECT COUNT(*) FROM news n" + where, tuple(params))
    pager = build_pagination(total, page, 10)
    rows = query(
        "SELECT n.*, c.name AS category_name FROM news n"
        " JOIN categories c ON n.category_id = c.id" + where +
        " ORDER BY n.is_top DESC, n.created_at DESC LIMIT ? OFFSET ?",
        tuple(params) + (pager["per_page"], pager["offset"]))
    cats = query("SELECT * FROM categories ORDER BY sort_order")
    return render_template("admin/news.html", news=rows, pager=pager, cats=cats,
                           keyword=keyword, cid=cid, status=status)


@admin_bp.route("/news/create", methods=["GET", "POST"])
@admin_required
def news_create():
    cats = query("SELECT * FROM categories ORDER BY sort_order")
    if request.method == "POST":
        data = _read_news_form()
        if not data["title"] or not data["category_id"] or not data["content"]:
            flash("标题、栏目和正文不能为空", "warning")
        else:
            nid = execute(
                "INSERT INTO news (title, category_id, author_id, summary, content, cover,"
                " source, views, is_top, is_recommend, status, created_at, updated_at)"
                " VALUES (?, ?, ?, ?, ?, ?, ?, 0, ?, ?, ?, ?, ?)",
                (data["title"], data["category_id"], session["user_id"], data["summary"],
                 data["content"], data["cover"], data["source"], data["is_top"],
                 data["is_recommend"], data["status"], now_str(), now_str()))
            log_action(session["user_id"], "发布新闻 #%d %s" % (nid, data["title"]))
            flash("新闻发布成功", "success")
            return redirect(url_for("admin.news_list"))
    return render_template("admin/news_form.html", cats=cats, news=None)


@admin_bp.route("/news/<int:nid>/edit", methods=["GET", "POST"])
@admin_required
def news_edit(nid):
    news = query("SELECT * FROM news WHERE id = ?", (nid,), one=True)
    if news is None:
        flash("新闻不存在", "warning")
        return redirect(url_for("admin.news_list"))
    cats = query("SELECT * FROM categories ORDER BY sort_order")

    if request.method == "POST":
        data = _read_news_form()
        if not data["title"] or not data["category_id"] or not data["content"]:
            flash("标题、栏目和正文不能为空", "warning")
        else:
            execute(
                "UPDATE news SET title = ?, category_id = ?, summary = ?, content = ?,"
                " cover = ?, source = ?, is_top = ?, is_recommend = ?, status = ?,"
                " updated_at = ? WHERE id = ?",
                (data["title"], data["category_id"], data["summary"], data["content"],
                 data["cover"], data["source"], data["is_top"], data["is_recommend"],
                 data["status"], now_str(), nid))
            log_action(session["user_id"], "编辑新闻 #%d" % nid)
            flash("新闻已保存", "success")
            return redirect(url_for("admin.news_list"))
    return render_template("admin/news_form.html", cats=cats, news=news)


def _read_news_form():
    """读取新闻表单，并处理封面图上传。"""
    cover = (request.form.get("cover") or "").strip()
    uploaded = save_image(request.files.get("cover_file"))
    if uploaded:
        cover = uploaded
    return {
        "title": (request.form.get("title") or "").strip(),
        "category_id": request.form.get("category_id", type=int),
        "summary": (request.form.get("summary") or "").strip(),
        "content": (request.form.get("content") or "").strip(),
        "cover": cover,
        "source": (request.form.get("source") or "").strip(),
        "is_top": 1 if request.form.get("is_top") else 0,
        "is_recommend": 1 if request.form.get("is_recommend") else 0,
        "status": 1 if request.form.get("status") else 0,
    }


@admin_bp.route("/news/<int:nid>/delete", methods=["POST"])
@admin_required
def news_delete(nid):
    execute("DELETE FROM news WHERE id = ?", (nid,))
    flash("新闻已删除", "success")
    log_action(session["user_id"], "删除新闻 #%d" % nid)
    return redirect(url_for("admin.news_list"))


@admin_bp.route("/news/<int:nid>/toggle", methods=["POST"])
@admin_required
def news_toggle(nid):
    field = request.form.get("field")
    if field not in ("is_top", "is_recommend", "status"):
        flash("参数错误", "warning")
        return redirect(url_for("admin.news_list"))
    row = query("SELECT " + field + " AS v FROM news WHERE id = ?", (nid,), one=True)
    if row:
        execute("UPDATE news SET " + field + " = ? WHERE id = ?",
                (0 if row["v"] else 1, nid))
        flash("状态已更新", "success")
    return redirect(request.referrer or url_for("admin.news_list"))


# ---------------------------------------------------------------------------
# 留言管理
# ---------------------------------------------------------------------------
@admin_bp.route("/messages")
@admin_required
def messages():
    status = request.args.get("status")
    page = request.args.get("page", 1, type=int)
    where = ""
    params = []
    if status in ("0", "1", "2"):
        where = " WHERE status = ?"
        params.append(int(status))
    total = scalar("SELECT COUNT(*) FROM messages" + where, tuple(params))
    pager = build_pagination(total, page, 10)
    rows = query("SELECT * FROM messages" + where +
                 " ORDER BY status ASC, created_at DESC LIMIT ? OFFSET ?",
                 tuple(params) + (pager["per_page"], pager["offset"]))
    counts = {
        "all": scalar("SELECT COUNT(*) FROM messages"),
        "pending": scalar("SELECT COUNT(*) FROM messages WHERE status = 0"),
        "passed": scalar("SELECT COUNT(*) FROM messages WHERE status = 1"),
    }
    return render_template("admin/messages.html", messages=rows, pager=pager,
                           status=status, counts=counts)


@admin_bp.route("/messages/<int:mid>/review", methods=["POST"])
@admin_required
def message_review(mid):
    action = request.form.get("action")
    mapping = {"pass": 1, "hide": 2, "pending": 0}
    if action in mapping:
        execute("UPDATE messages SET status = ? WHERE id = ?", (mapping[action], mid))
        flash("留言状态已更新", "success")
    return redirect(request.referrer or url_for("admin.messages"))


@admin_bp.route("/messages/<int:mid>/reply", methods=["POST"])
@admin_required
def message_reply(mid):
    reply = (request.form.get("reply") or "").strip()
    if not reply:
        flash("回复内容不能为空", "warning")
    else:
        execute("UPDATE messages SET reply = ?, reply_at = ?, status = 1 WHERE id = ?",
                (reply, now_str(), mid))
        flash("回复成功", "success")
    return redirect(request.referrer or url_for("admin.messages"))


@admin_bp.route("/messages/<int:mid>/delete", methods=["POST"])
@admin_required
def message_delete(mid):
    execute("DELETE FROM messages WHERE id = ?", (mid,))
    flash("留言已删除", "success")
    return redirect(url_for("admin.messages"))


# ---------------------------------------------------------------------------
# 友情链接
# ---------------------------------------------------------------------------
@admin_bp.route("/links", methods=["GET", "POST"])
@permission_required("admin")
def links():
    if request.method == "POST":
        name = (request.form.get("name") or "").strip()
        url = (request.form.get("url") or "").strip()
        description = (request.form.get("description") or "").strip()
        sort_order = request.form.get("sort_order", 0, type=int)
        if not name or not url.startswith(("http://", "https://")):
            flash("名称不能为空，链接需以 http:// 或 https:// 开头", "warning")
        else:
            execute("INSERT INTO links (name, url, description, sort_order, is_active)"
                    " VALUES (?, ?, ?, ?, 1)", (name, url, description, sort_order))
            flash("友情链接已添加", "success")
    rows = query("SELECT * FROM links ORDER BY sort_order, id")
    return render_template("admin/links.html", links=rows)


@admin_bp.route("/links/<int:lid>/toggle", methods=["POST"])
@permission_required("admin")
def link_toggle(lid):
    row = query("SELECT is_active FROM links WHERE id = ?", (lid,), one=True)
    if row:
        execute("UPDATE links SET is_active = ? WHERE id = ?", (0 if row["is_active"] else 1, lid))
    return redirect(url_for("admin.links"))


@admin_bp.route("/links/<int:lid>/delete", methods=["POST"])
@permission_required("admin")
def link_delete(lid):
    execute("DELETE FROM links WHERE id = ?", (lid,))
    flash("链接已删除", "success")
    return redirect(url_for("admin.links"))


# ---------------------------------------------------------------------------
# 账号与上传
# ---------------------------------------------------------------------------
@admin_bp.route("/profile", methods=["GET", "POST"])
@admin_required
def profile():
    user = query("SELECT * FROM users WHERE id = ?", (session["user_id"],), one=True)
    if request.method == "POST":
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
            flash("密码修改成功", "success")
    logs = query("SELECT * FROM logs ORDER BY id DESC LIMIT 8")
    return render_template("admin/profile.html", user=user, logs=logs)


@admin_bp.route("/upload", methods=["POST"])
@admin_required
def upload():
    """富文本编辑器中的图片上传接口，返回 JSON。"""
    url = save_image(request.files.get("image"))
    if not url:
        return jsonify({"message": "仅支持 jpg、png、gif、webp 格式的图片"}), 400
    return jsonify({"url": url_for("static", filename=url)})
