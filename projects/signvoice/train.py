"""Train and cross-validate the gesture -> word classifier.

Usage:
    python train.py                 # full 5-fold CV + final model
    python train.py --quick         # faster, for a smoke test
"""

from __future__ import annotations

import argparse
import json
import time
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

plt.rcParams["font.sans-serif"] = ["Microsoft YaHei", "SimHei", "DejaVu Sans"]
plt.rcParams["axes.unicode_minus"] = False

import numpy as np
import torch
import torch.nn as nn
from sklearn.metrics import (
    accuracy_score,
    classification_report,
    confusion_matrix,
    f1_score,
)

from sign_speech.config import (
    ALL_KEYS,
    CLASSIFIER_PATH,
    DEFAULT_SEED,
    LABEL_MAP_PATH,
    RUNS_DIR,
    WORD_BY_KEY,
)
from sign_speech.dataset import counts, load_dataset, stratified_folds
from sign_speech.features import augment_vector
from sign_speech.model import GestureMLP, save_checkpoint, write_label_map


def set_seed(seed: int) -> None:
    np.random.seed(seed)
    torch.manual_seed(seed)
    torch.cuda.manual_seed_all(seed)


def class_weights(y: np.ndarray, n_classes: int) -> torch.Tensor:
    counts_ = np.bincount(y, minlength=n_classes).astype(np.float64)
    w = len(y) / (n_classes * np.maximum(counts_, 1.0))
    return torch.tensor(w, dtype=torch.float32)


def make_batches(n: int, batch_size: int, rng: np.random.Generator):
    order = rng.permutation(n)
    for start in range(0, n, batch_size):
        yield order[start:start + batch_size]


def train_one(
    Xtr: np.ndarray,
    ytr: np.ndarray,
    Xva: np.ndarray,
    yva: np.ndarray,
    *,
    epochs: int,
    seed: int,
    batch_size: int = 64,
    lr: float = 2e-3,
    weight_decay: float = 1e-4,
    patience: int = 35,
    verbose: bool = False,
) -> dict:
    set_seed(seed)
    model = GestureMLP(input_dim=Xtr.shape[1], n_classes=len(ALL_KEYS))
    opt = torch.optim.AdamW(model.parameters(), lr=lr, weight_decay=weight_decay)
    sched = torch.optim.lr_scheduler.CosineAnnealingLR(opt, T_max=epochs, eta_min=1e-5)
    lossf = nn.CrossEntropyLoss(
        weight=class_weights(ytr, len(ALL_KEYS)),
        label_smoothing=0.05,
    )
    rng = np.random.default_rng(seed)

    best_acc = -1.0
    best_epoch = 0
    best_state = None
    wait = 0
    hist = {"train_loss": [], "train_acc": [], "val_acc": [], "val_loss": []}

    for epoch in range(1, epochs + 1):
        model.train()
        Xa = np.stack([augment_vector(x, rng) for x in Xtr])
        total_loss, correct, seen = 0.0, 0, 0
        for idx in make_batches(len(Xa), batch_size, rng):
            xb = torch.from_numpy(Xa[idx])
            yb = torch.from_numpy(ytr[idx])
            opt.zero_grad(set_to_none=True)
            logits = model(xb)
            loss = lossf(logits, yb)
            loss.backward()
            nn.utils.clip_grad_norm_(model.parameters(), 5.0)
            opt.step()
            total_loss += float(loss) * len(idx)
            correct += int((logits.argmax(1) == yb).sum())
            seen += len(idx)
        sched.step()

        model.eval()
        with torch.no_grad():
            val_logits = model(torch.from_numpy(Xva))
            val_loss = float(nn.functional.cross_entropy(val_logits, torch.from_numpy(yva)))
            val_pred = val_logits.argmax(1).numpy()
        val_acc = accuracy_score(yva, val_pred)

        hist["train_loss"].append(total_loss / max(seen, 1))
        hist["train_acc"].append(correct / max(seen, 1))
        hist["val_loss"].append(val_loss)
        hist["val_acc"].append(val_acc)

        if val_acc > best_acc + 1e-6:
            best_acc = val_acc
            best_epoch = epoch
            best_state = {k: v.detach().cpu().clone() for k, v in model.state_dict().items()}
            wait = 0
        else:
            wait += 1

        if verbose and (epoch == 1 or epoch % 10 == 0):
            print(
                f"  epoch {epoch:3d} | train {hist['train_acc'][-1]:.3f} "
                f"| val {val_acc:.3f} | best {best_acc:.3f} @ {best_epoch}"
            )
        if wait >= patience:
            break

    assert best_state is not None
    model.load_state_dict(best_state)
    model.eval()
    with torch.no_grad():
        proba = torch.softmax(model(torch.from_numpy(Xva)), dim=-1).numpy()
    return {
        "model": model,
        "best_acc": best_acc,
        "best_epoch": best_epoch,
        "history": hist,
        "val_proba": proba,
        "val_pred": proba.argmax(1),
    }


def plot_confusion(cm: np.ndarray, keys: list[str], path: Path) -> None:
    labels = [WORD_BY_KEY.get(k).zh if k in WORD_BY_KEY else "静音" for k in keys]
    fig, ax = plt.subplots(figsize=(8.6, 7.2))
    im = ax.imshow(cm, cmap="Blues")
    ax.set_xticks(range(len(labels)), labels, rotation=45, ha="right")
    ax.set_yticks(range(len(labels)), labels)
    ax.set_xlabel("Predicted")
    ax.set_ylabel("True")
    ax.set_title("Gesture classifier - held-out confusion matrix")
    for i in range(len(labels)):
        for j in range(len(labels)):
            ax.text(j, i, str(cm[i, j]), ha="center", va="center",
                    color="white" if cm[i, j] > cm.max() * 0.55 else "#0f172a",
                    fontsize=9)
    fig.colorbar(im, ax=ax, shrink=0.8)
    fig.tight_layout()
    fig.savefig(path, dpi=150)
    plt.close(fig)


def plot_curves(histories: list[dict], path: Path) -> None:
    fig, axes = plt.subplots(1, 2, figsize=(12, 4.2))
    for i, h in enumerate(histories):
        axes[0].plot(h["train_loss"], alpha=0.65, label=f"fold {i + 1}")
        axes[1].plot(h["val_acc"], alpha=0.8, label=f"fold {i + 1}")
    axes[0].set_title("Training loss")
    axes[0].set_xlabel("epoch")
    axes[1].set_title("Validation accuracy")
    axes[1].set_xlabel("epoch")
    axes[1].set_ylim(0, 1.02)
    for ax in axes:
        ax.grid(alpha=0.25)
        ax.legend(fontsize=7, ncol=2)
    fig.tight_layout()
    fig.savefig(path, dpi=150)
    plt.close(fig)


def main() -> None:
    parser = argparse.ArgumentParser(description="Train the SignVoice gesture classifier")
    parser.add_argument("--epochs", type=int, default=140)
    parser.add_argument("--folds", type=int, default=5)
    parser.add_argument("--seed", type=int, default=DEFAULT_SEED)
    parser.add_argument("--quick", action="store_true", help="fewer epochs/folds for a smoke test")
    parser.add_argument("--patience", type=int, default=45, help="early-stopping patience")
    parser.add_argument("--verbose", action="store_true")
    args = parser.parse_args()

    if args.quick:
        args.epochs = min(args.epochs, 45)
        args.folds = min(args.folds, 3)

    RUNS_DIR.mkdir(parents=True, exist_ok=True)
    data = load_dataset()
    X, y, keys = data["X"], data["y"], data["keys"]
    print(f"dataset: {len(X)} samples, {X.shape[1]} features, {len(keys)} classes")
    print("counts:", counts(y, keys))

    folds = stratified_folds(y, n_splits=args.folds, seed=args.seed)
    oof = np.zeros(len(y), dtype=np.int64)
    oof_proba = np.zeros((len(y), len(keys)), dtype=np.float32)
    fold_metrics = []
    best_epochs = []
    histories = []
    t0 = time.time()

    for i, (tr, va) in enumerate(folds, 1):
        print(f"\n[{i}/{len(folds)}] train={len(tr)} val={len(va)}")
        res = train_one(X[tr], y[tr], X[va], y[va], epochs=args.epochs,
                        seed=args.seed + i, patience=args.patience, verbose=args.verbose)
        oof[va] = res["val_pred"]
        oof_proba[va] = res["val_proba"]
        best_epochs.append(res["best_epoch"])
        histories.append(res["history"])
        acc = accuracy_score(y[va], res["val_pred"])
        f1 = f1_score(y[va], res["val_pred"], average="macro", zero_division=0)
        fold_metrics.append({"fold": i, "accuracy": acc, "macro_f1": f1,
                             "best_epoch": res["best_epoch"]})
        print(f"  accuracy={acc:.4f}  macro_f1={f1:.4f}  best_epoch={res['best_epoch']}")

    acc = accuracy_score(y, oof)
    f1 = f1_score(y, oof, average="macro", zero_division=0)
    word_mask = np.array([k in WORD_BY_KEY for k in keys])[y]
    word_acc = accuracy_score(y[word_mask], oof[word_mask])
    print(f"\nOOF accuracy={acc:.4f}  macro_f1={f1:.4f}  10-word_acc={word_acc:.4f}")

    cm = confusion_matrix(y, oof, labels=np.arange(len(keys)))
    plot_confusion(cm, keys, RUNS_DIR / "confusion_matrix.png")
    plot_curves(histories, RUNS_DIR / "training_curve.png")

    report = classification_report(
        y, oof, labels=np.arange(len(keys)), target_names=keys, output_dict=True, zero_division=0
    )
    import csv

    with open(RUNS_DIR / "per_class_f1.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["class", "chinese", "precision", "recall", "f1", "support"])
        for k in keys:
            r = report.get(k, {})
            w.writerow([k, WORD_BY_KEY[k].zh if k in WORD_BY_KEY else "静音",
                        f"{r.get('precision', 0):.4f}", f"{r.get('recall', 0):.4f}",
                        f"{r.get('f1-score', 0):.4f}", r.get("support", 0)])

    # Final model: train on every sample using the median best epoch count.
    final_epochs = max(40, int(np.median(best_epochs) * 1.15))
    print(f"\nfinal model: training on {len(X)} samples for {final_epochs} epochs")
    set_seed(args.seed)
    model = GestureMLP(input_dim=X.shape[1], n_classes=len(keys))
    opt = torch.optim.AdamW(model.parameters(), lr=2e-3, weight_decay=1e-4)
    sched = torch.optim.lr_scheduler.CosineAnnealingLR(opt, T_max=final_epochs, eta_min=1e-5)
    lossf = nn.CrossEntropyLoss(weight=class_weights(y, len(keys)), label_smoothing=0.05)
    rng = np.random.default_rng(args.seed + 999)
    for epoch in range(1, final_epochs + 1):
        model.train()
        Xa = np.stack([augment_vector(x, rng) for x in X])
        total = 0.0
        for idx in make_batches(len(Xa), 64, rng):
            xb = torch.from_numpy(Xa[idx])
            yb = torch.from_numpy(y[idx])
            opt.zero_grad(set_to_none=True)
            loss = lossf(model(xb), yb)
            loss.backward()
            nn.utils.clip_grad_norm_(model.parameters(), 5.0)
            opt.step()
            total += float(loss) * len(idx)
        sched.step()
        if epoch % 20 == 0 or epoch == final_epochs:
            print(f"  epoch {epoch:3d}/{final_epochs} loss={total / len(Xa):.4f}")

    meta = {
        "val_accuracy": float(acc),
        "val_macro_f1": float(f1),
        "word_accuracy": float(word_acc),
        "folds": fold_metrics,
        "final_epochs": final_epochs,
        "n_samples": int(len(X)),
        "seed": int(args.seed),
        "classes": keys,
    }
    save_checkpoint(CLASSIFIER_PATH, model, keys=keys, meta=meta)
    write_label_map(LABEL_MAP_PATH)

    with open(RUNS_DIR / "cv_metrics.json", "w", encoding="utf-8") as f:
        json.dump(
            {
                "dataset": "HaGRID MediaPipe landmarks (10 words + no_gesture)",
                "n_samples": int(len(X)),
                "n_features": int(X.shape[1]),
                "classes": keys,
                "counts": counts(y, keys),
                "oof_accuracy": float(acc),
                "oof_macro_f1": float(f1),
                "word_only_accuracy": float(word_acc),
                "folds": fold_metrics,
                "mean_fold_accuracy": float(np.mean([m["accuracy"] for m in fold_metrics])),
                "std_fold_accuracy": float(np.std([m["accuracy"] for m in fold_metrics])),
                "final_epochs": final_epochs,
                "elapsed_sec": round(time.time() - t0, 2),
                "checkpoint": str(CLASSIFIER_PATH.relative_to(Path(__file__).resolve().parent)),
            },
            f,
            ensure_ascii=False,
            indent=2,
        )

    print(f"\nsaved model -> {CLASSIFIER_PATH}")
    print(f"saved metrics -> {RUNS_DIR / 'cv_metrics.json'}")
    print(f"elapsed {time.time() - t0:.1f}s")


if __name__ == "__main__":
    main()
