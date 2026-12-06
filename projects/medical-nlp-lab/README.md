# 医学文本实体抽取与多标签分类实验

## 实验结果

**合成样本实验对比**

![合成样本实验对比](docs/screenshots/comparison.jpg)

**训练曲线**

![训练曲线](docs/screenshots/training.jpg)

**多标签实验各类别结果**

![多标签实验各类别结果](docs/screenshots/labels.jpg)

## 运行

使用 Python 3.11 或 3.12，安装 requirements.txt 后执行 `python -m src.generate_data` 生成合成样本，或运行 `python run_all.py --force` 复算实验。示例用于练习 NLP，数据由生成器合成。
