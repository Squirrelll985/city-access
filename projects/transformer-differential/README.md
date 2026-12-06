# 变压器纵联差动保护建模与仿真

## 仿真结果

**Simulink 模型**

![Simulink 模型](docs/screenshots/model.jpg)

**区外故障时序**

![区外故障时序](docs/screenshots/external-fault.jpg)

**区内故障动作时序**

![区内故障动作时序](docs/screenshots/trip.jpg)

## 运行

需要 MATLAB、Simulink 与模型使用的 Simscape Electrical 库。打开 `TransformerDiffProtection.slx`，运行 `run_transformer.m` 生成四种工况结果，再用 `plot_transformer.m` 出图。
