# YOLOv3-tiny 商品识别与 Web 部署

以五类商品为例展示轻量目标检测，包含 Keras 模型、原 Vue 页面结构和本地推理接口。

## 本地运行

按 `back/requirements.txt` 准备 Python 3.10 或 3.11 环境。将自行取得的兼容权重放到 `back/yolov3_tiny_mAP-0.7465.h5`。在 `back` 内执行 `python app.py`，浏览器访问 `http://127.0.0.1:5003`。

## 教学练习

对输入与标注图核对框的尺寸、置信度和无目标情形。这里提供原实验结构，需准备权重后测试完整推理。

## 界面与实验图

**商品目标框实例**

![商品目标框实例](docs/preview-01.webp)

**Web 检测工作台**

![Web 检测工作台](docs/preview-02.webp)

**留出集分类检测精度**

![留出集分类检测精度](docs/preview-03.webp)

**检测框重合度和面积关系**

![检测框重合度和面积关系](docs/preview-04.webp)

**输入尺寸对精度和耗时的影响**

![输入尺寸对精度和耗时的影响](docs/preview-05.webp)

**阈值与精确率、召回率**

![阈值与精确率、召回率](docs/preview-06.webp)
