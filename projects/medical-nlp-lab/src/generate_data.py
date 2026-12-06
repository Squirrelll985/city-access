from __future__ import annotations

import csv
import random
from collections import Counter

from .common import DATA_DIR, ensure_dirs, set_seed, write_json, write_jsonl


ATTRIBUTES = [
    "乳腺构成",
    "肿块侧别",
    "肿块象限和钟面位置",
    "肿块深度",
    "肿块大小",
    "肿块形状",
    "肿块边缘",
    "肿块密度",
    "肿块内钙化形态",
    "扭曲侧别",
]


BREAST_TERMS = {
    "乳腺构成": ["脂肪型", "散在纤维腺体型", "不均匀致密型", "极度致密型"],
    "肿块侧别": ["左侧", "右侧", "双侧"],
    "肿块象限和钟面位置": ["外上象限", "外下象限", "内上象限", "内下象限", "12点钟方向"],
    "肿块深度": ["浅表", "中部", "深部", "靠近胸壁"],
    "肿块形状": ["圆形", "卵圆形", "不规则形", "分叶状"],
    "肿块边缘": ["光整", "模糊", "毛刺状", "微分叶"],
    "肿块密度": ["高密度", "等密度", "低密度"],
    "肿块内钙化形态": ["点状", "粗大", "细小多形性", "线样分支状"],
    "扭曲侧别": ["左侧", "右侧", "双侧"],
}


DISEASE_TEMPLATES = {
    "鼻中隔棘突": ["鼻中隔一侧可见棘突", "鼻中隔形成骨性棘突", "鼻中隔单侧棘突明显"],
    "鼻中隔偏曲": ["鼻中隔向右偏曲", "鼻中隔左偏", "鼻中隔呈S形偏曲"],
    "慢性鼻炎": ["双侧鼻腔黏膜充血，下鼻甲肿大", "鼻黏膜慢性充血伴下鼻甲肥大", "鼻腔黏膜暗红、下甲肿胀"],
    "过敏性鼻炎": ["鼻腔黏膜苍白，可见清水样分泌物", "反复喷嚏并有大量清涕，黏膜苍白", "双鼻腔水肿伴清水样鼻涕"],
    "萎缩性鼻炎": ["鼻黏膜萎缩，鼻腔宽大并有痂皮", "黏膜干燥萎缩，可见黄绿色痂皮", "鼻甲缩小，鼻腔异常宽敞"],
    "鼻前庭炎": ["鼻前庭皮肤红肿并触痛", "鼻前庭皲裂伴结痂", "鼻前庭处糜烂疼痛"],
    "鼻中隔糜烂": ["鼻中隔前端黏膜糜烂", "鼻中隔黏膜破损伴少量渗血", "鼻中隔Little区糜烂"],
    "急性鼻炎": ["鼻黏膜急性充血肿胀，鼻塞明显", "近期流涕鼻塞，黏膜鲜红", "鼻腔急性水肿伴黏液性分泌物"],
    "鼻息肉": ["中鼻道可见灰白色半透明息肉样组织", "鼻腔内见荔枝肉样新生物", "双侧中鼻道息肉堵塞"],
    "下鼻甲糜烂": ["下鼻甲前端黏膜糜烂", "右侧下鼻甲表面破损", "下鼻甲黏膜糜烂并有血痂"],
    "干燥性鼻炎": ["鼻黏膜干燥，分泌物减少", "鼻腔干涩伴少量薄痂", "黏膜干燥发亮，无明显分泌物"],
    "副鼻窦炎": ["中鼻道见脓性分泌物，伴面部胀痛", "鼻窦区压痛并有黄脓涕", "中鼻道脓涕提示鼻窦炎症"],
}


def _pick_weighted(rng: random.Random, items: list[str]) -> str:
    # 让规则未覆盖的最后一项只占约 14%，保留有区分度但不过度造难。
    weights = [0.30, 0.29, 0.27] + ([0.14] if len(items) == 4 else [])
    if len(items) == 5:
        weights = [0.24, 0.22, 0.20, 0.20, 0.14]
    return rng.choices(items, weights=weights[: len(items)], k=1)[0]


def make_breast_records(n: int = 260, seed: int = 42) -> list[dict]:
    rng = random.Random(seed)
    rows = []
    for i in range(n):
        values = {k: _pick_weighted(rng, v) for k, v in BREAST_TERMS.items()}
        values["肿块大小"] = f"{rng.randint(5, 28)}mm×{rng.randint(4, 22)}mm"
        has_mass = rng.random() > 0.10
        has_distort = rng.random() > 0.35
        if not has_mass:
            for k in ATTRIBUTES[1:9]:
                values[k] = ""
        if not has_distort:
            values["扭曲侧别"] = ""

        segments: list[str] = []
        spans: list[dict] = []

        def append_segment(template: str, fields: list[str]) -> None:
            start = sum(len(x) for x in segments)
            segment = template.format(**values)
            segments.append(segment)
            for field in fields:
                value = values[field]
                if not value:
                    continue
                local = segment.find(value)
                if local >= 0:
                    spans.append({"start": start + local, "end": start + local + len(value), "label": field})

        append_segment("双乳腺实质呈{乳腺构成}。", ["乳腺构成"])
        if has_mass:
            mass_templates = [
                "{肿块侧别}乳{肿块象限和钟面位置}{肿块深度}可见{肿块形状}肿块，大小约{肿块大小}，边缘{肿块边缘}，呈{肿块密度}，内见{肿块内钙化形态}钙化。",
                "于{肿块侧别}乳{肿块象限和钟面位置}发现一枚{肿块形状}结节，位于{肿块深度}，约{肿块大小}；其边缘{肿块边缘}、{肿块密度}，伴{肿块内钙化形态}钙化。",
            ]
            append_segment(rng.choice(mass_templates), ATTRIBUTES[1:9])
        else:
            segments.append("双乳未见明确占位性病变。")
        if has_distort:
            append_segment("另见{扭曲侧别}乳局部结构扭曲。", ["扭曲侧别"])
        else:
            segments.append("未见明确结构扭曲。")
        if rng.random() < 0.25:
            segments.append("建议结合超声及临床随访。")
        text = "".join(segments)
        rows.append({"id": f"BR-{i + 1:04d}", "text": text, "attributes": values, "spans": spans})
    return rows


def make_nose_records(per_class: int = 52, seed: int = 42) -> list[dict]:
    rng = random.Random(seed)
    labels = list(DISEASE_TEMPLATES)
    rows: list[dict] = []
    idx = 1
    for label in labels:
        for _ in range(per_class):
            sample_labels = [label]
            parts = [rng.choice(DISEASE_TEMPLATES[label])]
            if rng.random() < 0.27:
                second = rng.choice([x for x in labels if x != label])
                sample_labels.append(second)
                parts.append(rng.choice(DISEASE_TEMPLATES[second]))
            rng.shuffle(parts)
            prefix = rng.choice(["检查：", "鼻内镜示：", "患者诉鼻塞，查体见：", ""])
            text = prefix + "；".join(parts)
            # 约 3% 标注噪声模拟真实数据，防止指标虚高。
            if rng.random() < 0.03 and len(sample_labels) == 1:
                sample_labels.append(rng.choice([x for x in labels if x not in sample_labels]))
            rows.append({"id": f"NOSE-{idx:05d}", "text": text, "labels": sorted(set(sample_labels), key=labels.index)})
            idx += 1
    rng.shuffle(rows)
    return rows


def generate_all(seed: int = 42) -> dict:
    ensure_dirs()
    set_seed(seed)
    breast = make_breast_records(seed=seed)
    # 固定 70/15/15 划分，同时保证 notebook 每次复跑一致。
    breast_split = {"train": breast[:182], "dev": breast[182:221], "test": breast[221:]}
    for split, rows in breast_split.items():
        write_jsonl(DATA_DIR / f"breast_{split}.jsonl", rows)

    nose = make_nose_records(seed=seed)
    n = len(nose)
    nose_split = {"train": nose[: int(n * 0.8)], "dev": nose[int(n * 0.8) : int(n * 0.9)], "test": nose[int(n * 0.9) :]}
    for split, rows in nose_split.items():
        with (DATA_DIR / f"nose_{split}.csv").open("w", encoding="utf-8-sig", newline="") as f:
            writer = csv.DictWriter(f, fieldnames=["id", "text", "labels"])
            writer.writeheader()
            for row in rows:
                writer.writerow({**row, "labels": "|".join(row["labels"])})
    (DATA_DIR / "nose_labels.txt").write_text("\n".join(DISEASE_TEMPLATES) + "\n", encoding="utf-8")
    summary = {
        "seed": seed,
        "breast": {k: len(v) for k, v in breast_split.items()},
        "nose": {k: len(v) for k, v in nose_split.items()},
        "nose_label_frequency": dict(Counter(x for row in nose for x in row["labels"])),
    }
    write_json(DATA_DIR / "dataset_summary.json", summary)
    return summary


if __name__ == "__main__":
    print(generate_all())
