"""Tool-using Chinese travel assistant on top of DeepSeek chat completions.

The LLM never invents prices/weather: every factual question is routed to a
tool that reads the local dataset or the Open-Meteo forecast.
"""
from __future__ import annotations

import json
from typing import Any

import numpy as np

from src.config import CITY_BY_NAME
from src.data.live_weather import get_forecast, wmo_desc
from src.llm.client import DeepSeekClient, LLMError
from src.planner.agent import CAT_ZH, TravelAgent

CITY_LOOKUP = {}
for _en, _meta in CITY_BY_NAME.items():
    CITY_LOOKUP[_meta["zh"]] = _en
    CITY_LOOKUP[_en.lower()] = _en
    CITY_LOOKUP[_en] = _en

INTEREST_LOOKUP = {
    "博物馆": "museum", "地标": "landmark", "教堂": "church", "宗教建筑": "church",
    "公园": "park", "城堡": "castle", "宫殿": "castle", "塔楼": "tower",
    "广场": "square", "街区": "square", "观景": "viewpoint", "纪念碑": "monument",
    "桥梁": "bridge", "娱乐": "entertainment", "城市体验": "experience",
    "体验": "experience", "游船": "cruise", "徒步": "walk", "骑行": "bike",
    "演出": "show", "美食": "food", "餐饮": "food", "咖啡": "food",
    "市集": "market", "夜生活": "nightlife",
}

TOOLS = [
    {
        "type": "function",
        "function": {
            "name": "plan_trip",
            "description": "按城市、天数、预算、兴趣、节奏、月份重新生成一份逐日行程。"
                           "用户要求改天数/预算/兴趣时必须调用。",
            "parameters": {
                "type": "object",
                "properties": {
                    "city": {"type": "string", "description": "城市中文名或英文名"},
                    "days": {"type": "integer", "description": "天数，1-7"},
                    "budget": {"type": "number", "description": "欧元/人，0 表示不限制"},
                    "interests": {"type": "array", "items": {"type": "string"},
                                  "description": "中文兴趣，如 博物馆、地标、城市体验、餐饮"},
                    "pace": {"type": "string", "enum": ["轻松", "适中", "紧凑"]},
                    "month": {"type": "integer", "description": "出行月份 1-12"},
                },
                "required": ["city"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_weather",
            "description": "查询城市某月的历史气候（均温、降水、雨天），并返回当前实时天气与 7 天预报。",
            "parameters": {
                "type": "object",
                "properties": {
                    "city": {"type": "string"},
                    "month": {"type": "integer"},
                },
                "required": ["city", "month"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_hidden_gems",
            "description": "查询城市的小众宝藏景点 Top5。",
            "parameters": {
                "type": "object",
                "properties": {"city": {"type": "string"}},
                "required": ["city"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_price_traps",
            "description": "查询城市中价格相对同城偏高的景点/体验，作为避坑候选。",
            "parameters": {
                "type": "object",
                "properties": {"city": {"type": "string"}},
                "required": ["city"],
            },
        },
    },
    {
        "type": "function",
        "function": {
            "name": "get_attraction_info",
            "description": "按名称查询景点/餐厅/体验的类型、参考门票和介绍。",
            "parameters": {
                "type": "object",
                "properties": {"name": {"type": "string"}},
                "required": ["name"],
            },
        },
    },
]


def _safe(o: Any):
    if isinstance(o, (np.integer,)):
        return int(o)
    if isinstance(o, (np.floating,)):
        return float(o)
    if isinstance(o, (np.bool_,)):
        return bool(o)
    return str(o)


def _city(name: str) -> str:
    if not name:
        return "Amsterdam"
    key = str(name).strip()
    return CITY_LOOKUP.get(key, CITY_LOOKUP.get(key.lower(), key if key in CITY_BY_NAME else "Amsterdam"))


def _interests(items) -> list[str]:
    if not items:
        return ["museum", "landmark", "experience", "food"]
    out = []
    for x in items:
        s = str(x).strip()
        out.append(INTEREST_LOOKUP.get(s, s))
    return [x for x in out if x in CAT_ZH]


class TravelChatAgent:
    def __init__(self, api_key: str | None = None, model: str = "deepseek-flash"):
        self.agent = TravelAgent()
        self.llm = DeepSeekClient(api_key=api_key, model=model)

    def _summary(self, plan: dict) -> dict:
        days = []
        for day in plan["itinerary"]:
            days.append({
                "day": day["day"],
                "stops": [{
                    "time": f"{i['start']//60:02d}:{i['start']%60:02d}-{i['end']//60:02d}:{i['end']%60:02d}",
                    "name": self.agent.display_name(i),
                    "type": i["kind"],
                    "price": i["price"],
                    "why": i["why"],
                } for i in day["items"]],
            })
        return {
            "city": plan["city_zh"], "days": plan["days"],
            "budget_level": plan["budget_level"], "total": plan["cost"]["total"],
            "remaining": plan["remaining"], "walk_km_total": plan["walk_km"],
            "walk_km_per_day": round(plan["walk_km"] / max(1, plan["days"]), 1),
            "category_mix": plan["category_mix"], "days_detail": days,
            "tips": plan["tips"][:4],
        }

    def _exec(self, name: str, args: dict) -> dict:
        ctx = getattr(self, "_context", {}) or {}
        city = _city(args.get("city") or ctx.get("city", ""))
        if name == "plan_trip":
            days = int(args.get("days") or ctx.get("days", 3) or 3)
            budget = args.get("budget", ctx.get("budget", 900))
            budget = None if not budget or float(budget) <= 0 else float(budget)
            interests = args.get("interests") or ctx.get("interests") or []
            plan = self.agent.plan(
                city, max(1, min(7, days)), _interests(interests),
                args.get("pace") or ctx.get("pace", "适中") or "适中",
                int(args.get("month") or ctx.get("month", 5) or 5), budget,
                budget_level="自动",
            )
            return self._summary(plan)
        if name == "get_weather":
            month = int(args.get("month") or ctx.get("month", 5) or 5)
            hist = self.agent.weather_tool(city, month)
            center = CITY_BY_NAME[city]["center"]
            fc = get_forecast(center[0], center[1], 7)
            return {"city": CITY_BY_NAME[city]["zh"], "month": month,
                    "historical": hist, "forecast": fc}
        if name == "get_hidden_gems":
            return {"city": CITY_BY_NAME[city]["zh"], "gems": self.agent.gems_tool(city, 5)}
        if name == "get_price_traps":
            rows = []
            if self.agent.traps is not None and not self.agent.traps.empty:
                for _, r in self.agent.traps[self.agent.traps.city == city].head(5).iterrows():
                    rows.append({"name": self.agent.zh.get(r["name"], r["name"]),
                                 "category": CAT_ZH.get(r["category"], r["category"]),
                                 "price": r["price_eur"], "popularity": r["pop"]})
            return {"city": CITY_BY_NAME[city]["zh"], "traps": rows}
        if name == "get_attraction_info":
            q = str(args.get("name", "")).strip().lower()
            pool = self.agent.df[self.agent.df.city == city]
            hit = pool[pool.name.astype(str).str.lower().str.contains(q, regex=False, na=False)]
            if hit.empty:
                hit = pool[pool.name_zh.astype(str).str.contains(q, regex=False, na=False)]
            out = []
            for _, r in hit.head(3).iterrows():
                out.append({"name": self.agent.display_name(r), "category": CAT_ZH.get(r["category"], r["category"]),
                            "price": r["price_eur"], "desc": str(r.get("desc", ""))[:220]})
            return {"city": CITY_BY_NAME[city]["zh"], "matches": out}
        return {"error": f"unknown tool {name}"}

    def chat(self, message: str, history: list[dict] | None = None,
             context: dict | None = None) -> tuple[str, list[dict]]:
        if not self.llm.ready:
            return ("还没有配置 DeepSeek API Key。请在左侧“AI 设置”里填入，"
                    "或设置环境变量 DEEPSEEK_API_KEY；不填也可以继续用左侧参数生成行程。"), []
        system = (
            "你是“海外旅游景点智能规划”的中文助手。回答要简洁、可执行，先给结论再给理由。\n"
            "规则：\n"
            "1. 涉及天气、景点、价格、行程时必须调用工具，不要凭记忆编造。\n"
            "2. 票价缺失就说“价格待查”，不要猜。\n"
            "3. 用户要改城市/天数/预算/兴趣时，调用 plan_trip 重新算，并提醒左侧参数可同步调整。\n"
            "4. 用 Markdown，适当用表格；不要输出 API Key。\n"
            "5. walk_km_total 是全程总步行，walk_km_per_day 才是每天平均，不要混用。\n"
            f"当前上下文：{json.dumps(context or {}, ensure_ascii=False)[:2500]}"
        )
        msgs = [{"role": "system", "content": system}]
        for m in (history or [])[-8:]:
            if m.get("role") in ("user", "assistant") and m.get("content"):
                msgs.append({"role": m["role"], "content": str(m["content"])[:1500]})
        msgs.append({"role": "user", "content": message})
        traces = []
        self._context = context or {}
        try:
            for _ in range(4):
                data = self.llm.chat(msgs, tools=TOOLS, temperature=0.25, max_tokens=1000)
                msg = data["choices"][0]["message"]
                calls = msg.get("tool_calls") or []
                if not calls:
                    content = (msg.get("content") or "").strip()
                    return (content or "我没有生成有效回答，请换个问法。"), traces
                msgs.append({"role": "assistant", "content": msg.get("content") or "",
                             "tool_calls": calls})
                for tc in calls:
                    fn = tc.get("function", {})
                    name = fn.get("name", "")
                    try:
                        args = json.loads(fn.get("arguments") or "{}")
                    except Exception:
                        args = {}
                    try:
                        result = self._exec(name, args)
                    except Exception as exc:  # noqa: BLE001
                        result = {"error": str(exc)[:200]}
                    traces.append({"tool": name, "args": args})
                    msgs.append({"role": "tool", "tool_call_id": tc.get("id", ""),
                                 "content": json.dumps(result, ensure_ascii=False, default=_safe)})
            return "工具调用次数过多，请把问题拆小一点再问。", traces
        except LLMError as exc:
            return f"大模型暂时不可用：{exc}\n\n你仍然可以用左侧参数生成行程，或稍后再试。", traces
        except Exception as exc:  # noqa: BLE001
            return f"对话处理失败：{exc}", traces
