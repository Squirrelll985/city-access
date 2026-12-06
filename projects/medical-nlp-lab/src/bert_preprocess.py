from __future__ import annotations

import csv
import json
from collections import Counter

import numpy as np

from .common import DATA_DIR, RESULT_DIR, write_json


SPECIAL_TOKENS = ["[PAD]", "[UNK]", "[CLS]", "[SEP]", "[MASK]"]


def read_split(split: str) -> list[dict]:
    with (DATA_DIR / f"nose_{split}.csv").open("r", encoding="utf-8-sig", newline="") as f:
        return [
            {"id": row["id"], "text": row["text"], "labels": [x for x in row["labels"].split("|") if x]}
            for row in csv.DictReader(f)
        ]


class ChineseCharTokenizer:
    """可离线复现的 BERT 字级 tokenizer，保留标准特殊标记与三类输入张量。"""

    def __init__(self, vocab: dict[str, int], max_length: int = 64):
        self.vocab = vocab
        self.max_length = max_length

    def tokenize(self, text: str) -> list[str]:
        return [ch if ch in self.vocab else "[UNK]" for ch in text if not ch.isspace()]

    def encode(self, text: str) -> dict[str, list[int]]:
        tokens = ["[CLS]"] + self.tokenize(text)[: self.max_length - 2] + ["[SEP]"]
        input_ids = [self.vocab[t] for t in tokens]
        attention_mask = [1] * len(input_ids)
        token_type_ids = [0] * len(input_ids)
        pad = self.max_length - len(input_ids)
        input_ids += [self.vocab["[PAD]"]] * pad
        attention_mask += [0] * pad
        token_type_ids += [0] * pad
        return {
            "tokens": tokens + ["[PAD]"] * pad,
            "input_ids": input_ids,
            "attention_mask": attention_mask,
            "token_type_ids": token_type_ids,
        }


def build_vocab(train_rows: list[dict], min_frequency: int = 1) -> dict[str, int]:
    counts = Counter(ch for row in train_rows for ch in row["text"] if not ch.isspace())
    chars = sorted(ch for ch, count in counts.items() if count >= min_frequency)
    return {token: i for i, token in enumerate(SPECIAL_TOKENS + chars)}


def preprocess_bert(max_length: int = 64) -> dict:
    splits = {name: read_split(name) for name in ("train", "dev", "test")}
    labels = [x.strip() for x in (DATA_DIR / "nose_labels.txt").read_text(encoding="utf-8").splitlines() if x.strip()]
    label2id = {label: i for i, label in enumerate(labels)}
    vocab = build_vocab(splits["train"])
    tokenizer = ChineseCharTokenizer(vocab, max_length=max_length)
    write_json(DATA_DIR / "bert_vocab.json", vocab)
    write_json(DATA_DIR / "bert_label2id.json", label2id)

    arrays = {}
    summary = {"max_length": max_length, "vocab_size": len(vocab), "num_labels": len(labels), "splits": {}}
    for split, rows in splits.items():
        encoded = [tokenizer.encode(row["text"]) for row in rows]
        arrays[f"{split}_input_ids"] = np.asarray([x["input_ids"] for x in encoded], dtype=np.int64)
        arrays[f"{split}_attention_mask"] = np.asarray([x["attention_mask"] for x in encoded], dtype=np.int64)
        arrays[f"{split}_token_type_ids"] = np.asarray([x["token_type_ids"] for x in encoded], dtype=np.int64)
        label_matrix = np.zeros((len(rows), len(labels)), dtype=np.float32)
        for i, row in enumerate(rows):
            for label in row["labels"]:
                label_matrix[i, label2id[label]] = 1.0
        arrays[f"{split}_labels"] = label_matrix
        summary["splits"][split] = {
            "samples": len(rows),
            "positive_labels": int(label_matrix.sum()),
            "average_text_length": round(float(np.mean([len(x["text"]) for x in rows])), 2),
            "truncated_samples": sum(len(row["text"]) > max_length - 2 for row in rows),
        }
    np.savez_compressed(DATA_DIR / "bert_processed.npz", **arrays)
    sample = splits["train"][0]
    sample_encoded = tokenizer.encode(sample["text"])
    summary["example"] = {
        "id": sample["id"],
        "text": sample["text"],
        "labels": sample["labels"],
        "tokens": sample_encoded["tokens"],
        "input_ids": sample_encoded["input_ids"],
        "attention_mask": sample_encoded["attention_mask"],
        "token_type_ids": sample_encoded["token_type_ids"],
    }
    write_json(RESULT_DIR / "bert_preprocess_summary.json", summary)
    return summary


def load_tokenizer(max_length: int = 64) -> ChineseCharTokenizer:
    vocab = json.loads((DATA_DIR / "bert_vocab.json").read_text(encoding="utf-8"))
    return ChineseCharTokenizer(vocab, max_length=max_length)


if __name__ == "__main__":
    print(preprocess_bert())
