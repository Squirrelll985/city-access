# -*- coding: utf-8 -*-
"""
Web 服务与可视化模块（前后端）
功能：Flask Web 界面、MySQL 用户认证、后台管理、AI 推荐、ECharts 可视化
"""
import os
import sys
import json
import csv
import math
import socket
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from urllib.parse import parse_qs, urlparse

WEB_DIR = os.path.dirname(os.path.abspath(__file__))
if WEB_DIR not in sys.path:
    sys.path.insert(0, WEB_DIR)

try:
    import pandas as pd
    from flask import Flask, render_template, request, jsonify, redirect, url_for, session
    HAS_FLASK_STACK = True
except ModuleNotFoundError:
    pd = None
    Flask = render_template = request = jsonify = redirect = url_for = session = None
    HAS_FLASK_STACK = False

BASE = os.path.dirname(os.path.dirname(WEB_DIR))
PROC = os.path.join(BASE, "data", "processed")
MODEL_PATH = os.path.join(BASE, "src", "model", "model_artifacts.json")
TEMPLATE_PATH = os.path.join(WEB_DIR, "templates", "index.html")
HOST = "127.0.0.1"
PORT = 5000

ARTIFACTS = json.load(open(MODEL_PATH, encoding="utf-8"))

if HAS_FLASK_STACK:
    from config import SECRET_KEY, ROLE_ADMIN, ROLE_CANTEEN_MANAGER, ROLE_STUDENT
    from auth import (
        authenticate, login_user, logout_user, get_current_user,
        login_required, roles_required,
    )
    from admin_routes import admin_bp
    from database import query_all, query_one

    app = Flask(__name__, template_folder="templates", static_folder="static")
    app.secret_key = SECRET_KEY
    app.register_blueprint(admin_bp)
    MENU = pd.read_csv(os.path.join(PROC, "menu_clean.csv"))
    RATINGS = pd.read_csv(os.path.join(PROC, "ratings_clean.csv"))
else:
    app = None
    with open(os.path.join(PROC, "menu_clean.csv"), encoding="utf-8-sig", newline="") as f:
        MENU = list(csv.DictReader(f))
    with open(os.path.join(PROC, "ratings_clean.csv"), encoding="utf-8-sig", newline="") as f:
        RATINGS = list(csv.DictReader(f))


def load_model():
    a = ARTIFACTS
    import numpy as np
    mf, ncf = a["mf"], a["ncf"]
    return {
        "mf": {
            "k": mf["k"], "gm": mf["global_mean"],
            "ui": mf["user_idx"], "di": mf["dish_idx"],
            "P": np.array(mf["P"]), "Q": np.array(mf["Q"]),
            "bu": np.array(mf["bu"]), "bi": np.array(mf["bi"]),
            "dishes": list(mf["dish_idx"].keys()),
        },
        "ncf": {
            "k": ncf["k"], "ymin": ncf["y_min"], "ymax": ncf["y_max"],
            "ui": ncf["user_idx"], "di": ncf["dish_idx"],
            "Pu": np.array(ncf["Pu"]), "Qd": np.array(ncf["Qd"]),
            "W1": np.array(ncf["W1"]), "b1": np.array(ncf["b1"]),
            "W2": np.array(ncf["W2"]), "b2": np.array(ncf["b2"]),
        },
    }


M = load_model() if HAS_FLASK_STACK else None


def _to_float(v, default=0.0):
    try:
        return float(v)
    except (TypeError, ValueError):
        return default


def _to_int(v, default=0):
    try:
        return int(float(v))
    except (TypeError, ValueError):
        return default


def _dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def _mat_vec(rows, vec, bias):
    return [_dot(row, vec) + b for row, b in zip(rows, bias)]


def _sigmoid(x):
    if x < -60:
        return 0.0
    if x > 60:
        return 1.0
    return 1 / (1 + math.exp(-x))


def find_free_port(start=PORT, attempts=20):
    for port in range(start, start + attempts):
        with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as s:
            try:
                s.bind((HOST, port))
                return port
            except OSError:
                continue
    raise OSError("没有找到可用端口，请关闭占用 5000 附近端口的程序后重试")


def _pure_hybrid_recommend(user_id, top_n=10, alpha=0.5):
    mf, ncf = ARTIFACTS["mf"], ARTIFACTS["ncf"]
    if user_id not in mf["user_idx"] or user_id not in ncf["user_idx"]:
        return []
    uim = mf["user_idx"][user_id]
    uin = ncf["user_idx"][user_id]
    res = []
    for d, dim in mf["dish_idx"].items():
        if d not in ncf["dish_idx"]:
            continue
        din = ncf["dish_idx"][d]
        s_mf = mf["global_mean"] + mf["bu"][uim] + mf["bi"][dim] + _dot(mf["P"][uim], mf["Q"][dim])
        x = ncf["Pu"][uin] + ncf["Qd"][din]
        hidden = [math.tanh(v) for v in _mat_vec(ncf["W1"], x, ncf["b1"])]
        w2 = ncf["W2"][0] if ncf["W2"] and isinstance(ncf["W2"][0], list) else ncf["W2"]
        b2 = ncf["b2"][0] if isinstance(ncf["b2"], list) else ncf["b2"]
        pred = _sigmoid(_dot(w2, hidden) + b2)
        s_ncf = ncf["y_min"] + pred * (ncf["y_max"] - ncf["y_min"])
        res.append((d, round(float(alpha * s_mf + (1 - alpha) * s_ncf), 3)))
    res.sort(key=lambda x: -x[1])
    return res[:top_n]


def hybrid_recommend(user_id, top_n=10, alpha=0.5):
    if not HAS_FLASK_STACK:
        return _pure_hybrid_recommend(user_id, top_n, alpha)
    mf, ncf = M["mf"], M["ncf"]
    if user_id not in mf["ui"]:
        return []
    uim, uin = mf["ui"][user_id], ncf["ui"][user_id]
    res = []
    for d in mf["dishes"]:
        dim, din = mf["di"][d], ncf["di"][d]
        s_mf = mf["gm"] + mf["bu"][uim] + mf["bi"][dim] + mf["P"][uim] @ mf["Q"][dim]
        import numpy as np
        x = np.concatenate([ncf["Pu"][uin], ncf["Qd"][din]])
        a1 = np.tanh(ncf["W1"] @ x + ncf["b1"])
        s_ncf = ncf["ymin"] + (1 / (1 + np.exp(-(ncf["W2"] @ a1 + ncf["b2"]))))[0] * (ncf["ymax"] - ncf["ymin"])
        res.append((d, round(float(alpha * s_mf + (1 - alpha) * s_ncf), 3)))
    res.sort(key=lambda x: -x[1])
    return res[:top_n]


def dish_info_db(dish_id):
    row = query_one("SELECT * FROM dishes WHERE dish_id=%s AND status=1", (dish_id,))
    if not row:
        return None
    return {
        "dish_id": row["dish_id"], "name": row["name"], "canteen": row["canteen"],
        "category": row["category"], "price": float(row["price"]),
        "calorie": int(row["calorie"]), "protein": int(row["protein"]),
        "taste": row["taste"], "nutrition": row["nutrition"],
        "month_sales": int(row["month_sales"]),
    }


def dish_info(dish_id):
    if HAS_FLASK_STACK:
        info = dish_info_db(dish_id)
        if info:
            return info
    if not HAS_FLASK_STACK:
        row = next((r for r in MENU if r["dish_id"] == dish_id), None)
        if not row:
            return None
        return {
            "dish_id": row["dish_id"], "name": row["name"], "canteen": row["canteen"],
            "category": row["category"], "price": _to_float(row["price"]),
            "calorie": _to_int(row["calorie"]), "protein": _to_int(row["protein"]),
            "taste": row["taste"], "nutrition": row["nutrition"],
            "month_sales": _to_int(row["month_sales"]),
        }
    row = MENU[MENU["dish_id"] == dish_id]
    if row.empty:
        return None
    r = row.iloc[0]
    return {
        "dish_id": r["dish_id"], "name": r["name"], "canteen": r["canteen"],
        "category": r["category"], "price": float(r["price"]),
        "calorie": int(r["calorie"]), "protein": int(r["protein"]),
        "taste": r["taste"], "nutrition": r["nutrition"],
        "month_sales": int(r["month_sales"]),
    }


if HAS_FLASK_STACK:
    USERS = sorted(RATINGS["user_id"].unique())
else:
    USERS = sorted({row["user_id"] for row in RATINGS})


def build_stats_db():
    dishes = query_all("SELECT * FROM dishes WHERE status=1")
    ratings = query_all("SELECT r.user_id, r.dish_id, r.score, d.canteen FROM ratings r JOIN dishes d ON r.dish_id=d.dish_id")
    canteen_scores = {}
    for r in ratings:
        canteen_scores.setdefault(r["canteen"], []).append(float(r["score"]))
    cat_sales = {}
    scatter = []
    for d in dishes:
        cat_sales[d["category"]] = cat_sales.get(d["category"], 0) + int(d["month_sales"])
        scatter.append([float(d["price"]), int(d["calorie"]), d["name"]])
    score_dist = {}
    total = 0.0
    for r in ratings:
        s = float(r["score"])
        total += s
        k = int(round(s))
        score_dist[k] = score_dist.get(k, 0) + 1
    return {
        "canteen_score": {k: round(sum(v) / len(v), 3) for k, v in canteen_scores.items()},
        "cat_sales": cat_sales,
        "scatter": scatter,
        "score_dist": dict(sorted(score_dist.items())),
        "avg_score": round(total / len(ratings), 3) if ratings else 0,
        "total_dishes": len(dishes),
        "total_ratings": len(ratings),
    }


def build_stats():
    if HAS_FLASK_STACK:
        try:
            return build_stats_db()
        except Exception:
            pass
        canteen_score = RATINGS.merge(MENU[["dish_id", "canteen"]], on="dish_id") \
            .groupby("canteen")["score"].mean().round(3).to_dict()
        cat_sales = MENU.groupby("category")["month_sales"].sum().to_dict()
        scatter = MENU[["price", "calorie", "name"]].values.tolist()
        dist = RATINGS["score"].round().value_counts().sort_index().to_dict()
        return {
            "canteen_score": canteen_score,
            "cat_sales": cat_sales,
            "scatter": scatter,
            "score_dist": {int(k): int(v) for k, v in dist.items()},
            "avg_score": round(float(RATINGS["score"].mean()), 3),
            "total_dishes": int(len(MENU)),
            "total_ratings": int(len(RATINGS)),
        }
    dish_canteens = {row["dish_id"]: row["canteen"] for row in MENU}
    canteen_scores, score_dist, total_score = {}, {}, 0.0
    for row in RATINGS:
        score = _to_float(row["score"])
        total_score += score
        canteen = dish_canteens.get(row["dish_id"], "未知")
        canteen_scores.setdefault(canteen, []).append(score)
        score_dist[int(round(score))] = score_dist.get(int(round(score)), 0) + 1
    cat_sales, scatter = {}, []
    for row in MENU:
        cat_sales[row["category"]] = cat_sales.get(row["category"], 0) + _to_int(row["month_sales"])
        scatter.append([_to_float(row["price"]), _to_int(row["calorie"]), row["name"]])
    return {
        "canteen_score": {k: round(sum(v) / len(v), 3) for k, v in canteen_scores.items()},
        "cat_sales": cat_sales, "scatter": scatter,
        "score_dist": dict(sorted(score_dist.items())),
        "avg_score": round(total_score / len(RATINGS), 3) if RATINGS else 0,
        "total_dishes": len(MENU), "total_ratings": len(RATINGS),
    }


def _redirect_after_login(user):
    if user["role"] in (ROLE_ADMIN, ROLE_CANTEEN_MANAGER):
        return url_for("admin.dashboard")
    return url_for("index")


if HAS_FLASK_STACK:
    @app.route("/login")
    def login_page():
        user = get_current_user()
        if user:
            return redirect(_redirect_after_login(user))
        return render_template("login.html")

    @app.route("/api/login", methods=["POST"])
    def api_login():
        data = request.get_json(silent=True) or request.form
        username = (data.get("username") or "").strip()
        password = (data.get("password") or "").strip()
        if not username or not password:
            return jsonify({"error": "请输入用户名和密码"}), 400
        user = authenticate(username, password)
        if not user:
            return jsonify({"error": "用户名或密码错误"}), 401
        login_user(user)
        return jsonify({
            "ok": True,
            "user": {
                "username": user["username"],
                "display_name": user["display_name"],
                "role": user["role"],
                "linked_user_id": user.get("linked_user_id"),
            },
            "redirect": _redirect_after_login(user),
        })

    @app.route("/logout")
    def logout():
        logout_user()
        return redirect(url_for("login_page"))

    @app.route("/api/me")
    def api_me():
        user = get_current_user()
        if not user:
            return jsonify({"error": "未登录"}), 401
        return jsonify({
            "username": user["username"],
            "display_name": user["display_name"],
            "role": user["role"],
            "linked_user_id": user.get("linked_user_id"),
            "canteen": user.get("canteen"),
        })

    @app.route("/")
    @roles_required(ROLE_STUDENT, ROLE_ADMIN)
    def index():
        user = get_current_user()
        if user["role"] == ROLE_ADMIN:
            return redirect(url_for("admin.dashboard"))
        rec_uid = user.get("linked_user_id") or USERS[0]
        return render_template("index.html", user=user, rec_user_id=rec_uid)

    @app.route("/api/recommend")
    @login_required
    def api_recommend():
        user = get_current_user()
        if user["role"] == ROLE_STUDENT:
            uid = user.get("linked_user_id") or USERS[0]
        else:
            uid = request.args.get("user_id", USERS[0])
        n = int(request.args.get("n", 10))
        recs = hybrid_recommend(uid, n)
        data = [{"dish": dish_info(d), "score": s} for d, s in recs if dish_info(d)]
        return jsonify({"user_id": uid, "recommendations": data})

    @app.route("/api/stats")
    @login_required
    def api_stats():
        return jsonify(build_stats())

    @app.route("/api/search")
    @login_required
    def api_search():
        kw = request.args.get("kw", "")
        try:
            rows = query_all(
                "SELECT * FROM dishes WHERE status=1 AND "
                "(name LIKE %s OR canteen LIKE %s OR category LIKE %s)",
                (f"%{kw}%", f"%{kw}%", f"%{kw}%"),
            )
            return jsonify(rows)
        except Exception:
            c = MENU[MENU["name"].str.contains(kw) | MENU["canteen"].str.contains(kw) |
                 MENU["category"].str.contains(kw)]
            return jsonify(c.to_dict(orient="records"))


class FallbackHandler(BaseHTTPRequestHandler):
    def _send(self, body, content_type="application/json; charset=utf-8", status=200):
        data = body if isinstance(body, bytes) else body.encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(data)))
        self.end_headers()
        self.wfile.write(data)

    def _send_json(self, payload, status=200):
        self._send(json.dumps(payload, ensure_ascii=False), status=status)

    def do_GET(self):
        parsed = urlparse(self.path)
        params = parse_qs(parsed.query)
        if parsed.path == "/":
            html = open(TEMPLATE_PATH, encoding="utf-8").read()
            html = html.replace("{{ users | tojson }}", json.dumps(USERS[:20], ensure_ascii=False))
            self._send(html, "text/html; charset=utf-8")
            return
        if parsed.path == "/login":
            login_path = os.path.join(WEB_DIR, "templates", "login.html")
            self._send(open(login_path, encoding="utf-8").read(), "text/html; charset=utf-8")
            return
        if parsed.path == "/api/stats":
            self._send_json(build_stats())
            return
        if parsed.path == "/api/recommend":
            uid = params.get("user_id", [USERS[0]])[0]
            n = _to_int(params.get("n", ["10"])[0], 10)
            recs = hybrid_recommend(uid, n)
            self._send_json({
                "user_id": uid,
                "recommendations": [{"dish": dish_info(d), "score": s} for d, s in recs],
            })
            return
        if parsed.path == "/api/search":
            kw = params.get("kw", [""])[0]
            rows = [r for r in MENU if kw in r["name"] or kw in r["canteen"] or kw in r["category"]]
            self._send_json(rows)
            return
        self._send_json({"error": "not found"}, status=404)

    def log_message(self, fmt, *args):
        print("%s - %s" % (self.address_string(), fmt % args))


def run_fallback_server():
    port = find_free_port()
    server = ThreadingHTTPServer((HOST, port), FallbackHandler)
    print(">>> 未检测到 Flask/Pandas/Numpy，已启用标准库备用服务")
    print(f">>> 启动校园智能食堂推荐系统： http://{HOST}:{port}")
    server.serve_forever()


if __name__ == "__main__":
    if HAS_FLASK_STACK:
        port = find_free_port()
        print(f">>> 启动校园智能食堂推荐系统： http://{HOST}:{port}")
        print(f">>> 登录页面： http://{HOST}:{port}/login")
        app.run(host=HOST, port=port, debug=False)
    else:
        run_fallback_server()
