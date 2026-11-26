# -*- coding: utf-8 -*-
"""在线点评。只在配置了 api_key 时启用，失败就退回离线结果，不影响主流程。"""
from __future__ import annotations

import json
import urllib.error
import urllib.request
from pathlib import Path

PROMPT_DIR = Path(__file__).resolve().parent.parent / "prompts"
DEFAULT_BASE = "https://api.deepseek.com/v1"
DEFAULT_MODEL = "deepseek-chat"


def enabled(cfg: dict) -> bool:
    return bool((cfg or {}).get("api_key"))


def _messages(report: dict, excerpt: str) -> list[dict]:
    system = (PROMPT_DIR / "system_v1.2.md").read_text(encoding="utf-8")
    tpl = (PROMPT_DIR / "diagnose_v1.2.md").read_text(encoding="utf-8")
    dims = "；".join(
        f"{d['name']}{d['score']}/{d['max']}" for d in report["score"]["dims"]
    )
    rep = "；".join(
        f"{i['name']}{i['count']}处（{i['level']}）" for i in report["representation"]["items"]
    )
    issues = "；".join(f"[{i['level']}] {i['title']}" for i in report["issues"][:4])
    task = tpl.format(
        topic=report["meta"]["topic"],
        stage=report["meta"]["stage"],
        doc_type=report["meta"]["doc_type"],
        chars=report["meta"]["chars"],
        total=report["score"]["total"],
        dims=dims,
        representation=rep,
        issues=issues,
        excerpt=excerpt[:420],
    )
    return [
        {"role": "system", "content": system},
        {"role": "user", "content": task},
    ]


def comment(report: dict, text: str, cfg: dict, timeout: int = 30) -> str | None:
    if not enabled(cfg):
        return None
    base = (cfg.get("base_url") or DEFAULT_BASE).rstrip("/")
    body = json.dumps(
        {
            "model": cfg.get("model") or DEFAULT_MODEL,
            "messages": _messages(report, text),
            "temperature": 0.4,
            "max_tokens": 700,
        }
    ).encode("utf-8")
    req = urllib.request.Request(
        base + "/chat/completions",
        data=body,
        headers={
            "Content-Type": "application/json",
            "Authorization": "Bearer " + cfg["api_key"],
        },
        method="POST",
    )
    try:
        with urllib.request.urlopen(req, timeout=timeout) as resp:
            data = json.loads(resp.read().decode("utf-8"))
        return data["choices"][0]["message"]["content"].strip()
    except (urllib.error.URLError, KeyError, TimeoutError, json.JSONDecodeError) as exc:
        print("[llm] 调用失败，使用离线结果：", exc)
        return None
