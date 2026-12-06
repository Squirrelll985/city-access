"""项目全局配置：路径、字段、类别与随机种子。"""
from pathlib import Path

RANDOM_STATE = 42
N_SAMPLES = 80_000
TEST_SIZE = 0.20
N_JOBS = -1

ROOT = Path(__file__).resolve().parents[1]
RAW_DIR = ROOT / "data" / "raw"
PROCESSED_DIR = ROOT / "data" / "processed"
FIGURE_DIR = ROOT / "outputs" / "figures"
TABLE_DIR = ROOT / "outputs" / "tables"
MODEL_DIR = ROOT / "outputs" / "models"

for _dir in (RAW_DIR, PROCESSED_DIR, FIGURE_DIR, TABLE_DIR, MODEL_DIR):
    _dir.mkdir(parents=True, exist_ok=True)

RAW_PATH = RAW_DIR / "equipment_condition_raw.csv"
TRAIN_PATH = PROCESSED_DIR / "train.csv"
TEST_PATH = PROCESSED_DIR / "test.csv"
METRICS_PATH = ROOT / "outputs" / "metrics.json"
MODEL_PATH = MODEL_DIR / "best_model.joblib"

CLASS_NAMES = ["正常", "轴承磨损", "转子不平衡", "过热故障"]
CLASS_IDS = {name: idx for idx, name in enumerate(CLASS_NAMES)}
CLASS_WEIGHTS = [0.55, 0.15, 0.15, 0.15]

ID_COLUMNS = ["record_id", "machine_id", "timestamp"]
TARGET = "fault_type"

BASE_FEATURES = [
    "ambient_temp", "humidity", "load_pct", "speed_rpm", "torque_nm",
    "vibration_x", "vibration_y", "vibration_z", "bearing_temp",
    "motor_current", "voltage", "oil_pressure", "oil_particle",
    "acoustic_db", "run_hours", "maintenance_days", "shift", "load_change",
]

ENGINEERED_FEATURES = [
    "vib_rms", "temp_rise", "current_per_load", "mech_stress",
    "power_proxy", "oil_health", "thermal_load", "speed_deviation",
]

# 缺失与异常注入只作用于以下连续变量，便于在报告中解释数据治理过程。
MISSING_FEATURES = [
    "ambient_temp", "vibration_x", "bearing_temp", "motor_current", "oil_pressure",
]
OUTLIER_FEATURES = [
    "vibration_x", "vibration_y", "vibration_z", "bearing_temp", "motor_current",
]

HGB_SEARCH_SPACE = {
    "learning_rate": [0.04, 0.06, 0.08, 0.12],
    "max_leaf_nodes": [15, 31, 63],
    "min_samples_leaf": [20, 40, 80],
    "l2_regularization": [0.0, 0.5, 2.0],
    "max_iter": [250],
}

FEATURE_CN = {
    "ambient_temp": "环境温度",
    "humidity": "环境湿度",
    "load_pct": "负载率",
    "speed_rpm": "转速",
    "torque_nm": "扭矩",
    "vibration_x": "横向振动",
    "vibration_y": "纵向振动",
    "vibration_z": "轴向振动",
    "bearing_temp": "轴承温度",
    "motor_current": "电机电流",
    "voltage": "母线电压",
    "oil_pressure": "润滑油压",
    "oil_particle": "油液颗粒数",
    "acoustic_db": "噪声声压级",
    "run_hours": "累计运行时长",
    "maintenance_days": "距上次维护天数",
    "shift": "班次",
    "load_change": "负载变化率",
    "vib_rms": "振动有效值",
    "temp_rise": "轴承温升",
    "current_per_load": "单位负载电流",
    "mech_stress": "机械应力",
    "power_proxy": "功率估算",
    "oil_health": "油液健康度",
    "thermal_load": "热负荷",
    "speed_deviation": "转速偏差",
    "log_oil_particle": "油液颗粒对数",
}
