# 工业设备异常状态识别与可解释性分析

## 实验结果

**分类模型对比**

![分类模型对比](docs/screenshots/models.jpg)

**混淆矩阵**

![混淆矩阵](docs/screenshots/confusion.jpg)

**排列重要性**

![排列重要性](docs/screenshots/importance.jpg)

## 运行

安装 requirements.txt 中的依赖后，从项目目录运行 `python src/run_all.py`。数据生成器使用固定种子模拟设备状态，比较分类模型和排列重要性。
