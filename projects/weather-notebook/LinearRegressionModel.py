"""
线性回归预测算法（基线模型，答辩展示用）

算法说明：
    线性回归（Linear Regression）是最基础的回归算法，
    通过拟合特征与目标之间的线性关系进行预测。

    优点：实现简单、训练速度快、可解释性强
    缺点：只能建模线性关系，对气象等非线性数据拟合能力有限

本文件作为模型改进前的基线方案，用于与随机森林进行效果对比。
不参与主程序 main.py 的实际运行。
"""

from sklearn.linear_model import LinearRegression
from sklearn.multioutput import MultiOutputRegressor


def build_model():
    """
    构建线性回归预测模型

  由于本项目需同时预测最高温、最低温、空气质量指数三个目标，
  使用 MultiOutputRegressor 包装，实现对多输出目标的回归预测。

    :return: 线性回归模型实例
    """
    base_model = LinearRegression()
    model = MultiOutputRegressor(base_model)
    return model


def predict(model, X):
    """
    使用线性回归模型进行预测

    :param model: 已训练的线性回归模型
    :param X: 预测特征数据
    :return: 预测结果（未来天气指标）
    """
    return model.predict(X)
