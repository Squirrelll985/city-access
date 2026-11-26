# -*- coding: utf-8 -*-
"""一键复现全部分析流程：数据清洗 -> 行为分析 -> RFM -> 聚类 -> 购买预测 -> 流失预测。

用法：
    python run_all.py            # 完整运行
    python run_all.py --stage eda
"""
from __future__ import annotations

import argparse
import json
import sys
import time
from pathlib import Path

import numpy as np
import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parent / "src"))

from ecom import analysis, behavior, clustering, config, data_pipeline, features, modeling


def _rule(text: str) -> None:
    print("\n" + "=" * 68)
    print(text)
    print("=" * 68)


def stage_data() -> dict:
    _rule("1. 数据读取与清洗")
    df, meta = data_pipeline.run(save=True)
    print(json.dumps(meta, ensure_ascii=False, indent=2))
    return meta


def stage_eda() -> dict:
    _rule("2. 用户行为分析")
    df, _ = data_pipeline.run(save=False)
    summary = {
        "月度趋势": analysis.monthly_trend(df),
        "时段分布": analysis.weekday_hour_heatmap(df),
        "商品分析": analysis.product_analysis(df),
        "区域分析": analysis.country_analysis(df),
        "金额分布": analysis.amount_distribution(df),
        "转化漏斗": analysis.conversion_funnel(df),
    }
    analysis.save_summary(summary)
    print(json.dumps({k: v for k, v in summary.items() if k != "月度趋势"},
                     ensure_ascii=False, indent=2)[:2000])
    return summary


def stage_behavior() -> dict:
    _rule("3. 埋点行为漏斗")
    res = behavior.run(save=True)
    pd.DataFrame(res["漏斗"]).to_string()
    print(pd.DataFrame(res["漏斗"]).to_string(index=False))
    return res


def stage_rfm() -> dict:
    _rule("4. RFM 用户价值分层")
    df, _ = data_pipeline.run(save=False)
    ref = str(df["InvoiceDate"].max().date())
    rfm = features.rfm_table(df, ref)
    res = analysis.rfm_visual(rfm)
    rfm.to_csv(config.OUT_DIR / "rfm_table.csv", index=False, encoding="utf-8-sig")
    print(pd.DataFrame(res["分层统计"]).to_string(index=False))
    res["参考日期"] = ref
    res["总体RFM均值"] = {"R": round(float(rfm["recency"].mean()), 2),
                      "F": round(float(rfm["frequency"].mean()), 2),
                      "M": round(float(rfm["monetary"].mean()), 2)}
    return res


def stage_cluster() -> dict:
    _rule("5. 用户群体聚类")
    df, _ = data_pipeline.run(save=False)
    feats = features.user_features(df, str(df["InvoiceDate"].max().date()))
    res = clustering.run(feats, str(df["InvoiceDate"].max().date()), k=5)
    print(res["画像"].to_string(index=False))
    print(res["算法对比"].to_string(index=False))
    return {"k": res["k"], "轮廓系数": res["轮廓系数"],
            "画像": res["画像"].to_dict(orient="records"),
            "算法对比": res["算法对比"].to_dict(orient="records"),
            "命名": res["命名"]}


def stage_buy() -> dict:
    _rule("6. 用户购买行为预测")
    df, _ = data_pipeline.run(save=False)
    feats, y, meta = features.build_buy_dataset(df)
    x, y = features.prepare_xy(feats, y)
    print(json.dumps(meta, ensure_ascii=False, indent=2))
    feats.to_csv(config.OUT_DIR / "buy_features.csv", index=False, encoding="utf-8-sig")

    res = modeling.evaluate(x, y, "buy", "购买预测")
    print(res["指标表"].to_string(index=False))
    tune_res = modeling.tune(x, y, "购买预测")
    print(json.dumps(tune_res, ensure_ascii=False, indent=2))
    imb = modeling.imbalance_study(x, y, "购买预测", "fig_buy_imbalance.png")
    print(imb["对比表"].to_string(index=False))

    x_te, y_te, p = res["测试集"]
    top = modeling.top_customers_scoring("buy", feats.iloc[x_te.index], p, y_te,
                                        res["最优模型指标"]["阈值"])

    # 名单效果：命中率、名单外命中率与相对提升
    thr = float(res["最优模型指标"]["阈值"])
    sel = p >= thr
    n_sel = int(sel.sum())
    tp = int(y_te[sel].sum())
    base_rate = float(y_te.mean())
    list_effect = {
        "名单人数": n_sel,
        "名单外人数": int(len(y_te) - n_sel),
        "名单命中人数": tp,
        "名单命中率": round(tp / max(n_sel, 1), 4),
        "名单外命中率": round((int(y_te.sum()) - tp) / max(len(y_te) - n_sel, 1), 4),
        "整体购买率": round(base_rate, 4),
        "相对提升": round((tp / max(n_sel, 1)) / max(base_rate, 1e-6), 2),
    }
    modeling.dump_json({"数据集": meta, "调参": tune_res,
                        "最优模型": res["最优模型"],
                        "最优模型指标": res["最优模型指标"],
                        "名单效果": list_effect}, "buy_summary.json")
    return {"数据集": meta, "指标表": res["指标表"].to_dict(orient="records"),
            "最优模型": res["最优模型"], "最优模型指标": res["最优模型指标"],
            "调参": tune_res, "不平衡": imb["对比表"].to_dict(orient="records"),
            "名单效果": list_effect,
            "特征重要性": pd.Series(res["特征重要性"], index=x.columns)
                            .sort_values(ascending=False).head(10).round(4).to_dict(),
            "高风险顾客": top.to_dict(orient="records")}


def stage_churn() -> dict:
    _rule("7. 用户流失预测")
    df, _ = data_pipeline.run(save=False)
    feats, y, meta = features.build_churn_dataset(df)
    x, y = features.prepare_xy(feats, y)
    print(json.dumps(meta, ensure_ascii=False, indent=2))
    feats.to_csv(config.OUT_DIR / "churn_features.csv", index=False, encoding="utf-8-sig")

    res = modeling.evaluate(x, y, "churn", "流失预测")
    print(res["指标表"].to_string(index=False))
    imb = modeling.imbalance_study(x, y, "流失预测", "fig_churn_imbalance.png")
    print(imb["对比表"].to_string(index=False))

    # 流失风险四级分层：按预测概率的分位数划分，保证每档都有足够的干预对象
    x_te, y_te, prob = res["测试集"]
    q_hi, q_mid, q_low = (np.quantile(prob, 0.80), np.quantile(prob, 0.60),
                          np.quantile(prob, 0.30))
    risk = np.where(prob >= q_hi, "高风险流失",
             np.where(prob >= q_mid, "潜在流失",
               np.where(prob >= q_low, "一般活跃", "高活跃")))
    tmp = pd.DataFrame({"风险等级": risk, "实际流失": y_te.values, "概率": prob})
    agg = (tmp.groupby("风险等级")
              .agg(用户数=("概率", "size"), 平均概率=("概率", "mean"),
                   实际流失率=("实际流失", "mean")).reset_index())
    order = {"高活跃": 0, "一般活跃": 1, "潜在流失": 2, "高风险流失": 3}
    agg["_o"] = agg["风险等级"].map(order)
    agg = agg.sort_values("_o").drop(columns="_o")
    agg["占比"] = (agg["用户数"] / agg["用户数"].sum())
    agg = agg.round({"平均概率": 4, "实际流失率": 4, "占比": 4})
    risk_df = agg[["风险等级", "用户数", "占比", "平均概率", "实际流失率"]]
    risk_df.to_csv(config.OUT_DIR / "churn_risk_levels.csv", index=False, encoding="utf-8-sig")

    plt = config.setup_plot_style()
    fig2, ax = plt.subplots(figsize=(6.6, 3.5))
    colors = ["#9BBB59", "#4F81BD", "#F79646", "#C0504D"]
    bars = ax.bar(risk_df["风险等级"], risk_df["用户数"], color=colors, alpha=0.92, width=0.55)
    for b_, v, r in zip(bars, risk_df["用户数"], risk_df["实际流失率"]):
        ax.text(b_.get_x() + b_.get_width() / 2, v + risk_df["用户数"].max() * 0.02,
                f"{v}人\n流失率{r:.0%}", ha="center", fontsize=8.4)
    ax.set_ylim(0, risk_df["用户数"].max() * 1.25)
    ax.set_ylabel("用户数")
    ax.set_title("流失风险等级分布与各等级实际流失率")
    ax.grid(axis="x", visible=False)
    fig2.tight_layout()
    fig2.savefig(config.FIG_DIR / "fig_13_churn_risk.png", facecolor="white")
    plt.close(fig2)

    modeling.dump_json({"数据集": meta, "最优模型": res["最优模型"],
                        "最优模型指标": res["最优模型指标"]}, "churn_summary.json")
    return {"数据集": meta, "指标表": res["指标表"].to_dict(orient="records"),
            "最优模型": res["最优模型"], "最优模型指标": res["最优模型指标"],
            "风险分级": risk_df.to_dict(orient="records"),
            "不平衡": imb["对比表"].to_dict(orient="records"),
            "特征重要性": pd.Series(res["特征重要性"], index=x.columns)
                            .sort_values(ascending=False).head(10).round(4).to_dict()}


STAGES = {"data": stage_data, "eda": stage_eda, "behavior": stage_behavior,
          "rfm": stage_rfm, "cluster": stage_cluster,
          "buy": stage_buy, "churn": stage_churn}


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--stage", default="all",
                        choices=["all", *STAGES.keys()])
    args = parser.parse_args()
    t0 = time.time()
    todo = list(STAGES) if args.stage == "all" else [args.stage]
    report_path = config.OUT_DIR / "run_report.json"
    report = {}
    if report_path.exists() and args.stage != "all":
        try:
            report = json.loads(report_path.read_text(encoding="utf-8"))
        except Exception:
            report = {}
    for name in todo:
        report[name] = STAGES[name]()
    report_path.write_text(
        json.dumps(report, ensure_ascii=False, indent=2, default=str), encoding="utf-8")
    print(f"\n全部流程完成，耗时 {time.time() - t0:.1f}s，输出目录：{config.OUT_DIR}")


if __name__ == "__main__":
    main()
