"""A compact MLP that classifies normalised hand landmarks into words."""

from __future__ import annotations

import json
from pathlib import Path

import numpy as np
import torch
import torch.nn as nn

from .config import ALL_KEYS, DEFAULT_DROPOUT, DEFAULT_HIDDEN, INPUT_DIM, LABEL_MAP_PATH


class GestureMLP(nn.Module):
    def __init__(self, input_dim: int = INPUT_DIM, n_classes: int = len(ALL_KEYS),
                 hidden: int = DEFAULT_HIDDEN, dropout: float = DEFAULT_DROPOUT):
        super().__init__()
        self.input_dim = int(input_dim)
        self.n_classes = int(n_classes)
        self.hidden = int(hidden)
        self.dropout = float(dropout)

        self.stem = nn.Sequential(
            nn.Linear(input_dim, hidden),
            nn.BatchNorm1d(hidden),
            nn.GELU(),
            nn.Dropout(dropout),
        )
        self.block = nn.Sequential(
            nn.Linear(hidden, hidden),
            nn.BatchNorm1d(hidden),
            nn.GELU(),
            nn.Dropout(dropout),
        )
        self.head = nn.Sequential(
            nn.Linear(hidden, hidden // 2),
            nn.BatchNorm1d(hidden // 2),
            nn.GELU(),
            nn.Dropout(dropout * 0.6),
            nn.Linear(hidden // 2, n_classes),
        )

    def forward(self, x: torch.Tensor) -> torch.Tensor:
        h = self.stem(x)
        h = h + self.block(h)
        return self.head(h)

    @torch.no_grad()
    def predict_proba(self, x: np.ndarray | torch.Tensor) -> np.ndarray:
        self.eval()
        t = torch.as_tensor(x, dtype=torch.float32)
        if t.ndim == 1:
            t = t.unsqueeze(0)
        logits = self.forward(t)
        return torch.softmax(logits, dim=-1).cpu().numpy()


def save_checkpoint(
    path: Path,
    model: GestureMLP,
    *,
    keys: list[str],
    meta: dict | None = None,
) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    payload = {
        "state_dict": model.state_dict(),
        "keys": list(keys),
        "input_dim": model.input_dim,
        "hidden": model.hidden,
        "dropout": model.dropout,
        "meta": meta or {},
    }
    torch.save(payload, path)


def load_checkpoint(path: Path, map_location: str = "cpu") -> tuple[GestureMLP, dict]:
    payload = torch.load(path, map_location=map_location, weights_only=False)
    model = GestureMLP(
        input_dim=int(payload.get("input_dim", INPUT_DIM)),
        n_classes=len(payload["keys"]),
        hidden=int(payload.get("hidden", DEFAULT_HIDDEN)),
        dropout=float(payload.get("dropout", DEFAULT_DROPOUT)),
    )
    model.load_state_dict(payload["state_dict"])
    model.eval()
    return model, payload


def write_label_map(path: Path = LABEL_MAP_PATH) -> None:
    from .config import word_dict

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(
        json.dumps(
            {"classes": list(ALL_KEYS), "words": word_dict()},
            ensure_ascii=False,
            indent=2,
        ),
        encoding="utf-8",
    )
