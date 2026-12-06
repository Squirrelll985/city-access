"""生成具有设备退化机理特征的多源运行数据集。

说明：真实工业设备运行数据通常受企业保密约束，本项目使用可复现的
机理仿真数据完成方法验证。数据生成过程显式引入类别不平衡、传感器缺失、
极端读数和重复记录，以检验后续数据治理流程。
"""
from __future__ import annotations

import json

import numpy as np
import pandas as pd

import config as cfg


def _sigmoid(x: np.ndarray) -> np.ndarray:
    return 1.0 / (1.0 + np.exp(-x))


def generate_raw(n_samples: int = cfg.N_SAMPLES, seed: int = cfg.RANDOM_STATE) -> pd.DataFrame:
    rng = np.random.default_rng(seed)
    n_machines = 20
    per_machine = n_samples // n_machines

    machine_id = np.repeat(np.arange(1, n_machines + 1), per_machine)
    n = machine_id.size
    record_id = np.arange(1, n + 1)
    base_time = pd.Timestamp("2025-01-01 00:00:00")
    timestamp = np.tile(
        base_time + pd.to_timedelta(np.arange(per_machine) * 10, unit="min"),
        n_machines,
    )

    # 类别由现场先验比例抽样，并加入少量标签噪声，避免形成不可信的满分模型。
    fault_type = rng.choice(4, size=n, p=cfg.CLASS_WEIGHTS)
    noise_mask = rng.random(n) < 0.025
    fault_type[noise_mask] = rng.integers(0, 4, size=noise_mask.sum())
    severity = np.where(fault_type == 0, 0.0, rng.uniform(0.35, 1.0, size=n))

    load = np.clip(rng.normal(65, 14, n), 20, 100)
    ambient = rng.normal(24, 6, n) + 2.5 * np.sin(np.arange(n) / 900.0)
    humidity = np.clip(58 - 0.8 * (ambient - 24) + rng.normal(0, 9, n), 25, 90)
    speed = 1500 - 0.75 * (load - 65) + rng.normal(0, 18, n)
    torque = 6.0 + 0.18 * load + rng.normal(0, 0.55, n)
    voltage = 380 + rng.normal(0, 4.2, n)
    current = 8.0 + 0.16 * load + rng.normal(0, 1.2, n)
    oil_pressure = 3.2 - 0.012 * load + rng.normal(0, 0.14, n)
    oil_particle = rng.lognormal(mean=1.1, sigma=0.55, size=n)
    run_hours = rng.uniform(500, 15000, n)
    maintenance_days = np.clip(0.008 * run_hours + rng.normal(0, 18, n), 0, 180)
    shift = rng.choice([0, 1, 2], size=n, p=[0.42, 0.33, 0.25])
    load_change = np.abs(rng.normal(3.5, 2.2, n))

    vib_x = 0.62 + 0.0085 * load + rng.normal(0, 0.26, n)
    vib_y = 0.54 + 0.0070 * load + rng.normal(0, 0.22, n)
    vib_z = 0.47 + 0.0060 * load + rng.normal(0, 0.18, n)
    bearing_temp = 38 + 0.22 * load + 0.18 * (ambient - 24) + rng.normal(0, 2.7, n)
    acoustic = 58 + 0.20 * load + 5.5 * np.log1p(vib_x + vib_y) + rng.normal(0, 2.0, n)

    # 不同设备的安装刚度、散热条件与传感器标定存在稳定差异，
    # 形成无法由运行工况完全解释的机台随机效应。
    machine_temp_offset = np.repeat(rng.normal(0, 1.8, n_machines), per_machine)
    machine_vib_offset = np.repeat(rng.normal(0, 0.15, n_machines), per_machine)
    machine_current_offset = np.repeat(rng.normal(0, 0.6, n_machines), per_machine)
    vib_x = vib_x + machine_vib_offset
    vib_y = vib_y + 0.8 * machine_vib_offset
    vib_z = vib_z + 0.6 * machine_vib_offset
    bearing_temp = bearing_temp + machine_temp_offset
    current = current + machine_current_offset

    bearing = fault_type == 1
    rotor = fault_type == 2
    overheat = fault_type == 3

    vib_x = vib_x + bearing * (1.95 * severity + rng.normal(0, 0.35, n))
    vib_y = vib_y + bearing * (0.95 * severity) + rotor * (2.25 * severity)
    vib_z = vib_z + bearing * (0.70 * severity) + rotor * (1.70 * severity)
    speed = speed + rotor * (7.0 * severity + rng.normal(0, 5, n))
    torque = torque + rotor * (0.8 * severity + rng.normal(0, 0.4, n))
    bearing_temp = bearing_temp + bearing * (9.0 * severity) + overheat * (18.5 * severity)
    current = current + overheat * (3.4 * severity) + bearing * (0.3 * severity)
    oil_pressure = oil_pressure - bearing * (0.20 * severity) - overheat * (0.68 * severity)
    oil_particle = oil_particle + bearing * (13.5 * severity) + overheat * (1.8 * severity)
    acoustic = acoustic + bearing * (6.2 * severity) + overheat * (2.2 * severity)
    load_change = load_change + rotor * (2.8 * severity)

    # 传感器测量误差与量程边界。
    vib_x = np.clip(vib_x + rng.normal(0, 0.05, n), 0.05, None)
    vib_y = np.clip(vib_y + rng.normal(0, 0.05, n), 0.05, None)
    vib_z = np.clip(vib_z + rng.normal(0, 0.04, n), 0.05, None)
    oil_pressure = np.clip(oil_pressure, 0.5, None)
    humidity = np.clip(humidity, 20, 95)

    df = pd.DataFrame({
        "record_id": record_id,
        "machine_id": machine_id,
        "timestamp": timestamp,
        "ambient_temp": ambient,
        "humidity": humidity,
        "load_pct": load,
        "speed_rpm": speed,
        "torque_nm": torque,
        "vibration_x": vib_x,
        "vibration_y": vib_y,
        "vibration_z": vib_z,
        "bearing_temp": bearing_temp,
        "motor_current": current,
        "voltage": voltage,
        "oil_pressure": oil_pressure,
        "oil_particle": oil_particle,
        "acoustic_db": acoustic,
        "run_hours": run_hours,
        "maintenance_days": maintenance_days,
        "shift": shift,
        "load_change": load_change,
        cfg.TARGET: fault_type,
    })

    # 随机缺失：模拟点式传感器掉线与通信丢包。
    missing_rate = 0.035
    for col in cfg.MISSING_FEATURES:
        mask = rng.random(n) < missing_rate
        df.loc[mask, col] = np.nan

    # 极端读数：模拟电磁干扰造成的尖峰，后续用稳健分位数截尾。
    outlier_rate = 0.012
    for col in cfg.OUTLIER_FEATURES:
        mask = rng.random(n) < outlier_rate
        df.loc[mask, col] = df.loc[mask, col] * rng.uniform(6, 12, mask.sum())

    # 越界值：温度探头故障、负压与负振动。
    bad = rng.choice(n, size=120, replace=False)
    df.loc[bad[:40], "bearing_temp"] = rng.choice([-999, 999], 40)
    df.loc[bad[40:80], "oil_pressure"] = -rng.uniform(0.1, 2.0, 40)
    df.loc[bad[80:], "vibration_x"] = -rng.uniform(0.1, 1.0, 40)

    # 重复上报：检验去重逻辑。
    duplicates = df.sample(n=250, random_state=seed)
    df = pd.concat([df, duplicates], ignore_index=True)
    df = df.sample(frac=1.0, random_state=seed).reset_index(drop=True)
    return df


def main() -> None:
    df = generate_raw()
    df.to_csv(cfg.RAW_PATH, index=False, encoding="utf-8-sig")
    summary = {
        "rows_including_duplicates": int(len(df)),
        "columns": int(df.shape[1]),
        "machines": int(df["machine_id"].nunique()),
        "class_counts": {
            cfg.CLASS_NAMES[k]: int(v)
            for k, v in df[cfg.TARGET].value_counts().sort_index().items()
        },
        "missing_cells": int(df[cfg.BASE_FEATURES].isna().sum().sum()),
        "duplicate_rows": int(df.duplicated().sum()),
    }
    with open(cfg.ROOT / "outputs" / "data_generation_summary.json", "w", encoding="utf-8") as f:
        json.dump(summary, f, ensure_ascii=False, indent=2)
    print(f"[数据生成] 已写入 {cfg.RAW_PATH}，共 {len(df):,} 行")
    print(json.dumps(summary, ensure_ascii=False, indent=2))


if __name__ == "__main__":
    main()
