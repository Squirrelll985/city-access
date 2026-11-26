"""系统级配置：研究范围、设施分类、步行参数与评价阈值。"""
from __future__ import annotations

import math
from pathlib import Path

BASE_DIR = Path(__file__).resolve().parent.parent
DATA_DIR = BASE_DIR / "data"
CITY_DATA_PATH = DATA_DIR / "demo_city.json"

# 示范片区中心（成都市锦江区东湖片区附近）。地图为示意性矢量底图，
# 用于课程演示，不代表真实测绘成果。
LON0 = 104.0835
LAT0 = 30.6420
M_PER_DEG_LAT = 111_132.0
M_PER_DEG_LON = 111_320.0 * math.cos(math.radians(LAT0))

WALK_SPEED = 1.10  # m/s，兼顾老人、儿童及过街等待的保守步速
TIME_BANDS = (300, 600, 900)
BAND_LABELS = {300: "5分钟", 600: "10分钟", 900: "15分钟"}
DEFAULT_BAND = 900

CATEGORIES = {
    "market": {
        "name": "菜场",
        "full_name": "生鲜菜场",
        "color": "#C96A3D",
        "soft": "#F4DED1",
        "icon": "market",
        "standard": "步行15分钟可达生鲜购物点",
        "advice": "结合社区闲置用房、架空层或街角空间，增设生鲜便民菜店 / 社区市集。",
    },
    "pharmacy": {
        "name": "药店",
        "full_name": "药店与健康服务",
        "color": "#3E7CB1",
        "soft": "#DCE8F2",
        "icon": "pharmacy",
        "standard": "步行15分钟可达药店或社区卫生服务站",
        "advice": "引入连锁药房、社区卫生服务站代配药窗口，补齐日常用药最后一公里。",
    },
    "park": {
        "name": "公园",
        "full_name": "公园绿地",
        "color": "#4E8C5A",
        "soft": "#DFEBD8",
        "icon": "park",
        "standard": "步行15分钟可达公园绿地或口袋公园",
        "advice": "利用拆违腾退地、桥下空间和边角地建设口袋公园，串联社区绿道。",
    },
    "school": {
        "name": "学校",
        "full_name": "基础教育设施",
        "color": "#8A6AAE",
        "soft": "#E8E0F0",
        "icon": "school",
        "standard": "步行15分钟可达幼儿园或义务教育学校",
        "advice": "结合学位缺口增开普惠托育点，优化学区边界并完善通学路径安全设计。",
    },
}
CATEGORY_ORDER = ("market", "pharmacy", "park", "school")

# 15 分钟生活圈评价阈值
COVERAGE_TARGET = 0.80
GRADE_STOPS = ((85, "A"), (75, "B+"), (65, "B"), (55, "C"), (0, "D"))

DATA_NOTE = "示范片区 · 示意性矢量底图与模拟设施数据，仅用于系统演示"
DISTRICT_NAME = "云溪市 · 东湖片区"
CITY_NAME = "云溪市"
