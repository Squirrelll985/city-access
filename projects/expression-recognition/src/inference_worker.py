"""
独立推理进程：在子进程中加载 TensorFlow 模型，避免与 PyQt5 的 DLL 冲突。
"""
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
os.chdir(ROOT)
sys.path.insert(0, os.path.join(ROOT, 'src'))
os.environ["KMP_DUPLICATE_LIB_OK"] = "TRUE"
os.environ["TF_ENABLE_ONEDNN_OPTS"] = "0"
os.environ["TF_CPP_MIN_LOG_LEVEL"] = "2"


def run_worker(task_queue, result_queue, model_path):
    from model import CNN3
    from recognition import predict_expression

    model = CNN3()
    model.load_weights(model_path)

    while True:
        task = task_queue.get()
        if task is None:
            break
        img_path = task
        try:
            emotion, possibility = predict_expression(img_path, model)
            result_queue.put({
                'ok': True,
                'emotion': emotion,
                'possibility': possibility.tolist() if hasattr(possibility, 'tolist') else list(possibility),
            })
        except Exception as e:
            result_queue.put({'ok': False, 'error': str(e)})


if __name__ == '__main__':
    # 命令行单次预测模式（供调试）
    from model import CNN3
    from recognition import predict_expression
    model = CNN3()
    model.load_weights(os.path.join(ROOT, 'models', 'cnn3_best_weights.h5'))
    emotion, possibility = predict_expression(sys.argv[1], model)
    print(emotion, possibility)
