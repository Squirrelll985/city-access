# -*- coding: utf-8 -*-
"""圆通快递公司配送信息系统 —— 课程设计演示程序

技术栈：Python 3 + Flask + SQLite（免安装，双击即可运行）
正式部署可按报告 4.4 节改用 MySQL，建库脚本见 数据库/圆通配送数据库.sql
"""
import os
import sys
import sqlite3
import hashlib
import random
import datetime as dt
import webbrowser
import threading

from flask import (Flask, g, render_template, request, redirect, url_for,
                   session, flash, jsonify, abort)

BASE_DIR = os.path.dirname(os.path.abspath(sys.executable if getattr(sys, "frozen", False)
                                          else __file__))
DATA_DIR = os.path.join(BASE_DIR, "数据")
DB_PATH = os.path.join(DATA_DIR, "yto.db")

app = Flask(__name__)
app.secret_key = __import__('os').environ.get('APP_SECRET_KEY') or __import__('secrets').token_hex(32)
app.config["JSON_AS_ASCII"] = False

STATUS = {
    "00": "已下单", "10": "已揽收", "20": "运输中", "30": "到达末端网点",
    "40": "派送中", "50": "已签收", "60": "投递失败", "70": "退回中", "90": "已作废",
}
SCAN_TYPE = {"01": "揽收扫描", "02": "发车扫描", "03": "到件扫描",
             "04": "派件扫描", "05": "签收扫描"}
EXC_TYPE = {"01": "客户不在", "02": "地址不详", "03": "外包装破损", "04": "客户拒收"}
EXC_RESULT = {"01": "改约派送", "02": "客户自提", "03": "退回始发地"}

BRANCHES = [('01310108', '教学网点1', '01310100', '01', '3', '示例市教学路1号'), ('01310109', '教学网点2', '01310100', '01', '3', '示例市教学路2号'), ('01310100', '教学网点3', None, '01', '1', '示例市教学路3号'), ('02310105', '教学网点4', '02310100', '02', '3', '示例市教学路4号')]





EMPLOYEES = [('admin', '教学员工1', '01310108', '03', '19900000000', '1'), ('E0000001', '教学员工2', '01310108', '02', '19900000001', '1'), ('E0000002', '教学员工3', '01310108', '02', '19900000002', '1'), ('E0000003', '教学员工4', '01310109', '02', '19900000003', '1'), ('E0000004', '教学员工5', '01310108', '03', '19900000004', '1'), ('E0000005', '教学员工6', '01310108', '01', '19900000005', '1'), ('E0000006', '教学员工7', '01310109', '01', '19900000006', '1')]








AREAS = ["张江 A 区", "张江 B 区", "金桥 C 区", "碧波路片区", "丹桂路片区"]
STREETS = ["张江路", "碧波路", "丹桂路", "祖冲之路", "松涛路", "金桥路", "文三路"]
SENDERS = [('教学寄件人1', '19900001111', '示例市演示路1号'), ('教学寄件人2', '19900003333', '示例市演示路2号'), ('教学寄件人3', '19900005555', '示例市演示路3号'), ('教学寄件人4', '19900007777', '示例市演示路4号')]



RECEIVERS = [('教学收件人1', '19900002222', '示例市演示路1号'), ('教学收件人2', '19900004444', '示例市演示路2号'), ('教学收件人3', '19900006666', '示例市演示路3号'), ('教学收件人4', '19900008888', '示例市演示路4号'), ('教学收件人5', '19900009999', '示例市演示路5号'), ('教学收件人6', '19900001234', '示例市演示路6号')]







# ----------------------------------------------------------------- 数据库
SCHEMA = """
CREATE TABLE IF NOT EXISTS t_branch (
  branch_code TEXT PRIMARY KEY, branch_name TEXT NOT NULL, parent_code TEXT,
  region_code TEXT NOT NULL, branch_type TEXT NOT NULL DEFAULT '3', address TEXT);

CREATE TABLE IF NOT EXISTS t_employee (
  emp_id TEXT PRIMARY KEY, emp_name TEXT NOT NULL, branch_code TEXT NOT NULL,
  emp_role TEXT NOT NULL, phone TEXT, status TEXT NOT NULL DEFAULT '1',
  password TEXT NOT NULL DEFAULT '');

CREATE TABLE IF NOT EXISTS t_waybill (
  waybill_no TEXT PRIMARY KEY, sender_name TEXT, sender_phone TEXT, sender_addr TEXT,
  receiver_name TEXT, receiver_phone TEXT, receiver_addr TEXT,
  product_code TEXT NOT NULL DEFAULT '01', weight REAL NOT NULL DEFAULT 1,
  volume REAL, insured_amount REAL DEFAULT 0, cod_amount REAL DEFAULT 0,
  fee REAL NOT NULL, status_code TEXT NOT NULL DEFAULT '00',
  origin_branch TEXT, dest_branch TEXT, create_time TEXT, sign_time TEXT);

CREATE TABLE IF NOT EXISTS t_package (
  package_no TEXT PRIMARY KEY, waybill_no TEXT NOT NULL, seq_no INTEGER NOT NULL,
  weight REAL, volume REAL, dest_branch TEXT, status_code TEXT, current_node TEXT);

CREATE TABLE IF NOT EXISTS t_scan (
  scan_id INTEGER PRIMARY KEY AUTOINCREMENT, waybill_no TEXT NOT NULL, package_no TEXT,
  node_code TEXT NOT NULL, scan_type TEXT NOT NULL, emp_id TEXT, device_no TEXT,
  scan_time TEXT NOT NULL, remark TEXT);

CREATE TABLE IF NOT EXISTS t_task (
  task_no TEXT PRIMARY KEY, task_date TEXT NOT NULL, branch_code TEXT NOT NULL,
  area_code TEXT NOT NULL, courier_id TEXT NOT NULL, vehicle_no TEXT,
  package_count INTEGER DEFAULT 0, total_weight REAL DEFAULT 0, plan_route TEXT,
  status TEXT DEFAULT '0', create_time TEXT);

CREATE TABLE IF NOT EXISTS t_task_item (
  task_no TEXT NOT NULL, waybill_no TEXT NOT NULL, seq INTEGER DEFAULT 0,
  PRIMARY KEY (task_no, waybill_no));

CREATE TABLE IF NOT EXISTS t_exception (
  exc_id INTEGER PRIMARY KEY AUTOINCREMENT, waybill_no TEXT NOT NULL, exc_type TEXT NOT NULL,
  occur_time TEXT NOT NULL, handler_id TEXT, handle_note TEXT, handle_result TEXT,
  close_time TEXT);

CREATE TABLE IF NOT EXISTS t_fee (
  bill_no TEXT PRIMARY KEY, waybill_no TEXT NOT NULL, branch_code TEXT,
  fee_amount REAL DEFAULT 0, cod_amount REAL DEFAULT 0, pay_amount REAL DEFAULT 0,
  bill_status TEXT DEFAULT '0', bill_date TEXT);

CREATE INDEX IF NOT EXISTS idx_scan_wb ON t_scan(waybill_no, scan_time);
CREATE INDEX IF NOT EXISTS idx_wb_status ON t_waybill(status_code, dest_branch);
"""


def db():
    if "db" not in g:
        g.db = sqlite3.connect(DB_PATH)
        g.db.row_factory = sqlite3.Row
        g.db.execute("PRAGMA foreign_keys=ON")
    return g.db


@app.teardown_appcontext
def close_db(exc):
    d = g.pop("db", None)
    if d is not None:
        d.close()


def h(pwd):
    return hashlib.sha256(("yto$" + pwd).encode("utf-8")).hexdigest()


def init_db(force=False):
    os.makedirs(DATA_DIR, exist_ok=True)
    if os.path.exists(DB_PATH) and not force:
        return
    if force and os.path.exists(DB_PATH):
        os.remove(DB_PATH)
    conn = sqlite3.connect(DB_PATH)
    conn.executescript(SCHEMA)
    conn.executemany("INSERT INTO t_branch VALUES (?,?,?,?,?,?)", BRANCHES)
    conn.executemany(
        "INSERT INTO t_employee VALUES (?,?,?,?,?,?,?)",
        [e + (h("123456"),) for e in EMPLOYEES])
    seed_waybills(conn)
    conn.commit()
    conn.close()


def next_waybill_no(conn, branch="01310108"):
    y = dt.date.today().strftime("%y")
    n = conn.execute("SELECT COUNT(*) FROM t_waybill").fetchone()[0] + 1
    return "Y%s%s%06d7" % (y, branch[-6:], n)


def calc_fee(weight, product="01", insured=0.0, cod=0.0):
    base = {"01": 12.0, "02": 20.0, "03": 8.0}[product]
    w = max(float(weight or 1), 1.0)
    extra = max(0, int((w - 1 + 0.49) // 0.5)) * 2.0
    fee = base + extra + float(insured) * 0.005
    return round(fee, 2)


def area_of(addr):
    if "张江路" in addr:
        return "张江 A 区"
    if "碧波" in addr or "祖冲之" in addr:
        return "张江 B 区"
    if "金桥" in addr:
        return "金桥 C 区"
    if "丹桂" in addr:
        return "丹桂路片区"
    if "松涛" in addr:
        return "碧波路片区"
    if "文三" in addr or "古墩" in addr:
        return "文三路片区"
    return "其他片区"


def seed_waybills(conn):
    random.seed(20261028)
    now = dt.datetime.now()
    rows, scans, pkgs, fees = [], [], [], []
    # 3 天内的运单：越早的越接近签收，形成真实的业务漏斗
    plan = {2: ["50"] * 9 + ["60"], 1: ["50"] * 5 + ["40"] * 2 + ["30"] * 1 + ["20"],
            0: ["30"] * 6 + ["00"] * 3 + ["10"] * 2 + ["40"] * 1}
    for i in range(48):
        days_ago = i % 3
        st = plan[days_ago][(i // 3) % len(plan[days_ago])]
        branch = "01310108" if i % 3 else "01310109"
        sender = SENDERS[i % len(SENDERS)]
        recv = RECEIVERS[i % len(RECEIVERS)]
        weight = round(random.uniform(0.8, 8.0), 1)
        volume = round(weight / 200.0, 3)
        product = ["01", "01", "01", "02", "03"][i % 5]
        insured = 2000.0 if i % 7 == 0 else 0.0
        cod = 150.0 if i % 6 == 0 else 0.0
        fee = calc_fee(weight, product, insured, cod)
        days_ago = i % 3
        created = (now - dt.timedelta(days=days_ago, hours=random.randint(0, 8)))
        wb = "Y26%s%04d7" % (branch[-6:], 1000 + i)
        sign = None
        if st == "50":
            sign = created + dt.timedelta(hours=random.randint(18, 30))
            if sign > now:
                sign = now - dt.timedelta(hours=1)
        dest = ["02310105", "01310109", "01310108"][i % 3]
        if dest == "02310105":
            addr = "杭州市西湖区文三路 %d 号" % (100 + i)
        elif dest == "01310109":
            addr = "上海市浦东新区金桥路 %d 号" % (200 + i)
        else:
            addr = "上海市浦东新区张江路 %d 号" % (300 + i)
        recv2 = (recv[0], recv[1], addr)
        recv = recv2
        rows.append((wb, sender[0], sender[1], sender[2], recv[0], recv[1], recv[2],
                     product, weight, volume, insured, cod, fee, st, branch, dest,
                     created.strftime("%Y-%m-%d %H:%M:%S"),
                     sign.strftime("%Y-%m-%d %H:%M:%S") if sign else None))
        pno = "P" + wb[1:] + "01"
        pkgs.append((pno, wb, 1, weight, volume, rows[-1][15], st, branch))
        chain = [("01", created + dt.timedelta(minutes=40)),
                 ("02", created + dt.timedelta(hours=6)),
                 ("03", created + dt.timedelta(hours=16)),
                 ("04", created + dt.timedelta(hours=22)),
                 ("05", sign)] if st != "00" else []
        if st == "10":
            chain = chain[:1]
        elif st == "20":
            chain = chain[:2]
        elif st == "30":
            chain = chain[:3]
        elif st in ("40", "60"):
            chain = chain[:4]
        for etype, tm in chain:
            if tm and tm <= now:
                scans.append((wb, pno, branch, etype, "E0000005", "PDA-001",
                              tm.strftime("%Y-%m-%d %H:%M:%S"), None))
        if st == "50":
            fees.append(("B" + wb[1:], wb, branch, fee, cod, 3.5, "1",
                         now.strftime("%Y-%m-%d")))
        else:
            fees.append(("B" + wb[1:], wb, branch, fee, cod, 3.5, "0",
                         now.strftime("%Y-%m-%d")))
    conn.executemany("INSERT INTO t_waybill VALUES (%s)" % ",".join(["?"] * 18), rows)
    conn.executemany("INSERT INTO t_package VALUES (?,?,?,?,?,?,?,?)", pkgs)
    conn.executemany("INSERT INTO t_scan (waybill_no,package_no,node_code,scan_type,"
                     "emp_id,device_no,scan_time,remark) VALUES (?,?,?,?,?,?,?,?)", scans)
    conn.executemany("INSERT INTO t_fee VALUES (?,?,?,?,?,?,?,?)", fees)
    # 一条示例异常件
    conn.execute("INSERT INTO t_exception (waybill_no,exc_type,occur_time,handler_id,"
                 "handle_note,handle_result,close_time) VALUES (?,?,?,?,?,?,?)",
                 (rows[8][0], "01", (now - dt.timedelta(hours=3)).strftime("%Y-%m-%d %H:%M:%S"),
                  "E0000001", "客户不在，电话约定次日上午再投", "01", None))
    conn.execute("UPDATE t_waybill SET status_code='60' WHERE waybill_no=?", (rows[8][0],))


# ----------------------------------------------------------------- 登录
def current_user():
    return session.get("user")


@app.context_processor
def inject_globals():
    return dict(user=current_user(), STATUS=STATUS, SCAN_TYPE=SCAN_TYPE,
                EXC_TYPE=EXC_TYPE, EXC_RESULT=EXC_RESULT, today=dt.date.today().strftime("%Y-%m-%d"))


def login_required(fn):
    from functools import wraps

    @wraps(fn)
    def wrapper(*a, **kw):
        if not current_user():
            return redirect(url_for("login", next=request.path))
        return fn(*a, **kw)
    return wrapper


@app.route("/login", methods=["GET", "POST"])
def login():
    if request.method == "POST":
        emp_id, pwd = request.form.get("emp_id", "").strip(), request.form.get("password", "")
        row = db().execute("SELECT * FROM t_employee WHERE emp_id=?", (emp_id,)).fetchone()
        if row and row["password"] == h(pwd):
            session["user"] = {"id": row["emp_id"], "name": row["emp_name"],
                               "role": row["emp_role"], "branch": row["branch_code"]}
            return redirect(url_for("dashboard"))
        flash("工号或密码不正确，请重试（演示账号：admin / 123456）", "error")
    return render_template("login.html")


@app.route("/logout")
def logout():
    session.clear()
    return redirect(url_for("login"))


# ----------------------------------------------------------------- 管理端
@app.route("/")
@app.route("/dashboard")
@login_required
def dashboard():
    d = db()
    today = dt.date.today().strftime("%Y-%m-%d")
    kpi = {
        "today": d.execute("SELECT COUNT(*) FROM t_waybill WHERE date(create_time)=?",
                           (today,)).fetchone()[0],
        "fail": d.execute("SELECT COUNT(*) FROM t_waybill WHERE status_code='60'").fetchone()[0],
        "dist": d.execute("SELECT COUNT(*) FROM t_waybill WHERE status_code IN "
                          "('40','60')").fetchone()[0],
        "task": d.execute("SELECT COUNT(*) FROM t_task WHERE task_date=?", (today,)).fetchone()[0],
    }
    total = d.execute("SELECT COUNT(*) FROM t_waybill").fetchone()[0] or 1
    signed = d.execute("SELECT COUNT(*) FROM t_waybill WHERE status_code='50'").fetchone()[0]
    kpi["rate"] = round(signed * 100.0 / total, 1)
    kpi["total_all"] = total
    kpi["signed_cnt"] = signed
    dist = d.execute("SELECT status_code, COUNT(*) c FROM t_waybill GROUP BY status_code "
                     "ORDER BY status_code").fetchall()
    tasks = d.execute("""SELECT t.*, e.emp_name FROM t_task t
                         LEFT JOIN t_employee e ON e.emp_id=t.courier_id
                         ORDER BY t.create_time DESC LIMIT 6""").fetchall()
    latest = d.execute("""SELECT w.*, b.branch_name FROM t_waybill w
                          LEFT JOIN t_branch b ON b.branch_code=w.dest_branch
                          ORDER BY w.create_time DESC LIMIT 8""").fetchall()
    return render_template("dashboard.html", kpi=kpi, dist=dist, tasks=tasks,
                           latest=latest, total=total)


@app.route("/waybills")
@login_required
def waybills():
    d = db()
    q = request.args.get("q", "").strip()
    st = request.args.get("status", "")
    page = max(1, int(request.args.get("page", 1)))
    size = 12
    where, args = [], []
    if q:
        where.append("(waybill_no LIKE ? OR receiver_name LIKE ? OR receiver_phone LIKE ?)")
        args += ["%%%s%%" % q] * 3
    if st:
        where.append("status_code=?")
        args.append(st)
    w = (" WHERE " + " AND ".join(where)) if where else ""
    total = d.execute("SELECT COUNT(*) FROM t_waybill" + w, args).fetchone()[0]
    rows = d.execute("SELECT * FROM t_waybill" + w +
                     " ORDER BY create_time DESC LIMIT ? OFFSET ?",
                     args + [size, (page - 1) * size]).fetchall()
    pages = max(1, (total + size - 1) // size)
    return render_template("waybills.html", rows=rows, total=total, page=page,
                           pages=pages, q=q, st=st)


@app.route("/waybill/new", methods=["GET", "POST"])
@login_required
def waybill_new():
    d = db()
    if request.method == "POST":
        f = request.form
        try:
            weight = float(f.get("weight") or 1)
        except ValueError:
            flash("重量必须为数字", "error")
            return redirect(url_for("waybill_new"))
        if not f.get("receiver_addr") or len(f.get("receiver_addr")) < 8:
            flash("收件地址不完整，请补充到门牌号", "error")
            return redirect(url_for("waybill_new"))
        no = next_waybill_no(d)
        product = f.get("product", "01")
        insured = float(f.get("insured") or 0)
        cod = float(f.get("cod") or 0)
        fee = calc_fee(weight, product, insured, cod)
        now = dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
        origin = "01310108"
        dest = "02310105" if "杭州" in f["receiver_addr"] else "01310109"
        d.execute("""INSERT INTO t_waybill VALUES
            (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)""",
                  (no, f.get("sender_name"), f.get("sender_phone"), f.get("sender_addr"),
                   f.get("receiver_name"), f.get("receiver_phone"), f["receiver_addr"],
                   product, weight, round(weight / 200.0, 3), insured, cod, fee, "00",
                   origin, dest, now, None))
        pno = "P" + no[1:] + "01"
        d.execute("INSERT INTO t_package VALUES (?,?,?,?,?,?,?,?)",
                  (pno, no, 1, weight, round(weight / 200.0, 3), dest, "00", origin))
        d.commit()
        flash("运单 %s 创建成功，运费 %.2f 元" % (no, fee), "ok")
        return redirect(url_for("waybill_detail", no=no))
    return render_template("waybill_new.html", new_no=next_waybill_no(d))


@app.route("/waybill/<no>")
@login_required
def waybill_detail(no):
    d = db()
    w = d.execute("SELECT * FROM t_waybill WHERE waybill_no=?", (no,)).fetchone()
    if not w:
        abort(404)
    scans = d.execute("SELECT s.*, b.branch_name FROM t_scan s "
                      "LEFT JOIN t_branch b ON b.branch_code=s.node_code "
                      "WHERE s.waybill_no=? ORDER BY s.scan_time", (no,)).fetchall()
    exc = d.execute("SELECT * FROM t_exception WHERE waybill_no=? ORDER BY occur_time DESC",
                    (no,)).fetchall()
    pkgs = d.execute("SELECT * FROM t_package WHERE waybill_no=?", (no,)).fetchall()
    return render_template("waybill_detail.html", w=w, scans=scans, exc=exc, pkgs=pkgs)


@app.route("/waybill/<no>/scan", methods=["POST"])
@login_required
def waybill_scan(no):
    d = db()
    stype = request.form.get("scan_type", "01")
    w = d.execute("SELECT * FROM t_waybill WHERE waybill_no=?", (no,)).fetchone()
    if not w:
        abort(404)
    next_status = {"01": "10", "02": "20", "03": "30", "04": "40", "05": "50"}[stype]
    now = dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    node = w["origin_branch"] if stype in ("01", "02") else w["dest_branch"]
    d.execute("INSERT INTO t_scan (waybill_no,package_no,node_code,scan_type,emp_id,"
              "device_no,scan_time) VALUES (?,?,?,?,?,?,?)",
              (no, "P" + no[1:] + "01", node, stype, current_user()["id"], "WEB-01", now))
    d.execute("UPDATE t_waybill SET status_code=? WHERE waybill_no=?", (next_status, no))
    if stype == "05":
        d.execute("UPDATE t_waybill SET sign_time=? WHERE waybill_no=?", (now, no))
    d.commit()
    flash("已登记%s，运单状态更新为「%s」" % (SCAN_TYPE[stype], STATUS[next_status]), "ok")
    return redirect(url_for("waybill_detail", no=no))


@app.route("/waybill/<no>/exception", methods=["POST"])
@login_required
def waybill_exception(no):
    d = db()
    etype = request.form.get("exc_type", "01")
    result = request.form.get("handle_result", "01")
    note = request.form.get("note", "").strip()
    now = dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    d.execute("INSERT INTO t_exception (waybill_no,exc_type,occur_time,handler_id,"
              "handle_note,handle_result,close_time) VALUES (?,?,?,?,?,?,?)",
              (no, etype, now, current_user()["id"], note or "-", result, now))
    d.execute("UPDATE t_waybill SET status_code='60' WHERE waybill_no=?", (no,))
    d.commit()
    flash("异常已登记并生成处理记录", "ok")
    return redirect(url_for("waybill_detail", no=no))


@app.route("/tasks")
@login_required
def tasks():
    d = db()
    today = dt.date.today().strftime("%Y-%m-%d")
    rows = d.execute("""SELECT t.*, e.emp_name, b.branch_name,
        (SELECT COUNT(*) FROM t_task_item i WHERE i.task_no=t.task_no) items
        FROM t_task t LEFT JOIN t_employee e ON e.emp_id=t.courier_id
        LEFT JOIN t_branch b ON b.branch_code=t.branch_code
        WHERE t.task_date=? ORDER BY t.task_no""", (today,)).fetchall()
    pending = d.execute("SELECT COUNT(*) FROM t_waybill WHERE status_code='30'").fetchone()[0]
    return render_template("tasks.html", rows=rows, pending=pending)


@app.route("/tasks/generate", methods=["POST"])
@login_required
def tasks_generate():
    """派件任务生成算法（对应报告 5.2 节图5-1）"""
    d = db()
    today = dt.date.today().strftime("%Y-%m-%d")
    rows = d.execute("SELECT * FROM t_waybill WHERE status_code='30'").fetchall()
    if not rows:
        flash("当前没有待派件（状态为“到达末端网点”）的运单", "error")
        return redirect(url_for("tasks"))
    groups = {}
    for w in rows:
        key = (w["dest_branch"], area_of(w["receiver_addr"]))
        groups.setdefault(key, []).append(w)
    couriers = d.execute("SELECT * FROM t_employee WHERE emp_role='02' AND status='1'").fetchall()
    load = {c["emp_id"]: d.execute(
        "SELECT COALESCE(SUM(package_count),0) FROM t_task WHERE courier_id=? AND task_date=?",
        (c["emp_id"], today)).fetchone()[0] for c in couriers}
    made = 0
    for (branch, area), items in sorted(groups.items()):
        weight = sum(i["weight"] for i in items)
        volume = sum((i["volume"] or 0) for i in items)
        batches, cur_w, cur_v, cur = [], 0, 0, []
        for it in items:  # 超载拆分：额定 300kg / 2.5m³
            if cur and (cur_w + it["weight"] > 300 or cur_v + (it["volume"] or 0) > 2.5):
                batches.append(cur)
                cur, cur_w, cur_v = [], 0, 0
            cur.append(it)
            cur_w += it["weight"]
            cur_v += it["volume"] or 0
        if cur:
            batches.append(cur)
        for b in batches:
            cand = [c for c in couriers if c["branch_code"] == branch] or couriers
            emp = min(cand, key=lambda c: load.get(c["emp_id"], 0))
            seq = d.execute("SELECT COUNT(*) FROM t_task WHERE task_date=?", (today,)).fetchone()[0]
            task_no = "%s%s%02d" % (branch, today.replace("-", ""), seq + 1)
            route = "→".join([c["branch_code"] for c in cand[:1]] +
                             sorted({area_of(i["receiver_addr"]) for i in b}))
            d.execute("""INSERT INTO t_task (task_no,task_date,branch_code,area_code,
                courier_id,vehicle_no,package_count,total_weight,plan_route,status,create_time)
                VALUES (?,?,?,?,?,?,?,?,?,'0',?)""",
                      (task_no, today, branch, area, emp["emp_id"], "沪A" + str(random.randint(10000, 99999)),
                       len(b), round(sum(i["weight"] for i in b), 2), route,
                       dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")))
            for k, it in enumerate(b):
                d.execute("INSERT INTO t_task_item VALUES (?,?,?)", (task_no, it["waybill_no"], k + 1))
                d.execute("UPDATE t_waybill SET status_code='40' WHERE waybill_no=?", (it["waybill_no"],))
            load[emp["emp_id"]] = load.get(emp["emp_id"], 0) + len(b)
            made += 1
    d.commit()
    flash("已按片区聚类与负载均衡生成 %d 个派件批次，涉及 %d 票运单" % (made, len(rows)), "ok")
    return redirect(url_for("tasks"))


@app.route("/task/<no>")
@login_required
def task_detail(no):
    d = db()
    t = d.execute("""SELECT t.*, e.emp_name FROM t_task t
        LEFT JOIN t_employee e ON e.emp_id=t.courier_id WHERE t.task_no=?""", (no,)).fetchone()
    if not t:
        abort(404)
    items = d.execute("""SELECT i.seq, w.* FROM t_task_item i
        JOIN t_waybill w ON w.waybill_no=i.waybill_no WHERE i.task_no=? ORDER BY i.seq""",
                      (no,)).fetchall()
    return render_template("task_detail.html", t=t, items=items)


@app.route("/reports")
@login_required
def reports():
    d = db()
    by_status = d.execute("SELECT status_code, COUNT(*) c FROM t_waybill GROUP BY status_code "
                          "ORDER BY status_code").fetchall()
    by_branch = d.execute("""SELECT b.branch_name, COUNT(*) c, ROUND(AVG(w.fee),2) avg_fee
        FROM t_waybill w JOIN t_branch b ON b.branch_code=w.dest_branch
        GROUP BY w.dest_branch ORDER BY c DESC""").fetchall()
    ontime = d.execute("""SELECT ROUND(AVG((julianday(sign_time)-julianday(create_time))*24),1)
        FROM t_waybill WHERE status_code='50' AND sign_time IS NOT NULL""").fetchone()[0]
    fee_sum = d.execute("SELECT ROUND(SUM(fee),2), ROUND(SUM(cod_amount),2) FROM t_waybill").fetchone()
    exc = d.execute("SELECT exc_type, COUNT(*) c FROM t_exception GROUP BY exc_type").fetchall()
    total = d.execute("SELECT COUNT(*) FROM t_waybill").fetchone()[0] or 1
    signed = d.execute("SELECT COUNT(*) FROM t_waybill WHERE status_code='50'").fetchone()[0]
    return render_template("reports.html", by_status=by_status, by_branch=by_branch,
                           ontime=ontime, fee_sum=fee_sum, exc=exc, total=total,
                           signed=signed, rate=round(signed * 100.0 / total, 1))


# ----------------------------------------------------------------- 移动端（配送员 APP）
@app.route("/m/login", methods=["GET", "POST"])
def m_login():
    if request.method == "POST":
        emp_id, pwd = request.form.get("emp_id", "").strip(), request.form.get("password", "")
        row = db().execute("SELECT * FROM t_employee WHERE emp_id=?", (emp_id,)).fetchone()
        if row and row["password"] == h(pwd):
            session["user"] = {"id": row["emp_id"], "name": row["emp_name"],
                               "role": row["emp_role"], "branch": row["branch_code"]}
            return redirect(url_for("m_tasks"))
        flash("工号或密码不正确（演示：E0000001 / 123456）", "error")
    return render_template("m_login.html")


@app.route("/m")
@app.route("/m/tasks")
@login_required
def m_tasks():
    d = db()
    uid = current_user()["id"]
    today = dt.date.today().strftime("%Y-%m-%d")
    rows = d.execute("""SELECT t.*, (SELECT COUNT(*) FROM t_task_item i WHERE i.task_no=t.task_no) items,
        (SELECT COUNT(*) FROM t_task_item i JOIN t_waybill w ON w.waybill_no=i.waybill_no
          WHERE i.task_no=t.task_no AND w.status_code='50') done
        FROM t_task t WHERE t.courier_id=? ORDER BY t.task_date DESC""", (uid,)).fetchall()
    return render_template("m_tasks.html", rows=rows, today=today)


@app.route("/m/task/<no>")
@login_required
def m_task(no):
    d = db()
    t = d.execute("SELECT * FROM t_task WHERE task_no=?", (no,)).fetchone()
    if not t:
        abort(404)
    items = d.execute("""SELECT i.seq, w.* FROM t_task_item i
        JOIN t_waybill w ON w.waybill_no=i.waybill_no WHERE i.task_no=? ORDER BY i.seq""",
                      (no,)).fetchall()
    return render_template("m_task.html", t=t, items=items)


@app.route("/m/sign/<no>", methods=["POST"])
@login_required
def m_sign(no):
    d = db()
    now = dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    d.execute("INSERT INTO t_scan (waybill_no,package_no,node_code,scan_type,emp_id,"
              "device_no,scan_time,remark) VALUES (?,?,?,?,?,?,?,?)",
              (no, "P" + no[1:] + "01", current_user()["branch"], "05",
               current_user()["id"], "PDA-APP", now,
               "签收人：" + (request.form.get("signer") or "本人")))
    d.execute("UPDATE t_waybill SET status_code='50', sign_time=? WHERE waybill_no=?", (now, no))
    d.commit()
    flash("运单 %s 签收成功" % no, "ok")
    return redirect(request.referrer or url_for("m_tasks"))


@app.route("/m/exception/<no>", methods=["POST"])
@login_required
def m_exception(no):
    d = db()
    now = dt.datetime.now().strftime("%Y-%m-%d %H:%M:%S")
    d.execute("INSERT INTO t_exception (waybill_no,exc_type,occur_time,handler_id,"
              "handle_note,handle_result,close_time) VALUES (?,?,?,?,?,?,?)",
              (no, request.form.get("exc_type", "01"), now, current_user()["id"],
               request.form.get("note") or "-", request.form.get("handle_result", "01"), now))
    d.execute("UPDATE t_waybill SET status_code='60' WHERE waybill_no=?", (no,))
    d.commit()
    flash("异常已上报，等待网点调度处理", "ok")
    return redirect(request.referrer or url_for("m_tasks"))


@app.route("/api/stats")
def api_stats():
    d = db()
    rows = d.execute("SELECT status_code, COUNT(*) c FROM t_waybill GROUP BY status_code").fetchall()
    return jsonify([{"status": r["status_code"], "name": STATUS.get(r["status_code"], ""),
                     "count": r["c"]} for r in rows])


# ----------------------------------------------------------------- 截图专用（仅本机调试，设置 YTO_DEMO_SHOT=1 时启用）
if os.environ.get("YTO_DEMO_SHOT") == "1":
    @app.route("/__shot/<role>")
    def __shot(role):
        emp_id = "admin" if role == "admin" else "E0000001"
        row = db().execute("SELECT * FROM t_employee WHERE emp_id=?", (emp_id,)).fetchone()
        session["user"] = {"id": row["emp_id"], "name": row["emp_name"],
                           "role": row["emp_role"], "branch": row["branch_code"]}
        return redirect(request.args.get("to") or ("/dashboard" if role == "admin" else "/m/tasks"))


# ----------------------------------------------------------------- 启动
def open_browser(url):
    try:
        webbrowser.open(url)
    except Exception:
        pass


def main():
    init_db()
    port = 8765
    for p in range(8765, 8795):
        import socket
        s = socket.socket()
        try:
            s.bind(("127.0.0.1", p))
            port = p
            break
        except OSError:
            continue
        finally:
            s.close()
    url = "http://127.0.0.1:%d" % port
    print("=" * 60)
    print("  圆通快递公司配送信息系统  已启动")
    print("  管理端：%s/login      账号 admin / 123456" % url)
    print("  配送员 APP：%s/m/login  账号 E0000001 / 123456" % url)
    print("  关闭本窗口即停止服务")
    print("=" * 60)
    if os.environ.get("YTO_NO_BROWSER") != "1":
        threading.Timer(1.2, lambda: open_browser(url)).start()
    app.run(host="127.0.0.1", port=port, debug=False, threaded=True, use_reloader=False)


if __name__ == "__main__":
    main()
