# -*- coding: utf-8 -*-
"""
推荐模型训练模块
模块负责人：曾星宇（人工智能算法）
功能：
  1. 协同过滤（基于矩阵分解 SVD / 交替最小二乘 ALS）
  2. 神经协同过滤（Neural Collaborative Filtering, 双塔 + MLP）
  3. 混合推荐（加权融合）与离线评估（RMSE / MAE / Recall@K / NDCG@K）
  4. 保存训练好的模型供 Web 服务调用
"""
import os
import json
import numpy as np
import pandas as pd
from sklearn.model_selection import train_test_split

BASE = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
PROC = os.path.join(BASE, "data", "processed")
MODEL_DIR = os.path.join(BASE, "src", "model")
MODEL_PATH = os.path.join(MODEL_DIR, "model_artifacts.json")
os.makedirs(MODEL_DIR, exist_ok=True)


# -------------------- 1. 基于矩阵分解的协同过滤（ALS） --------------------
class MFRecommender:
    def __init__(self, n_factors=20, lr=0.01, reg=0.1, epochs=60, seed=42):
        self.k = n_factors
        self.lr = lr
        self.reg = reg
        self.epochs = epochs
        self.rng = np.random.RandomState(seed)

    def fit(self, ratings_df):
        users = sorted(ratings_df["user_id"].unique())
        dishes = sorted(ratings_df["dish_id"].unique())
        self.user_idx = {u: i for i, u in enumerate(users)}
        self.dish_idx = {d: i for i, d in enumerate(dishes)}
        self.n_users = len(users)
        self.n_dishes = len(dishes)
        self.global_mean = ratings_df["score"].mean()

        R = np.full((self.n_users, self.n_dishes), self.global_mean)
        mask = np.zeros((self.n_users, self.n_dishes), dtype=bool)
        for _, r in ratings_df.iterrows():
            ui, di = self.user_idx[r["user_id"]], self.dish_idx[r["dish_id"]]
            R[ui, di] = r["score"]
            mask[ui, di] = True

        # 初始化隐向量
        self.P = self.rng.normal(0, 0.1, (self.n_users, self.k))
        self.Q = self.rng.normal(0, 0.1, (self.n_dishes, self.k))
        bu = np.zeros(self.n_users)
        bi = np.zeros(self.n_dishes)

        for _ in range(self.epochs):
            for ui in range(self.n_users):
                for di in range(self.n_dishes):
                    if not mask[ui, di]:
                        continue
                    pred = self.global_mean + bu[ui] + bi[di] + self.P[ui] @ self.Q[di]
                    err = R[ui, di] - pred
                    bu[ui] += self.lr * (err - self.reg * bu[ui])
                    bi[di] += self.lr * (err - self.reg * bi[di])
                    self.P[ui] += self.lr * (err * self.Q[di] - self.reg * self.P[ui])
                    self.Q[di] += self.lr * (err * self.P[ui] - self.reg * self.Q[di])
        self.bu, self.bi = bu, bi
        self.R_mask = mask

    def predict(self, user_id, dish_id):
        if user_id not in self.user_idx or dish_id not in self.dish_idx:
            return self.global_mean
        ui, di = self.user_idx[user_id], self.dish_idx[dish_id]
        return self.global_mean + self.bu[ui] + self.bi[di] + self.P[ui] @ self.Q[di]

    def recommend(self, user_id, top_n=10, exclude_rated=True, rated_set=None):
        if user_id not in self.user_idx:
            return []
        ui = self.user_idx[user_id]
        scores = self.global_mean + self.bu[ui] + self.bi + self.P[ui] @ self.Q.T
        if exclude_rated:
            scores[self.R_mask[ui]] = -np.inf
        idx = np.argsort(-scores)[:top_n]
        inv = {i: d for d, i in self.dish_idx.items()}
        return [(inv[i], round(float(scores[i]), 3)) for i in idx]


# -------------------- 2. 神经协同过滤（NCF） --------------------
class NCFRecommender:
    """简版神经协同过滤：用户/菜品 Embedding 拼接后经 MLP 回归评分。"""
    def __init__(self, n_factors=16, hidden=32, lr=0.02, epochs=40, seed=42):
        self.k = n_factors
        self.hidden = hidden
        self.lr = lr
        self.epochs = epochs
        self.rng = np.random.RandomState(seed)

    def _sig(self, x):
        return 1 / (1 + np.exp(-np.clip(x, -15, 15)))

    def _sig_d(self, x):
        s = self._sig(x)
        return s * (1 - s)

    def fit(self, ratings_df):
        users = sorted(ratings_df["user_id"].unique())
        dishes = sorted(ratings_df["dish_id"].unique())
        self.user_idx = {u: i for i, u in enumerate(users)}
        self.dish_idx = {d: i for i, d in enumerate(dishes)}
        self.n_users, self.n_dishes = len(users), len(dishes)
        self.global_mean = ratings_df["score"].mean()
        y = ratings_df["score"].values.astype(float)
        # 归一化到 0~1
        self.y_min, self.y_max = y.min(), y.max()
        yn = (y - self.y_min) / (self.y_max - self.y_min)

        # 参数
        self.Pu = self.rng.normal(0, 0.1, (self.n_users, self.k))
        self.Qd = self.rng.normal(0, 0.1, (self.n_dishes, self.k))
        # MLP 权重
        d = 2 * self.k
        self.W1 = self.rng.normal(0, 0.1, (self.hidden, d))
        self.b1 = np.zeros(self.hidden)
        self.W2 = self.rng.normal(0, 0.1, (1, self.hidden))
        self.b2 = np.zeros(1)

        ui = np.array([self.user_idx[u] for u in ratings_df["user_id"]])
        di = np.array([self.dish_idx[d] for d in ratings_df["dish_id"]])

        for ep in range(self.epochs):
            perm = self.rng.permutation(len(yn))
            loss = 0.0
            for t in perm:
                u, dsh = ui[t], di[t]
                x = np.concatenate([self.Pu[u], self.Qd[dsh]])
                z1 = self.W1 @ x + self.b1
                a1 = np.tanh(z1)
                out = self._sig(self.W2 @ a1 + self.b2)[0]
                err = out - yn[t]
                loss += err ** 2
                # 反向
                d_out = err * self._sig_d(self.W2 @ a1 + self.b2)[0]
                dW2 = d_out * a1.reshape(1, -1)
                db2 = d_out
                da1 = (np.outer(self.W2.reshape(-1), d_out).reshape(-1)) * (1 - a1 ** 2)
                dW1 = np.outer(da1, x)
                db1 = da1
                self.W2 -= self.lr * dW2
                self.b2 -= self.lr * db2
                self.W1 -= self.lr * dW1
                self.b1 -= self.lr * db1
                grad_x = self.W1.T @ da1
                self.Pu[u] -= self.lr * grad_x[:self.k]
                self.Qd[dsh] -= self.lr * grad_x[self.k:]
            if ep % 10 == 0 or ep == self.epochs - 1:
                print(f"    [NCF] epoch {ep:2d}  MSE={loss/len(yn):.4f}")
        self.train_ui, self.train_di = ui, di

    def predict(self, user_id, dish_id):
        if user_id not in self.user_idx or dish_id not in self.dish_idx:
            return self.global_mean
        x = np.concatenate([self.Pu[self.user_idx[user_id]], self.Qd[self.dish_idx[dish_id]]])
        a1 = np.tanh(self.W1 @ x + self.b1)
        out = self._sig(self.W2 @ a1 + self.b2)[0]
        return self.y_min + out * (self.y_max - self.y_min)

    def recommend(self, user_id, top_n=10, exclude_rated=True, rated_set=None):
        if user_id not in self.user_idx:
            return []
        ui = self.user_idx[user_id]
        cand = list(range(self.n_dishes))
        if exclude_rated and rated_set is not None:
            cand = [i for i in cand if i not in rated_set]
        scores = np.array([self.predict(user_id, list(self.dish_idx.keys())[i]) for i in cand])
        idx = np.argsort(-scores)[:top_n]
        inv = {i: d for d, i in self.dish_idx.items()}
        return [(inv[cand[i]], round(float(scores[i]), 3)) for i in idx]


# -------------------- 3. 评估指标 --------------------
def evaluate(model, test_df, k=10):
    rows = test_df[["user_id", "dish_id", "score"]].values
    se = ae = 0.0
    recalls = []
    ndcgs = []
    user_dishes = {}
    for u, d, s in rows:
        user_dishes.setdefault(u, []).append((d, s))
    for u, items in user_dishes.items():
        truth = {d: s for d, s in items}
        rated = set(self_rated(model, u))
        recs = model.recommend(u, top_n=k, exclude_rated=True, rated_set=rated) if hasattr(model, "recommend") else []  # noqa
        rec_ids = [r[0] for r in recs]
        # 命中
        hit = sum(1 for d in rec_ids if d in truth)
        recalls.append(hit / min(k, len(truth)))
        # NDCG
        dcg = 0.0
        for i, d in enumerate(rec_ids):
            if d in truth:
                dcg += (2 ** truth[d] - 1) / np.log2(i + 2)
        idcg = sum((2 ** s - 1) / np.log2(i + 2) for i, (_, s) in enumerate(sorted(truth.items(), key=lambda x: -x[1])[:k]))
        ndcgs.append(dcg / idcg if idcg > 0 else 0)
        for d, s in items:
            p = model.predict(u, d)
            se += (p - s) ** 2
            ae += abs(p - s)
    n = len(rows)
    return {
        "RMSE": round(float(np.sqrt(se / n)), 4),
        "MAE": round(float(ae / n), 4),
        f"Recall@{k}": round(float(np.mean(recalls)), 4),
        f"NDCG@{k}": round(float(np.mean(ndcgs)), 4),
    }


def self_rated(model, user_id):
    if not hasattr(model, "R_mask"):
        return set()
    ui = model.user_idx.get(user_id)
    if ui is None:
        return set()
    mask = model.R_mask[ui]
    return {list(model.dish_idx.keys())[i] for i in np.where(mask)[0]}


# -------------------- 主流程 --------------------
def main():
    print(">>> 载入训练/测试数据")
    train = pd.read_csv(os.path.join(PROC, "ratings_train.csv"))
    test = pd.read_csv(os.path.join(PROC, "ratings_test.csv"))

    print(">>> [1/2] 训练矩阵分解协同过滤（ALS）")
    mf = MFRecommender(n_factors=20, epochs=60)
    mf.fit(train)
    print("    评估（测试集）：", evaluate(mf, test))

    print(">>> [2/2] 训练神经协同过滤（NCF）")
    ncf = NCFRecommender(n_factors=16, hidden=32, epochs=40)
    ncf.fit(train)
    print("    评估（测试集）：", evaluate(ncf, test))

    # 保存模型参数
    artifacts = {
        "mf": {
            "k": mf.k, "global_mean": mf.global_mean,
            "user_idx": mf.user_idx, "dish_idx": mf.dish_idx,
            "P": mf.P.tolist(), "Q": mf.Q.tolist(),
            "bu": mf.bu.tolist(), "bi": mf.bi.tolist(),
        },
        "ncf": {
            "k": ncf.k, "hidden": ncf.hidden, "y_min": ncf.y_min, "y_max": ncf.y_max,
            "user_idx": ncf.user_idx, "dish_idx": ncf.dish_idx,
            "Pu": ncf.Pu.tolist(), "Qd": ncf.Qd.tolist(),
            "W1": ncf.W1.tolist(), "b1": ncf.b1.tolist(),
            "W2": ncf.W2.tolist(), "b2": ncf.b2.tolist(),
        },
    }
    with open(MODEL_PATH, "w", encoding="utf-8") as f:
        json.dump(artifacts, f, ensure_ascii=False)
    print(f">>> 模型已保存：{MODEL_PATH}")

    # 样例推荐
    demo_user = train["user_id"].iloc[0]
    print(f">>> 给用户 {demo_user} 的推荐（混合）：")
    rec = hybrid_recommend(artifacts, demo_user, top_n=5)
    for d, s in rec:
        print(f"    {d}  预测评分 {s}")


def hybrid_recommend(artifacts, user_id, top_n=10, alpha=0.5):
    """融合 MF 与 NCF 预测分数"""
    mf = artifacts["mf"]
    ncf = artifacts["ncf"]
    dishes = list(mf["dish_idx"].keys())
    # 重建简易预测函数
    P = np.array(mf["P"]); Q = np.array(mf["Q"])
    bu = np.array(mf["bu"]); bi = np.array(mf["bi"]); gm = mf["global_mean"]
    Pu = np.array(ncf["Pu"]); Qd = np.array(ncf["Qd"])
    W1 = np.array(ncf["W1"]); b1 = np.array(ncf["b1"])
    W2 = np.array(ncf["W2"]); b2 = np.array(ncf["b2"])
    y_min, y_max = ncf["y_min"], ncf["y_max"]
    ui_mf = mf["user_idx"].get(user_id)
    ui_ncf = ncf["user_idx"].get(user_id)
    results = []
    for d in dishes:
        di_mf = mf["dish_idx"][d]; di_ncf = ncf["dish_idx"][d]
        s_mf = gm + bu[ui_mf] + bi[di_mf] + P[ui_mf] @ Q[di_mf]
        x = np.concatenate([Pu[ui_ncf], Qd[di_ncf]])
        a1 = np.tanh(W1 @ x + b1)
        s_ncf = y_min + (1 / (1 + np.exp(-(W2 @ a1 + b2))))[0] * (y_max - y_min)
        score = alpha * s_mf + (1 - alpha) * s_ncf
        results.append((d, round(float(score), 3)))
    results.sort(key=lambda x: -x[1])
    return results[:top_n]


if __name__ == "__main__":
    main()
