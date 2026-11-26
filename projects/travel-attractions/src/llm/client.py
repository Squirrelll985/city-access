"""Minimal OpenAI-compatible client for DeepSeek chat completions."""
from __future__ import annotations

import os
from pathlib import Path

import requests

ROOT = Path(__file__).resolve().parents[2]


def _load_dotenv():
    path = ROOT / ".env"
    if not path.exists():
        return
    for line in path.read_text(encoding="utf-8", errors="ignore").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        k, v = line.split("=", 1)
        os.environ.setdefault(k.strip(), v.strip().strip('"').strip("'"))


class LLMError(RuntimeError):
    pass


class DeepSeekClient:
    def __init__(self, api_key: str | None = None, model: str = "deepseek-flash",
                 base_url: str = "https://api.deepseek.com"):
        _load_dotenv()
        self.api_key = (api_key or os.environ.get("DEEPSEEK_API_KEY", "")).strip()
        self.model = model
        self.base_url = base_url.rstrip("/")

    @property
    def ready(self) -> bool:
        return bool(self.api_key)

    def chat(self, messages: list[dict], tools: list[dict] | None = None,
             temperature: float = 0.3, max_tokens: int = 900) -> dict:
        if not self.api_key:
            raise LLMError("未配置 DeepSeek API Key，请在侧边栏填写或设置 DEEPSEEK_API_KEY。")
        payload = {
            "model": self.model,
            "messages": messages,
            "temperature": temperature,
            "max_tokens": max_tokens,
            "stream": False,
        }
        if tools:
            payload["tools"] = tools
            payload["tool_choice"] = "auto"
        try:
            r = requests.post(
                f"{self.base_url}/chat/completions",
                headers={"Authorization": f"Bearer {self.api_key}",
                         "Content-Type": "application/json"},
                json=payload, timeout=90,
            )
        except Exception as exc:  # noqa: BLE001
            raise LLMError(f"大模型请求失败：{exc}") from exc
        if r.status_code != 200:
            raise LLMError(f"大模型返回 HTTP {r.status_code}：{r.text[:200]}")
        return r.json()
