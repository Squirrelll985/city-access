from __future__ import annotations

import re
from pathlib import Path

from .common import DATA_DIR, RESULT_DIR, attribute_metrics, read_jsonl, write_json, write_jsonl
from .generate_data import ATTRIBUTES


RULE_TERMS = {
    "乳腺构成": ["脂肪型", "散在纤维腺体型", "不均匀致密型", "极度致密型"],
    "肿块侧别": ["左侧", "右侧", "双侧"],
    "肿块象限和钟面位置": ["外上象限", "外下象限", "内上象限", "内下象限"],
    "肿块深度": ["浅表", "中部", "深部"],
    "肿块形状": ["圆形", "卵圆形", "不规则形"],
    "肿块边缘": ["光整", "模糊", "毛刺状"],
    "肿块密度": ["高密度", "等密度", "低密度"],
    "肿块内钙化形态": ["点状", "粗大", "细小多形性"],
    "扭曲侧别": ["左侧", "右侧", "双侧"],
}


def _first(text: str, terms: list[str]) -> str:
    hits = [(text.find(t), t) for t in terms if t in text]
    return min(hits)[1] if hits else ""


def extract_rule(text: str) -> dict[str, str]:
    result = {k: "" for k in ATTRIBUTES}
    sentences = [x for x in re.split(r"(?<=[。；])", text) if x]
    result["乳腺构成"] = _first(text, RULE_TERMS["乳腺构成"])
    # 一条肿块描述可能被分号拆成两段；以“另见…结构扭曲”为边界保留完整上下文。
    mass_context = text.split("另见", 1)[0]
    mass_sentence = mass_context if ("肿块" in mass_context or "结节" in mass_context) else ""
    distort_sentence = next((s for s in sentences if "结构扭曲" in s), "")
    for key in ATTRIBUTES[1:9]:
        if key == "肿块大小":
            m = re.search(r"\d{1,2}\s*mm\s*[×xX*]\s*\d{1,2}\s*mm", mass_sentence, re.I)
            result[key] = re.sub(r"\s+", "", m.group()).replace("x", "×").replace("X", "×").replace("*", "×") if m else ""
        else:
            result[key] = _first(mass_sentence, RULE_TERMS[key])
    result["扭曲侧别"] = _first(distort_sentence, RULE_TERMS["扭曲侧别"])
    return result


def run_rule_evaluation(input_path: Path | None = None) -> dict:
    input_path = input_path or DATA_DIR / "breast_test.jsonl"
    rows = read_jsonl(input_path)
    predictions = [extract_rule(row["text"]) for row in rows]
    truths = [row["attributes"] for row in rows]
    metrics = attribute_metrics(truths, predictions, ATTRIBUTES)
    write_jsonl(
        RESULT_DIR / "rule_predictions.jsonl",
        ({"id": row["id"], "text": row["text"], "truth": truth, "prediction": pred} for row, truth, pred in zip(rows, truths, predictions)),
    )
    write_json(RESULT_DIR / "rule_metrics.json", metrics)
    return metrics


if __name__ == "__main__":
    m = run_rule_evaluation()
    print({k: round(v * 100, 2) for k, v in m["overall"].items()})
