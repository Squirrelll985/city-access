"""公共工具函数：登录校验、权限控制、CSRF 防护、图片上传、分页。"""
import functools
import os
import uuid

from flask import (abort, current_app, flash, redirect, request, session,
                   url_for)
from PIL import Image, UnidentifiedImageError
from werkzeug.security import check_password_hash, generate_password_hash

from db import query


# --------------------------------------------------------------------------
# 登录与权限
# --------------------------------------------------------------------------
def login_required(view):
    """要求登录，未登录时跳转到登录页并记住来源地址。"""

    @functools.wraps(view)
    def wrapped(*args, **kwargs):
        if not session.get("user_id"):
            flash("请先登录后再进行该操作", "warning")
            return redirect(url_for("auth.login", next=request.path))
        return view(*args, **kwargs)

    return wrapped


def permission_required(*roles):
    """在登录基础上校验角色，例如 permission_required('admin')。"""

    def decorator(view):
        @functools.wraps(view)
        def wrapped(*args, **kwargs):
            if not session.get("user_id"):
                flash("请先登录后再进行该操作", "warning")
                return redirect(url_for("auth.login", next=request.path))
            if session.get("role") not in roles:
                abort(403)
            return view(*args, **kwargs)

        return wrapped

    return decorator


def verify_password(password, password_hash):
    return check_password_hash(password_hash, password)


def make_password_hash(password):
    return generate_password_hash(password, method="pbkdf2:sha256")


# --------------------------------------------------------------------------
# CSRF
# --------------------------------------------------------------------------
def get_csrf_token():
    if "csrf_token" not in session:
        session["csrf_token"] = uuid.uuid4().hex
    return session["csrf_token"]


def check_csrf():
    """对所有写操作校验令牌，防止跨站请求伪造。"""
    if request.method in ("POST", "PUT", "PATCH", "DELETE"):
        expected = session.get("csrf_token")
        supplied = request.form.get("csrf_token") or request.headers.get("X-CSRF-Token", "")
        if not expected or expected != supplied:
            abort(400, description="表单校验失败，请刷新页面后重新提交")


# --------------------------------------------------------------------------
# 上传
# --------------------------------------------------------------------------
def allowed_file(filename):
    if "." not in filename:
        return False
    ext = filename.rsplit(".", 1)[1].lower()
    return ext in current_app.config["ALLOWED_EXTENSIONS"]


def save_image(file_storage):
    """校验并保存上传图片，返回可访问的相对路径；不合法时返回 None。

    除扩展名白名单外，还通过 Pillow 实际解码校验文件内容，
    并统一转码为 JPEG，去除可能夹带的脚本代码。
    """
    if file_storage is None or not file_storage.filename:
        return None
    if not allowed_file(file_storage.filename):
        return None

    try:
        image = Image.open(file_storage.stream)
        image.load()
    except (UnidentifiedImageError, OSError):
        return None

    if image.mode in ("RGBA", "LA", "P"):
        image = image.convert("RGBA")
        background = Image.new("RGB", image.size, (255, 255, 255))
        background.paste(image, mask=image.split()[-1])
        image = background
    else:
        image = image.convert("RGB")

    if max(image.size) > 1600:
        image.thumbnail((1600, 1600))

    filename = uuid.uuid4().hex + ".jpg"
    folder = current_app.config["UPLOAD_FOLDER"]
    os.makedirs(folder, exist_ok=True)
    image.save(os.path.join(folder, filename), "JPEG", quality=88, optimize=True)
    return "uploads/" + filename


# --------------------------------------------------------------------------
# 分页与杂项
# --------------------------------------------------------------------------
def build_pagination(total, page, per_page):
    pages = max(1, (total + per_page - 1) // per_page)
    page = min(max(1, page), pages)
    return {
        "page": page,
        "per_page": per_page,
        "total": total,
        "pages": pages,
        "has_prev": page > 1,
        "has_next": page < pages,
        "offset": (page - 1) * per_page,
    }


def page_url(page):
    """在保留当前查询参数的前提下生成分页链接。"""
    args = request.args.to_dict(flat=True)
    args["page"] = page
    view_args = request.view_args or {}
    return url_for(request.endpoint, **dict(view_args, **args))


def load_current_user():
    uid = session.get("user_id")
    if not uid:
        return None
    return query("SELECT * FROM users WHERE id = ? AND status = 1", (uid,), one=True)


def log_action(user_id, action):
    """简单记录后台关键操作，便于审计。"""
    from db import execute
    from datetime import datetime

    execute(
        "INSERT INTO logs (user_id, action, created_at) VALUES (?, ?, ?)",
        (user_id, action, datetime.now().strftime("%Y-%m-%d %H:%M:%S")),
    )
