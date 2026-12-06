# -*- coding: utf-8 -*-
"""
数据预处理与特征工程模块
模块负责人：陈歆乐（数据采集、分析及预处理）
功能：
  1. 读取 raw 目录下的原始数据
  2. 数据清洗（去重、缺失值处理、异常值过滤）
  3. 特征工程（菜品特征向量化，供推荐模型使用）
  4. 划分训练集 / 测试集
  5. 统计分析，输出数据概览
"""
import os
import sys
import json
import pandas as pd
import numpy as np

BASE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
RAW = os.path.join(BASE, "data", "raw")
PROC = os.path.join(BASE, "data", "processed")
os.makedirs(PROC, exist_ok=True)


def load_raw():
    menu = pd.read_csv(os.path.join(RAW, "menu_raw.csv"))
    users = pd.read_csv(os.path.join(RAW, "users_raw.csv"))
    ratings = pd.read_csv(os.path.join(RAW, "ratings_raw.csv"))
    return menu, users, ratings


def clean(menu, users, ratings):
    """数据清洗"""
    log = []
    # 1. 去重
    before = len(ratings)
    ratings = ratings.drop_duplicates(subset=["user_id", "dish_id"])
    log.append(f"评分去重：{before} -> {len(ratings)}")

    # 2. 评分范围约束
    ratings = ratings[(ratings["score"] >= 1) & (ratings["score"] <= 5)]
    # 3. 价格/热量异常过滤（3σ 原则）
    for col in ["price", "calorie", "protein"]:
        mean, std = menu[col].mean(), menu[col].std()
        mask = (menu[col] > mean - 3 * std) & (menu[col] < mean + 3 * std)
        dropped = (~mask).sum()
        menu = menu[mask]
        if dropped:
            log.append(f"菜品[{col}]异常剔除：{dropped} 条")
    # 4. 仅保留有效用户-菜品关联
    valid_d = set(menu["dish_id"])
    valid_u = set(users["user_id"])
    ratings = ratings[ratings["dish_id"].isin(valid_d) & ratings["user_id"].isin(valid_u)]
    log.append(f"清洗后评分记录：{len(ratings)}，菜品：{len(menu)}，用户：{len(users)}")
    return menu, users, ratings, log


def feature_engineering(menu):
    """菜品特征工程：类别变量 one-hot，数值变量归一化"""
    # 类别特征
    cat_feats = pd.get_dummies(menu[["canteen", "category", "taste", "nutrition"]], prefix_sep="_")
    # 数值特征归一化
    num_cols = ["price", "calorie", "protein", "month_sales"]
    num_norm = menu[num_cols].copy()
    num_norm = (num_norm - num_norm.min()) / (num_norm.max() - num_norm.min())
    feat = pd.concat([menu[["dish_id"]], num_norm, cat_feats], axis=1)
    return feat


def split_train_test(ratings, test_ratio=0.2, seed=42):
    rng = np.random.RandomState(seed)
    ratings = ratings.sample(frac=1, random_state=seed).reset_index(drop=True)
    n_test = int(len(ratings) * test_ratio)
    test = ratings.iloc[:n_test]
    train = ratings.iloc[n_test:]
    return train, test


def analyze(menu, ratings):
    """输出数据统计概览"""
    stats = {
        "菜品总数": int(len(menu)),
        "食堂数量": int(menu["canteen"].nunique()),
        "品类数量": int(menu["category"].nunique()),
        "评分记录数": int(len(ratings)),
        "平均评分": round(float(ratings["score"].mean()), 3),
        "评分标准差": round(float(ratings["score"].std()), 3),
        "用户数": int(ratings["user_id"].nunique()),
        "人均评分数": round(len(ratings) / ratings["user_id"].nunique(), 2),
        "价格区间": [float(menu["price"].min()), float(menu["price"].max())],
        "各食堂菜品数": menu["canteen"].value_counts().to_dict(),
        "各品类菜品数": menu["category"].value_counts().to_dict(),
        "评分分布": {
            k: int(v) for k, v in ratings["score"].round().value_counts().sort_index().items()
        },
    }
    return stats


def main():
    print(">>> 开始数据预处理")
    menu, users, ratings = load_raw()
    menu, users, ratings, log = clean(menu, users, ratings)
    for line in log:
        print("  -", line)

    feat = feature_engineering(menu)
    train, test = split_train_test(ratings)
    stats = analyze(menu, ratings)

    # 保存
    menu.to_csv(os.path.join(PROC, "menu_clean.csv"), index=False, encoding="utf-8-sig")
    users.to_csv(os.path.join(PROC, "users_clean.csv"), index=False, encoding="utf-8-sig")
    ratings.to_csv(os.path.join(PROC, "ratings_clean.csv"), index=False, encoding="utf-8-sig")
    train.to_csv(os.path.join(PROC, "ratings_train.csv"), index=False, encoding="utf-8-sig")
    test.to_csv(os.path.join(PROC, "ratings_test.csv"), index=False, encoding="utf-8-sig")
    feat.to_csv(os.path.join(PROC, "dish_features.csv"), index=False, encoding="utf-8-sig")

    with open(os.path.join(PROC, "data_stats.json"), "w", encoding="utf-8") as f:
        json.dump(stats, f, ensure_ascii=False, indent=2)

    print(">>> 预处理完成，输出位于：", PROC)
    print(">>> 数据概览：")
    print(json.dumps(stats, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
