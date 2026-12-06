from __future__ import annotations

import json
from pathlib import Path

import matplotlib.pyplot as plt
import numpy as np

from .common import FIGURE_DIR, RESULT_DIR, configure_chinese_font


def _save(fig, path: Path) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    fig.tight_layout()
    fig.savefig(path, dpi=180, bbox_inches="tight")
    plt.close(fig)


def plot_rule_metrics(metrics: dict) -> None:
    configure_chinese_font()
    names = ["Precision", "Recall", "F1"]
    vals = [metrics["overall"]["precision"], metrics["overall"]["recall"], metrics["overall"]["f1"]]
    fig, ax = plt.subplots(figsize=(7.2, 4.5))
    bars = ax.bar(names, np.array(vals) * 100)
    ax.set_ylim(0, 105)
    ax.set_ylabel("百分比（%）")
    ax.set_title("实验一：基于规则的信息提取")
    ax.grid(axis="y", alpha=0.2)
    for bar, value in zip(bars, vals):
        ax.text(bar.get_x() + bar.get_width()/2, value*100 + 1, f"{value*100:.2f}%", ha="center")
    _save(fig, FIGURE_DIR / "02_规则法指标.png")


def plot_bilstm_history(history: dict) -> None:
    configure_chinese_font()
    fig, ax1 = plt.subplots(figsize=(8.2, 4.8))
    epochs = history["epoch"]
    ax1.plot(epochs, history["train_loss"], marker="o", label="训练损失")
    ax1.set_xlabel("Epoch")
    ax1.set_ylabel("Loss")
    ax1.grid(alpha=0.2)
    ax2 = ax1.twinx()
    ax2.plot(epochs, np.array(history["dev_f1"]) * 100, marker="s", label="验证集实体F1")
    ax2.set_ylabel("F1（%）")
    ax2.set_ylim(0, 105)
    ax1.set_title("实验二：BiLSTM-CRF 训练过程")
    _save(fig, FIGURE_DIR / "03_BiLSTM训练曲线.png")


def plot_compare(rule: dict, hybrid: dict) -> None:
    configure_chinese_font()
    names = ["规则法", "BiLSTM-CRF+规则"]
    values = [rule["overall"]["f1"] * 100, hybrid["overall"]["f1"] * 100]
    fig, ax = plt.subplots(figsize=(7.2, 4.5))
    bars = ax.bar(names, values)
    ax.set_ylim(0, 105)
    ax.set_ylabel("F1（%）")
    ax.set_title("规则法与混合法效果对比")
    ax.grid(axis="y", alpha=0.2)
    for bar, value in zip(bars, values):
        ax.text(bar.get_x() + bar.get_width()/2, value + 1, f"{value:.2f}%", ha="center")
    _save(fig, FIGURE_DIR / "04_规则与混合对比.png")


def plot_bert_history(history: dict) -> None:
    configure_chinese_font()
    fig, ax1 = plt.subplots(figsize=(8.2, 4.8))
    epochs = history["epoch"]
    ax1.plot(epochs, history["train_loss"], label="训练损失")
    if "dev_loss" in history:
        ax1.plot(epochs, history["dev_loss"], label="验证损失")
    ax1.set_xlabel("Epoch")
    ax1.set_ylabel("Loss")
    ax1.grid(alpha=0.2)
    ax2 = ax1.twinx()
    ax2.plot(epochs, np.array(history["dev_micro_f1"]) * 100, label="验证 Micro-F1")
    ax2.set_ylabel("Micro-F1（%）")
    ax2.set_ylim(0, 105)
    ax1.set_title("实验四：BERT 多标签分类训练曲线")
    _save(fig, FIGURE_DIR / "07_BERT训练曲线.png")


def plot_bert_metrics(metrics: dict) -> None:
    configure_chinese_font()
    labels = metrics["labels"]
    values = np.array(metrics["per_label_f1"]) * 100
    fig, ax = plt.subplots(figsize=(8.5, 6.0))
    order = np.argsort(values)
    bars = ax.barh(np.arange(len(labels)), values[order])
    ax.set_yticks(np.arange(len(labels)), np.array(labels)[order])
    ax.set_xlim(0, 105)
    ax.set_xlabel("F1（%）")
    ax.set_title(f"BERT 测试集分疾病 F1（Micro-F1={metrics['micro_f1']*100:.2f}%）")
    ax.grid(axis="x", alpha=0.2)
    for bar, value in zip(bars, values[order]):
        ax.text(value + 0.5, bar.get_y() + bar.get_height()/2, f"{value:.1f}", va="center", fontsize=8)
    _save(fig, FIGURE_DIR / "08_BERT分类指标.png")


def plot_dashboard(summary: dict) -> None:
    configure_chinese_font()
    names = ["规则提取F1", "混合提取F1", "BERT Micro-F1", "BERT Macro-F1"]
    values = [
        summary["rule"]["f1"] * 100,
        summary["hybrid"]["f1"] * 100,
        summary["bert"]["micro_f1"] * 100,
        summary["bert"]["macro_f1"] * 100,
    ]
    fig, ax = plt.subplots(figsize=(9.0, 5.0))
    bars = ax.bar(names, values)
    ax.set_ylim(0, 105)
    ax.set_ylabel("百分比（%）")
    ax.set_title("医学 NLP 四模块综合实验结果")
    ax.grid(axis="y", alpha=0.2)
    ax.tick_params(axis="x", rotation=12)
    for bar, value in zip(bars, values):
        ax.text(bar.get_x() + bar.get_width()/2, value + 1, f"{value:.2f}%", ha="center")
    _save(fig, FIGURE_DIR / "10_综合仪表板.png")


def plot_all(summary: dict | None = None) -> None:
    """只生成实验图表，不生成或伪造任何 PyCharm 截图。"""
    if summary is None:
        summary = json.loads((RESULT_DIR / "experiment_summary.json").read_text(encoding="utf-8"))
    rule = json.loads((RESULT_DIR / "rule_metrics.json").read_text(encoding="utf-8"))
    hybrid = json.loads((RESULT_DIR / "hybrid_metrics.json").read_text(encoding="utf-8"))
    bilstm = json.loads((RESULT_DIR / "bilstm_history.json").read_text(encoding="utf-8"))
    bert_history = json.loads((RESULT_DIR / "bert_history.json").read_text(encoding="utf-8"))
    bert_metrics = json.loads((RESULT_DIR / "bert_test_metrics.json").read_text(encoding="utf-8"))
    plot_rule_metrics(rule)
    plot_bilstm_history(bilstm)
    plot_compare(rule, hybrid)
    plot_bert_history(bert_history)
    plot_bert_metrics(bert_metrics)
    plot_dashboard(summary)


if __name__ == "__main__":
    plot_all()
    print("实验可视化已更新到 figures/；本脚本不会生成 PyCharm 假截图。")
