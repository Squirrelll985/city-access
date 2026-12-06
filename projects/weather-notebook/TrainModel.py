"""
模型训练模块（答辩展示用）

功能说明：
    1. 加载预处理后的训练集、验证集、测试集
    2. 调用线性回归 / 随机森林算法完成模型训练
    3. 使用 MAE 指标评估模型效果
    4. 将训练好的模型持久化保存到本地

本文件用于答辩展示完整的模型训练流程，不参与主程序 main.py 的实际运行。
"""

import joblib
from sklearn.metrics import mean_absolute_error

import ProcessData
import LinearRegressionModel
import RandomForestModel


def train_and_evaluate(model_type="random_forest", model_path="Model.pkl"):
    """
    训练并评估天气预测模型

    :param model_type: 模型类型，可选 "linear_regression" 或 "random_forest"
    :param model_path: 模型保存路径
    :return: [mae_score, X_test]
    """
    # 获取训练集、验证集、测试集
    [X_train, X_valid, y_train, y_valid, X_test] = ProcessData.ProcessData()

    # 根据模型类型选择对应算法
    if model_type == "linear_regression":
        model = LinearRegressionModel.build_model()
        model_name = "线性回归"
    else:
        model = RandomForestModel.build_model()
        model_name = "随机森林"

    # 训练模型
    print(f"正在训练【{model_name}】模型...")
    model.fit(X_train, y_train)

    # 在验证集上预测并计算 MAE
    preds = model.predict(X_valid)
    mae_score = mean_absolute_error(y_valid, preds)
    print(f"【{model_name}】验证集 MAE: {mae_score}")

    # 保存模型到本地
    joblib.dump(model, model_path)
    print(f"模型已保存至: {model_path}")

    return [mae_score, X_test]


def compare_models():
    """对比线性回归与随机森林两种模型的 MAE 效果（答辩演示用）"""
    print("=" * 40)
    print("模型效果对比（基线 vs 改进）")
    print("=" * 40)

    lr_mae, _ = train_and_evaluate("linear_regression", "Model_LR.pkl")
    rf_mae, _ = train_and_evaluate("random_forest", "Model_RF.pkl")

    print("-" * 40)
    print(f"线性回归 MAE: {lr_mae:.4f}")
    print(f"随机森林 MAE: {rf_mae:.4f}")
    if rf_mae < lr_mae:
        print("结论: 随机森林模型优于线性回归基线")
    else:
        print("结论: 两种模型效果接近，可进一步调参优化")
    print("=" * 40)


if __name__ == "__main__":
    # 默认训练随机森林模型（与主项目一致）
    train_and_evaluate("random_forest", "Model.pkl")
