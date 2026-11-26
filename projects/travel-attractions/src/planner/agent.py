"""A deterministic, budget-aware travel-planning agent.

Tools: retrieve → rank → route → cost → tips → weather.  The agent is
LLM-free so the demo runs offline and reproducibly.

Compared with the first version it (1) mixes in experiences and food stops,
(2) enforces category quotas so a plan is not five museums in a row, and
(3) adapts hotel/meal/transport assumptions and the ticket cap to a budget
profile (穷游 / 经济 / 舒适 / 品质).
"""
from __future__ import annotations

import argparse
import re
import sys
from collections import Counter
from pathlib import Path

import pandas as pd

sys.path.insert(0, str(Path(__file__).resolve().parents[2]))
from src.config import CITY_BY_NAME, DATA_PROC, DATA_RAW, OUT_DEMO, OUT_TAB  # noqa: E402
from src.planner.route import (BUDGET_PROFILES, build_itinerary, haversine,
                               itinerary_cost)  # noqa: E402

CAT_ZH = {"museum": "博物馆", "church": "教堂/宗教建筑", "castle": "城堡/宫殿",
          "tower": "塔楼", "bridge": "桥梁", "park": "公园", "nature": "自然",
          "entertainment": "娱乐", "viewpoint": "观景", "square": "广场/街区",
          "monument": "纪念碑", "landmark": "地标", "experience": "城市体验",
          "cruise": "游船", "walk": "城市徒步", "bike": "骑行", "show": "演出",
          "food": "餐饮", "market": "市集", "nightlife": "夜生活", "shopping": "购物"}

BAD_NAME = re.compile(
    r"\b(FC|Football Club|Old Bailey|Lloyds|Mascot|Gaol|Prison|Hospital|"
    r"University|School|Office|Court|Station|Airport|Crematorium|Cemetery)\b", re.I)

CITY_TIPS = {
    "Paris": ["卢浮宫、奥赛等热门馆建议提前在官网预约，周一部分博物馆闭馆。",              "地铁 1/4/13 号线高峰非常拥挤，背包尽量放身前。",
              "景点周边常见签名、手环等搭讪骗局，不要理会陌生人。"],
    "London": ["大英博物馆免费但通常需要预约；部分展馆周一闭馆。",
               "市区刷 contactless 银行卡最方便，公交已不收现金。",
               "西区看剧可提前订票，开演前有时段折扣。"],
    "Rome": ["斗兽场、梵蒂冈博物馆排队久，务必提前预约。",
             "进教堂需遮肩膝，夏天穿短裤短裙可能被拦。",
             "景点周边餐厅先看菜单和座位费，再决定是否入座。"],
    "Barcelona": ["圣家堂、桂尔公园分时段预约，旺季提前一周。",
                  "兰布拉大道扒手多，包放身前，手机不要放外侧口袋。",
                  "14:00–17:00 很多小店午休，博物馆可安排在这段时间。"],
    "Amsterdam": ["国立博物馆、梵高博物馆需预约，旺季建议提前一周。",
                  "运河区自行车多，走路不要站在红色自行车道上。",
                  "红灯区禁止对着橱窗拍照，尊重当地规定。"],
    "Vienna": ["美泉宫、金色大厅演出建议提前订票。",
               "周日多数商店关门，适合安排博物馆或公园。",
               "地铁买票后记得打票（validate），否则视为逃票。"],
    "Tokyo": ["热门美术馆周一闭馆较多，出发前查官网。",
              "早晚高峰电车拥挤，尽量避开 8:00–9:00。",
              "现金仍有用，便利店 ATM 可取现。"],
    "Seoul": ["景福宫周二闭馆；穿韩服可免门票。",
              "地铁老弱病残座不要坐，即使空着。",
              "明洞换钱通常比机场划算，带护照。"],
    "Bangkok": ["大皇宫着装要求长裤、遮肩，门口租借可能偏贵。",
                "出租车坚持打表，或直接用 Grab。",
                "进寺庙脱鞋，女性不要触碰僧侣。"],
    "Singapore": ["地铁、公交内禁止饮食，罚款很高。",
                  "滨海湾花园、金沙观景台提前买票，傍晚场次最抢手。",
                  "小贩中心先找座位再买餐，纸巾占座是本地习惯。"],
    "New York City": ["自由女神、帝国大厦提前预约，安检排队久。",
                      "地铁夜间尽量选人多车厢，避免空车厢。",
                      "餐厅结账另加 18–20% 小费，账单可能已含服务费。"],
    "Sydney": ["悉尼歌剧院导览提前订，演出票另算。",
               "海滩游泳待在红黄旗之间，注意离岸流。",
               "周日部分商店缩短营业，购物安排在周六。"],
}


CATEGORY_FIX = {
    "Natura Artis Magistra Zoo": "entertainment",
    "Pathé Tuschinski": "show",
    "NEMO": "museum",
    "Torture Museum": "museum",
    "Hannekes Boom": "nightlife",
}


def price_str(v) -> str:
    if pd.isna(v):
        return "价格待查"
    if float(v) == 0:
        return "免费"
    return f"{float(v):.0f} €"


class TravelAgent:
    def __init__(self):
        path = DATA_PROC / "attractions_scored.csv"
        if not path.exists():
            path = DATA_PROC / "attractions.csv"
        attr = pd.read_csv(path)
        attr["source"] = "attraction"
        attr["kind"] = "景点"
        exp_path = DATA_PROC / "experiences.csv"
        exp = pd.read_csv(exp_path) if exp_path.exists() else pd.DataFrame(columns=attr.columns)
        if not exp.empty:
            exp["kind"] = "体验"
            exp["prob_must"] = pd.to_numeric(exp.prob_must, errors="coerce").fillna(0.45)
            exp["tier"] = 1
            for c in ["open_min", "close_min", "hours_known", "desc_len"]:
                if c not in exp:
                    exp[c] = 0
        self.df = pd.concat([attr, exp], ignore_index=True, sort=False)
        self.df["price_eur"] = pd.to_numeric(self.df.price_eur, errors="coerce")
        self.df["lat"] = pd.to_numeric(self.df.lat, errors="coerce")
        self.df["lon"] = pd.to_numeric(self.df.lon, errors="coerce")
        self.df = self.df.dropna(subset=["lat", "lon"])
        self.df["category"] = self.df.apply(
            lambda r: CATEGORY_FIX.get(r["name"], r["category"]), axis=1)

        zh = DATA_PROC / "name_zh.csv"
        self.zh = pd.read_csv(zh).set_index("name")["name_zh"].to_dict() if zh.exists() else {}
        self.df["name_zh"] = self.df.apply(
            lambda r: r.get("name_zh") if isinstance(r.get("name_zh"), str) and r.get("name_zh") else self.zh.get(r["name"], ""),
            axis=1)

        self.cost = pd.read_csv(OUT_TAB / "cost_estimate.csv").set_index("城市")
        self.months = pd.read_csv(OUT_TAB / "best_months.csv").set_index("城市")
        self.weather = pd.read_csv(DATA_RAW / "weather_monthly.csv")
        self.gems = pd.read_csv(OUT_TAB / "hidden_gems.csv") if (OUT_TAB / "hidden_gems.csv").exists() else pd.DataFrame()
        self.traps = pd.read_csv(OUT_TAB / "possible_traps.csv") if (OUT_TAB / "possible_traps.csv").exists() else pd.DataFrame()

    # ------------------------------------------------------------------ names
    def display_name(self, row) -> str:
        zh = row.get("name_zh")
        if isinstance(zh, str) and zh.strip():
            return zh
        cat = row.get("category", "")
        suffix = {"food": "（本地餐厅）", "market": "（市集）", "nightlife": "（夜生活）",
                  "shopping": "（购物）", "cruise": "（游船）", "walk": "（徒步）"}.get(cat, "")
        return str(row.get("name", "")) + suffix

    # ------------------------------------------------------------------ tools
    def retrieve(self, city: str, interests: list[str]) -> pd.DataFrame:
        d = self.df[self.df.city == city].copy()
        d = d[~d.name.astype(str).str.contains(BAD_NAME)]
        # merge aliases such as "Picasso Museum" / "Musée Picasso"
        generic = {"museum", "musee", "gallery", "galerie", "palais", "palace",
                   "national", "royal", "the", "de", "du", "des", "la", "le", "les"}
        def core(s):
            toks = [t for t in re.sub(r"[^a-z0-9 ]", " ", str(s).lower()).split()
                    if t not in generic]
            return " ".join(toks)
        d["_core"] = d.name.map(core)
        d = d.sort_values("prob_must", ascending=False).drop_duplicates("_core")
        if "dist_center_km" in d.columns:
            d = d[(d.dist_center_km.isna()) | (d.dist_center_km <= 7.0)]
        return d

    def budget_profile(self, city: str, days: int, budget: float | None,
                       level: str | None = None) -> dict:
        c = self.cost.loc[city]
        baseline = float(c["住宿(欧元/晚)"]) + float(c["餐饮(欧元/天)"]) + float(c["市内交通(欧元/天)"]) + 20
        if level is None or level == "自动":
            if not budget:
                level = "舒适"
            else:
                ratio = (budget / max(1, days)) / max(1.0, baseline)
                level = ("穷游" if ratio < 0.7 else "经济" if ratio < 1.0
                         else "舒适" if ratio < 1.4 else "品质" if ratio < 2.5 else "奢华")
        p = dict(BUDGET_PROFILES.get(level, BUDGET_PROFILES["舒适"]))
        p["level"] = level
        p["hotel"] = float(c["住宿(欧元/晚)"]) * p["hotel"]
        p["meal"] = float(c["餐饮(欧元/天)"]) / 3 * p["meal"]
        p["transport"] = float(c["市内交通(欧元/天)"]) * p["transport"]
        p["baseline"] = baseline
        return p

    def weather_tool(self, city: str, month: int) -> dict:
        m = self.months.loc[city]
        w = self.weather[(self.weather.city == city) & (self.weather.month == month)].iloc[0]
        advice = []
        if int(m["最佳月份"]) == month:
            advice.append("正值最佳旅行季节")
        if w.rainy_days > 12:
            advice.append("雨天偏多，建议安排室内博物馆")
        if w.temp_mean < 5:
            advice.append("气温较低，注意保暖")
        if w.temp_mean > 30:
            advice.append("天气炎热，避开正午户外")
        return {"best_month": int(m["最佳月份"]), "temp": round(float(w.temp_mean), 1),
                "precip": round(float(w.precip_mm), 1), "rainy_days": round(float(w.rainy_days), 1),
                "advice": "；".join(advice) or "气候总体适宜"}

    def tips_tool(self, city: str, limit: int = 5) -> list[str]:
        out = list(CITY_TIPS.get(city, []))[:limit]
        if self.traps is not None and not self.traps.empty:
            for _, r in self.traps[self.traps.city == city].head(2).iterrows():
                nm = self.zh.get(r["name"], r["name"])
                out.append(f"{nm} 门票约 {r['price_eur']:.0f} 欧，价格相对同城偏高，先比价再决定")
        return out[:limit + 2]

    def gems_tool(self, city: str, limit: int = 5) -> list[dict]:
        if self.gems is None or self.gems.empty:
            return []
        rows = []
        for _, r in self.gems[self.gems.city == city].head(limit).iterrows():
            rows.append({"name": self.zh.get(r["name"], r["name"]),
                         "category": CAT_ZH.get(r["category"], r["category"]),
                         "price_eur": r["price_eur"], "gem_score": r["gem_score"]})
        return rows

    # ------------------------------------------------------------------- plan
    def plan(self, city: str, days: int, interests: list[str], pace: str = "适中",
             month: int = 5, budget: float | None = None,
             hotel: tuple[float, float] | None = None,
             budget_level: str | None = None, seed: int = 42) -> dict:
        d = self.retrieve(city, interests)
        profile = self.budget_profile(city, days, budget, budget_level)
        itinerary = build_itinerary(d, days, interests, pace, hotel,
                                    budget_profile=profile, seed=seed)
        cost = itinerary_cost(itinerary, profile, days)
        n = sum(len(x["items"]) for x in itinerary)
        items = [i for day in itinerary for i in day["items"]]
        tickets = sum(i["price"] for i in items if i["kind"] != "餐饮")
        paid = sorted([i for i in items if i["kind"] != "餐饮" and i["price"] > 0],
                      key=lambda x: -x["price"])
        remaining = None if budget is None else round(budget - cost["total"], 1)
        saving = []
        if remaining is not None and remaining < 0:
            saving.append(f"当前超出预算 {abs(remaining):.0f} 欧。")
            if paid:
                saving.append(f"可把 {self.display_name(paid[0])}（{paid[0]['price']:.0f}€）换成免费景点，"
                              f"或把住宿从{profile['level']}降一档。")
            saving.append("减少 1 天、或把 1 顿正餐换成市集/快餐，也能明显降预算。")
        elif remaining is not None:
            saving.append(f"预算还剩 {remaining:.0f} 欧，可加一场游船/演出，或升级一晚住宿。")
        else:
            saving.append(f"未设置预算，当前按{profile['level']}档估算。")

        walk = 0.0
        for day in itinerary:
            prev = hotel or (d.lat.mean(), d.lon.mean())
            for it in day["items"]:
                walk += haversine(prev[0], prev[1], it["lat"], it["lon"])
                prev = (it["lat"], it["lon"])
        mix = Counter(CAT_ZH.get(i["category"], i["category"]) for i in items)
        return {
            "city": city, "city_zh": CITY_BY_NAME[city]["zh"], "days": days,
            "interests": interests, "pace": pace, "month": month,
            "itinerary": itinerary, "cost": cost, "n_attractions": n,
            "tickets": round(tickets, 1), "budget": budget,
            "budget_level": profile["level"],
            "within_budget": None if budget is None else cost["total"] <= budget,
            "remaining": remaining, "saving_tips": saving,
            "category_mix": dict(mix.most_common()),
            "diversity": round(len(set(i["category"] for i in items)) / max(1, len(items)), 2),
            "walk_km": round(walk, 1),
            "weather": self.weather_tool(city, month),
            "tips": self.tips_tool(city),
            "gems": self.gems_tool(city),
        }

    # ----------------------------------------------------------------- render
    def to_markdown(self, plan: dict) -> str:
        c = plan["cost"]
        lines = [f"# {plan['city_zh']} {plan['days']} 日行程（{plan['budget_level']}档）", ""]
        lines.append(f"**偏好**：{'、'.join(CAT_ZH.get(i, i) for i in plan['interests']) or '综合'} ｜ "
                     f"**节奏**：{plan['pace']} ｜ **共 {plan['n_attractions']} 站** ｜ "
                     f"**步行约 {plan['walk_km']} km**")
        lines.append("")
        lines.append(f"**预算估算**：约 **{c['total']:.0f} 欧元/人**（门票 {c['tickets']:.0f}、"
                     f"餐饮 {c['meals']:.0f}、住宿 {c['hotel']:.0f}、市内交通 {c['transport']:.0f}）")
        if plan["within_budget"] is not None:
            lines.append("预算状态：" + ("在预算内" if plan["within_budget"] else "超出预算"))
        lines.append("")
        lines.append("**安排构成**：" + "、".join(f"{k} {v}" for k, v in plan["category_mix"].items()))
        lines.append("")
        for day in plan["itinerary"]:
            lines.append(f"## 第 {day['day']} 天")
            lines.append("| 时间 | 安排 | 类型 | 门票 | 推荐理由 |")
            lines.append("|---|---|---|---|---|")
            for it in day["items"]:
                nm = self.display_name(it)
                lines.append(f"| {it['start']//60:02d}:{it['start']%60:02d}–{it['end']//60:02d}:{it['end']%60:02d} "
                             f"| {nm} | {it['kind']}/{CAT_ZH.get(it['category'], it['category'])} "
                             f"| {price_str(it['price'])} | {it['why'].replace('|', '/')} |")
            lines.append("")
        w = plan["weather"]
        lines.append("## 天气与季节")
        lines.append(f"最佳月份：**{w['best_month']} 月**；你选择的 {plan['month']} 月均温 {w['temp']}℃，"
                     f"月降水 {w['precip']} mm，雨天约 {w['rainy_days']} 天。{w['advice']}。")
        lines.append("")
        lines.append("## 预算建议")
        for t in plan["saving_tips"]:
            lines.append(f"- {t}")
        lines.append("")
        lines.append("## 实用提醒")
        for t in plan["tips"]:
            lines.append(f"- {t}")
        if plan["gems"]:
            lines.append("")
            lines.append("## 小众备选")
            for g in plan["gems"]:
                lines.append(f"- **{g['name']}**（{g['category']}，{price_str(g['price_eur'])}）")
        lines.append("")
        lines.append("> 数据：Wikivoyage / Wikidata / QRank / World Bank / Open-Meteo；"
                     "行程由规则化 Agent 生成，门票与开放时间请出行前复核。")
        return "\n".join(lines)


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--city", default="Amsterdam")
    ap.add_argument("--days", type=int, default=3)
    ap.add_argument("--interests", default="museum,landmark,experience,food")
    ap.add_argument("--pace", default="适中")
    ap.add_argument("--month", type=int, default=5)
    ap.add_argument("--budget", type=float, default=None)
    ap.add_argument("--budget-level", default="自动")
    ap.add_argument("--out", default=None)
    args = ap.parse_args()
    agent = TravelAgent()
    plan = agent.plan(args.city, args.days, args.interests.split(","), args.pace,
                      args.month, args.budget, budget_level=args.budget_level)
    md = agent.to_markdown(plan)
    out = Path(args.out) if args.out else OUT_DEMO / f"itinerary_{args.city.replace(' ', '_')}.md"
    out.write_text(md, encoding="utf-8")
    print(md)
    print("\nsaved", out)


if __name__ == "__main__":
    main()
