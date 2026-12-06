"""
随机森林预测算法（改进模型，答辩展示用）

算法说明：
    随机森林（Random Forest）是一种集成学习算法，
    通过构建多棵决策树并综合其结果，提升预测准确性和鲁棒性。

    优点：能捕捉非线性关系、抗过拟合能力强、适合多特征气象数据
    缺点：训练耗时较长、模型可解释性相对较弱

本文件为当前项目采用的改进预测算法，替代基线线性回归方案。
不参与主程序 main.py 的实际运行（主程序通过 GetModel.py 调用同类逻辑）。
"""

from sklearn.ensemble import RandomForestRegressor


def build_model(n_estimators=1001, random_state=0):
    """
    构建随机森林回归预测模型

    :param n_estimators: 决策树数量，默认 1001
    :param random_state: 随机种子，保证结果可复现
    :return: 随机森林模型实例
    """
    model = RandomForestRegressor(
        n_estimators=n_estimators,
        random_state=random_state,
    )
    return model


def predict(model, X):
    """
    使用随机森林模型进行预测

    :param model: 已训练的随机森林模型
    :param X: 预测特征数据
    :return: 预测结果（未来 7 天最高温、最低温、空气质量指数）
    """
    return model.predict(X)
