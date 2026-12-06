from __future__ import annotations

import argparse
import json
import platform
import sys
import time

import sklearn
import torch

from src.bert_predict import run_bert
from src.common import RESULT_DIR, ensure_dirs, write_json
from src.generate_data import generate_all
from src.hybrid_extraction import run_hybrid_evaluation
from src.rule_extraction import run_rule_evaluation
from src.visualize_results import plot_all


def main(force: bool = False, make_figures: bool = True) -> dict:
    ensure_dirs()
    started = time.perf_counter()
    print("=" * 76)
    print("医学自然语言处理综合实验：四模块一键运行")
    print("=" * 76)
    print(f"Python: {sys.version.split()[0]} | PyTorch: {torch.__version__} | Device: {'CUDA' if torch.cuda.is_available() else 'CPU'}")
    print()

    print("[1/5] 生成并划分脱敏教学数据")
    dataset = generate_all()

    print("[2/5] 实验一：基于规则的信息提取")
    rule = run_rule_evaluation()
    print(f"      P={rule['overall']['precision']*100:.2f}%  R={rule['overall']['recall']*100:.2f}%  F1={rule['overall']['f1']*100:.2f}%")

    print("[3/5] 实验二：BiLSTM-CRF 与规则的混合提取")
    hybrid = run_hybrid_evaluation(force_train=force)
    print(f"      P={hybrid['overall']['precision']*100:.2f}%  R={hybrid['overall']['recall']*100:.2f}%  F1={hybrid['overall']['f1']*100:.2f}%")

    print("[4/5] 实验三、四：BERT 预处理 + 多标签疾病预测")
    bert = run_bert(force_train=force)
    print(f"      Micro-F1={bert['test']['micro_f1']*100:.2f}%  Macro-F1={bert['test']['macro_f1']*100:.2f}%  Exact={bert['test']['exact_match']*100:.2f}%")

    elapsed = round(time.perf_counter() - started, 2)
    summary = {
        "dataset": dataset,
        "rule": rule["overall"],
        "hybrid": hybrid["overall"],
        "bert": bert["test"],
        "elapsed_seconds": elapsed,
        "environment": {
            "python": sys.version.split()[0],
            "platform": platform.platform(),
            "torch": torch.__version__,
            "scikit_learn": sklearn.__version__,
            "device": "cuda" if torch.cuda.is_available() else "cpu",
        },
    }
    write_json(RESULT_DIR / "experiment_summary.json", summary)
    if make_figures:
        plot_all(summary)

    print("[5/5] 完成：结果保存到 results/，图表保存到 figures/")
    print("-" * 76)
    print(json.dumps({
        "规则法F1": f"{rule['overall']['f1']*100:.2f}%",
        "混合法F1": f"{hybrid['overall']['f1']*100:.2f}%",
        "BERT Micro-F1": f"{bert['test']['micro_f1']*100:.2f}%",
        "BERT Macro-F1": f"{bert['test']['macro_f1']*100:.2f}%",
        "总耗时(秒)": elapsed,
    }, ensure_ascii=False, indent=2))
    return summary


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="四项医学 NLP 实验一键运行")
    parser.add_argument("--force", action="store_true", help="强制重新训练 BiLSTM-CRF 和 BERT；截图时不要加")
    parser.add_argument("--no-figures", action="store_true", help="不重新生成可视化图表")
    args = parser.parse_args()
    main(force=args.force, make_figures=not args.no_figures)
