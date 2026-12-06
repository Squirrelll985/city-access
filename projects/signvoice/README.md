# SignVoice · 手语转语音

## 归档中的系统界面

**手势骨架识别界面**

![手势骨架识别界面](docs/screenshots/recognition.jpg)

## 运行

安装 requirements.txt 中的依赖后，自行准备 MediaPipe 手部关键点模型与可用的手势分类权重，再运行 `python app.py --no-tts`。数据来源、许可归属见下文。

## 数据与许可

源码许可见 [LICENSE](LICENSE)。训练数据来源为 [HaGRID](https://github.com/hukenovs/hagrid)，遵循 CC BY-SA 4.0；[派生关键点数据](https://huggingface.co/datasets/GestureDetectionConnoisseurs/preprocessed_hand_skeletons)需要按来源许可使用。手部关键点模型来自 Google MediaPipe。
