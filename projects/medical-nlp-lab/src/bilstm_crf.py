from __future__ import annotations

import json
import time
from dataclasses import dataclass
from pathlib import Path

import torch
import torch.nn as nn
from torch.nn.utils.rnn import pack_padded_sequence, pad_packed_sequence
from torch.utils.data import DataLoader, Dataset

from .common import DATA_DIR, MODEL_DIR, RESULT_DIR, load_torch_state, read_jsonl, set_seed, write_json
from .generate_data import ATTRIBUTES


PAD_TOKEN = "<PAD>"
UNK_TOKEN = "<UNK>"


def build_tag_list() -> list[str]:
    return ["O"] + [f"{prefix}-{attr}" for attr in ATTRIBUTES for prefix in ("B", "I")]


def spans_to_tags(text: str, spans: list[dict]) -> list[str]:
    tags = ["O"] * len(text)
    for span in sorted(spans, key=lambda x: (x["start"], -(x["end"] - x["start"]))):
        if any(tags[i] != "O" for i in range(span["start"], span["end"])):
            continue
        tags[span["start"]] = f"B-{span['label']}"
        for i in range(span["start"] + 1, span["end"]):
            tags[i] = f"I-{span['label']}"
    return tags


def tags_to_entities(text: str, tags: list[str]) -> list[dict]:
    entities: list[dict] = []
    start = None
    current = None
    for i, tag in enumerate(tags + ["O"]):
        if tag.startswith("B-"):
            if current is not None:
                entities.append({"type": current, "text": text[start:i], "start": start, "end": i})
            current = tag[2:]
            start = i
        elif tag.startswith("I-") and current == tag[2:]:
            continue
        else:
            if current is not None:
                entities.append({"type": current, "text": text[start:i], "start": start, "end": i})
                current = None
                start = None
    return entities


class SequenceDataset(Dataset):
    def __init__(self, rows: list[dict], char2id: dict[str, int], tag2id: dict[str, int]):
        self.samples = []
        for row in rows:
            ids = [char2id.get(ch, char2id[UNK_TOKEN]) for ch in row["text"]]
            tag_ids = [tag2id[x] for x in spans_to_tags(row["text"], row["spans"])]
            self.samples.append((row["id"], row["text"], ids, tag_ids))

    def __len__(self):
        return len(self.samples)

    def __getitem__(self, index):
        return self.samples[index]


def collate_batch(batch):
    ids, texts, seqs, tags = zip(*batch)
    lengths = torch.tensor([len(x) for x in seqs], dtype=torch.long)
    max_len = int(lengths.max())
    x = torch.zeros(len(batch), max_len, dtype=torch.long)
    y = torch.zeros(len(batch), max_len, dtype=torch.long)
    mask = torch.zeros(len(batch), max_len, dtype=torch.bool)
    for i, (seq, tag) in enumerate(zip(seqs, tags)):
        x[i, : len(seq)] = torch.tensor(seq)
        y[i, : len(tag)] = torch.tensor(tag)
        mask[i, : len(seq)] = True
    return ids, texts, x, y, mask, lengths


class LinearChainCRF(nn.Module):
    """一阶线性链 CRF，包含起止转移并支持变长 batch。"""

    def __init__(self, num_tags: int):
        super().__init__()
        self.num_tags = num_tags
        self.start = nn.Parameter(torch.empty(num_tags))
        self.end = nn.Parameter(torch.empty(num_tags))
        self.transitions = nn.Parameter(torch.empty(num_tags, num_tags))  # [to, from]
        nn.init.uniform_(self.start, -0.1, 0.1)
        nn.init.uniform_(self.end, -0.1, 0.1)
        nn.init.uniform_(self.transitions, -0.1, 0.1)

    def _log_partition(self, emissions: torch.Tensor, mask: torch.Tensor) -> torch.Tensor:
        alpha = self.start + emissions[:, 0]
        for t in range(1, emissions.size(1)):
            score = alpha.unsqueeze(1) + self.transitions.unsqueeze(0) + emissions[:, t].unsqueeze(2)
            next_alpha = torch.logsumexp(score, dim=2)
            alpha = torch.where(mask[:, t].unsqueeze(1), next_alpha, alpha)
        return torch.logsumexp(alpha + self.end, dim=1)

    def _gold_score(self, emissions: torch.Tensor, tags: torch.Tensor, mask: torch.Tensor) -> torch.Tensor:
        score = self.start[tags[:, 0]] + emissions[:, 0].gather(1, tags[:, 0:1]).squeeze(1)
        for t in range(1, emissions.size(1)):
            step = self.transitions[tags[:, t], tags[:, t - 1]] + emissions[:, t].gather(1, tags[:, t : t + 1]).squeeze(1)
            score += step * mask[:, t]
        lengths = mask.long().sum(1) - 1
        last_tags = tags.gather(1, lengths.unsqueeze(1)).squeeze(1)
        return score + self.end[last_tags]

    def neg_log_likelihood(self, emissions: torch.Tensor, tags: torch.Tensor, mask: torch.Tensor) -> torch.Tensor:
        return (self._log_partition(emissions, mask) - self._gold_score(emissions, tags, mask)).mean()

    @torch.no_grad()
    def decode(self, emissions: torch.Tensor, mask: torch.Tensor) -> list[list[int]]:
        score = self.start + emissions[:, 0]
        history = []
        for t in range(1, emissions.size(1)):
            candidates = score.unsqueeze(1) + self.transitions.unsqueeze(0)
            best_score, best_path = candidates.max(dim=2)
            best_score += emissions[:, t]
            score = torch.where(mask[:, t].unsqueeze(1), best_score, score)
            history.append(best_path)
        score += self.end
        best_last = score.argmax(dim=1)
        paths = []
        lengths = mask.long().sum(1).tolist()
        for b, length in enumerate(lengths):
            tag = int(best_last[b])
            path = [tag]
            for backptr in reversed(history[: length - 1]):
                tag = int(backptr[b, tag])
                path.append(tag)
            paths.append(list(reversed(path)))
        return paths


class BiLSTMCRF(nn.Module):
    def __init__(self, vocab_size: int, num_tags: int, embedding_dim: int = 64, hidden_dim: int = 96):
        super().__init__()
        self.embedding = nn.Embedding(vocab_size, embedding_dim, padding_idx=0)
        self.lstm = nn.LSTM(embedding_dim, hidden_dim // 2, batch_first=True, bidirectional=True)
        self.dropout = nn.Dropout(0.18)
        self.classifier = nn.Linear(hidden_dim, num_tags)
        self.crf = LinearChainCRF(num_tags)

    def emissions(self, x: torch.Tensor, lengths: torch.Tensor) -> torch.Tensor:
        emb = self.dropout(self.embedding(x))
        packed = pack_padded_sequence(emb, lengths.cpu(), batch_first=True, enforce_sorted=False)
        encoded, _ = self.lstm(packed)
        encoded, _ = pad_packed_sequence(encoded, batch_first=True, total_length=x.size(1))
        return self.classifier(self.dropout(encoded))

    def loss(self, x, tags, mask, lengths):
        return self.crf.neg_log_likelihood(self.emissions(x, lengths), tags, mask)

    def decode(self, x, mask, lengths):
        return self.crf.decode(self.emissions(x, lengths), mask)


def _entity_sets(texts, gold_tags, pred_tags, id2tag):
    gold_all, pred_all = [], []
    for text, gold, pred in zip(texts, gold_tags, pred_tags):
        gold_set = {(x["type"], x["start"], x["end"]) for x in tags_to_entities(text, [id2tag[i] for i in gold])}
        pred_set = {(x["type"], x["start"], x["end"]) for x in tags_to_entities(text, [id2tag[i] for i in pred])}
        gold_all.append(gold_set)
        pred_all.append(pred_set)
    tp = sum(len(g & p) for g, p in zip(gold_all, pred_all))
    fp = sum(len(p - g) for g, p in zip(gold_all, pred_all))
    fn = sum(len(g - p) for g, p in zip(gold_all, pred_all))
    precision = tp / (tp + fp) if tp + fp else 0.0
    recall = tp / (tp + fn) if tp + fn else 0.0
    f1 = 2 * precision * recall / (precision + recall) if precision + recall else 0.0
    return {"precision": precision, "recall": recall, "f1": f1, "tp": tp, "fp": fp, "fn": fn}


@torch.no_grad()
def evaluate(model, loader, id2tag, device="cpu"):
    model.eval()
    all_texts, all_gold, all_pred = [], [], []
    for _, texts, x, y, mask, lengths in loader:
        x, y, mask, lengths = x.to(device), y.to(device), mask.to(device), lengths.to(device)
        predictions = model.decode(x, mask, lengths)
        lens = lengths.tolist()
        all_texts.extend(texts)
        all_pred.extend(predictions)
        all_gold.extend([row[:n].tolist() for row, n in zip(y, lens)])
    return _entity_sets(all_texts, all_gold, all_pred, id2tag)


def train_bilstm_crf(epochs: int = 14, force: bool = False, seed: int = 42) -> dict:
    set_seed(seed)
    train_rows = read_jsonl(DATA_DIR / "breast_train.jsonl")
    dev_rows = read_jsonl(DATA_DIR / "breast_dev.jsonl")
    chars = sorted({ch for row in train_rows for ch in row["text"]})
    char2id = {PAD_TOKEN: 0, UNK_TOKEN: 1, **{ch: i + 2 for i, ch in enumerate(chars)}}
    tag_list = build_tag_list()
    tag2id = {x: i for i, x in enumerate(tag_list)}
    id2tag = {i: x for x, i in tag2id.items()}
    write_json(MODEL_DIR / "bilstm_crf_vocab.json", {"char2id": char2id, "tag2id": tag2id})

    model_path = MODEL_DIR / "bilstm_crf.pt"
    history_path = RESULT_DIR / "bilstm_history.json"
    device = "cuda" if torch.cuda.is_available() else "cpu"
    model = BiLSTMCRF(len(char2id), len(tag2id)).to(device)
    if model_path.exists() and history_path.exists() and not force:
        payload = load_torch_state(model_path, map_location=device)
        model.load_state_dict(payload)
        return json.loads(history_path.read_text(encoding="utf-8"))

    train_loader = DataLoader(SequenceDataset(train_rows, char2id, tag2id), batch_size=16, shuffle=True, collate_fn=collate_batch)
    dev_loader = DataLoader(SequenceDataset(dev_rows, char2id, tag2id), batch_size=16, shuffle=False, collate_fn=collate_batch)
    optimizer = torch.optim.Adam(model.parameters(), lr=0.008, weight_decay=1e-5)
    history = {"epoch": [], "train_loss": [], "dev_precision": [], "dev_recall": [], "dev_f1": [], "device": device}
    best_f1 = -1.0
    started = time.perf_counter()
    for epoch in range(1, epochs + 1):
        model.train()
        total_loss = 0.0
        for _, _, x, y, mask, lengths in train_loader:
            x, y, mask, lengths = x.to(device), y.to(device), mask.to(device), lengths.to(device)
            optimizer.zero_grad()
            loss = model.loss(x, y, mask, lengths)
            loss.backward()
            nn.utils.clip_grad_norm_(model.parameters(), 5.0)
            optimizer.step()
            total_loss += float(loss.detach())
        metrics = evaluate(model, dev_loader, id2tag, device)
        history["epoch"].append(epoch)
        history["train_loss"].append(total_loss / len(train_loader))
        for k in ("precision", "recall", "f1"):
            history[f"dev_{k}"].append(metrics[k])
        if metrics["f1"] > best_f1:
            best_f1 = metrics["f1"]
            torch.save(model.state_dict(), model_path)
        print(f"[BiLSTM-CRF] epoch={epoch:02d} loss={history['train_loss'][-1]:.4f} dev_f1={metrics['f1']:.4f}")
    history["elapsed_seconds"] = round(time.perf_counter() - started, 2)
    history["best_dev_f1"] = best_f1
    write_json(history_path, history)
    return history


def load_bilstm_crf():
    meta = json.loads((MODEL_DIR / "bilstm_crf_vocab.json").read_text(encoding="utf-8"))
    char2id, tag2id = meta["char2id"], meta["tag2id"]
    id2tag = {i: tag for tag, i in tag2id.items()}
    model = BiLSTMCRF(len(char2id), len(tag2id))
    model.load_state_dict(load_torch_state(MODEL_DIR / "bilstm_crf.pt", map_location="cpu"))
    model.eval()
    return model, char2id, id2tag


@torch.no_grad()
def predict_entities(texts: list[str]) -> list[list[dict]]:
    model, char2id, id2tag = load_bilstm_crf()
    rows = [{"id": str(i), "text": text, "spans": []} for i, text in enumerate(texts)]
    # 预测阶段只需要占位 O 标签，Dataset 保持同一编码流程。
    tag2id = {tag: i for i, tag in id2tag.items()}
    loader = DataLoader(SequenceDataset(rows, char2id, tag2id), batch_size=16, shuffle=False, collate_fn=collate_batch)
    result = []
    for _, batch_texts, x, _, mask, lengths in loader:
        paths = model.decode(x, mask, lengths)
        for text, path in zip(batch_texts, paths):
            result.append(tags_to_entities(text, [id2tag[i] for i in path]))
    return result


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="BiLSTM-CRF 训练/复用入口")
    parser.add_argument("--force", action="store_true", help="强制从头训练；默认复用 models/ 中已有权重")
    args = parser.parse_args()
    print(train_bilstm_crf(force=args.force))
