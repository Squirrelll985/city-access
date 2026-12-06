import importlib
import platform
import sys

REQUIRED = ["numpy", "pandas", "matplotlib", "sklearn", "torch"]
OPTIONAL_FOR_NOTEBOOK = ["IPython", "ipykernel", "jupyter"]

print("=" * 68)
print("医学 NLP 实验环境检查")
print("=" * 68)
print("Python :", sys.version.split()[0])
print("系统   :", platform.platform())
if sys.version_info < (3, 10) or sys.version_info >= (3, 13):
    print("提示   : 推荐 Python 3.10 / 3.11 / 3.12，最建议 3.12。")

ok = True
for name in REQUIRED:
    try:
        module = importlib.import_module(name)
        print(f"[OK] {name:<12} {getattr(module, '__version__', '')}")
    except Exception as exc:
        ok = False
        print(f"[缺失] {name:<12} {exc}")

for name in OPTIONAL_FOR_NOTEBOOK:
    try:
        importlib.import_module(name)
        print(f"[OK] {name:<12} Notebook 可用")
    except Exception:
        print(f"[可选缺失] {name:<12} 只影响 ipynb，不影响 .py 实验脚本")

try:
    import torch
    print("设备   :", "CUDA" if torch.cuda.is_available() else "CPU")
except Exception:
    pass

print("\n结论：", "核心环境正常，可以直接运行 01~05 脚本。" if ok else "请先执行 pip install -r requirements.txt")
