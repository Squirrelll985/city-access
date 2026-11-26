# -*- coding: utf-8 -*-
"""离线诊断引擎。

在线模式下模型只负责写一段点评，分数和问题清单仍由这里的规则给出，
这样同一份设计两次诊断的结果是可复现的，答辩时也能解释每一分是怎么扣的。
"""
from __future__ import annotations

import re
from datetime import datetime

from . import retrieval

MACRO_WORDS = [
    "现象", "颜色", "沉淀", "气体", "气泡", "浑浊", "放热", "吸热", "发光",
    "气味", "观察", "溶解", "变红", "褪色",
]
MICRO_WORDS = [
    "离子", "分子", "原子", "电子", "微粒", "粒子", "电离", "自由移动",
    "碰撞", "水合", "浓度", "微观", "电荷", "取代", "电离平衡",
]
SYMBOL_WORDS = [
    "化学式", "离子方程式", "方程式", "符号", "化学计量数", "mol", "↑", "↓",
    "配平", "=", "→",
]
ACTIVITY_WORDS = [
    "学生活动", "小组", "讨论", "同桌", "动手", "探究", "回答", "思考",
    "练习", "上台", "板演", "交流",
]
ASSESS_WORDS = ["评价", "检测", "反馈", "作业", "当堂", "达标", "诊断"]
STUDY_WORDS = ["学情", "已有", "前概念", "初中", "迷思", "难点分析", "学生已经"]
VAGUE_WORDS = ["显然", "众所周知", "不难看出", "自然可知", "易知"]
TALK_WORDS = ["说教材", "说学情", "说教法", "说教学过程", "说课", "评委"]
TIME_RE = re.compile(r"(\d{1,2})\s*(?:分钟|min)")


def _count(text: str, words: list[str]) -> int:
    """长词优先，命中后从文本里挖掉，避免“离子方程式”又被“方程式”算一次。"""
    rest = text
    total = 0
    for w in sorted(words, key=len, reverse=True):
        n = rest.count(w)
        if n:
            total += n
            rest = rest.replace(w, "\u3000")
    return total


def _level_of(count: float, expected: float) -> str:
    if count >= expected * 1.5:
        return "充分"
    if count >= expected * 0.7:
        return "一般"
    return "薄弱"


def features(topic: str, text: str) -> dict:
    chars = len(re.sub(r"\s", "", text))
    times = [int(x) for x in TIME_RE.findall(text)]
    return {
        "chars": chars,
        "paragraphs": len([p for p in re.split(r"\n+", text) if p.strip()]),
        "questions": text.count("？") + text.count("?"),
        "macro": _count(text, MACRO_WORDS),
        "micro": _count(text, MICRO_WORDS),
        "symbol": _count(text, SYMBOL_WORDS),
        "activity": _count(text, ACTIVITY_WORDS),
        "assess": _count(text, ASSESS_WORDS),
        "study": _count(text, STUDY_WORDS),
        "vague": [w for w in VAGUE_WORDS if w in text],
        "talk": _count(text, TALK_WORDS),
        "times": times,
        "time_sum": sum(times),
        "equations": len(re.findall(r"[=＝]|→", text)),
        "topic": topic,
    }


def _issue(code, level, title, evidence, fix):
    return {
        "code": code,
        "level": level,
        "title": title,
        "evidence": evidence,
        "fix": fix,
    }


def find_issues(f: dict, doc_type: str, text: str) -> list[dict]:
    issues = []
    exp_micro = max(3.0, f["chars"] / 500 * 3)
    exp_macro = max(3.0, f["chars"] / 500 * 2.5)

    if f["study"] == 0 and doc_type != "说课稿":
        issues.append(
            _issue(
                "T01",
                "建议",
                "没有学情分析，教学起点是默认的",
                f"全文 {f['chars']} 字，没有出现“学情”“已有知识”“前概念”一类表述，"
                "看不出这节课接在什么基础之上。",
                "在教学目标之后补 3 至 5 句学情：学生已经会写哪些方程式、"
                "在哪个概念上容易出错、这节课要纠正哪一种错误认识。",
            )
        )

    vague_hits = _count(text, ["了解", "掌握", "理解", "熟悉", "认识"])
    if vague_hits >= 2:
        issues.append(
            _issue(
                "T02",
                "建议",
                "教学目标用的是不可观察的动词",
                f"目标段出现“了解／掌握／理解”一类动词 {vague_hits} 次，"
                "听课时无法判断学生是否达到。",
                "把每条目标改成学生能做出来的动作，例如“能写出……的离子方程式”"
                "“能用自己的话解释……”，一条目标只对应一个可观测行为。",
            )
        )

    if f["activity"] == 0 and f["questions"] < 3:
        issues.append(
            _issue(
                "T03",
                "硬伤",
                "整节课没有安排学生活动",
                "全文没有出现“学生活动”“小组”“讨论”“板演”等安排，"
                "提问也不足三次，四个环节都是教师讲述。",
                "至少插入两个学生任务：一个落在概念形成处（如让学生判断某物质是否属于电解质），"
                "一个落在符号落实处（如请两名学生上黑板写离子方程式并互评）。",
            )
        )
    elif f["activity"] < 3:
        issues.append(
            _issue(
                "T13",
                "建议",
                "学生活动偏少且集中在末段",
                f"与学生行为有关的表述只有 {f['activity']} 处，"
                f"提问 {f['questions']} 次，课堂上学生开口的机会不多。",
                "把其中一个讲解环节改成“先让学生猜、再说理由、最后对照实验”的三步结构，"
                "教师只在学生说不清时补话。",
            )
        )

    if (
        f["equations"] == 0
        and f["symbol"] < 5
        and re.search(r"离子|方程式|氧化还原|电离|原电池|电解", f["topic"] + text)
    ):
        cell_topic = bool(re.search(r"原电池|电解池|电化学|燃料电池", f["topic"] + text))
        issues.append(
            _issue(
                "T04",
                "硬伤",
                "符号表征缺位，方程式没有真正落地" if not cell_topic else "符号表征缺位，电极反应式没写",
                f"与化学式、方程式、配平有关的表述只有 {f['symbol']} 处，"
                f"全文出现等号或箭头 {f['equations']} 次，学生没有动笔写式子的机会。",
                "在微观解释之后紧接着安排书写任务：给出反应物，让学生写离子方程式，"
                "再请学生说明“为什么这个物质要拆、那个不拆”，把拆写规则讲在错例上。"
                if not cell_topic
                else "把电极反应式写进板书：先写负极失电子的半反应，再写正极，最后相加，"
                "让学生自己在草稿纸上写一遍并对照电子数目。",
            )
        )

    if f["micro"] < exp_micro * 0.7:
        issues.append(
            _issue(
                "T05",
                "建议",
                "微观解释偏薄，现象和粒子之间没有接上",
                f"宏观描述 {f['macro']} 处，微观描述 {f['micro']} 处，"
                "大部分篇幅在讲“看到什么”，很少讲“粒子上发生了什么”。",
                "挑一个关键现象，追问三次：看到了什么、哪种微粒在变、用哪个符号表示，"
                "把这三问写进教案，作为固定动作。",
            )
        )

    if f["assess"] == 0:
        issues.append(
            _issue(
                "T06",
                "建议",
                "没有当堂评价，无法判断学生是否学会",
                "全文没有出现评价、检测、反馈、作业等安排，课的结尾停在小结。",
                "在课末留 3 分钟做一道诊断性小题，题目要能暴露本节的典型错误，"
                "当堂收上来快速看一遍，据此决定作业分层。",
            )
        )

    if not f["times"]:
        issues.append(
            _issue(
                "T07",
                "建议",
                "没有标注各环节时间",
                f"全文 {f['paragraphs']} 段，未出现“×分钟”的时间分配。",
                "给每个环节标上起止时间，总量与课时对齐，并预留 3 至 5 分钟机动。",
            )
        )
    elif not 42 <= f["time_sum"] <= 47:
        issues.append(
            _issue(
                "T07",
                "硬伤",
                "各环节时间加起来对不上课时",
                f"文中标注的时间合计 {f['time_sum']} 分钟（{'＋'.join(map(str, f['times']))}），"
                "与 45 分钟标准课时不一致。",
                "按“导入 5＋建构 15＋应用 15＋小结与检测 8＋机动 2”重排，"
                "把多出来的时间给符号书写和当堂检测，不要平均分配。",
            )
        )

    if f["vague"]:
        issues.append(
            _issue(
                "T08",
                "建议",
                "用“显然”一类词跳过了推理",
                "文中出现“" + "”“".join(f["vague"]) + "”，学生需要补上的那一步被省略了。",
                "把“显然”换成一句可检验的话：依据什么现象、排除哪种可能、所以得到什么结论。",
            )
        )

    if f["talk"] >= 2 and doc_type in ("教学设计", "试讲逐字稿"):
        issues.append(
            _issue(
                "T09",
                "硬伤",
                "文本类型混用，教案里出现了说课口吻",
                f"文中有 {f['talk']} 处“说教材／说学情／说教学过程”一类表述，"
                f"但提交类型选的是“{doc_type}”。",
                "把面向评委的说明改成面向学生的课堂语言，或直接把类型改为“说课稿”，"
                "两种文本的评价标准不一样。",
            )
        )

    if re.search(r"制备|氯气|二氧化硫|浓硫酸|浓硝酸|点燃", text) and not re.search(
        r"安全|护目镜|通风|尾气|手套|防护", text
    ):
        issues.append(
            _issue(
                "T10",
                "建议",
                "涉及有危险的实验操作，但没有写安全与尾气处理",
                "文中出现了制备、加热或有毒气体的操作，却没有安全提示、尾气吸收或废液处理的交代。",
                "补一句操作规范和一个失误预案，例如“若通风故障则改用演示实验并说明原因”。",
            )
        )

    if f["chars"] < 300:
        issues.append(
            _issue(
                "T12",
                "可选",
                "文本过短，诊断结论的置信度有限",
                f"正文只有 {f['chars']} 字，可能只是片段。",
                "补充完整的教学过程（建议 800 字以上）后重新诊断，结论会更具体。",
            )
        )
    return issues


def literacy(f: dict, text: str) -> list[dict]:
    table = [
        ("宏观辨识与微观探析", ["现象", "颜色", "沉淀", "气体", "离子", "微粒", "分子"]),
        ("变化观念与平衡思想", ["平衡", "限度", "速率", "转化率", "能量", "焓变"]),
        ("证据推理与模型认知", ["证据", "推理", "模型", "因为", "所以", "结论", "数据"]),
        ("科学探究与创新意识", ["探究", "假设", "方案", "实验", "变量", "对比"]),
        ("科学态度与社会责任", ["社会", "环境", "工业", "安全", "生活", "应用"]),
    ]
    out = []
    for name, words in table:
        hits = [w for w in words if w in text]
        out.append(
            {
                "name": name,
                "hit": bool(hits),
                "count": sum(text.count(w) for w in words),
                "evidence": "、".join(hits[:3]),
            }
        )
    return out


def misconceptions(topic: str, text: str, limit: int = 3) -> list[dict]:
    data = retrieval.load_json("misconceptions.json")
    probe = topic + text
    scored = []
    for e in data["entries"]:
        hit = sum(1 for t in e["related"] if t in probe)
        if hit:
            scored.append((hit, e))
    scored.sort(key=lambda x: -x[0])
    picked, seen = [], set()
    for hit, e in scored:
        if e["topic"] in seen:
            continue
        seen.add(e["topic"])
        picked.append(
            {"statement": e["statement"], "why": e["why"], "probe": e["probe"]}
        )
        if len(picked) >= limit:
            break
    return picked


def _summary(f, total, issues, dims) -> str:
    hard = [i for i in issues if i["level"] == "硬伤"]
    if total >= 85:
        lead = "这份设计整体立得住，可以进入试讲打磨。"
    elif total >= 75:
        lead = "结构和内容基本成立，但有几处会直接影响试讲效果，需要先改。"
    elif total >= 65:
        lead = "设计有想法，但关键环节没落到学生身上，建议改完再试讲。"
    else:
        lead = "目前更像一份知识清单，还不具备上课的形态，建议重写教学过程。"

    parts = [
        f"{lead}全文 {f['chars']} 字，"
        f"宏观描述 {f['macro']} 处、微观描述 {f['micro']} 处、符号表达 {f['symbol']} 处，"
        f"三者比例为 {f['macro']}:{f['micro']}:{f['symbol']}。"
    ]
    if hard:
        parts.append(
            "需要优先处理的是：" + "；".join(i["title"] for i in hard[:3]) + "。"
        )
    else:
        weak = min(dims, key=lambda d: d["score"] / d["max"])
        parts.append(
            f"没有发现硬伤，最弱的一项是“{weak['name']}”（{weak['score']}/{weak['max']}），"
            "可以从这里开始改。"
        )
    low = [d for d in dims if d["score"] / d["max"] < 0.6]
    if low:
        parts.append(
            "扣分集中在" + "、".join(d["name"] for d in low[:2]) + "，调整时不必平均用力。"
        )
    return "".join(parts)


def analyze(
    topic: str,
    stage: str,
    doc_type: str,
    text: str,
    prompt_version: str = "v1.2",
) -> dict:
    topic = (topic or "").strip() or "未命名课题"
    text = text or ""
    f = features(topic, text)
    rubric = retrieval.load_json("rubric.json")
    moves = retrieval.load_json("moves.json")["moves"]

    if f["chars"] < 300:
        return {
            "meta": {
                "topic": topic,
                "stage": stage,
                "doc_type": doc_type,
                "chars": f["chars"],
                "paragraphs": f["paragraphs"],
                "prompt_version": prompt_version,
                "mode": "offline",
                "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
            },
            "insufficient": True,
            "message": f"正文只有 {f['chars']} 字，还看不出这节课的完整设计，先不打分。",
            "tips": [
                "补上教学目标与教学过程两部分，800 字左右结论最稳；",
                "保留环节标题和时间标注，检索会用到这些词；",
                "如果只测一个环节，请在正文开头注明它属于哪一课时的第几步。",
            ],
        }

    issues = find_issues(f, doc_type, text)
    dims = []
    for d in rubric["dims"]:
        dims.append({"key": d["key"], "name": d["name"], "max": d["max"], "score": d["max"]})

    for iss in issues:
        ded = rubric["deductions"].get(iss["code"])
        if not ded:
            continue
        for d in dims:
            if d["key"] == ded["dim"]:
                d["score"] = max(0, d["score"] - ded["points"])
                iss["dim"] = d["name"]
                iss["points"] = ded["points"]

    # 硬伤排在前面，同级别按扣分多少排
    order = {"硬伤": 0, "建议": 1, "可选": 2}
    issues.sort(key=lambda i: (order.get(i["level"], 3), -i.get("points", 0)))
    for iss in issues:
        cands = moves.get(iss["code"]) or ["如果换一个班上这节课，你会先改哪一处？"]
        iss["move"] = cands[len(iss["title"]) % len(cands)]

    total = sum(d["score"] for d in dims)
    level_text = rubric["levels"][-1]["text"]
    for lv in rubric["levels"]:
        if total >= lv["min"]:
            level_text = lv["text"]
            break

    kb, _meta = retrieval.build()
    query = retrieval.make_query(topic, text, "v2")
    hits = kb.search(query, top_k=4, tag_hint=topic)

    rep_items = [
        ("宏观", "看得到的变化", f["macro"], max(3.0, f["chars"] / 500 * 2.5)),
        ("微观", "粒子上发生了什么", f["micro"], max(3.0, f["chars"] / 500 * 3)),
        ("符号", "用什么式子表示", f["symbol"], max(3.0, f["chars"] / 500 * 2)),
    ]
    representation = {
        "items": [
            {"name": n, "hint": h, "count": c, "level": _level_of(c, e)}
            for n, h, c, e in rep_items
        ],
        "comment": "",
    }
    weak = [i["name"] for i in representation["items"] if i["level"] == "薄弱"]
    if weak:
        representation["comment"] = (
            "“" + "”“".join(weak) + "”这一层没有跟上，学生很难自己把现象翻译成式子。"
        )
    else:
        representation["comment"] = "三层都有涉及，接下来看的是它们是否出现在同一个环节里。"

    suggestions = []
    for iss in issues[:3]:
        suggestions.append({"title": iss["title"], "text": iss["fix"]})

    return {
        "meta": {
            "topic": topic,
            "stage": stage,
            "doc_type": doc_type,
            "chars": f["chars"],
            "paragraphs": f["paragraphs"],
            "prompt_version": prompt_version,
            "mode": "offline",
            "generated_at": datetime.now().strftime("%Y-%m-%d %H:%M"),
        },
        "score": {"total": total, "dims": dims, "level": level_text},
        "summary": _summary(f, total, issues, dims),
        "representation": representation,
        "literacy": literacy(f, text),
        "issues": issues,
        "misconceptions": misconceptions(topic, text),
        "suggestions": suggestions,
        "sources": [
            {"id": h["id"], "title": h["title"], "score": h["score"], "source": h["source"]}
            for h in hits
        ],
        "stats": {
            "macro": f["macro"],
            "micro": f["micro"],
            "symbol": f["symbol"],
            "questions": f["questions"],
            "time_sum": f["time_sum"],
        },
    }
