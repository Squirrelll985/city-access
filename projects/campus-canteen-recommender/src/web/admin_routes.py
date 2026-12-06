# -*- coding: utf-8 -*-
from flask import Blueprint, flash, redirect, render_template, request, url_for

from auth import admin_required, get_current_user, hash_password, staff_required
from config import ROLE_ADMIN, ROLE_CANTEEN_MANAGER, ROLE_LABELS, ROLE_STUDENT
from database import execute, query_all, query_one

admin_bp = Blueprint("admin", __name__, url_prefix="/admin")


def _canteen_filter(user):
    if user["role"] == ROLE_CANTEEN_MANAGER:
        return user.get("canteen")
    return None


@admin_bp.route("/")
@staff_required
def dashboard():
    user = get_current_user()
    canteen = _canteen_filter(user)
    where = "WHERE status=1"
    args = []
    if canteen:
        where += " AND canteen=%s"
        args.append(canteen)
    dish_count = query_one(f"SELECT COUNT(*) AS c FROM dishes {where}", args)["c"]
    rating_where = ""
    rating_args = []
    if canteen:
        rating_where = "WHERE dish_id IN (SELECT dish_id FROM dishes WHERE canteen=%s)"
        rating_args = [canteen]
    rating_count = query_one(f"SELECT COUNT(*) AS c FROM ratings {rating_where}", rating_args)["c"]
    user_count = query_one("SELECT COUNT(*) AS c FROM sys_users WHERE status=1")["c"]
    student_count = query_one(
        "SELECT COUNT(*) AS c FROM sys_users WHERE status=1 AND role=%s", (ROLE_STUDENT,)
    )["c"]
    top_dishes = query_all(
        f"SELECT dish_id,name,canteen,month_sales,avg_score FROM dishes {where} "
        "ORDER BY month_sales DESC LIMIT 5",
        args,
    )
    return render_template(
        "admin/dashboard.html",
        user=user,
        dish_count=dish_count,
        rating_count=rating_count,
        user_count=user_count,
        student_count=student_count,
        top_dishes=top_dishes,
        role_labels=ROLE_LABELS,
    )


@admin_bp.route("/users")
@admin_required
def users_page():
    users = query_all(
        "SELECT id,username,role,display_name,linked_user_id,canteen,status,created_at "
        "FROM sys_users ORDER BY id"
    )
    return render_template(
        "admin/users.html", user=get_current_user(), users=users, role_labels=ROLE_LABELS,
    )


@admin_bp.route("/users/add", methods=["POST"])
@admin_required
def users_add():
    username = request.form.get("username", "").strip()
    password = request.form.get("password", "").strip()
    role = request.form.get("role", ROLE_STUDENT)
    display_name = request.form.get("display_name", "").strip() or username
    linked_user_id = request.form.get("linked_user_id", "").strip() or None
    canteen = request.form.get("canteen", "").strip() or None
    if not username or not password:
        flash("用户名和密码不能为空", "error")
        return redirect(url_for("admin.users_page"))
    if query_one("SELECT id FROM sys_users WHERE username=%s", (username,)):
        flash("用户名已存在", "error")
        return redirect(url_for("admin.users_page"))
    execute(
        "INSERT INTO sys_users (username,password_hash,role,display_name,linked_user_id,canteen,status) "
        "VALUES (%s,%s,%s,%s,%s,%s,1)",
        (username, hash_password(password), role, display_name, linked_user_id, canteen),
    )
    flash("用户创建成功", "success")
    return redirect(url_for("admin.users_page"))


@admin_bp.route("/users/<int:uid>/toggle", methods=["POST"])
@admin_required
def users_toggle(uid):
    user = query_one("SELECT id,status FROM sys_users WHERE id=%s", (uid,))
    if not user:
        flash("用户不存在", "error")
        return redirect(url_for("admin.users_page"))
    new_status = 0 if user["status"] else 1
    execute("UPDATE sys_users SET status=%s WHERE id=%s", (new_status, uid))
    flash("用户状态已更新", "success")
    return redirect(url_for("admin.users_page"))


@admin_bp.route("/users/<int:uid>/reset", methods=["POST"])
@admin_required
def users_reset(uid):
    password = request.form.get("password", "123456").strip()
    execute("UPDATE sys_users SET password_hash=%s WHERE id=%s", (hash_password(password), uid))
    flash("密码已重置", "success")
    return redirect(url_for("admin.users_page"))


@admin_bp.route("/dishes")
@staff_required
def dishes_page():
    user = get_current_user()
    canteen = _canteen_filter(user)
    kw = request.args.get("kw", "").strip()
    sql = "SELECT * FROM dishes WHERE 1=1"
    args = []
    if canteen:
        sql += " AND canteen=%s"
        args.append(canteen)
    if kw:
        sql += " AND (name LIKE %s OR category LIKE %s)"
        args.extend([f"%{kw}%", f"%{kw}%"])
    sql += " ORDER BY dish_id"
    dishes = query_all(sql, args)
    canteens = ["一食堂", "二食堂", "三食堂", "教工食堂", "清真食堂"]
    categories = ["小吃", "快餐", "汤粥", "米饭套餐", "面条", "饮品", "麻辣烫"]
    return render_template(
        "admin/dishes.html", user=user, dishes=dishes, kw=kw,
        canteens=canteens, categories=categories, role_labels=ROLE_LABELS,
    )


@admin_bp.route("/dishes/add", methods=["POST"])
@staff_required
def dishes_add():
    user = get_current_user()
    canteen = request.form.get("canteen", "").strip()
    if user["role"] == ROLE_CANTEEN_MANAGER:
        canteen = user["canteen"]
    execute(
        "INSERT INTO dishes (dish_id,name,canteen,category,price,calorie,protein,"
        "taste,nutrition,avg_score,month_sales,status) VALUES (%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,1)",
        (
            request.form.get("dish_id", "").strip(),
            request.form.get("name", "").strip(),
            canteen,
            request.form.get("category", "").strip(),
            float(request.form.get("price", 0)),
            int(request.form.get("calorie", 0)),
            int(request.form.get("protein", 0)),
            request.form.get("taste", "清淡"),
            request.form.get("nutrition", "均衡"),
            float(request.form.get("avg_score", 4.0)),
            int(request.form.get("month_sales", 0)),
        ),
    )
    flash("菜品添加成功", "success")
    return redirect(url_for("admin.dishes_page"))


@admin_bp.route("/dishes/<dish_id>/edit", methods=["POST"])
@staff_required
def dishes_edit(dish_id):
    user = get_current_user()
    dish = query_one("SELECT * FROM dishes WHERE dish_id=%s", (dish_id,))
    if not dish:
        flash("菜品不存在", "error")
        return redirect(url_for("admin.dishes_page"))
    if user["role"] == ROLE_CANTEEN_MANAGER and dish["canteen"] != user["canteen"]:
        flash("无权编辑其他食堂菜品", "error")
        return redirect(url_for("admin.dishes_page"))
    canteen = request.form.get("canteen", dish["canteen"])
    if user["role"] == ROLE_CANTEEN_MANAGER:
        canteen = user["canteen"]
    execute(
        "UPDATE dishes SET name=%s,canteen=%s,category=%s,price=%s,calorie=%s,protein=%s,"
        "taste=%s,nutrition=%s,avg_score=%s,month_sales=%s,status=%s WHERE dish_id=%s",
        (
            request.form.get("name", dish["name"]),
            canteen,
            request.form.get("category", dish["category"]),
            float(request.form.get("price", dish["price"])),
            int(request.form.get("calorie", dish["calorie"])),
            int(request.form.get("protein", dish["protein"])),
            request.form.get("taste", dish["taste"]),
            request.form.get("nutrition", dish["nutrition"]),
            float(request.form.get("avg_score", dish["avg_score"])),
            int(request.form.get("month_sales", dish["month_sales"])),
            int(request.form.get("status", dish["status"])),
            dish_id,
        ),
    )
    flash("菜品已更新", "success")
    return redirect(url_for("admin.dishes_page"))


@admin_bp.route("/dishes/<dish_id>/delete", methods=["POST"])
@staff_required
def dishes_delete(dish_id):
    user = get_current_user()
    dish = query_one("SELECT canteen FROM dishes WHERE dish_id=%s", (dish_id,))
    if not dish:
        flash("菜品不存在", "error")
        return redirect(url_for("admin.dishes_page"))
    if user["role"] == ROLE_CANTEEN_MANAGER and dish["canteen"] != user["canteen"]:
        flash("无权删除其他食堂菜品", "error")
        return redirect(url_for("admin.dishes_page"))
    execute("UPDATE dishes SET status=0 WHERE dish_id=%s", (dish_id,))
    flash("菜品已下架", "success")
    return redirect(url_for("admin.dishes_page"))


@admin_bp.route("/ratings")
@staff_required
def ratings_page():
    user = get_current_user()
    canteen = _canteen_filter(user)
    page = max(1, int(request.args.get("page", 1)))
    size = 20
    offset = (page - 1) * size
    if canteen:
        total = query_one(
            "SELECT COUNT(*) AS c FROM ratings r "
            "JOIN dishes d ON r.dish_id=d.dish_id WHERE d.canteen=%s",
            (canteen,),
        )["c"]
        rows = query_all(
            "SELECT r.id,r.user_id,r.dish_id,r.score,r.ts,d.name,d.canteen "
            "FROM ratings r JOIN dishes d ON r.dish_id=d.dish_id "
            "WHERE d.canteen=%s ORDER BY r.id DESC LIMIT %s OFFSET %s",
            (canteen, size, offset),
        )
    else:
        total = query_one("SELECT COUNT(*) AS c FROM ratings")["c"]
        rows = query_all(
            "SELECT r.id,r.user_id,r.dish_id,r.score,r.ts,d.name,d.canteen "
            "FROM ratings r JOIN dishes d ON r.dish_id=d.dish_id "
            "ORDER BY r.id DESC LIMIT %s OFFSET %s",
            (size, offset),
        )
    pages = max(1, (total + size - 1) // size)
    return render_template(
        "admin/ratings.html", user=user, ratings=rows, page=page, pages=pages,
        total=total, role_labels=ROLE_LABELS,
    )
