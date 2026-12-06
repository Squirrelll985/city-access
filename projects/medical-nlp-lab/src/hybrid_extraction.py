from __future__ import annotations

from .bilstm_crf import predict_entities, train_bilstm_crf
from .common import DATA_DIR, RESULT_DIR, attribute_metrics, read_jsonl, write_json, write_jsonl
from .generate_data import ATTRIBUTES
from .rule_extraction import extract_rule


def merge_rule_and_entities(text: str, entities: list[dict]) -> dict[str, str]:
    result = extract_rule(text)
    # 规则负责稳定、明确的字段；模型只填补规则未命中的同类型实体，降低误覆盖风险。
    grouped: dict[str, list[dict]] = {k: [] for k in ATTRIBUTES}
    for entity in entities:
        if entity["type"] in grouped:
            grouped[entity["type"]].append(entity)
    for attr in ATTRIBUTES:
        if not result[attr] and grouped[attr]:
            result[attr] = grouped[attr][0]["text"]
    return result


def run_hybrid_evaluation(force_train: bool = False) -> dict:
    train_bilstm_crf(force=force_train)
    rows = read_jsonl(DATA_DIR / "breast_test.jsonl")
    entity_batches = predict_entities([row["text"] for row in rows])
    predictions = [merge_rule_and_entities(row["text"], entities) for row, entities in zip(rows, entity_batches)]
    truths = [row["attributes"] for row in rows]
    metrics = attribute_metrics(truths, predictions, ATTRIBUTES)
    write_jsonl(
        RESULT_DIR / "hybrid_predictions.jsonl",
        (
            {
                "id": row["id"],
                "text": row["text"],
                "entities": entities,
                "truth": truth,
                "prediction": prediction,
            }
            for row, entities, truth, prediction in zip(rows, entity_batches, truths, predictions)
        ),
    )
    write_json(RESULT_DIR / "hybrid_metrics.json", metrics)
    return metrics


if __name__ == "__main__":
    import argparse

    parser = argparse.ArgumentParser(description="BiLSTM-CRF + 规则混合提取")
    parser.add_argument("--force", action="store_true", help="强制重训 BiLSTM-CRF；默认复用已有权重")
    args = parser.parse_args()
    print(run_hybrid_evaluation(force_train=args.force)["overall"])
