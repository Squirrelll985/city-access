# Blender 流体与刚体耦合仿真

包括纯 Python 二维 SPH 演示与 Blender 烘焙脚本。

## 仿真结果

![纯 Python 流体与刚体耦合快照](docs/screenshots/coupling-result.png)

## 运行

~~~powershell
python -m pip install -r requirements.txt
python main.py simulate
~~~

本地生成的快照和 CSV 可在 output 目录查看。安装 Blender 后可执行 `python main.py bake`，再执行 `python main.py analyze` 绘制刚体轨迹。
