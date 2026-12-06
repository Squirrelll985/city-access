# -*- coding: utf-8 -*-
from functools import wraps

from flask import jsonify, redirect, request, session, url_for
from werkzeug.security import check_password_hash, generate_password_hash

from config import ROLE_ADMIN, ROLE_CANTEEN_MANAGER, ROLE_STUDENT
from database import query_one


def hash_password(password):
    return generate_password_hash(password)


def verify_password(password_hash, password):
    return check_password_hash(password_hash, password)


def get_current_user():
    uid = session.get("user_id")
    if not uid:
        return None
    return query_one(
        "SELECT id, username, role, display_name, linked_user_id, canteen, status "
        "FROM sys_users WHERE id=%s AND status=1",
        (uid,),
    )


def login_user(user):
    session.clear()
    session["user_id"] = user["id"]
    session["username"] = user["username"]
    session["role"] = user["role"]
    session["display_name"] = user["display_name"]
    session["linked_user_id"] = user.get("linked_user_id")
    session["canteen"] = user.get("canteen")


def logout_user():
    session.clear()


def login_required(view):
    @wraps(view)
    def wrapped(*args, **kwargs):
        if not get_current_user():
            if request.path.startswith("/api/"):
                return jsonify({"error": "未登录", "code": 401}), 401
            return redirect(url_for("login_page", next=request.path))
        return view(*args, **kwargs)

    return wrapped


def roles_required(*roles):
    def decorator(view):
        @wraps(view)
        def wrapped(*args, **kwargs):
            user = get_current_user()
            if not user:
                if request.path.startswith("/api/") or request.path.startswith("/admin/api/"):
                    return jsonify({"error": "未登录", "code": 401}), 401
                return redirect(url_for("login_page", next=request.path))
            if user["role"] not in roles:
                if request.path.startswith("/api/") or request.path.startswith("/admin/api/"):
                    return jsonify({"error": "权限不足", "code": 403}), 403
                return redirect(url_for("index"))
            return view(*args, **kwargs)

        return wrapped

    return decorator


def admin_required(view):
    return roles_required(ROLE_ADMIN)(view)


def staff_required(view):
    return roles_required(ROLE_ADMIN, ROLE_CANTEEN_MANAGER)(view)


def authenticate(username, password):
    user = query_one(
        "SELECT id, username, password_hash, role, display_name, linked_user_id, canteen, status "
        "FROM sys_users WHERE username=%s",
        (username,),
    )
    if not user or not user["status"]:
        return None
    if not verify_password(user["password_hash"], password):
        return None
    return user
