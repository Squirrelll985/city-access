# -*- coding: utf-8 -*-
"""电商用户行为分析与智能营销系统 —— Web 可视化端。

启动：
    python -m ecom.app            # 默认 http://127.0.0.1:5000
数据来源：out/ 下的分析结果与模型文件，由 run_all.py 生成。
"""
from __future__ import annotations

import json
from pathlib import Path

import joblib
import numpy as np
import pandas as pd
from flask import Flask, render_template, request

from . import config, features

OUT = config.OUT_DIR
FIG = config.FIG_DIR

# 直接以图表目录作为静态资源目录，页面上按 /static/fig_xx.png 引用
app = Flask(__name__, template_folder="templates", static_folder=str(FIG),
            static_url_path="/static")


def _csv(name: str) -> pd.DataFrame:
    p = OUT / name
    return pd.read_csv(p, encoding="utf-8-sig") if p.exists() else pd.DataFrame()


def _json(name: str) -> dict:
    p = OUT / name
    return json.loads(p.read_text(encoding="utf-8")) if p.exists() else {}


def _records(df, cols: list[str] | None = None) -> list[dict]:
    if isinstance(df, list):
        return df
    if df is None or df.empty:
        return []
    if cols:
        df = df[[c for c in cols if c in df.columns]]
    return df.round(4).to_dict(orient="records")


@app.route("/")
def index():
    report = _json("run_report.json")
    eda = report.get("eda", {})
    monthly = eda.get("月度趋势", {})
    data_profile = _json("data_profile.json")
    kpi = data_profile.get("数据概况", {})
    buy = report.get("buy", {})
    churn = report.get("churn", {})
    cluster = report.get("cluster", {})
    rfm = report.get("rfm", {})
    cards = [
        {"label": "分析记录数", "value": f"{kpi.get('记录数', 0):,}", "unit": "条"},
        {"label": "有效订单", "value": f"{kpi.get('订单数', 0):,}", "unit": "笔"},
        {"label": "客户规模", "value": f"{kpi.get('客户数', 0):,}", "unit": "人"},
        {"label": "销售总额", "value": f"{kpi.get('销售总额', 0)/10000:,.1f}", "unit": "万英镑"},
    ]
    model_cards = [
        {"label": "购买预测最优模型", "value": buy.get("最优模型", "—"),
         "unit": f"AUC {buy.get('最优模型指标', {}).get('AUC', '—')}"},
        {"label": "流失预测最优模型", "value": churn.get("最优模型", "—"),
         "unit": f"AUC {churn.get('最优模型指标', {}).get('AUC', '—')}"},
        {"label": "用户分群数量", "value": cluster.get("k", "—"),
         "unit": f"轮廓系数 {cluster.get('轮廓系数', '—')}"},
        {"label": "高价值客户", "value": f"{rfm.get('高价值用户数', 0):,}",
         "unit": f"贡献 {rfm.get('高价值金额占比', 0):.1%} 销售额"},
    ]
    return render_template("index.html", page="index", cards=cards, model_cards=model_cards,
                           monthly=monthly, profile=kpi,
                           cluster_profile=_records(cluster.get("画像", []) if isinstance(cluster.get("画像"), list) else []),
                           insights=_build_insights(report))


def _build_insights(report: dict) -> list[str]:
    eda = report.get("eda", {})
    nodes = []
    try:
        t = eda["月度趋势"]
        nodes.append(f"销售高峰出现在 {t['峰值月份']}，单月销售额约 {t['峰值销售额']/10000:.1f} 万英镑，"
                     f"月均销售额 {t['月均销售额']/10000:.1f} 万英镑。")
    except Exception:
        pass
    try:
        c = eda["转化漏斗"]
        nodes.append(f"整体复购转化率约 {c['复购转化率']:.1%}，首单之后的二次触达是留存的关键位置。")
    except Exception:
        pass
    try:
        b = report["buy"]
        nodes.append(f"购买预测采用{b['最优模型']}建模，测试集 AUC 达到 "
                     f"{b['最优模型指标']['AUC']:.3f}，可在营销前对高概率用户优先投放。")
    except Exception:
        pass
    try:
        ch = report["churn"]
        nodes.append(f"流失预测的 AUC 为 {ch['最优模型指标']['AUC']:.3f}，模型可提前一个月识别高风险用户。")
    except Exception:
        pass
    return nodes


@app.route("/analysis")
def analysis_page():
    report = _json("run_report.json")
    eda = report.get("eda", {})
    funnel = _csv("funnel_stages.csv")
    return render_template("analysis.html", page="analysis",
                           monthly=eda.get("月度趋势", {}),
                           weekday=eda.get("时段分布", {}),
                           product=eda.get("商品分析", {}),
                           country=eda.get("区域分析", {}),
                           amount=eda.get("金额分布", {}),
                           funnel=_records(funnel),
                           convert=eda.get("转化漏斗", {}))


@app.route("/value")
def value_page():
    rfm = _csv("rfm_table.csv")
    seg = []
    if not rfm.empty:
        g = rfm.groupby("segment", observed=False).agg(
            用户数=("CustomerID", "count"), 平均R=("recency", "mean"),
            平均F=("frequency", "mean"), 平均M=("monetary", "mean"),
            总金额=("monetary", "sum"))
        g["用户占比"] = g["用户数"] / g["用户数"].sum()
        g["金额占比"] = g["总金额"] / g["总金额"].sum()
        seg = _records(g.reset_index())
    top = rfm.sort_values("monetary", ascending=False).head(12) if not rfm.empty else pd.DataFrame()
    return render_template("value.html", page="value", seg=seg,
                           top=_records(top, ["CustomerID", "recency", "frequency",
                                              "monetary", "R_score", "F_score", "M_score", "segment"]))


@app.route("/cluster")
def cluster_page():
    report = _json("run_report.json")
    profile = _csv("cluster_profile.csv")
    compare = _csv("cluster_compare.csv")
    return render_template("cluster.html", page="cluster",
                           profile=_records(profile),
                           compare=_records(compare),
                           k=report.get("cluster", {}).get("k", "—"),
                           sil=report.get("cluster", {}).get("轮廓系数", "—"))


@app.route("/predict", methods=["GET", "POST"])
def predict_page():
    metrics = _csv("buy_metrics.csv")
    summary = _json("buy_summary.json")
    feats = _csv("buy_features.csv")
    result, error = None, None
    cid_arg = request.values.get("customer_id") if request.method == "POST" else request.args.get("customer_id")
    if request.method == "POST" or cid_arg:
        cid = (cid_arg or "").strip()
        if not cid:
            error = "请输入客户编号"
        elif feats.empty:
            error = "尚未生成特征文件，请先运行 run_all.py"
        else:
            row = feats[feats["CustomerID"].astype(str) == cid]
            if row.empty:
                error = f"客户 {cid} 不在建模样本中"
            else:
                model_path = OUT / "buy_model.joblib"
                bundle = joblib.load(model_path)
                x = row[bundle["features"]].replace([np.inf, -np.inf], np.nan).fillna(0)
                p = float(bundle["model"].predict_proba(x)[:, 1][0])
                result = {
                    "customer_id": cid,
                    "probability": round(p, 4),
                    "label": "高购买意向" if p >= bundle["threshold"] else "一般意向",
                    "threshold": round(float(bundle["threshold"]), 3),
                    "recency": int(row["recency"].iloc[0]),
                    "frequency": int(row["frequency"].iloc[0]),
                    "monetary": round(float(row["monetary"].iloc[0]), 2),
                    "avg_order_value": round(float(row["avg_order_value"].iloc[0]), 2),
                }
    return render_template("predict.html", page="predict",
                           metrics=_records(metrics), summary=summary,
                           result=result, error=error,
                           sample=_records(feats.head(6), ["CustomerID", "recency", "frequency",
                                                           "monetary", "n_products"]))


@app.route("/churn")
def churn_page():
    metrics = _csv("churn_metrics.csv")
    summary = _json("churn_summary.json")
    levels = _csv("churn_risk_levels.csv")
    return render_template("churn.html", page="churn",
                           metrics=_records(metrics), summary=summary,
                           levels=_records(levels))


@app.route("/model")
def model_page():
    buy = _json("buy_summary.json")
    churn = _json("churn_summary.json")
    return render_template("model.html", page="model", buy=buy, churn=churn,
                           buy_metrics=_records(_csv("buy_metrics.csv")),
                           churn_metrics=_records(_csv("churn_metrics.csv")),
                           imbalance=_records(_csv("imbalance_study.csv")))


if __name__ == "__main__":
    app.run(host="127.0.0.1", port=5000, debug=False)
