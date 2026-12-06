"""
仿真结果离线分析：轨迹可视化、简易 PCA 与参数敏感性占位流程（对应论文“数据处理与分析”）。
"""

from __future__ import annotations

from pathlib import Path

import numpy as np


def load_trajectory(csv_path: Path) -> np.ndarray:
    data = np.loadtxt(csv_path, delimiter=",", skiprows=1)
    return data


def plot_trajectory(traj_csv: Path, png_out: Path) -> None:
    import matplotlib

    matplotlib.use("Agg")
    import matplotlib.pyplot as plt

    data = load_trajectory(traj_csv)
    frame = data[:, 0]
    pz = data[:, 3]
    if data.shape[1] >= 4 and np.max(np.abs(pz)) < 1e-9:
        pos = data[:, 2]
        ylab = "质心 Y (2D)"
        legend = "质心 Y"
        title = "刚体垂向轨迹（2D 纯仿真）"
    else:
        pos = data[:, 3]
        ylab = "质心 Z (m)"
        legend = "质心 Z"
        title = "刚体障碍物垂向轨迹"
    fig, ax = plt.subplots(figsize=(8, 4))
    ax.plot(frame, pos, label=legend)
    ax.set_xlabel("帧序号")
    ax.set_ylabel(ylab)
    ax.set_title(title)
    ax.grid(True, alpha=0.3)
    ax.legend()
    png_out.parent.mkdir(parents=True, exist_ok=True)
    fig.tight_layout()
    fig.savefig(png_out, dpi=150)
    plt.close(fig)


def simple_pca_demo(matrix: np.ndarray, n_components: int = 2) -> np.ndarray:
    """可选：对多列仿真特征做降维（需安装 scikit-learn）。"""
    from sklearn.decomposition import PCA

    pca = PCA(n_components=n_components)
    return pca.fit_transform(matrix)


def correlation_xy(x: np.ndarray, y: np.ndarray) -> float:
    if x.size < 2 or y.size < 2:
        return float("nan")
    return float(np.corrcoef(x, y)[0, 1])
