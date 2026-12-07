# Blender 流体与刚体耦合仿真

包括纯 Python 二维 SPH 演示与 Blender 烘焙脚本。

## 设计复核图册

运行 `python main.py simulate`，使用默认配置导出起始、中间和最终快照。可在 `config/pure_simulation.json` 中调整 `snapshot_steps`。

**耦合过程起始**

![耦合过程起始](docs/screenshots/inspection-01.webp)

**耦合过程 · 第 300 步**

![耦合过程 · 第 300 步](docs/screenshots/inspection-02.webp)

**耦合过程后段**

![耦合过程后段](docs/screenshots/inspection-03.webp)

**纯 Python 流体与刚体耦合快照**

![纯 Python 流体与刚体耦合快照](docs/screenshots/inspection-04.webp)

**刚体质心坐标曲线**

![刚体质心坐标曲线](docs/screenshots/inspection-05.webp)

**刚体质心轨迹**

![刚体质心轨迹](docs/screenshots/inspection-06.webp)

## 仿真结果

![纯 Python 流体与刚体耦合快照](docs/screenshots/coupling-result.png)

## 运行

~~~powershell
python -m pip install -r requirements.txt
python main.py simulate
~~~

本地生成的快照和 CSV 可在 output 目录查看。安装 Blender 后可执行 `python main.py bake`，再执行 `python main.py analyze` 绘制刚体轨迹。
