"""数据清洗与训练/测试集划分。

原则：与标签无关的规则清洗可在划分前完成；缺失值填补、异常值截尾
等依赖数据分布的参数只在训练集上拟合，防止信息泄漏。
"""
from __future__ import annotations

import json

import numpy as np
import pandas as pd
from sklearn.model_selection import train_test_split

import config as cfg

# 领域允许范围，超出者视为传感器故障而非真实工况。
VALID_RANGES = {
    "ambient_temp": (-20, 60),
    "humidity": (0, 100),
    "load_pct": (0, 120),
    "speed_rpm": (0, 4000),
    "torque_nm": (0, 60),
    "vibration_x": (0, 100),
    "vibration_y": (0, 100),
    "vibration_z": (0, 100),
    "bearing_temp": (-10, 160),
    "motor_current": (0, 100),
    "voltage": (300, 450),
    "oil_pressure": (0, 10),
    "oil_particle": (0, 500),
    "acoustic_db": (30, 140),
    "run_hours": (0, 100000),
    "maintenance_days": (0, 3650),
    "load_change": (0, 100),
}


def load_raw() -> pd.DataFrame:
    if not cfg.RAW_PATH.exists():
        raise FileNotFoundError(f"未找到原始数据：{cfg.RAW_PATH}，请先运行 data_generator.py")
    return pd.read_csv(cfg.RAW_PATH, encoding="utf-8-sig", parse_dates=["timestamp"])


def clean_data(df: pd.DataFrame) -> tuple[pd.DataFrame, dict]:
    stats: dict[str, object] = {"raw_rows": int(len(df))}
    df = df.replace([np.inf, -np.inf], np.nan).copy()

    dup_before = int(df.duplicated().sum())
    df = df.drop_duplicates(keep="first").reset_index(drop=True)
    stats["duplicate_rows_removed"] = dup_before

    invalid_counts: dict[str, int] = {}
    for col, (low, high) in VALID_RANGES.items():
        bad = (df[col] < low) | (df[col] > high)
        invalid_counts[col] = int(bad.sum())
        df.loc[bad, col] = np.nan
    stats["invalid_values_set_missing"] = int(sum(invalid_counts.values()))
    stats["invalid_detail"] = {k: v for k, v in invalid_counts.items() if v}

    stats["missing_cells_before_impute"] = int(df[cfg.BASE_FEATURES].isna().sum().sum())
    stats["missing_rate_before_impute"] = round(
        float(df[cfg.BASE_FEATURES].isna().mean().mean()), 6
    )
    stats["clean_rows"] = int(len(df))
    stats["class_counts"] = {
        cfg.CLASS_NAMES[k]: int(v)
        for k, v in df[cfg.TARGET].value_counts().sort_index().items()
    }
    return df, stats


def iqr_outlier_count(df: pd.DataFrame) -> dict[str, int]:
    result = {}
    for col in cfg.OUTLIER_FEATURES:
        q1, q3 = df[col].quantile([0.25, 0.75])
        iqr = q3 - q1
        result[col] = int(((df[col] < q1 - 3 * iqr) | (df[col] > q3 + 3 * iqr)).sum())
    return result


def split_and_save(df: pd.DataFrame) -> tuple[pd.DataFrame, pd.DataFrame]:
    train, test = train_test_split(
        df,
        test_size=cfg.TEST_SIZE,
        random_state=cfg.RANDOM_STATE,
        stratify=df[cfg.TARGET],
    )
    train = train.sort_values(["machine_id", "timestamp"]).reset_index(drop=True)
    test = test.sort_values(["machine_id", "timestamp"]).reset_index(drop=True)
    train.to_csv(cfg.TRAIN_PATH, index=False, encoding="utf-8-sig")
    test.to_csv(cfg.TEST_PATH, index=False, encoding="utf-8-sig")
    return train, test


def main() -> None:
    raw = load_raw()
    clean, stats = clean_data(raw)
    train, test = split_and_save(clean)
    stats["outliers_flagged_train_only"] = iqr_outlier_count(train)
    stats["train_rows"] = int(len(train))
    stats["test_rows"] = int(len(test))
    stats["train_class_ratio"] = {
        cfg.CLASS_NAMES[k]: round(float(v), 4)
        for k, v in train[cfg.TARGET].value_counts(normalize=True).sort_index().items()
    }
    with open(cfg.ROOT / "outputs" / "cleaning_stats.json", "w", encoding="utf-8") as f:
        json.dump(stats, f, ensure_ascii=False, indent=2)
    print(f"[数据清洗] 原始 {stats['raw_rows']:,} 行，去重 {stats['duplicate_rows_removed']} 行，"
          f"清洗后 {stats['clean_rows']:,} 行")
    print(f"[数据划分] 训练集 {len(train):,} 行，测试集 {len(test):,} 行")


if __name__ == "__main__":
    main()
