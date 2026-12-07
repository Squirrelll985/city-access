# 船体加筋板架强度与屈曲分析

## 设计复核图册

工程截图沿用归档的载荷、约束和云图标尺。屈曲图用于复核对应模态。

**有限元网格**

![有限元网格](docs/screenshots/inspection-01.webp)

**边界条件**

![边界条件](docs/screenshots/inspection-02.webp)

**应力分布**

![应力分布](docs/screenshots/inspection-03.webp)

**位移分布**

![位移分布](docs/screenshots/inspection-04.webp)

**一阶屈曲模态**

![一阶屈曲模态](docs/screenshots/inspection-05.webp)

**二阶屈曲模态**

![二阶屈曲模态](docs/screenshots/inspection-06.webp)

## 仿真结果

**有限元网格**

![有限元网格](docs/screenshots/fig2_mesh.jpg)

**边界条件**

![边界条件](docs/screenshots/fig3_bc.jpg)

**应力分布**

![应力分布](docs/screenshots/fig4_stress.jpg)

**位移分布**

![位移分布](docs/screenshots/fig5_disp.jpg)

## 运行

在已安装 Abaqus/CAE 的环境中，从 `abaqus` 目录执行 `abaqus cae noGUI=run_all.py`。脚本创建强度和线性屈曲算例。
