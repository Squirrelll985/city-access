import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)

# 修复 Windows 下 PyQt5 找不到 qwindows.dll 的问题
_VENV = os.path.join(ROOT, '.venv311')
_QT_PLUGINS = os.path.join(_VENV, 'Lib', 'site-packages', 'PyQt5', 'Qt5', 'plugins')
_QT_BIN = os.path.join(_VENV, 'Lib', 'site-packages', 'PyQt5', 'Qt5', 'bin')
if os.path.isdir(_QT_PLUGINS):
    os.environ.setdefault('QT_QPA_PLATFORM_PLUGIN_PATH', os.path.join(_QT_PLUGINS, 'platforms'))
if os.path.isdir(_QT_BIN):
    os.environ['PATH'] = _QT_BIN + os.pathsep + os.environ.get('PATH', '')

os.environ.setdefault('KMP_DUPLICATE_LIB_OK', 'TRUE')
os.environ.setdefault('TF_ENABLE_ONEDNN_OPTS', '0')

sys.path.insert(0, os.path.join(ROOT, 'src'))
sys.path.insert(0, os.path.join(ROOT, 'src', 'ui'))

from PyQt5 import QtWidgets, QtCore, QtGui
from ui import UI


class InferenceClient:
    """通过子进程调用 TensorFlow 推理，主进程不加载 TF。"""

    def __init__(self):
        from multiprocessing import Process, Queue
        self._Queue = Queue
        self.task_queue = Queue()
        self.result_queue = Queue()
        model_path = os.path.join(ROOT, 'models', 'cnn3_best_weights.h5')
        if not os.path.exists(model_path):
            raise FileNotFoundError(f'未找到模型: {model_path}')

        from inference_worker import run_worker
        self.process = Process(
            target=run_worker,
            args=(self.task_queue, self.result_queue, model_path),
            daemon=True,
        )
        self.process.start()

    def predict(self, img_path, timeout=120):
        self.task_queue.put(img_path)
        try:
            return self.result_queue.get(timeout=timeout)
        except Exception as e:
            return {'ok': False, 'error': f'推理超时或失败: {e}'}

    def close(self):
        try:
            self.task_queue.put(None)
            self.process.join(timeout=5)
        except Exception:
            pass


class MainWindow(QtWidgets.QMainWindow):
    def __init__(self):
        super().__init__()
        self.setWindowTitle('人脸表情识别系统')
        self.resize(1200, 800)
        self._client = InferenceClient()
        self._ui = UI(self, model=self._client)
        self._loading = QtWidgets.QLabel('模型已在后台加载，请点击「选择图像」开始识别', self)
        self._loading.setGeometry(QtCore.QRect(400, 380, 400, 40))
        self._loading.setAlignment(QtCore.Qt.AlignCenter)

    def closeEvent(self, event):
        self._client.close()
        super().closeEvent(event)


if __name__ == '__main__':
    QtWidgets.QApplication.setAttribute(QtCore.Qt.AA_EnableHighDpiScaling, True)
    app = QtWidgets.QApplication(sys.argv)
    app.setApplicationName('人脸表情识别')
    window = MainWindow()
    window.show()
    window.raise_()
    window.activateWindow()
    sys.exit(app.exec_())
