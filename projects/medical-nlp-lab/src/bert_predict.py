from __future__ import annotations

import json
import time

import numpy as np
import torch
from sklearn.metrics import f1_score, precision_score, recall_score
from torch.utils.data import DataLoader, TensorDataset

from .bert_model import build_bert_model, load_bert_model
from .bert_preprocess import load_tokenizer, preprocess_bert
from .common import DATA_DIR, MODEL_DIR, RESULT_DIR, set_seed, write_json


def _load_arrays():
    return np.load(DATA_DIR / "bert_processed.npz")


def _dataset(arrays, split: str) -> TensorDataset:
    return TensorDataset(
        torch.tensor(arrays[f"{split}_input_ids"], dtype=torch.long),
        torch.tensor(arrays[f"{split}_attention_mask"], dtype=torch.long),
        torch.tensor(arrays[f"{split}_token_type_ids"], dtype=torch.long),
        torch.tensor(arrays[f"{split}_labels"], dtype=torch.float32),
    )


@torch.no_grad()
def _evaluate(model, loader, device, threshold: float = 0.5):
    model.eval()
    all_probs, all_labels, losses = [], [], []
    criterion = torch.nn.BCEWithLogitsLoss()
    for input_ids, attention_mask, token_type_ids, labels in loader:
        input_ids = input_ids.to(device)
        attention_mask = attention_mask.to(device)
        token_type_ids = token_type_ids.to(device)
        labels = labels.to(device)
        logits = model(input_ids=input_ids, attention_mask=attention_mask, token_type_ids=token_type_ids)
        losses.append(float(criterion(logits, labels).detach()))
        all_probs.append(torch.sigmoid(logits).cpu().numpy())
        all_labels.append(labels.cpu().numpy())

    probs = np.vstack(all_probs)
    truth = np.vstack(all_labels).astype(int)
    pred = (probs >= threshold).astype(int)
    empty = pred.sum(axis=1) == 0
    if empty.any():
        pred[empty, probs[empty].argmax(axis=1)] = 1
    metrics = {
        "loss": float(np.mean(losses)),
        "micro_precision": precision_score(truth, pred, average="micro", zero_division=0),
        "micro_recall": recall_score(truth, pred, average="micro", zero_division=0),
        "micro_f1": f1_score(truth, pred, average="micro", zero_division=0),
        "macro_f1": f1_score(truth, pred, average="macro", zero_division=0),
        "exact_match": float(np.mean(np.all(truth == pred, axis=1))),
        "per_label_f1": f1_score(truth, pred, average=None, zero_division=0).tolist(),
    }
    return metrics, probs, truth, pred


def _best_threshold(model, loader, device) -> float:
    """阈值只在验证集上选择，测试集不参与调参。"""
    best_threshold, best_f1 = 0.5, -1.0
    for threshold in np.arange(0.40, 0.91, 0.05):
        metrics, *_ = _evaluate(model, loader, device, float(threshold))
        if metrics["micro_f1"] > best_f1:
            best_threshold, best_f1 = float(threshold), metrics["micro_f1"]
    return round(best_threshold, 2)


def train_bert(epochs: int = 24, force: bool = False, seed: int = 42) -> dict:
    """训练轻量 BERT；默认存在权重时直接复用，避免截图时误触发长时间训练。"""
    set_seed(seed)
    if not (DATA_DIR / "bert_processed.npz").exists():
        preprocess_bert()
    arrays = _load_arrays()
    vocab = json.loads((DATA_DIR / "bert_vocab.json").read_text(encoding="utf-8"))
    label2id = json.loads((DATA_DIR / "bert_label2id.json").read_text(encoding="utf-8"))
    model_path = MODEL_DIR / "bert_multilabel.pt"
    history_path = RESULT_DIR / "bert_history.json"
    if model_path.exists() and history_path.exists() and not force:
        return json.loads(history_path.read_text(encoding="utf-8"))

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    model = build_bert_model(len(vocab), len(label2id)).to(device)
    train_loader = DataLoader(_dataset(arrays, "train"), batch_size=32, shuffle=True)
    dev_loader = DataLoader(_dataset(arrays, "dev"), batch_size=64, shuffle=False)

    positives = arrays["train_labels"].sum(axis=0)
    pos_weight = torch.tensor(
        (len(arrays["train_labels"]) - positives) / np.maximum(positives, 1),
        dtype=torch.float32,
        device=device,
    )
    criterion = torch.nn.BCEWithLogitsLoss(pos_weight=pos_weight)
    optimizer = torch.optim.AdamW(model.parameters(), lr=1.5e-3, weight_decay=0.01)
    total_steps = max(1, len(train_loader) * epochs)
    warmup_steps = max(1, int(total_steps * 0.10))

    def lr_scale(step: int) -> float:
        if step < warmup_steps:
            return (step + 1) / warmup_steps
        return max(0.05, (total_steps - step) / max(1, total_steps - warmup_steps))

    scheduler = torch.optim.lr_scheduler.LambdaLR(optimizer, lr_lambda=lr_scale)
    history = {
        "epoch": [],
        "train_loss": [],
        "dev_loss": [],
        "dev_micro_f1": [],
        "dev_macro_f1": [],
        "learning_rate": [],
        "device": str(device),
    }
    best_f1 = -1.0
    best_state = None
    started = time.perf_counter()

    for epoch in range(1, epochs + 1):
        model.train()
        epoch_losses = []
        for input_ids, attention_mask, token_type_ids, labels in train_loader:
            input_ids, attention_mask, token_type_ids, labels = (
                x.to(device) for x in (input_ids, attention_mask, token_type_ids, labels)
            )
            optimizer.zero_grad()
            logits = model(input_ids, attention_mask, token_type_ids)
            loss = criterion(logits, labels)
            loss.backward()
            torch.nn.utils.clip_grad_norm_(model.parameters(), 1.0)
            optimizer.step()
            scheduler.step()
            epoch_losses.append(float(loss.detach()))

        dev_metrics, *_ = _evaluate(model, dev_loader, device)
        history["epoch"].append(epoch)
        history["train_loss"].append(float(np.mean(epoch_losses)))
        history["dev_loss"].append(dev_metrics["loss"])
        history["dev_micro_f1"].append(dev_metrics["micro_f1"])
        history["dev_macro_f1"].append(dev_metrics["macro_f1"])
        history["learning_rate"].append(optimizer.param_groups[0]["lr"])
        if dev_metrics["micro_f1"] > best_f1:
            best_f1 = dev_metrics["micro_f1"]
            best_state = {k: v.detach().cpu().clone() for k, v in model.state_dict().items()}
        print(
            f"[BERT] epoch={epoch:02d} loss={history['train_loss'][-1]:.4f} "
            f"dev_micro_f1={dev_metrics['micro_f1']:.4f}"
        )

    if best_state is None:
        raise RuntimeError("BERT 训练未产生有效权重")
    torch.save(best_state, model_path)
    history["elapsed_seconds"] = round(time.perf_counter() - started, 2)
    history["best_dev_micro_f1"] = best_f1
    write_json(history_path, history)
    return history


def evaluate_test() -> dict:
    if not (MODEL_DIR / "bert_multilabel.pt").exists():
        train_bert(force=True)
    arrays = _load_arrays()
    labels = list(json.loads((DATA_DIR / "bert_label2id.json").read_text(encoding="utf-8")))
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    model = load_bert_model(device).eval()
    threshold = _best_threshold(model, DataLoader(_dataset(arrays, "dev"), batch_size=64), device)
    metrics, probs, truth, pred = _evaluate(
        model, DataLoader(_dataset(arrays, "test"), batch_size=64), device, threshold
    )
    metrics["threshold_selected_on_dev"] = threshold
    metrics["labels"] = labels
    write_json(RESULT_DIR / "bert_test_metrics.json", metrics)
    np.savez_compressed(
        RESULT_DIR / "bert_test_predictions.npz",
        probabilities=probs,
        truth=truth,
        prediction=pred,
    )
    return metrics


@torch.no_grad()
def predict_texts(texts: list[str], threshold: float | None = None) -> list[dict]:
    if not texts:
        return []
    if not (DATA_DIR / "bert_vocab.json").exists():
        preprocess_bert()
    if not (MODEL_DIR / "bert_multilabel.pt").exists():
        train_bert(force=True)

    tokenizer = load_tokenizer()
    label2id = json.loads((DATA_DIR / "bert_label2id.json").read_text(encoding="utf-8"))
    id2label = {i: label for label, i in label2id.items()}
    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")
    model = load_bert_model(device).eval()

    if threshold is None:
        metrics_path = RESULT_DIR / "bert_test_metrics.json"
        if not metrics_path.exists():
            evaluate_test()
        threshold = json.loads(metrics_path.read_text(encoding="utf-8")).get("threshold_selected_on_dev", 0.75)

    encoded = [tokenizer.encode(text) for text in texts]
    tensors = {
        key: torch.tensor([row[key] for row in encoded], dtype=torch.long, device=device)
        for key in ("input_ids", "attention_mask", "token_type_ids")
    }
    probs = torch.sigmoid(model(**tensors)).cpu().numpy()
    results = []
    for text, prob in zip(texts, probs):
        ids = np.where(prob >= threshold)[0].tolist()
        if not ids:
            ids = [int(prob.argmax())]
        ranked = sorted(ids, key=lambda i: float(prob[i]), reverse=True)
        results.append(
            {
                "text": text,
                "predictions": [
                    {"disease": id2label[i], "probability": round(float(prob[i]), 4)} for i in ranked
                ],
            }
        )
    return results


def run_bert(force_train: bool = False) -> dict:
    preprocess = preprocess_bert()
    history = train_bert(force=force_train)
    test = evaluate_test()
    examples = predict_texts(
        [
            "鼻腔黏膜苍白水肿，反复喷嚏并流清水样鼻涕",
            "鼻中隔向右偏曲；双侧下鼻甲肿大，黏膜暗红充血",
            "中鼻道见灰白色息肉样组织并伴黄脓性分泌物",
        ]
    )
    write_json(RESULT_DIR / "bert_demo_predictions.json", examples)
    return {"preprocess": preprocess, "history": history, "test": test, "examples": examples}


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="BERT 多标签疾病预测")
    parser.add_argument("--force", action="store_true", help="强制从头训练；默认复用已有权重")
    args = parser.parse_args()
    print(run_bert(force_train=args.force)["test"])
