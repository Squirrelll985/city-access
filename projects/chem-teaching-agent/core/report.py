# -*- coding: utf-8 -*-
"""把诊断结果拼成 Markdown，供导出用。字段和页面上的顺序保持一致。"""
from __future__ import annotations


def to_markdown(r: dict) -> str:
    m = r["meta"]
    if r.get("insufficient"):
        lines = [
            f"# 诊断未完成：{m['topic']}",
            "",
            r["message"],
            "",
            "建议补充：",
        ]
        lines += [f"{i}. {t}" for i, t in enumerate(r.get("tips", []), 1)]
        return "\n".join(lines)
    lines = [
        f"# 教学诊断报告：{m['topic']}",
        "",
        f"- 学段：{m['stage']}　文本类型：{m['doc_type']}　字数：{m['chars']}",
        f"- 诊断时间：{m['generated_at']}　量表：v2026-11-12　提示词：{m['prompt_version']}",
        f"- 总分：**{r['score']['total']} / 100**（{r['score']['level']}）",
        "",
        "## 一、总体判断",
        "",
        r["summary"],
        "",
        "## 二、三重表征",
        "",
        "| 层面 | 含义 | 出现次数 | 判断 |",
        "| --- | --- | --- | --- |",
    ]
    for i in r["representation"]["items"]:
        lines.append(f"| {i['name']} | {i['hint']} | {i['count']} | {i['level']} |")
    lines += ["", r["representation"]["comment"], "", "## 三、评分", "", "| 维度 | 得分 |", "| --- | --- |"]
    for d in r["score"]["dims"]:
        lines.append(f"| {d['name']} | {d['score']} / {d['max']} |")
    lines += ["", "## 四、问题清单", ""]
    for n, i in enumerate(r["issues"], 1):
        lines += [
            f"### {n}. [{i['level']}] {i['title']}",
            "",
            f"- 现象：{i['evidence']}",
            f"- 改法：{i['fix']}",
            f"- 追问：{i['move']}",
            "",
        ]
    if r["misconceptions"]:
        lines += ["## 五、学生可能的迷思概念", ""]
        for mc in r["misconceptions"]:
            lines += [f"- **{mc['statement']}**", f"  - 为什么不对：{mc['why']}", f"  - 追问：{mc['probe']}"]
        lines.append("")
    if r.get("commentary"):
        lines += ["## 六、教研员点评", "", r["commentary"], ""]
    lines += ["## 七、参考依据", ""]
    for s in r["sources"]:
        lines.append(f"- {s['id']} {s['title']}（相关度 {s['score']}）")
    lines += ["", "---", "本报告由“化育”化学师范生教学诊断智能体生成，结论需由使用者复核后使用。"]
    return "\n".join(lines)
