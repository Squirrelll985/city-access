# -*- coding: utf-8 -*-
"""知识库检索。

没有引入 jieba。一是交付环境不保证能联网装包，二是化学术语多是双字、三字词，
字符二元组的召回率已经够用，代价只是索引里多一些噪声词。
"""
from __future__ import annotations

import json
import math
import re
from pathlib import Path

KB_DIR = Path(__file__).resolve().parent.parent / "kb"

# 标点、空白、括号统一去掉，避免把“（”当成词的一部分
_PUNCT = re.compile(
    r"[\s，。；：、！？“”‘’（）()《》〈〉【】\-—…·,.;:!?\"'\[\]{}<>/\\|+=*#~`]+"
)


def normalize(text: str) -> str:
    return _PUNCT.sub("", text or "")


def grams(text: str, n: int = 2) -> list[str]:
    s = normalize(text)
    if len(s) < n:
        return [s] if s else []
    return [s[i : i + n] for i in range(len(s) - n + 1)]


def load_json(name: str) -> dict:
    with open(KB_DIR / name, encoding="utf-8") as f:
        return json.load(f)


class Retriever:
    """TF-IDF + 余弦相似度。文档短，直接用 dict 存稀疏向量。"""

    def __init__(self, entries: list[dict], use_tags: bool = True):
        self.entries = entries
        self.use_tags = use_tags
        self.docs: list[list[str]] = []
        self.vectors: list[dict[str, float]] = []
        self.norms: list[float] = []
        self.idf: dict[str, float] = {}
        self._build()

    def _build(self) -> None:
        df: dict[str, int] = {}
        for e in self.entries:
            toks = grams(e["title"] + "。" + e["text"])
            self.docs.append(toks)
            for t in set(toks):
                df[t] = df.get(t, 0) + 1
        n = len(self.entries)
        self.idf = {t: math.log((n + 1) / (c + 0.5)) + 1.0 for t, c in df.items()}
        for toks in self.docs:
            self.vectors.append(self._tfidf(toks))
        self.norms = [
            math.sqrt(sum(w * w for w in v.values())) or 1.0 for v in self.vectors
        ]

    def _tfidf(self, toks: list[str]) -> dict[str, float]:
        tf: dict[str, int] = {}
        for t in toks:
            tf[t] = tf.get(t, 0) + 1
        return {
            t: (1.0 + math.log(c)) * self.idf.get(t, 1.0) for t, c in tf.items()
        }

    def search(self, query: str, top_k: int = 4, tag_hint: str = "") -> list[dict]:
        qv = self._tfidf(grams(query))
        qn = math.sqrt(sum(w * w for w in qv.values())) or 1.0
        hint = normalize(tag_hint)
        scored = []
        for i, dv in enumerate(self.vectors):
            dot = 0.0
            # 只遍历较短的向量，长文本的稀疏向量做交集更快
            small, big = (qv, dv) if len(qv) < len(dv) else (dv, qv)
            for t, w in small.items():
                if t in big:
                    dot += w * big[t]
            score = dot / (qn * self.norms[i])
            # 课题名直接命中的，给一点加权，避免长文把短条目挤掉
            if hint and hint in normalize(self.entries[i]["title"]):
                score += 0.12
            scored.append((score, i))
        scored.sort(reverse=True)
        out = []
        for score, i in scored[:top_k]:
            e = dict(self.entries[i])
            e["score"] = round(score, 4)
            out.append(e)
        return out


def build(use_tags: bool = True) -> tuple[Retriever, dict]:
    data = load_json("curriculum.json")
    entries = []
    for e in data["entries"]:
        entries.append(
            {
                "id": e["id"],
                "title": e["title"],
                "text": e["text"],
                "stage": e.get("stage", ""),
                "section": e.get("section", ""),
                "source": e.get("source", ""),
                "tags": e.get("tags", []),
            }
        )
    return Retriever(entries, use_tags=use_tags), data


def make_query(topic: str, text: str, mode: str = "v2") -> str:
    """两种查询构造方式，评测脚本会分别跑一遍。

    v1 直接截取正文前 600 字；v2 把课题重复三次并接上全文，课题权重更高。
    """
    if mode == "v1":
        return (text or "")[:300]
    return "。".join([topic, topic, topic, text or ""])
