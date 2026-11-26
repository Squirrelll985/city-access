"""Minimal from-scratch graph neural networks (GAT / GCN) for node classification.

Implemented with dense node features and sparse edge lists so that the whole
model trains on CPU in a couple of seconds for a few thousand nodes.  No
PyTorch-Geometric dependency is required.
"""
from __future__ import annotations

import torch
import torch.nn as nn
import torch.nn.functional as F


def add_self_loops(edge_index: torch.Tensor, num_nodes: int) -> torch.Tensor:
    loop = torch.arange(num_nodes, dtype=torch.long)
    loop = torch.stack([loop, loop], dim=0)
    return torch.cat([edge_index, loop], dim=1)


class GATLayer(nn.Module):
    def __init__(self, in_dim: int, out_dim: int, heads: int = 4,
                 concat: bool = True, dropout: float = 0.2, gated: bool = False):
        super().__init__()
        self.heads = heads
        self.out_dim = out_dim
        self.concat = concat
        self.gated = gated
        self.W = nn.Parameter(torch.empty(heads, in_dim, out_dim))
        self.a_src = nn.Parameter(torch.empty(heads, out_dim))
        self.a_dst = nn.Parameter(torch.empty(heads, out_dim))
        self.bias = nn.Parameter(torch.zeros(heads * out_dim if concat else out_dim))
        self.dropout = dropout
        nn.init.xavier_uniform_(self.W)
        nn.init.xavier_uniform_(self.a_src.unsqueeze(0))
        nn.init.xavier_uniform_(self.a_dst.unsqueeze(0))
        if gated:
            self.self_lin = nn.Linear(in_dim, heads * out_dim)
            self.gate = nn.Linear(in_dim, heads)

    def forward(self, x: torch.Tensor, edge_index: torch.Tensor):
        n = x.size(0)
        h = torch.einsum("ni,hio->nho", x, self.W)          # [N, H, O]
        src, dst = edge_index
        e = (h[src] * self.a_src).sum(-1) + (h[dst] * self.a_dst).sum(-1)
        e = F.leaky_relu(e, 0.2)                             # [E, H]

        e_max = torch.full((n, self.heads), -1e9, device=x.device)
        e_max.scatter_reduce_(0, dst.unsqueeze(1).expand(-1, self.heads), e,
                              reduce="amax", include_self=True)
        exp = torch.exp(e - e_max[dst])
        denom = torch.zeros(n, self.heads, device=x.device).index_add_(0, dst, exp)
        alpha = exp / (denom[dst] + 1e-9)                    # [E, H]

        out = torch.zeros(n, self.heads, self.out_dim, device=x.device)
        out.index_add_(0, dst, alpha.unsqueeze(-1) * h[src])
        if self.gated:
            self_h = self.self_lin(x).view(n, self.heads, self.out_dim)
            gate = torch.sigmoid(self.gate(x)).unsqueeze(-1)  # [N, H, 1]
            out = gate * out + (1 - gate) * self_h
        out = out.reshape(n, self.heads * self.out_dim) if self.concat else out.mean(1)
        out = out + self.bias
        out = F.dropout(out, self.dropout, training=self.training)
        return F.elu(out), alpha


class GAT(nn.Module):
    def __init__(self, in_dim: int, hidden: int, n_classes: int,
                 heads: int = 4, dropout: float = 0.3, gated: bool = False):
        super().__init__()
        self.l1 = GATLayer(in_dim, hidden, heads=heads, concat=True, dropout=dropout, gated=gated)
        self.l2 = GATLayer(hidden * heads, n_classes, heads=1, concat=False, dropout=dropout, gated=gated)

    def forward(self, x, edge_index):
        h, a1 = self.l1(x, edge_index)
        logits, a2 = self.l2(h, edge_index)
        return logits, (a1, a2)


class GCNLayer(nn.Module):
    def __init__(self, in_dim: int, out_dim: int):
        super().__init__()
        self.lin = nn.Linear(in_dim, out_dim, bias=False)

    def forward(self, x, norm_adj):
        return torch.sparse.mm(norm_adj, self.lin(x))


class GCN(nn.Module):
    def __init__(self, in_dim: int, hidden: int, n_classes: int, dropout: float = 0.3):
        super().__init__()
        self.l1 = GCNLayer(in_dim, hidden)
        self.l2 = GCNLayer(hidden, n_classes)
        self.dropout = dropout

    def forward(self, x, norm_adj):
        h = F.relu(self.l1(x, norm_adj))
        h = F.dropout(h, self.dropout, training=self.training)
        return self.l2(h, norm_adj), None


class GraphSAGELayer(nn.Module):
    def __init__(self, in_dim: int, out_dim: int):
        super().__init__()
        self.self_lin = nn.Linear(in_dim, out_dim)
        self.neigh_lin = nn.Linear(in_dim, out_dim)

    def forward(self, x, edge_index):
        n = x.size(0)
        src, dst = edge_index
        agg = torch.zeros(n, x.size(1), device=x.device)
        agg.index_add_(0, dst, x[src])
        deg = torch.bincount(dst, minlength=n).float().clamp(min=1).unsqueeze(1)
        agg = agg / deg
        return self.self_lin(x) + self.neigh_lin(agg)


class GraphSAGE(nn.Module):
    def __init__(self, in_dim: int, hidden: int, n_classes: int, dropout: float = 0.3):
        super().__init__()
        self.l1 = GraphSAGELayer(in_dim, hidden)
        self.l2 = GraphSAGELayer(hidden, n_classes)
        self.dropout = dropout

    def forward(self, x, edge_index):
        h = F.relu(self.l1(x, edge_index))
        h = F.dropout(h, self.dropout, training=self.training)
        return self.l2(h, edge_index), None


class MLP(nn.Module):
    def __init__(self, in_dim: int, hidden: int, n_classes: int, dropout: float = 0.3):
        super().__init__()
        self.net = nn.Sequential(
            nn.Linear(in_dim, hidden), nn.ReLU(), nn.Dropout(dropout),
            nn.Linear(hidden, hidden), nn.ReLU(), nn.Dropout(dropout),
            nn.Linear(hidden, n_classes),
        )

    def forward(self, x, edge_index=None):
        return self.net(x), None


def normalize_adj(edge_index: torch.Tensor, n: int) -> torch.Tensor:
    edge_index = add_self_loops(edge_index, n)
    src, dst = edge_index
    deg = torch.bincount(src, minlength=n).float().clamp(min=1)
    vals = 1.0 / torch.sqrt(deg[src] * deg[dst])
    return torch.sparse_coo_tensor(edge_index, vals, (n, n)).coalesce()
