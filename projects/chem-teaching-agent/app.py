# -*- coding: utf-8 -*-
"""本地服务入口。

启动：python app.py
默认 http://127.0.0.1:8765
"""
from __future__ import annotations

import argparse
import json
import mimetypes
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path

from core import diagnose, llm, report, retrieval

ROOT = Path(__file__).resolve().parent
WEB = ROOT / "web"
VERSION = "1.2"


def load_config() -> dict:
    cfg = {}
    path = ROOT / "config.json"
    if path.exists():
        cfg = json.loads(path.read_text(encoding="utf-8"))
    if os.environ.get("HX_API_KEY"):
        cfg["api_key"] = os.environ["HX_API_KEY"]
    return cfg


class Handler(BaseHTTPRequestHandler):
    server_version = "HuayuAgent/" + VERSION

    def log_message(self, fmt, *args):  # 控制台只留一行，截图时干净些
        print("[%s] %s" % (self.log_date_time_string(), fmt % args))

    def _send(self, code: int, body: bytes, ctype: str = "application/json; charset=utf-8"):
        self.send_response(code)
        self.send_header("Content-Type", ctype)
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _json(self, obj, code: int = 200):
        self._send(code, json.dumps(obj, ensure_ascii=False).encode("utf-8"))

    def do_GET(self):
        path = self.path.split("?")[0]
        if path == "/api/health":
            return self._json({"ok": True, "version": VERSION})
        if path == "/api/meta":
            cur = retrieval.load_json("curriculum.json")
            mis = retrieval.load_json("misconceptions.json")
            cfg = load_config()
            return self._json(
                {
                    "version": VERSION,
                    "mode": "online" if llm.enabled(cfg) else "offline",
                    "model": cfg.get("model", "") if llm.enabled(cfg) else "",
                    "kb": len(cur["entries"]),
                    "mc": len(mis["entries"]),
                    "rubric": "v2026-11-12",
                }
            )
        if path == "/api/samples":
            out = []
            for p in sorted((ROOT / "samples").glob("*.json")):
                out.append(json.loads(p.read_text(encoding="utf-8")))
            return self._json(out)

        if path in ("/", "/index.html"):
            target = WEB / "index.html"
        else:
            target = (WEB / path.lstrip("/")).resolve()
            if WEB not in target.parents:
                return self._json({"error": "not found"}, 404)
        if not target.exists() or not target.is_file():
            return self._json({"error": "not found"}, 404)
        ctype = mimetypes.guess_type(str(target))[0] or "application/octet-stream"
        if ctype.startswith("text/") or ctype in ("application/javascript",):
            ctype += "; charset=utf-8"
        self._send(200, target.read_bytes(), ctype)

    def do_POST(self):
        if self.path.split("?")[0] != "/api/diagnose":
            return self._json({"error": "not found"}, 404)
        try:
            length = int(self.headers.get("Content-Length", "0"))
            payload = json.loads(self.rfile.read(length).decode("utf-8"))
        except (ValueError, json.JSONDecodeError):
            return self._json({"error": "请求体不是合法 JSON"}, 400)

        text = (payload.get("text") or "").strip()
        if not text:
            return self._json({"error": "正文为空，先粘贴教学设计"}, 400)

        result = diagnose.analyze(
            topic=payload.get("topic", ""),
            stage=payload.get("stage", "高中必修"),
            doc_type=payload.get("doc_type", "教学设计"),
            text=text,
            prompt_version=payload.get("prompt_version", "v1.2"),
        )

        cfg = load_config()
        if llm.enabled(cfg):
            note = llm.comment(result, text, cfg)
            if note:
                result["commentary"] = note
                result["meta"]["mode"] = "online"
                result["meta"]["model"] = cfg.get("model", llm.DEFAULT_MODEL)

        result["markdown"] = report.to_markdown(result)
        return self._json(result)


def main():
    ap = argparse.ArgumentParser(description="化育 · 化学师范生教学诊断智能体")
    ap.add_argument("--port", type=int, default=8765)
    ap.add_argument("--host", default="127.0.0.1")
    args = ap.parse_args()
    httpd = ThreadingHTTPServer((args.host, args.port), Handler)
    print(f"化育 v{VERSION} 已启动： http://{args.host}:{args.port}")
    print("按 Ctrl+C 停止。")
    try:
        httpd.serve_forever()
    except KeyboardInterrupt:
        print("\n已停止。")


if __name__ == "__main__":
    main()
