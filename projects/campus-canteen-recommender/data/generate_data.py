# -*- coding: utf-8 -*-
"""
数据生成脚本（模拟校园食堂原始数据采集）
模块负责人：陈歆乐（数据采集、分析及预处理）
说明：为演示实训全流程，本脚本生成贴近真实场景的食堂菜品与用户评分原始数据。
实际项目中可替换为爬虫采集的校园一卡通消费记录或问卷数据。
"""
import csv
import os
import random

random.seed(2026)

BASE = os.path.dirname(os.path.abspath(__file__))
RAW = os.path.join(BASE, "raw")
os.makedirs(RAW, exist_ok=True)

CANTEENS = ["一食堂", "二食堂", "三食堂", "清真食堂", "教工食堂"]
CATEGORIES = ["快餐", "面条", "米饭套餐", "麻辣烫", "小吃", "汤粥", "饮品"]
TASTE = ["清淡", "微辣", "中辣", "重口"]
NUTRI_LEVEL = ["低卡", "均衡", "高热量"]

# 菜品名称词根，用于组合出丰富的菜品
DISH_ROOTS = [
    "红烧肉", "宫保鸡丁", "鱼香肉丝", "番茄炒蛋", "青椒肉丝", "土豆烧牛肉",
    "糖醋里脊", "麻婆豆腐", "酸辣土豆丝", "清蒸鱼", "口水鸡", "回锅肉",
    "辣子鸡", "蒜蓉西兰花", "紫菜蛋花汤", "排骨汤", "牛肉粉", "热干面",
    "炸酱面", "馄饨", "小笼包", "煎饼", "烤冷面", "手抓饼", "麻辣香锅",
    "黄焖鸡米饭", "盖浇饭", "蛋炒饭", "皮蛋瘦肉粥", "豆浆油条", "关东煮",
]

DEPARTMENTS = ["计算机学院", "电气学院", "土木学院", "经管学院", "外国语学院", "艺术学院"]


def gen_menu(n=60):
    rows = []
    for i in range(1, n + 1):
        root = random.choice(DISH_ROOTS)
        canteen = random.choice(CANTEENS)
        cat = random.choice(CATEGORIES)
        price = round(random.uniform(4.0, 22.0), 1)
        cal = random.randint(180, 900)
        protein = random.randint(6, 45)
        taste = random.choice(TASTE)
        nutri = random.choice(NUTRI_LEVEL)
        rating_base = round(random.uniform(3.2, 4.8), 1)
        rows.append({
            "dish_id": f"D{i:03d}",
            "name": root,
            "canteen": canteen,
            "category": cat,
            "price": price,
            "calorie": cal,
            "protein": protein,
            "taste": taste,
            "nutrition": nutri,
            "avg_score": rating_base,
            "month_sales": random.randint(120, 3200),
        })
    return rows


def gen_users(n=400):
    rows = []
    for i in range(1, n + 1):
        rows.append({
            "user_id": f"U{i:04d}",
            "department": random.choice(DEPARTMENTS),
            "prefer_taste": random.choice(TASTE),
            "prefer_category": random.choice(CATEGORIES),
            "budget": round(random.uniform(8.0, 20.0), 1),
            "health_goal": random.choice(["减脂", "增肌", "维持", "无所谓"]),
        })
    return rows


def gen_ratings(users, menu, density=0.12):
    """生成稀疏评分矩阵（模拟用户真实打分偏好）"""
    rows = []
    uid_map = {u["user_id"]: u for u in users}
    for u in users:
        # 每个用户评分 8~25 个菜品
        k = random.randint(8, 25)
        chosen = random.sample(menu, min(k, len(menu)))
        for m in chosen:
            # 基础分 + 口味契合 + 预算契合 + 噪声
            score = m["avg_score"]
            if u["prefer_taste"] == m["taste"]:
                score += 0.4
            if u["prefer_category"] == m["category"]:
                score += 0.3
            if abs(u["budget"] - m["price"]) < 4:
                score += 0.2
            score += random.uniform(-0.5, 0.5)
            score = max(1.0, min(5.0, round(score, 1)))
            rows.append({
                "user_id": u["user_id"],
                "dish_id": m["dish_id"],
                "score": score,
                "timestamp": random.randint(20260601, 20260710),
            })
    return rows


def write_csv(path, rows, fieldnames):
    with open(path, "w", newline="", encoding="utf-8-sig") as f:
        w = csv.DictWriter(f, fieldnames=fieldnames)
        w.writeheader()
        w.writerows(rows)


def main():
    menu = gen_menu(60)
    users = gen_users(400)
    ratings = gen_ratings(users, menu)
    write_csv(os.path.join(RAW, "menu_raw.csv"), menu, list(menu[0].keys()))
    write_csv(os.path.join(RAW, "users_raw.csv"), users, list(users[0].keys()))
    write_csv(os.path.join(RAW, "ratings_raw.csv"), ratings, list(ratings[0].keys()))
    print(f"数据生成完成：菜品{len(menu)} 用户{len(users)} 评分记录{len(ratings)}")
    print(f"存放于：{RAW}")


if __name__ == "__main__":
    main()
