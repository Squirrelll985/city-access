from __future__ import annotations

import os
import secrets
import sqlite3
from datetime import datetime, timedelta
from functools import wraps
from pathlib import Path

from flask import (
    Flask,
    abort,
    flash,
    g,
    redirect,
    render_template,
    request,
    session,
    url_for,
)
from werkzeug.security import check_password_hash, generate_password_hash
from werkzeug.utils import secure_filename

BASE_DIR = Path(__file__).resolve().parent
DB_PATH = BASE_DIR / "data" / "campus_club.db"
UPLOAD_DIR = BASE_DIR / "static" / "uploads"
ACTIVITY_UPLOAD_DIR = UPLOAD_DIR / "activities"
AVATAR_UPLOAD_DIR = UPLOAD_DIR / "avatars"
ALLOWED_IMAGE_EXTENSIONS = {"png", "jpg", "jpeg", "webp", "gif"}

DEFAULT_ACTIVITY_COVERS = {
    "周末社区数字助老志愿服务": "images/activity-covers/volunteer.svg",
    "AI 海报设计工作坊": "images/activity-covers/ai-poster.svg",
    "城市夜景摄影采风": "images/activity-covers/photography.svg",
    "校园荧光夜跑": "images/activity-covers/night-run.svg",
    "商业数据可视化案例分享": "images/activity-covers/data-viz.svg",
    "校园绿色回收日": "images/activity-covers/recycle.svg",
    "Web 前端组件化分享会": "images/activity-covers/web-components.svg",
    "校园人像摄影交流": "images/activity-covers/portrait.svg",
}
CATEGORY_COVERS = {
    "公益实践": "images/activity-covers/volunteer.svg",
    "科技创新": "images/activity-covers/ai-poster.svg",
    "文化艺术": "images/activity-covers/photography.svg",
    "体育健康": "images/activity-covers/night-run.svg",
    "学术交流": "images/activity-covers/data-viz.svg",
}
DEFAULT_AVATARS = {
    "admin": "images/avatars/admin.svg",
    "student": "images/avatars/student.svg",
    "lihua": "images/avatars/lihua.svg",
    "wangrui": "images/avatars/wangrui.svg",
    "chenxi": "images/avatars/chenxi.svg",
}
_schema_ready = False

app = Flask(__name__)
app.config.update(
    SECRET_KEY=os.environ.get("SECRET_KEY") or secrets.token_hex(32),
    DATABASE=str(DB_PATH),
    MAX_CONTENT_LENGTH=8 * 1024 * 1024,
)


def now_text() -> str:
    return datetime.now().strftime("%Y-%m-%d %H:%M:%S")


def get_db() -> sqlite3.Connection:
    if "db" not in g:
        g.db = sqlite3.connect(app.config["DATABASE"])
        g.db.row_factory = sqlite3.Row
        g.db.execute("PRAGMA foreign_keys = ON")
    return g.db


@app.teardown_appcontext
def close_db(error=None):
    db = g.pop("db", None)
    if db is not None:
        db.close()


def query_one(sql: str, params=()):
    return get_db().execute(sql, params).fetchone()


def query_all(sql: str, params=()):
    return get_db().execute(sql, params).fetchall()


def execute(sql: str, params=()):
    db = get_db()
    cur = db.execute(sql, params)
    db.commit()
    return cur


def allowed_image(filename: str) -> bool:
    return "." in filename and filename.rsplit(".", 1)[1].lower() in ALLOWED_IMAGE_EXTENSIONS


def default_cover_for(category: str) -> str:
    return CATEGORY_COVERS.get(category, "images/activity-covers/web-components.svg")


def save_uploaded_image(file_storage, subfolder: str, prefix: str) -> str | None:
    if not file_storage or not getattr(file_storage, "filename", ""):
        return None
    if not allowed_image(file_storage.filename):
        raise ValueError("仅支持 PNG、JPG、JPEG、WEBP、GIF 图片。")
    ext = file_storage.filename.rsplit(".", 1)[1].lower()
    target_dir = ACTIVITY_UPLOAD_DIR if subfolder == "activities" else AVATAR_UPLOAD_DIR
    target_dir.mkdir(parents=True, exist_ok=True)
    filename = f"{secure_filename(prefix) or 'image'}_{secrets.token_hex(6)}.{ext}"
    file_storage.save(target_dir / filename)
    return f"uploads/{subfolder}/{filename}"


def delete_uploaded_file(relative_path: str | None):
    if not relative_path or not relative_path.startswith("uploads/"):
        return
    try:
        target = (BASE_DIR / "static" / relative_path).resolve()
        static_root = (BASE_DIR / "static").resolve()
        if static_root in target.parents and target.exists():
            target.unlink()
    except OSError:
        pass


def ensure_schema():
    global _schema_ready
    if _schema_ready:
        return
    db = get_db()
    user_cols = {row[1] for row in db.execute("PRAGMA table_info(users)").fetchall()}
    activity_cols = {row[1] for row in db.execute("PRAGMA table_info(activities)").fetchall()}
    if "avatar" not in user_cols:
        db.execute("ALTER TABLE users ADD COLUMN avatar TEXT")
    if "cover_image" not in activity_cols:
        db.execute("ALTER TABLE activities ADD COLUMN cover_image TEXT")
    for username, avatar in DEFAULT_AVATARS.items():
        db.execute("UPDATE users SET avatar=COALESCE(NULLIF(avatar,''), ?) WHERE username=?", (avatar, username))
    for title, cover in DEFAULT_ACTIVITY_COVERS.items():
        db.execute("UPDATE activities SET cover_image=COALESCE(NULLIF(cover_image,''), ?) WHERE title=?", (cover, title))
    db.commit()
    ACTIVITY_UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
    AVATAR_UPLOAD_DIR.mkdir(parents=True, exist_ok=True)
    _schema_ready = True


def log_action(action: str, detail: str = ""):
    if session.get("user_id"):
        execute(
            "INSERT INTO operation_logs(user_id, action, detail, created_at) VALUES (?, ?, ?, ?)",
            (session["user_id"], action, detail[:500], now_text()),
        )


def login_required(view):
    @wraps(view)
    def wrapped(*args, **kwargs):
        if not session.get("user_id"):
            flash("请先登录系统。", "warning")
            return redirect(url_for("login", next=request.path))
        return view(*args, **kwargs)

    return wrapped


def admin_required(view):
    @wraps(view)
    @login_required
    def wrapped(*args, **kwargs):
        if session.get("role") != "admin":
            flash("该功能仅管理员可用。", "danger")
            return redirect(url_for("dashboard"))
        return view(*args, **kwargs)

    return wrapped


@app.context_processor
def inject_globals():
    user = None
    if session.get("user_id"):
        user = query_one("SELECT * FROM users WHERE id = ?", (session["user_id"],))
    return {
        "current_user": user,
        "current_year": datetime.now().year,
    }


def init_db(force=False):
    DB_PATH.parent.mkdir(parents=True, exist_ok=True)
    if DB_PATH.exists() and not force:
        return
    if DB_PATH.exists():
        DB_PATH.unlink()

    conn = sqlite3.connect(DB_PATH)
    conn.execute("PRAGMA foreign_keys = ON")
    conn.executescript(
        """
        CREATE TABLE users (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            username TEXT UNIQUE NOT NULL,
            password_hash TEXT NOT NULL,
            real_name TEXT NOT NULL,
            student_no TEXT UNIQUE,
            role TEXT NOT NULL DEFAULT 'student' CHECK(role IN ('admin','student')),
            college TEXT,
            phone TEXT,
            avatar TEXT,
            created_at TEXT NOT NULL
        );

        CREATE TABLE clubs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            name TEXT UNIQUE NOT NULL,
            category TEXT NOT NULL,
            description TEXT,
            leader TEXT,
            member_count INTEGER NOT NULL DEFAULT 0,
            status TEXT NOT NULL DEFAULT '正常' CHECK(status IN ('正常','筹备','暂停')),
            created_at TEXT NOT NULL
        );

        CREATE TABLE activities (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            club_id INTEGER NOT NULL,
            title TEXT NOT NULL,
            category TEXT NOT NULL,
            location TEXT NOT NULL,
            start_time TEXT NOT NULL,
            end_time TEXT NOT NULL,
            capacity INTEGER NOT NULL DEFAULT 30,
            credit REAL NOT NULL DEFAULT 1.0,
            status TEXT NOT NULL DEFAULT '报名中' CHECK(status IN ('草稿','报名中','已满员','已结束','已取消')),
            description TEXT,
            cover_image TEXT,
            created_by INTEGER NOT NULL,
            created_at TEXT NOT NULL,
            FOREIGN KEY(club_id) REFERENCES clubs(id) ON DELETE RESTRICT,
            FOREIGN KEY(created_by) REFERENCES users(id) ON DELETE RESTRICT
        );

        CREATE TABLE registrations (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            activity_id INTEGER NOT NULL,
            user_id INTEGER NOT NULL,
            status TEXT NOT NULL DEFAULT '已报名' CHECK(status IN ('已报名','已签到','已取消')),
            checkin_code TEXT,
            registered_at TEXT NOT NULL,
            checkin_at TEXT,
            UNIQUE(activity_id, user_id),
            FOREIGN KEY(activity_id) REFERENCES activities(id) ON DELETE CASCADE,
            FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
        );

        CREATE TABLE feedback (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            activity_id INTEGER NOT NULL,
            user_id INTEGER NOT NULL,
            rating INTEGER NOT NULL CHECK(rating BETWEEN 1 AND 5),
            content TEXT,
            created_at TEXT NOT NULL,
            UNIQUE(activity_id, user_id),
            FOREIGN KEY(activity_id) REFERENCES activities(id) ON DELETE CASCADE,
            FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
        );

        CREATE TABLE notices (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            title TEXT NOT NULL,
            content TEXT NOT NULL,
            level TEXT NOT NULL DEFAULT '普通' CHECK(level IN ('普通','重要','紧急')),
            published_by INTEGER NOT NULL,
            created_at TEXT NOT NULL,
            FOREIGN KEY(published_by) REFERENCES users(id) ON DELETE RESTRICT
        );

        CREATE TABLE operation_logs (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            user_id INTEGER NOT NULL,
            action TEXT NOT NULL,
            detail TEXT,
            created_at TEXT NOT NULL,
            FOREIGN KEY(user_id) REFERENCES users(id) ON DELETE CASCADE
        );
        """
    )

    users = [
        ("admin", "admin123", "系统管理员", "A0001", "admin", "管理学院", ""),
        ("student", "student123", "张同学", "20260001", "student", "管理学院", ""),
        ("lihua", "student123", "李华", "20260002", "student", "计算机学院", ""),
        ("wangrui", "student123", "王睿", "20260003", "student", "经济学院", ""),
        ("chenxi", "student123", "陈曦", "20260004", "student", "外国语学院", ""),
    ]
    for username, pwd, real_name, sno, role, college, phone in users:
        conn.execute(
            """INSERT INTO users(username, password_hash, real_name, student_no, role, college, phone, avatar, created_at)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            (username, generate_password_hash(pwd), real_name, sno, role, college, phone, DEFAULT_AVATARS.get(username), now_text()),
        )

    clubs = [
        ("青禾志愿服务协会", "公益实践", "组织校园公益、社区服务、环保宣传等志愿活动。", "周老师", 128, "正常"),
        ("数字创意社", "科技创新", "面向设计、前端开发与数字媒体爱好者开展作品共创。", "刘老师", 96, "正常"),
        ("拾光摄影社", "文化艺术", "通过主题采风、摄影展览和后期分享提升视觉表达能力。", "郑老师", 82, "正常"),
        ("校园跑团", "体育健康", "组织晨跑、校园定向和趣味运动，倡导健康生活方式。", "何老师", 143, "正常"),
        ("商业案例研习社", "学术交流", "围绕商业案例、创新创业和数据分析开展学习交流。", "赵老师", 75, "正常"),
    ]
    for row in clubs:
        conn.execute(
            "INSERT INTO clubs(name, category, description, leader, member_count, status, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)",
            (*row, now_text()),
        )

    admin_id = conn.execute("SELECT id FROM users WHERE username='admin'").fetchone()[0]
    base = datetime.now().replace(minute=0, second=0, microsecond=0)
    activities = [
        (1, "周末社区数字助老志愿服务", "公益实践", "洪山区珞南街社区服务中心", base + timedelta(days=2, hours=3), base + timedelta(days=2, hours=6), 45, 2.0, "报名中", "面向社区老年人开展智能手机使用、线上挂号、防诈骗知识讲解。"),
        (2, "AI 海报设计工作坊", "科技创新", "大学生活动中心 A302", base + timedelta(days=4, hours=6), base + timedelta(days=4, hours=8), 36, 1.5, "报名中", "使用常见设计工具完成校园主题海报，包含创意拆解、版式与实操。"),
        (3, "城市夜景摄影采风", "文化艺术", "东湖听涛景区集合", base + timedelta(days=5, hours=8), base + timedelta(days=5, hours=11), 30, 1.0, "报名中", "练习夜景曝光、构图与手机/相机低光拍摄技巧。"),
        (4, "校园荧光夜跑", "体育健康", "南湖田径场", base + timedelta(days=7, hours=7), base + timedelta(days=7, hours=9), 120, 1.0, "报名中", "5 公里校园夜跑，设置补给点与趣味打卡点。"),
        (5, "商业数据可视化案例分享", "学术交流", "管理学院 401", base + timedelta(days=3, hours=5), base + timedelta(days=3, hours=7), 60, 1.5, "报名中", "从业务问题到指标体系，展示如何用图表讲清楚一份经营分析。"),
        (1, "校园绿色回收日", "公益实践", "北湖学生社区广场", base - timedelta(days=8), base - timedelta(days=8) + timedelta(hours=3), 80, 2.0, "已结束", "设置纸类、塑料、废旧电池分类回收点，并开展环保知识宣传。"),
        (2, "Web 前端组件化分享会", "科技创新", "鉴湖主教学楼 210", base - timedelta(days=15), base - timedelta(days=15) + timedelta(hours=2), 50, 1.0, "已结束", "围绕组件化、状态管理和响应式布局进行案例分享。"),
        (3, "校园人像摄影交流", "文化艺术", "南湖图书馆前", base - timedelta(days=21), base - timedelta(days=21) + timedelta(hours=2), 40, 1.0, "已结束", "人像构图、自然光与后期基础。"),
    ]
    for club_id, title, category, location, st, et, cap, credit, status, desc in activities:
        conn.execute(
            """INSERT INTO activities(club_id,title,category,location,start_time,end_time,capacity,credit,status,description,cover_image,created_by,created_at)
               VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""",
            (club_id, title, category, location, st.strftime("%Y-%m-%d %H:%M:%S"), et.strftime("%Y-%m-%d %H:%M:%S"), cap, credit, status, desc, DEFAULT_ACTIVITY_COVERS.get(title), admin_id, now_text()),
        )

    # Seed registrations to make dashboard/report data meaningful.
    student_ids = [r[0] for r in conn.execute("SELECT id FROM users WHERE role='student'").fetchall()]
    activity_ids = [r[0] for r in conn.execute("SELECT id FROM activities").fetchall()]
    for i, aid in enumerate(activity_ids):
        for uid in student_ids[: (i % len(student_ids)) + 1]:
            status = "已签到" if aid >= 6 else "已报名"
            checkin_at = now_text() if status == "已签到" else None
            try:
                conn.execute(
                    "INSERT INTO registrations(activity_id,user_id,status,checkin_code,registered_at,checkin_at) VALUES (?,?,?,?,?,?)",
                    (aid, uid, status, secrets.token_hex(2).upper(), (base - timedelta(days=i+1)).strftime("%Y-%m-%d %H:%M:%S"), checkin_at),
                )
            except sqlite3.IntegrityError:
                pass

    feedback_seed = [
        (6, student_ids[0], 5, "组织顺畅，任务分工清晰，参与感很好。"),
        (6, student_ids[1], 4, "环保主题很有意义，希望下次增加更多互动。"),
        (7, student_ids[0], 5, "案例实用，演示节奏比较清楚。"),
        (8, student_ids[0], 4, "拍摄地点和指导都不错。"),
    ]
    for aid, uid, rating, content in feedback_seed:
        conn.execute(
            "INSERT OR IGNORE INTO feedback(activity_id,user_id,rating,content,created_at) VALUES (?,?,?,?,?)",
            (aid, uid, rating, content, now_text()),
        )

    notices = [
        ("2026 秋季学期社团活动报名说明", "活动报名采用实名制，请确认学号、学院和手机号信息准确。报名后如无法参加，请提前取消。", "重要"),
        ("活动签到规则更新", "参加者需在活动现场完成签到，签到后方可计入活动参与统计。", "普通"),
        ("志愿服务类活动安全提示", "校外志愿服务请听从带队人员安排，注意往返交通与个人财物安全。", "普通"),
    ]
    for title, content, level in notices:
        conn.execute(
            "INSERT INTO notices(title,content,level,published_by,created_at) VALUES (?,?,?,?,?)",
            (title, content, level, admin_id, now_text()),
        )

    conn.commit()
    conn.close()


@app.before_request
def ensure_database():
    if not DB_PATH.exists():
        init_db(force=False)
    ensure_schema()


@app.route("/")
def index():
    if session.get("user_id"):
        return redirect(url_for("dashboard"))
    return redirect(url_for("login"))


@app.route("/login", methods=["GET", "POST"])
def login():
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")
        user = query_one("SELECT * FROM users WHERE username = ?", (username,))
        if not user or not check_password_hash(user["password_hash"], password):
            flash("账号或密码错误，请重新输入。", "danger")
        else:
            session.clear()
            session["user_id"] = user["id"]
            session["role"] = user["role"]
            log_action("登录系统", f"账号：{username}")
            flash(f"欢迎回来，{user['real_name']}。", "success")
            return redirect(request.args.get("next") or url_for("dashboard"))
    return render_template("login.html")


@app.route("/register", methods=["GET", "POST"])
def register():
    if request.method == "POST":
        username = request.form.get("username", "").strip()
        password = request.form.get("password", "")
        real_name = request.form.get("real_name", "").strip()
        student_no = request.form.get("student_no", "").strip()
        college = request.form.get("college", "").strip()
        phone = request.form.get("phone", "").strip()
        if not all([username, password, real_name, student_no]):
            flash("用户名、密码、姓名和学号不能为空。", "warning")
        elif len(password) < 6:
            flash("密码长度至少为 6 位。", "warning")
        else:
            try:
                execute(
                    """INSERT INTO users(username,password_hash,real_name,student_no,role,college,phone,created_at)
                       VALUES (?,?,?,?, 'student', ?, ?, ?)""",
                    (username, generate_password_hash(password), real_name, student_no, college, phone, now_text()),
                )
                flash("注册成功，请使用新账号登录。", "success")
                return redirect(url_for("login"))
            except sqlite3.IntegrityError:
                flash("用户名或学号已存在。", "danger")
    return render_template("register.html")


@app.route("/logout")
@login_required
def logout():
    log_action("退出系统")
    session.clear()
    flash("已安全退出。", "info")
    return redirect(url_for("login"))


@app.route("/dashboard")
@login_required
def dashboard():
    user_id = session["user_id"]
    totals = {
        "clubs": query_one("SELECT COUNT(*) c FROM clubs WHERE status='正常'")["c"],
        "activities": query_one("SELECT COUNT(*) c FROM activities")["c"],
        "open": query_one("SELECT COUNT(*) c FROM activities WHERE status='报名中'")["c"],
        "registrations": query_one("SELECT COUNT(*) c FROM registrations WHERE status!='已取消'")["c"],
    }
    my = {
        "joined": query_one(
            "SELECT COUNT(*) c FROM registrations WHERE user_id=? AND status!='已取消'", (user_id,)
        )["c"],
        "checked": query_one(
            "SELECT COUNT(*) c FROM registrations WHERE user_id=? AND status='已签到'", (user_id,)
        )["c"],
        "credit": query_one(
            """SELECT COALESCE(SUM(a.credit),0) c
               FROM registrations r JOIN activities a ON a.id=r.activity_id
               WHERE r.user_id=? AND r.status='已签到'""",
            (user_id,),
        )["c"],
    }
    upcoming = query_all(
        """SELECT a.*, c.name club_name,
                  (SELECT COUNT(*) FROM registrations r WHERE r.activity_id=a.id AND r.status!='已取消') reg_count,
                  (SELECT status FROM registrations r WHERE r.activity_id=a.id AND r.user_id=?) my_status
           FROM activities a JOIN clubs c ON c.id=a.club_id
           WHERE a.status='报名中'
           ORDER BY a.start_time ASC LIMIT 5""",
        (user_id,),
    )
    notices = query_all(
        """SELECT n.*, u.real_name publisher FROM notices n JOIN users u ON u.id=n.published_by
           ORDER BY n.created_at DESC LIMIT 4"""
    )
    categories = [dict(r) for r in query_all(
        """SELECT category, COUNT(*) value FROM activities GROUP BY category ORDER BY value DESC"""
    )]
    return render_template(
        "dashboard.html",
        totals=totals,
        my=my,
        upcoming=upcoming,
        notices=notices,
        categories=categories,
    )


@app.route("/activities")
@login_required
def activities():
    q = request.args.get("q", "").strip()
    category = request.args.get("category", "").strip()
    status = request.args.get("status", "").strip()
    params = [session["user_id"]]
    where = ["1=1"]
    if q:
        where.append("(a.title LIKE ? OR a.location LIKE ? OR c.name LIKE ?)")
        like = f"%{q}%"
        params.extend([like, like, like])
    if category:
        where.append("a.category = ?")
        params.append(category)
    if status:
        where.append("a.status = ?")
        params.append(status)
    rows = query_all(
        f"""SELECT a.*, c.name club_name,
                    (SELECT COUNT(*) FROM registrations r WHERE r.activity_id=a.id AND r.status!='已取消') reg_count,
                    (SELECT status FROM registrations r WHERE r.activity_id=a.id AND r.user_id=?) my_status
             FROM activities a JOIN clubs c ON c.id=a.club_id
             WHERE {' AND '.join(where)}
             ORDER BY CASE a.status WHEN '报名中' THEN 0 WHEN '已满员' THEN 1 WHEN '草稿' THEN 2 ELSE 3 END,
                      a.start_time DESC""",
        tuple(params),
    )
    cats = query_all("SELECT DISTINCT category FROM activities ORDER BY category")
    return render_template("activities.html", activities=rows, categories=cats, q=q, selected_category=category, selected_status=status)


@app.route("/activity/<int:activity_id>")
@login_required
def activity_detail(activity_id):
    row = query_one(
        """SELECT a.*, c.name club_name, c.description club_description, u.real_name creator,
                  (SELECT COUNT(*) FROM registrations r WHERE r.activity_id=a.id AND r.status!='已取消') reg_count,
                  (SELECT ROUND(AVG(rating),1) FROM feedback f WHERE f.activity_id=a.id) avg_rating
           FROM activities a JOIN clubs c ON c.id=a.club_id JOIN users u ON u.id=a.created_by
           WHERE a.id=?""",
        (activity_id,),
    )
    if not row:
        abort(404)
    my_reg = query_one(
        "SELECT * FROM registrations WHERE activity_id=? AND user_id=?",
        (activity_id, session["user_id"]),
    )
    my_feedback = query_one(
        "SELECT * FROM feedback WHERE activity_id=? AND user_id=?",
        (activity_id, session["user_id"]),
    )
    feedbacks = query_all(
        """SELECT f.*, u.real_name FROM feedback f JOIN users u ON u.id=f.user_id
           WHERE f.activity_id=? ORDER BY f.created_at DESC LIMIT 8""",
        (activity_id,),
    )
    registrations = []
    if session["role"] == "admin":
        registrations = query_all(
            """SELECT r.*,u.real_name,u.student_no,u.college FROM registrations r JOIN users u ON u.id=r.user_id
               WHERE r.activity_id=? ORDER BY r.registered_at DESC""",
            (activity_id,),
        )
    return render_template(
        "activity_detail.html",
        activity=row,
        my_reg=my_reg,
        my_feedback=my_feedback,
        feedbacks=feedbacks,
        registrations=registrations,
    )


@app.post("/activity/<int:activity_id>/register")
@login_required
def activity_register(activity_id):
    activity = query_one("SELECT * FROM activities WHERE id=?", (activity_id,))
    if not activity or activity["status"] != "报名中":
        flash("当前活动不可报名。", "warning")
        return redirect(url_for("activities"))
    count = query_one(
        "SELECT COUNT(*) c FROM registrations WHERE activity_id=? AND status!='已取消'", (activity_id,)
    )["c"]
    if count >= activity["capacity"]:
        execute("UPDATE activities SET status='已满员' WHERE id=?", (activity_id,))
        flash("活动名额已满。", "warning")
        return redirect(url_for("activity_detail", activity_id=activity_id))
    existing = query_one(
        "SELECT * FROM registrations WHERE activity_id=? AND user_id=?",
        (activity_id, session["user_id"]),
    )
    if existing and existing["status"] != "已取消":
        flash("你已经报名该活动。", "info")
    elif existing:
        execute(
            "UPDATE registrations SET status='已报名', checkin_code=?, registered_at=?, checkin_at=NULL WHERE id=?",
            (secrets.token_hex(2).upper(), now_text(), existing["id"]),
        )
        log_action("重新报名活动", activity["title"])
        flash("报名成功。", "success")
    else:
        execute(
            "INSERT INTO registrations(activity_id,user_id,status,checkin_code,registered_at) VALUES (?,?,'已报名',?,?)",
            (activity_id, session["user_id"], secrets.token_hex(2).upper(), now_text()),
        )
        log_action("报名活动", activity["title"])
        flash("报名成功。", "success")
    return redirect(url_for("activity_detail", activity_id=activity_id))


@app.post("/activity/<int:activity_id>/cancel")
@login_required
def activity_cancel(activity_id):
    reg = query_one(
        "SELECT * FROM registrations WHERE activity_id=? AND user_id=?",
        (activity_id, session["user_id"]),
    )
    if reg and reg["status"] == "已报名":
        execute("UPDATE registrations SET status='已取消' WHERE id=?", (reg["id"],))
        activity = query_one("SELECT title,status FROM activities WHERE id=?", (activity_id,))
        if activity and activity["status"] == "已满员":
            execute("UPDATE activities SET status='报名中' WHERE id=?", (activity_id,))
        log_action("取消报名", activity["title"] if activity else str(activity_id))
        flash("已取消报名。", "info")
    else:
        flash("当前报名状态无法取消。", "warning")
    return redirect(url_for("activity_detail", activity_id=activity_id))


@app.post("/activity/<int:activity_id>/checkin")
@login_required
def activity_checkin(activity_id):
    code = request.form.get("code", "").strip().upper()
    reg = query_one(
        "SELECT r.*,a.title FROM registrations r JOIN activities a ON a.id=r.activity_id WHERE r.activity_id=? AND r.user_id=?",
        (activity_id, session["user_id"]),
    )
    if not reg or reg["status"] == "已取消":
        flash("你尚未报名该活动。", "warning")
    elif reg["status"] == "已签到":
        flash("你已经完成签到。", "info")
    elif code != reg["checkin_code"]:
        flash("签到码不正确。演示环境可在活动详情页查看个人签到码。", "danger")
    else:
        execute("UPDATE registrations SET status='已签到', checkin_at=? WHERE id=?", (now_text(), reg["id"]))
        log_action("活动签到", reg["title"])
        flash("签到成功，活动参与记录已更新。", "success")
    return redirect(url_for("activity_detail", activity_id=activity_id))


@app.post("/activity/<int:activity_id>/feedback")
@login_required
def submit_feedback(activity_id):
    rating = request.form.get("rating", type=int)
    content = request.form.get("content", "").strip()
    reg = query_one(
        "SELECT * FROM registrations WHERE activity_id=? AND user_id=? AND status='已签到'",
        (activity_id, session["user_id"]),
    )
    if not reg:
        flash("仅已签到的参与者可以提交评价。", "warning")
    elif rating not in {1, 2, 3, 4, 5}:
        flash("请选择 1-5 星评分。", "warning")
    else:
        execute(
            """INSERT INTO feedback(activity_id,user_id,rating,content,created_at) VALUES (?,?,?,?,?)
               ON CONFLICT(activity_id,user_id) DO UPDATE SET rating=excluded.rating,content=excluded.content,created_at=excluded.created_at""",
            (activity_id, session["user_id"], rating, content, now_text()),
        )
        log_action("提交活动评价", f"activity_id={activity_id}, rating={rating}")
        flash("评价已保存。", "success")
    return redirect(url_for("activity_detail", activity_id=activity_id))


@app.route("/clubs")
@login_required
def clubs():
    q = request.args.get("q", "").strip()
    category = request.args.get("category", "").strip()
    status = request.args.get("status", "").strip()
    params = []
    where = []
    if q:
        where.append("(c.name LIKE ? OR c.category LIKE ? OR c.leader LIKE ?)")
        like = f"%{q}%"
        params.extend([like, like, like])
    if category:
        where.append("c.category = ?")
        params.append(category)
    if status:
        where.append("c.status = ?")
        params.append(status)
    where_sql = ("WHERE " + " AND ".join(where)) if where else ""
    rows = query_all(
        f"""SELECT c.*,
                   (SELECT COUNT(*) FROM activities a WHERE a.club_id=c.id) activity_count,
                   (SELECT COUNT(*) FROM registrations r JOIN activities a ON a.id=r.activity_id WHERE a.club_id=c.id AND r.status!='已取消') join_count
            FROM clubs c {where_sql}
            ORDER BY CASE c.status WHEN '正常' THEN 0 WHEN '筹备' THEN 1 ELSE 2 END, c.member_count DESC""",
        tuple(params),
    )
    cats = query_all("SELECT DISTINCT category FROM clubs ORDER BY category")
    summary = query_one(
        """SELECT COUNT(*) total,
                  COUNT(CASE WHEN status='正常' THEN 1 END) normal,
                  COUNT(CASE WHEN status='筹备' THEN 1 END) preparing,
                  COUNT(CASE WHEN status='暂停' THEN 1 END) paused,
                  COALESCE(SUM(member_count),0) members,
                  (SELECT COUNT(*) FROM activities) activities
           FROM clubs"""
    )
    return render_template(
        "clubs.html",
        clubs=rows,
        q=q,
        categories=cats,
        selected_category=category,
        selected_status=status,
        summary=summary,
    )


@app.route("/notices")
@login_required
def notices():
    rows = query_all(
        """SELECT n.*,u.real_name publisher FROM notices n JOIN users u ON u.id=n.published_by
           ORDER BY CASE n.level WHEN '紧急' THEN 0 WHEN '重要' THEN 1 ELSE 2 END, n.created_at DESC"""
    )
    return render_template("notices.html", notices=rows)


@app.route("/reports")
@login_required
def reports():
    overview = {
        "users": query_one("SELECT COUNT(*) c FROM users WHERE role='student'")["c"],
        "clubs": query_one("SELECT COUNT(*) c FROM clubs")["c"],
        "activities": query_one("SELECT COUNT(*) c FROM activities")["c"],
        "registrations": query_one("SELECT COUNT(*) c FROM registrations WHERE status!='已取消'")["c"],
        "checkins": query_one("SELECT COUNT(*) c FROM registrations WHERE status='已签到'")["c"],
        "avg_rating": query_one("SELECT ROUND(COALESCE(AVG(rating),0),1) c FROM feedback")["c"],
    }
    category_stats = query_all(
        """SELECT a.category label, COUNT(DISTINCT a.id) activities,
                  COUNT(CASE WHEN r.status!='已取消' THEN 1 END) registrations
           FROM activities a LEFT JOIN registrations r ON r.activity_id=a.id
           GROUP BY a.category ORDER BY registrations DESC"""
    )
    popularity = [dict(r) for r in query_all(
        """SELECT a.title label, COUNT(r.id) value
           FROM activities a LEFT JOIN registrations r ON r.activity_id=a.id AND r.status!='已取消'
           GROUP BY a.id ORDER BY value DESC, a.start_time DESC LIMIT 6"""
    )]
    trend = [dict(r) for r in query_all(
        """SELECT substr(registered_at,1,10) day, COUNT(*) value
           FROM registrations WHERE status!='已取消'
           GROUP BY day ORDER BY day ASC LIMIT 14"""
    )]
    club_stats = query_all(
        """SELECT c.name label,
                  COUNT(DISTINCT a.id) activities,
                  COUNT(CASE WHEN r.status!='已取消' THEN 1 END) registrations
           FROM clubs c LEFT JOIN activities a ON a.club_id=c.id
           LEFT JOIN registrations r ON r.activity_id=a.id
           GROUP BY c.id ORDER BY registrations DESC"""
    )
    return render_template(
        "reports.html",
        overview=overview,
        category_stats=category_stats,
        popularity=popularity,
        trend=trend,
        club_stats=club_stats,
    )


@app.route("/profile", methods=["GET", "POST"])
@login_required
def profile():
    user = query_one("SELECT * FROM users WHERE id=?", (session["user_id"],))
    if request.method == "POST":
        real_name = request.form.get("real_name", "").strip()
        college = request.form.get("college", "").strip()
        phone = request.form.get("phone", "").strip()
        password = request.form.get("password", "")
        avatar_path = user["avatar"]
        avatar_file = request.files.get("avatar")
        if not real_name:
            flash("姓名不能为空。", "warning")
        else:
            if avatar_file and avatar_file.filename:
                try:
                    new_avatar = save_uploaded_image(avatar_file, "avatars", f"user_{session['user_id']}")
                    delete_uploaded_file(avatar_path)
                    avatar_path = new_avatar
                except ValueError as exc:
                    flash(str(exc), "danger")
                    return redirect(url_for("profile"))
            execute(
                "UPDATE users SET real_name=?,college=?,phone=?,avatar=? WHERE id=?",
                (real_name, college, phone, avatar_path, session["user_id"]),
            )
            if password:
                if len(password) < 6:
                    flash("新密码长度至少为 6 位，其他资料已保存。", "warning")
                else:
                    execute(
                        "UPDATE users SET password_hash=? WHERE id=?",
                        (generate_password_hash(password), session["user_id"]),
                    )
                    flash("资料、头像与密码已更新。", "success")
            else:
                flash("个人资料已更新。", "success")
            log_action("修改个人资料")
            return redirect(url_for("profile"))
    my_stats = query_one(
        """SELECT COUNT(CASE WHEN status!='已取消' THEN 1 END) joined,
                  COUNT(CASE WHEN status='已签到' THEN 1 END) checked
           FROM registrations WHERE user_id=?""",
        (session["user_id"],),
    )
    return render_template("profile.html", user=user, my_stats=my_stats)


@app.route("/admin/activities/new", methods=["GET", "POST"])
@admin_required
def activity_new():
    clubs = query_all("SELECT * FROM clubs WHERE status!='暂停' ORDER BY name")
    if request.method == "POST":
        try:
            club_id = int(request.form["club_id"])
            title = request.form["title"].strip()
            category = request.form["category"].strip()
            location = request.form["location"].strip()
            start_time = request.form["start_time"].replace("T", " ") + ":00"
            end_time = request.form["end_time"].replace("T", " ") + ":00"
            capacity = max(1, int(request.form["capacity"]))
            credit = max(0, float(request.form["credit"]))
            status = request.form["status"]
            description = request.form.get("description", "").strip()
        except (ValueError, KeyError):
            flash("请检查表单数据。", "danger")
            return render_template("activity_form.html", clubs=clubs, activity=None)
        if not all([title, category, location]):
            flash("活动名称、类型、地点不能为空。", "warning")
        elif end_time <= start_time:
            flash("结束时间必须晚于开始时间。", "warning")
        else:
            cover_image = default_cover_for(category)
            cover_file = request.files.get("cover_image")
            if cover_file and cover_file.filename:
                try:
                    cover_image = save_uploaded_image(cover_file, "activities", "activity") or cover_image
                except ValueError as exc:
                    flash(str(exc), "danger")
                    return render_template("activity_form.html", clubs=clubs, activity=None)
            cur = execute(
                """INSERT INTO activities(club_id,title,category,location,start_time,end_time,capacity,credit,status,description,cover_image,created_by,created_at)
                   VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)""",
                (club_id, title, category, location, start_time, end_time, capacity, credit, status, description, cover_image, session["user_id"], now_text()),
            )
            log_action("新建活动", title)
            flash("活动已创建，封面已同步上架。", "success")
            return redirect(url_for("activity_detail", activity_id=cur.lastrowid))
    return render_template("activity_form.html", clubs=clubs, activity=None)


@app.route("/admin/activity/<int:activity_id>/edit", methods=["GET", "POST"])
@admin_required
def activity_edit(activity_id):
    activity = query_one("SELECT * FROM activities WHERE id=?", (activity_id,))
    if not activity:
        abort(404)
    clubs = query_all("SELECT * FROM clubs ORDER BY name")
    if request.method == "POST":
        try:
            club_id = int(request.form["club_id"])
            title = request.form["title"].strip()
            category = request.form["category"].strip()
            location = request.form["location"].strip()
            start_time = request.form["start_time"].replace("T", " ") + ("" if len(request.form["start_time"]) > 16 else ":00")
            end_time = request.form["end_time"].replace("T", " ") + ("" if len(request.form["end_time"]) > 16 else ":00")
            capacity = max(1, int(request.form["capacity"]))
            credit = max(0, float(request.form["credit"]))
            status = request.form["status"]
            description = request.form.get("description", "").strip()
        except (ValueError, KeyError):
            flash("请检查表单数据。", "danger")
            return redirect(request.url)
        cover_image = activity["cover_image"] or default_cover_for(category)
        if request.form.get("remove_cover") == "1":
            delete_uploaded_file(cover_image)
            cover_image = default_cover_for(category)
        cover_file = request.files.get("cover_image")
        if cover_file and cover_file.filename:
            try:
                new_cover = save_uploaded_image(cover_file, "activities", f"activity_{activity_id}")
                delete_uploaded_file(cover_image)
                cover_image = new_cover or cover_image
            except ValueError as exc:
                flash(str(exc), "danger")
                return redirect(request.url)
        execute(
            """UPDATE activities SET club_id=?,title=?,category=?,location=?,start_time=?,end_time=?,capacity=?,credit=?,status=?,description=?,cover_image=? WHERE id=?""",
            (club_id, title, category, location, start_time, end_time, capacity, credit, status, description, cover_image, activity_id),
        )
        log_action("编辑活动", title)
        flash("活动信息与封面已更新。", "success")
        return redirect(url_for("activity_detail", activity_id=activity_id))
    return render_template("activity_form.html", clubs=clubs, activity=activity)


@app.post("/admin/activity/<int:activity_id>/delete")
@admin_required
def activity_delete(activity_id):
    activity = query_one("SELECT title FROM activities WHERE id=?", (activity_id,))
    if activity:
        execute("DELETE FROM activities WHERE id=?", (activity_id,))
        log_action("删除活动", activity["title"])
        flash("活动已删除。", "info")
    return redirect(url_for("activities"))


@app.route("/admin/clubs/new", methods=["GET", "POST"])
@admin_required
def club_new():
    if request.method == "POST":
        name = request.form.get("name", "").strip()
        category = request.form.get("category", "").strip()
        leader = request.form.get("leader", "").strip()
        member_count = request.form.get("member_count", 0, type=int)
        status = request.form.get("status", "正常")
        description = request.form.get("description", "").strip()
        try:
            execute(
                "INSERT INTO clubs(name,category,description,leader,member_count,status,created_at) VALUES (?,?,?,?,?,?,?)",
                (name, category, description, leader, member_count or 0, status, now_text()),
            )
            log_action("新建社团", name)
            flash("社团已创建。", "success")
            return redirect(url_for("clubs"))
        except sqlite3.IntegrityError:
            flash("社团名称已存在或数据不合法。", "danger")
    return render_template("club_form.html", club=None)


@app.route("/admin/club/<int:club_id>/edit", methods=["GET", "POST"])
@admin_required
def club_edit(club_id):
    club = query_one("SELECT * FROM clubs WHERE id=?", (club_id,))
    if not club:
        abort(404)
    if request.method == "POST":
        execute(
            "UPDATE clubs SET name=?,category=?,description=?,leader=?,member_count=?,status=? WHERE id=?",
            (
                request.form.get("name", "").strip(),
                request.form.get("category", "").strip(),
                request.form.get("description", "").strip(),
                request.form.get("leader", "").strip(),
                request.form.get("member_count", 0, type=int) or 0,
                request.form.get("status", "正常"),
                club_id,
            ),
        )
        log_action("编辑社团", request.form.get("name", ""))
        flash("社团信息已更新。", "success")
        return redirect(url_for("clubs"))
    return render_template("club_form.html", club=club)


@app.post("/admin/club/<int:club_id>/delete")
@admin_required
def club_delete(club_id):
    club = query_one("SELECT name FROM clubs WHERE id=?", (club_id,))
    if club:
        try:
            execute("DELETE FROM clubs WHERE id=?", (club_id,))
            log_action("删除社团", club["name"])
            flash("社团已删除。", "info")
        except sqlite3.IntegrityError:
            flash("该社团已有关联活动，无法删除；可先删除相关活动，或将社团状态改为“暂停”。", "warning")
    return redirect(url_for("clubs"))


@app.route("/admin/notices/new", methods=["GET", "POST"])
@admin_required
def notice_new():
    if request.method == "POST":
        title = request.form.get("title", "").strip()
        content = request.form.get("content", "").strip()
        level = request.form.get("level", "普通")
        if not title or not content:
            flash("标题和内容不能为空。", "warning")
        else:
            execute(
                "INSERT INTO notices(title,content,level,published_by,created_at) VALUES (?,?,?,?,?)",
                (title, content, level, session["user_id"], now_text()),
            )
            log_action("发布公告", title)
            flash("公告已发布。", "success")
            return redirect(url_for("notices"))
    return render_template("notice_form.html")


@app.post("/admin/notice/<int:notice_id>/delete")
@admin_required
def notice_delete(notice_id):
    n = query_one("SELECT title FROM notices WHERE id=?", (notice_id,))
    if n:
        execute("DELETE FROM notices WHERE id=?", (notice_id,))
        log_action("删除公告", n["title"])
        flash("公告已删除。", "info")
    return redirect(url_for("notices"))


@app.route("/admin/users")
@admin_required
def users_admin():
    q = request.args.get("q", "").strip()
    params = []
    where = ""
    if q:
        where = "WHERE u.username LIKE ? OR u.real_name LIKE ? OR u.student_no LIKE ? OR u.college LIKE ?"
        like = f"%{q}%"
        params = [like, like, like, like]
    rows = query_all(
        f"""SELECT u.*,
                   (SELECT COUNT(*) FROM registrations r WHERE r.user_id=u.id AND r.status!='已取消') joined,
                   (SELECT COUNT(*) FROM registrations r WHERE r.user_id=u.id AND r.status='已签到') checked
            FROM users u {where} ORDER BY CASE u.role WHEN 'admin' THEN 0 ELSE 1 END, u.created_at DESC""",
        tuple(params),
    )
    total_students = query_one("SELECT COUNT(*) c FROM users WHERE role='student'")["c"]
    total_admins = query_one("SELECT COUNT(*) c FROM users WHERE role='admin'")["c"]
    return render_template("users.html", users=rows, q=q, total_students=total_students, total_admins=total_admins)


@app.route("/admin/user/<int:user_id>/edit", methods=["GET", "POST"])
@admin_required
def user_edit(user_id):
    user = query_one("SELECT * FROM users WHERE id=?", (user_id,))
    if not user:
        abort(404)
    if request.method == "POST":
        real_name = request.form.get("real_name", "").strip()
        college = request.form.get("college", "").strip()
        phone = request.form.get("phone", "").strip()
        student_no = request.form.get("student_no", "").strip() or None
        password = request.form.get("password", "")
        avatar_path = user["avatar"]
        if not real_name:
            flash("姓名不能为空。", "warning")
            return redirect(request.url)
        avatar_file = request.files.get("avatar")
        if avatar_file and avatar_file.filename:
            try:
                new_avatar = save_uploaded_image(avatar_file, "avatars", f"user_{user_id}")
                delete_uploaded_file(avatar_path)
                avatar_path = new_avatar
            except ValueError as exc:
                flash(str(exc), "danger")
                return redirect(request.url)
        try:
            execute(
                "UPDATE users SET real_name=?,student_no=?,college=?,phone=?,avatar=? WHERE id=?",
                (real_name, student_no, college, phone, avatar_path, user_id),
            )
        except sqlite3.IntegrityError:
            flash("学号已被其他用户使用。", "danger")
            return redirect(request.url)
        if password:
            if len(password) < 6:
                flash("密码未修改：新密码长度至少 6 位。", "warning")
            else:
                execute("UPDATE users SET password_hash=? WHERE id=?", (generate_password_hash(password), user_id))
        log_action("编辑用户档案", f"{user['username']} / {real_name}")
        flash("用户档案与头像已更新。", "success")
        return redirect(url_for("users_admin"))
    stats = query_one(
        """SELECT COUNT(CASE WHEN status!='已取消' THEN 1 END) joined,
                  COUNT(CASE WHEN status='已签到' THEN 1 END) checked
           FROM registrations WHERE user_id=?""",
        (user_id,),
    )
    return render_template("user_form.html", user=user, stats=stats)


@app.route("/admin/logs")
@admin_required
def logs_admin():
    rows = query_all(
        """SELECT l.*,u.real_name,u.username FROM operation_logs l JOIN users u ON u.id=l.user_id
           ORDER BY l.created_at DESC LIMIT 100"""
    )
    return render_template("logs.html", logs=rows)


@app.errorhandler(404)
def not_found(error):
    return render_template("404.html"), 404


if __name__ == "__main__":
    init_db(force=False)
    app.run(host="127.0.0.1", port=5000, debug=False)
