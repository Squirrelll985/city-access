"""Download the public data/model files and build the processed dataset.

Usage:
    python tools/download_data.py            # only missing files
    python tools/download_data.py --force    # re-download everything

The repository already ships with data/processed/hagrid_10words.npz,
data/raw/hagrid_gestures.csv and models/hand_landmarker.task, so this script is
only needed after a clean clone without those files.
"""

from __future__ import annotations

import argparse
import sys
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parent.parent
if str(ROOT) not in sys.path:
    sys.path.insert(0, str(ROOT))

from sign_speech.config import HAGRID_CSV, HAND_MODEL_PATH, PROCESSED_NPZ  # noqa: E402
from sign_speech.dataset import build_dataset  # noqa: E402

CSV_URLS = [
    "https://hf-mirror.com/datasets/GestureDetectionConnoisseurs/"
    "preprocessed_hand_skeletons/resolve/main/basic_export.csv",
    "https://huggingface.co/datasets/GestureDetectionConnoisseurs/"
    "preprocessed_hand_skeletons/resolve/main/basic_export.csv",
]
MODEL_URLS = [
    "https://storage.googleapis.com/mediapipe-models/hand_landmarker/"
    "hand_landmarker/float16/1/hand_landmarker.task",
]


def download(urls: list[str], dest: Path, force: bool = False) -> bool:
    if dest.exists() and dest.stat().st_size > 1024 and not force:
        print(f"[skip] {dest} ({dest.stat().st_size / 1e6:.1f} MB)")
        return True
    dest.parent.mkdir(parents=True, exist_ok=True)
    for url in urls:
        try:
            print(f"[download] {url}")
            with requests.get(url, stream=True, timeout=60,
                              headers={"User-Agent": "Mozilla/5.0 SignVoice/1.0"}) as r:
                r.raise_for_status()
                total = int(r.headers.get("content-length") or 0)
                tmp = dest.with_suffix(dest.suffix + ".part")
                done = 0
                with open(tmp, "wb") as f:
                    for chunk in r.iter_content(chunk_size=1024 * 256):
                        if not chunk:
                            continue
                        f.write(chunk)
                        done += len(chunk)
                        if total:
                            print(f"\r  {done / 1e6:6.1f}/{total / 1e6:6.1f} MB", end="")
                print()
                tmp.replace(dest)
                print(f"[ok] {dest} ({dest.stat().st_size / 1e6:.1f} MB)")
                return True
        except Exception as exc:
            print(f"\n[fail] {exc}")
    return False


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--force", action="store_true")
    args = parser.parse_args()

    ok_csv = download(CSV_URLS, HAGRID_CSV, args.force)
    ok_model = download(MODEL_URLS, HAND_MODEL_PATH, args.force)
    if not (ok_csv and ok_model):
        raise SystemExit("下载失败，请检查网络（国内可先开启代理）或手动放置文件。")

    if args.force or not PROCESSED_NPZ.exists():
        build_dataset()
    else:
        print(f"[skip] {PROCESSED_NPZ}")


if __name__ == "__main__":
    main()
