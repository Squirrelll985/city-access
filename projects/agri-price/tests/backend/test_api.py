import time

import pytest
from fastapi.testclient import TestClient

from backend.app.main import app

USERNAME = "apitest"
PASSWORD = "test123456"
# 每次运行使用唯一用户名，避免上次运行残留（改密/禁用）影响本次
VIEWER_NAME = f"viewer_{int(time.time())}"


def _mysql_available() -> bool:
    try:
        from sqlalchemy import text

        from backend.app.core.db import get_engine

        with get_engine().connect() as conn:
            conn.execute(text("SELECT 1"))
        return True
    except Exception:  # noqa: BLE001
        return False


pytestmark = pytest.mark.skipif(not _mysql_available(), reason="MySQL 未启动，跳过接口测试")


@pytest.fixture(scope="module", autouse=True)
def _schema():
    from backend.app.core.db import ensure_schema

    ensure_schema()


@pytest.fixture(scope="module")
def client():
    instance = TestClient(app)
    instance.post("/api/auth/register", json={"username": USERNAME, "password": PASSWORD})
    response = instance.post(
        "/api/auth/login", json={"username": USERNAME, "password": PASSWORD}
    )
    token = response.json()["data"]["token"]
    instance.headers.update({"Authorization": f"Bearer {token}"})
    return instance


def test_health():
    body = TestClient(app).get("/api/health").json()
    assert body["code"] == 0
    assert body["data"]["status"] == "ok"


def test_data_api_requires_login():
    response = TestClient(app).get("/api/kpi")
    assert response.status_code == 401


def test_login_with_wrong_password():
    response = TestClient(app).post(
        "/api/auth/login", json={"username": USERNAME, "password": "wrong-password"}
    )
    assert response.status_code == 401


def test_register_duplicate_username(client):
    response = client.post(
        "/api/auth/register", json={"username": USERNAME, "password": PASSWORD}
    )
    assert response.status_code == 400


def test_me_returns_current_user(client):
    body = client.get("/api/auth/me").json()
    assert body["code"] == 0
    assert body["data"]["username"] == USERNAME


def test_kpi_global(client):
    body = client.get("/api/kpi").json()
    assert body["code"] == 0
    data = body["data"]
    assert data["scope_type"] == "global"
    assert data["avg_price"] > 0
    assert data["product_count"] == 30
    assert data["market_count"] == 20


def test_kpi_market_scope(client):
    body = client.get("/api/kpi", params={"market": "新发地批发市场"}).json()
    assert body["code"] == 0
    assert body["data"]["scope_type"] == "market"
    assert body["data"]["scope_key"] == "新发地批发市场"


def test_trend_returns_series(client):
    body = client.get("/api/trend", params={"products": "大白菜,土豆", "days": 7}).json()
    assert body["code"] == 0
    assert len(body["data"]) == 2
    assert len(body["data"][0]["points"]) == 7


def test_ranking_limits_rows(client):
    body = client.get("/api/ranking", params={"category": "蔬菜", "limit": 10}).json()
    assert body["code"] == 0
    assert 0 < len(body["data"]) <= 10
    assert body["data"][0]["rank_no"] == 1


def test_price_index_series(client):
    body = client.get(
        "/api/index", params={"category": "蔬菜", "province": "北京", "months": 6}
    ).json()
    assert body["code"] == 0
    assert len(body["data"]) == 6
    assert body["data"][-1]["month"] > body["data"][0]["month"]


def test_first_user_is_admin(client):
    body = client.get("/api/auth/me").json()
    assert body["data"]["role"] == "admin"


def test_user_list_requires_admin(client):
    body = client.get("/api/users").json()
    assert body["code"] == 0
    usernames = [row["username"] for row in body["data"]]
    assert USERNAME in usernames


def test_viewer_cannot_manage_users(client):
    client.post("/api/auth/register", json={"username": VIEWER_NAME, "password": PASSWORD})
    viewer = TestClient(app)
    token = viewer.post(
        "/api/auth/login", json={"username": VIEWER_NAME, "password": PASSWORD}
    ).json()["data"]["token"]
    viewer.headers.update({"Authorization": f"Bearer {token}"})

    assert viewer.get("/api/users").status_code == 403
    # 普通用户仍可访问业务数据
    assert viewer.get("/api/kpi").status_code == 200


def test_disable_and_enable_user(client):
    rows = client.get("/api/users").json()["data"]
    target = next(row for row in rows if row["username"] == VIEWER_NAME)

    disabled = client.patch(f"/api/users/{target['id']}", json={"is_active": False})
    assert disabled.status_code == 200
    assert disabled.json()["data"]["is_active"] == 0

    blocked = TestClient(app).post(
        "/api/auth/login", json={"username": VIEWER_NAME, "password": PASSWORD}
    )
    assert blocked.status_code == 403

    enabled = client.patch(f"/api/users/{target['id']}", json={"is_active": True})
    assert enabled.json()["data"]["is_active"] == 1


def test_reset_password(client):
    rows = client.get("/api/users").json()["data"]
    target = next(row for row in rows if row["username"] == VIEWER_NAME)

    response = client.post(
        f"/api/users/{target['id']}/password", json={"password": "newpass123"}
    )
    assert response.status_code == 200

    login = TestClient(app).post(
        "/api/auth/login", json={"username": VIEWER_NAME, "password": "newpass123"}
    )
    assert login.status_code == 200


def test_cannot_demote_last_admin(client):
    me = client.get("/api/auth/me").json()["data"]
    rows = client.get("/api/users").json()["data"]
    admin = next(row for row in rows if row["username"] == me["username"])

    response = client.patch(f"/api/users/{admin['id']}", json={"role": "viewer"})
    assert response.status_code == 400
