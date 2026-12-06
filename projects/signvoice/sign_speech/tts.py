"""Offline text-to-speech through the Windows SAPI (pywin32) engine."""

from __future__ import annotations

import threading
from pathlib import Path

try:
    import pythoncom
    import win32com.client
except Exception:  # pragma: no cover
    pythoncom = None
    win32com = None


class TTSEngine:
    """Small thread-safe facade around SAPI.SpVoice.

    SAPI's async flag makes ``Speak`` return immediately, so the camera loop is
    never blocked.  A lock protects the COM object if a background helper (for
    example the demo recorder) calls it.
    """

    def __init__(self, *, rate: int = 0, volume: int = 100, prefer_chinese: bool = True):
        self.available = False
        self.voice_name = ""
        self._voice = None
        self._lock = threading.Lock()

        if win32com is None:
            print("[TTS] 未安装 pywin32，语音播报已关闭。")
            return
        try:
            if pythoncom is not None:
                pythoncom.CoInitialize()
            voice = win32com.client.Dispatch("SAPI.SpVoice")
            voices = voice.GetVoices()
            chosen = None
            for i in range(voices.Count):
                item = voices.Item(i)
                desc = str(item.GetDescription())
                if prefer_chinese and any(
                    token in desc.lower()
                    for token in ("chinese", "huihui", "yaoyao", "xiaoxiao", "kangkang")
                ):
                    chosen = item
                    break
                if chosen is None:
                    chosen = item
            if chosen is not None:
                voice.Voice = chosen
                self.voice_name = str(chosen.GetDescription())
            voice.Rate = int(rate)
            voice.Volume = int(volume)
            self._voice = voice
            self.available = True
            print(f"[TTS] 使用语音: {self.voice_name}")
        except Exception as exc:  # pragma: no cover
            print(f"[TTS] 初始化失败，语音播报已关闭: {exc}")

    # ------------------------------------------------------------------
    def speak(self, text: str, *, interrupt: bool = False) -> bool:
        text = (text or "").strip()
        if not text or not self.available:
            return False
        flags = 1  # SVSFlagsAsync
        if interrupt:
            flags |= 2  # SVSFPurgeBeforeSpeak
        try:
            with self._lock:
                self._voice.Speak(text, flags)
            return True
        except Exception as exc:  # pragma: no cover
            print(f"[TTS] 播报失败: {exc}")
            return False

    def stop(self) -> None:
        if not self.available:
            return
        try:
            with self._lock:
                self._voice.Speak("", 2)
        except Exception:
            pass

    def list_voices(self) -> list[str]:
        if not self.available:
            return []
        out = []
        try:
            voices = self._voice.GetVoices()
            for i in range(voices.Count):
                out.append(str(voices.Item(i).GetDescription()))
        except Exception:
            pass
        return out

    def save_wav(self, text: str, path: Path) -> bool:
        """Render a phrase to a WAV file (used by the demo video builder)."""
        if not self.available:
            return False
        path = Path(path)
        path.parent.mkdir(parents=True, exist_ok=True)
        stream = None
        try:
            stream = win32com.client.Dispatch("SAPI.SpFileStream")
            # 22 kHz, 16 bit, mono.
            stream.Format.Type = 22
            stream.Open(str(path), 3)  # SSFMCreateForWrite
            with self._lock:
                old = self._voice.AudioOutputStream
                self._voice.AudioOutputStream = stream
                self._voice.Speak((text or "").strip(), 0)  # synchronous
                self._voice.AudioOutputStream = old
            stream.Close()
            return path.exists() and path.stat().st_size > 44
        except Exception as exc:  # pragma: no cover
            print(f"[TTS] 导出 WAV 失败: {exc}")
            try:
                if stream is not None:
                    stream.Close()
            except Exception:
                pass
            return False
