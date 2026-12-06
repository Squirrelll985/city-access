"""一键复现：数据生成 → 清洗 → 特征工程 → EDA → 建模 → 解释。"""
from __future__ import annotations

import argparse
import time

import config as cfg
import data_generator
import eda
import features
import interpretation
import modeling
import preprocessing


def run_step(name: str, func) -> None:
    start = time.perf_counter()
    print(f"\n{'=' * 20} {name} {'=' * 20}")
    func()
    print(f"[耗时] {name} 完成，用时 {time.perf_counter() - start:.1f} 秒")


def main() -> None:
    parser = argparse.ArgumentParser(description="工业设备异常状态识别全流程")
    parser.add_argument("--skip-generation", action="store_true",
                        help="复用 data/raw 下已有数据，不重新生成")
    args = parser.parse_args()

    if not args.skip_generation:
        run_step("1/6 数据生成", data_generator.main)
    run_step("2/6 数据清洗与划分", preprocessing.main)
    run_step("3/6 特征工程与筛选", features.main)
    run_step("4/6 探索性分析", eda.main)
    run_step("5/6 模型训练与评估", modeling.main)
    run_step("6/6 可解释性分析", interpretation.main)

    print("\n全部流程执行完毕。")
    print(f"图表目录：{cfg.FIGURE_DIR}")
    print(f"表格目录：{cfg.TABLE_DIR}")
    print(f"指标文件：{cfg.METRICS_PATH}")


if __name__ == "__main__":
    main()
