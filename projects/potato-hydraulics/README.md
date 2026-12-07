# 马铃薯收获机液压系统设计

## 设计复核图册

运行 `python scripts/simulate.py` 生成 65 秒工况数据，再执行 `python scripts/plot_cycle.py` 重绘供油压力与执行元件位移。

**泵站装配模型局部**

![泵站装配模型局部](docs/screenshots/inspection-01.webp)

**液压系统原理图**

![液压系统原理图](docs/screenshots/inspection-02.webp)

**液压主回路局部**

![液压主回路局部](docs/screenshots/inspection-03.webp)

**泵站三维装配图**

![泵站三维装配图](docs/screenshots/inspection-04.webp)

**液压仿真设计图**

![液压仿真设计图](docs/screenshots/inspection-05.webp)

**工作循环仿真曲线**

![工作循环仿真曲线](docs/screenshots/inspection-06.webp)

## 工程图与仿真

**液压原理图**

![液压原理图](docs/screenshots/circuit.jpg)

**泵站装配图**

![泵站装配图](docs/screenshots/pump.jpg)

**工作循环仿真**

![工作循环仿真](docs/screenshots/simulation.jpg)

## 运行

安装 NumPy、pandas 和 Matplotlib，运行 `python scripts/simulate.py`。输入在 `scripts/design_data.json`，计算结果输出到 `sim/`。这里用集总参数 Python 模型演示典型液压工作循环。
