"""SignVoice - live sign language -> Chinese speech demo.

Run:
    python app.py

Keys:
    Q / ESC  quit        C  clear sentence     S  speak sentence
    SPACE    pause       M  mirror camera      P  save screenshot
"""

from __future__ import annotations

import argparse
import time
from pathlib import Path

import cv2

from sign_speech.config import (
    ALL_KEYS,
    DEFAULT_CAMERA,
    DEFAULT_COOLDOWN,
    DEFAULT_THRESHOLD,
    WORD_BY_KEY,
)
from sign_speech.inference import SentenceBuffer, SignRecognizer
from sign_speech.landmarks import HandTracker
from sign_speech.tts import TTSEngine
from sign_speech.ui import Renderer


def parse_args() -> argparse.Namespace:
    p = argparse.ArgumentParser(description="SignVoice 手语转语音")
    p.add_argument("--camera", type=int, default=DEFAULT_CAMERA, help="摄像头序号，默认 0")
    p.add_argument("--threshold", type=float, default=DEFAULT_THRESHOLD, help="触发置信度阈值")
    p.add_argument("--cooldown", type=float, default=DEFAULT_COOLDOWN, help="同一词再次触发间隔（秒）")
    p.add_argument("--no-tts", action="store_true", help="关闭语音播报")
    p.add_argument("--no-mirror", action="store_true", help="关闭摄像头镜像")
    p.add_argument("--width", type=int, default=1280)
    p.add_argument("--height", type=int, default=760)
    p.add_argument("--list-voices", action="store_true", help="列出系统语音后退出")
    p.add_argument("--duration", type=float, default=0.0, help="自动退出前运行的秒数（0=不限制）")
    p.add_argument("--save-last", type=str, default="", help="退出时保存最后一帧到该路径")
    return p.parse_args()


def open_camera(index: int) -> cv2.VideoCapture:
    cap = cv2.VideoCapture(index, cv2.CAP_DSHOW) if hasattr(cv2, "CAP_DSHOW") else cv2.VideoCapture(index)
    if not cap.isOpened():
        cap.release()
        cap = cv2.VideoCapture(index)
    if cap.isOpened():
        cap.set(cv2.CAP_PROP_FRAME_WIDTH, 640)
        cap.set(cv2.CAP_PROP_FRAME_HEIGHT, 480)
        cap.set(cv2.CAP_PROP_FPS, 30)
        cap.set(cv2.CAP_PROP_BUFFERSIZE, 1)
    return cap


def main() -> None:
    args = parse_args()
    if args.list_voices:
        tts = TTSEngine()
        for v in tts.list_voices():
            print(v)
        return

    print("[SignVoice] 正在加载模型...")
    recognizer = SignRecognizer(threshold=args.threshold, cooldown=args.cooldown)
    tracker = HandTracker()
    renderer = Renderer(args.width, args.height)
    tts = None if args.no_tts else TTSEngine()
    sentence = SentenceBuffer()

    cap = open_camera(args.camera)
    if not cap.isOpened():
        raise SystemExit(
            f"无法打开摄像头 {args.camera}。请检查摄像头是否被占用，或用 --camera 1 指定其他设备。"
        )
    print("[SignVoice] 摄像头已就绪。Q 退出，C 清空，S 朗读，SPACE 暂停，M 镜像。")

    cv2.namedWindow("SignVoice - 手语转语音", cv2.WINDOW_NORMAL)
    cv2.resizeWindow("SignVoice - 手语转语音", args.width, args.height)

    mirror = not args.no_mirror
    paused = False
    fps = 0.0
    last_t = time.perf_counter()
    toast = ""
    toast_until = 0.0
    shots = 0
    started = time.perf_counter()
    last_canvas = None

    try:
        while True:
            ok, frame = cap.read()
            if not ok or frame is None:
                print("[SignVoice] 读取摄像头失败，退出。")
                break
            now = time.perf_counter()

            if mirror:
                frame = cv2.flip(frame, 1)

            if paused:
                hands = []
                state = recognizer.state
            else:
                hands = tracker.detect(frame, now * 1000.0)
                right, left, _ = tracker.assign_slots(hands)
                state = recognizer.update(right, left, now)

                if state.triggered_key:
                    word = WORD_BY_KEY.get(state.triggered_key)
                    if word is not None:
                        sentence.add(word.zh, now)
                        if tts is not None:
                            tts.speak(word.zh)
                        toast = "已播报"
                        toast_until = now + 0.9

            if now > toast_until:
                toast = ""

            dt = max(now - last_t, 1e-6)
            last_t = now
            fps = 0.9 * fps + 0.1 * (1.0 / dt) if fps > 0 else 1.0 / dt

            canvas = renderer.render(
                frame,
                hands,
                state,
                sentence.text,
                fps=fps,
                paused=paused,
                tts_on=tts is not None and tts.available,
                toast=toast,
            )
            last_canvas = canvas
            cv2.imshow("SignVoice - 手语转语音", canvas)

            if args.duration > 0 and (now - started) >= args.duration:
                break

            key = cv2.waitKey(1) & 0xFF
            if key in (ord("q"), 27):
                break
            if key == ord("c"):
                sentence.clear()
                recognizer.reset()
            elif key == ord("s"):
                text = sentence.speakable()
                if tts is not None and text:
                    tts.speak(text, interrupt=True)
            elif key == ord(" "):
                paused = not paused
            elif key == ord("m"):
                mirror = not mirror
            elif key == ord("p"):
                shots += 1
                out = Path("runs") / f"screenshot_{shots:02d}.png"
                out.parent.mkdir(exist_ok=True)
                cv2.imwrite(str(out), canvas)
                print(f"[SignVoice] 截图已保存: {out}")
            elif key == ord("r"):
                recognizer.reset()
    except KeyboardInterrupt:
        pass
    finally:
        cap.release()
        tracker.close()
        if tts is not None:
            tts.stop()
        if last_canvas is not None and args.save_last:
            Path(args.save_last).parent.mkdir(parents=True, exist_ok=True)
            cv2.imwrite(args.save_last, last_canvas)
            print(f"[SignVoice] 已保存截图: {args.save_last}")
        cv2.destroyAllWindows()
        print("[SignVoice] 已退出。")


if __name__ == "__main__":
    main()
