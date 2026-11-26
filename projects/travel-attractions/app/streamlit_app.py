"""Streamlit MVP：真实地图/天气 + 预算行程 + DeepSeek 对话助手。"""
from __future__ import annotations

import os
import sys
from pathlib import Path

import folium
import pandas as pd
import plotly.express as px
import plotly.graph_objects as go
import streamlit as st
import streamlit.components.v1 as components
from plotly.subplots import make_subplots

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT))
from src.config import CITY_BY_NAME, OUT_FIG, OUT_TAB  # noqa: E402
from src.data.live_weather import get_forecast, wmo_desc  # noqa: E402
from src.llm.chat_agent import TravelChatAgent  # noqa: E402
from src.planner.agent import CAT_ZH, TravelAgent, price_str  # noqa: E402

st.set_page_config(page_title="海外旅游景点智能规划", layout="wide")
st.markdown("<style>#MainMenu{visibility:hidden;} header{visibility:hidden;} footer{visibility:hidden;}</style>",
            unsafe_allow_html=True)
st.title("海外旅游景点热度分析与智能行程规划")
st.caption("数据：Wikivoyage / Wikidata / QRank / World Bank / Open-Meteo｜模型：XGBoost v4 / GraphSAGE / LightGBM｜对话：DeepSeek")

PLOTLY_CONFIG = {"displayModeBar": False}
CAT_COLORS = ["#2E86AB", "#F18F01", "#C73E1D", "#6BAA75", "#3B1F2B", "#8E6C88",
              "#4C956C", "#D4A373", "#457B9D", "#E76F51", "#6D597A", "#2A9D8F"]

INTEREST_ORDER = ["museum", "landmark", "church", "park", "castle", "tower", "square",
                  "viewpoint", "monument", "bridge", "entertainment", "experience",
                  "cruise", "walk", "show", "market", "food", "nightlife"]
THEME = {
    "综合": ["museum", "landmark", "experience", "food"],
    "博物馆": ["museum", "landmark"],
    "城市漫步": ["square", "landmark", "park", "walk"],
    "亲子": ["museum", "park", "entertainment", "experience"],
    "摄影": ["viewpoint", "tower", "landmark", "park"],
    "美食": ["food", "market", "experience"],
    "夜生活": ["nightlife", "show", "experience"],
}

agent = TravelAgent()
city_options = {v["zh"]: k for k, v in CITY_BY_NAME.items()}

if "seed" not in st.session_state:
    st.session_state.seed = 42
if "chat_messages" not in st.session_state:
    st.session_state.chat_messages = []
if "chat_key" not in st.session_state:
    st.session_state.chat_key = ""
if "chat_agent" not in st.session_state:
    st.session_state.chat_agent = None


@st.cache_data(ttl=1800, show_spinner=False)
def live_weather(lat: float, lon: float):
    return get_forecast(lat, lon, 7)


with st.sidebar:
    st.header("行程设置")
    city_zh = st.selectbox("目的地", list(city_options.keys()),
                           index=list(city_options.keys()).index("阿姆斯特丹")
                           if "阿姆斯特丹" in city_options else 0)
    city_en = city_options[city_zh]
    days = st.slider("天数", 1, 7, 3)
    month = st.slider("出行月份", 1, 12, 5)
    pace = st.selectbox("节奏", ["轻松", "适中", "紧凑"], index=1)
    budget = st.number_input("预算（欧元/人）", 200, 8000, 900, step=100)
    level = st.selectbox("预算档位", ["自动", "穷游", "经济", "舒适", "品质", "奢华"], index=0)
    theme = st.selectbox("旅行主题", list(THEME.keys()), index=0)
    interests = st.multiselect("兴趣（可多选）", INTEREST_ORDER,
                               default=THEME[theme],
                               format_func=lambda x: CAT_ZH.get(x, x),
                               placeholder="选择兴趣（可多选）")
    if st.button("换一批方案", use_container_width=True):
        st.session_state.seed += 1

    st.divider()
    st.header("AI 设置")
    api_key = st.text_input("DeepSeek API Key", type="password",
                            value=os.environ.get("DEEPSEEK_API_KEY", ""),
                            help="只保存在当前浏览器会话，不写入磁盘")
    model = st.selectbox("模型", ["deepseek-flash", "deepseek-v4-pro"], index=0)
    st.caption("密钥只用于本次会话；换模型或密钥后对话会重新初始化。")

plan = agent.plan(city_en, days, interests or THEME[theme], pace, month,
                  budget, budget_level=level, seed=st.session_state.seed)
c = plan["cost"]
city_df = agent.df[agent.df.city == city_en].copy()
city_df["类别"] = city_df.category.map(lambda x: CAT_ZH.get(x, x))
city_df["名称"] = city_df.apply(agent.display_name, axis=1)

st.subheader(f"{city_zh} · {days} 日行程")
st.caption(f"{plan['budget_level']}档 ｜ 预算 {budget} € ｜ 节奏 {pace} ｜ 主题 {theme}")

k1, k2, k3, k4, k5 = st.columns(5)
k1.metric("行程站数", f"{plan['n_attractions']} 站")
k2.metric("预计总花费", f"€ {c['total']:.0f}")
if plan["remaining"] is not None:
    k3.metric("预算剩余", f"€ {plan['remaining']:.0f}",
              delta=f"{plan['remaining']:.0f} €",
              delta_color="normal" if plan["remaining"] >= 0 else "inverse")
else:
    k3.metric("预算剩余", "未设置")
k4.metric("步行距离", f"{plan['walk_km']} km")
k5.metric("类别多样性", f"{plan['diversity']:.0%}")
if budget:
    st.progress(min(c["total"] / budget, 1.0), text=f"预算使用 {min(c['total'] / budget, 1.0):.0%}")

tabs = st.tabs(["行程总览", "地图", "花费", "天气", "小众与避坑", "数据洞察", "AI 对话", "模型说明"])

with tabs[0]:
    if plan["within_budget"] is False:
        st.warning("当前方案超出预算。" + " ".join(plan["saving_tips"]))
    else:
        st.success(" ".join(plan["saving_tips"]))
    mix = pd.DataFrame({"类别": list(plan["category_mix"].keys()),
                        "数量": list(plan["category_mix"].values())})
    fig_mix = px.bar(mix, x="数量", y="类别", orientation="h", text="数量",
                     color="类别", color_discrete_sequence=CAT_COLORS)
    fig_mix.update_layout(height=240, showlegend=False, margin=dict(l=10, r=10, t=10, b=10),
                          xaxis_title="", yaxis_title="")
    st.plotly_chart(fig_mix, use_container_width=True, config=PLOTLY_CONFIG)
    for day in plan["itinerary"]:
        st.markdown(f"#### 第 {day['day']} 天")
        rows = [{
            "时间": f"{it['start']//60:02d}:{it['start']%60:02d}–{it['end']//60:02d}:{it['end']%60:02d}",
            "安排": agent.display_name(it),
            "类型": f"{it['kind']} / {CAT_ZH.get(it['category'], it['category'])}",
            "门票": price_str(it["price"]),
            "推荐理由": it["why"],
        } for it in day["items"]]
        st.dataframe(pd.DataFrame(rows), use_container_width=True, hide_index=True)

with tabs[1]:
    m = folium.Map(location=[city_df.lat.mean(), city_df.lon.mean()], zoom_start=12,
                   tiles=None, control_scale=True, prefer_canvas=True)
    folium.TileLayer(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/{z}/{y}/{x}",
        attr="Tiles © Esri — Esri, HERE, Garmin, © OpenStreetMap contributors",
        name="街道图", max_zoom=19).add_to(m)
    folium.TileLayer(
        "https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}",
        attr="Tiles © Esri — Esri, Maxar, Earthstar Geographics",
        name="卫星图", max_zoom=19, show=False).add_to(m)
    for _, r in city_df.iterrows():
        folium.CircleMarker([r.lat, r.lon], radius=3, color="#B8C4CE", fill=True,
                            fill_opacity=0.7, weight=0,
                            tooltip=r["名称"]).add_to(m)
    colors = ["#2E86AB", "#F18F01", "#C73E1D", "#6BAA75", "#3B1F2B"]
    for day in plan["itinerary"]:
        pts = [(it["lat"], it["lon"]) for it in day["items"]]
        if not pts:
            continue
        col = colors[(day["day"] - 1) % len(colors)]
        folium.PolyLine(pts, color=col, weight=5, opacity=0.85).add_to(m)
        for k, it in enumerate(day["items"], 1):
            folium.Marker(
                [it["lat"], it["lon"]],
                popup=f"第{day['day']}天 · {k}. {agent.display_name(it)}",
                tooltip=f"{agent.display_name(it)}（{price_str(it['price'])}）",
                icon=folium.DivIcon(html=f"<div style='background:{col};color:white;border-radius:50%;"
                                         f"width:22px;height:22px;text-align:center;line-height:22px;"
                                         f"font-size:11px;'>{k}</div>"),
            ).add_to(m)
    folium.LayerControl(collapsed=False).add_to(m)
    components.html(m._repr_html_(), height=600)
    st.caption("底图：Esri 街道图/卫星图（真实地图）；灰点为候选景点，彩色折线为每日路线。")

with tabs[2]:
    col1, col2 = st.columns([1, 1])
    with col1:
        fig = go.Figure(go.Pie(labels=["门票", "餐饮", "住宿", "市内交通"],
                               values=[c["tickets"], c["meals"], c["hotel"], c["transport"]],
                               hole=0.55, textinfo="label+percent",
                               marker_colors=["#2E86AB", "#F18F01", "#C73E1D", "#6BAA75"]))
        fig.update_layout(height=330, margin=dict(l=10, r=10, t=30, b=10),
                          title="花费构成", showlegend=True)
        st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)
    with col2:
        if budget:
            fig = go.Figure(go.Indicator(
                mode="gauge+number", value=c["total"], number={"suffix": " €"},
                title={"text": "预算使用"},
                gauge={"axis": {"range": [0, max(budget, c["total"] * 1.2)]},
                       "bar": {"color": "#2E86AB"},
                       "threshold": {"line": {"color": "#C73E1D", "width": 4},
                                     "thickness": 0.75, "value": budget}}))
            fig.update_layout(height=330, margin=dict(l=20, r=20, t=50, b=10))
            st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)
        else:
            st.info("未设置预算上限。")
    daily = []
    for day in plan["itinerary"]:
        daily.append({"日期": f"第{day['day']}天",
                      "门票": sum(i["price"] for i in day["items"] if i["kind"] != "餐饮"),
                      "餐饮": sum(i["price"] for i in day["items"] if i["kind"] == "餐饮")})
    ddf = pd.DataFrame(daily)
    fig = px.bar(ddf, x="日期", y=["门票", "餐饮"], barmode="stack",
                 color_discrete_sequence=["#2E86AB", "#F18F01"], title="每日可控花费",
                 labels={"variable": "项目", "value": "金额(€)"})
    fig.update_layout(height=300, margin=dict(l=10, r=10, t=40, b=10), yaxis_title="欧元")
    st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)
    cost_labels = {"tickets": "门票", "meals": "餐饮", "hotel": "住宿", "transport": "市内交通"}
    st.dataframe(pd.DataFrame([{"项目": cost_labels.get(k, k), "金额(€)": v}
                               for k, v in c.items() if k != "total"]),
                 use_container_width=True, hide_index=True)

with tabs[3]:
    center = CITY_BY_NAME[city_en]["center"]
    fc = live_weather(center[0], center[1])
    if fc:
        st.markdown("#### 实时天气（Open-Meteo）")
        cur = fc["current"]
        w1, w2, w3, w4, w5 = st.columns(5)
        w1.metric("当前天气", cur["desc"])
        w2.metric("气温", f"{cur['temp']} ℃")
        w3.metric("体感", f"{cur['feels']} ℃")
        w4.metric("湿度", f"{cur['humidity']} %")
        w5.metric("风速", f"{cur['wind']} km/h")
        daily = pd.DataFrame(fc["daily"])
        daily["日期"] = pd.to_datetime(daily["date"]).dt.strftime("%m-%d")
        fig = go.Figure()
        fig.add_trace(go.Bar(x=daily["日期"], y=daily["rain_prob"], name="降水概率(%)",
                             marker_color="#9ECAE1", yaxis="y2", opacity=0.65))
        fig.add_trace(go.Scatter(x=daily["日期"], y=daily["tmax"], name="最高温",
                                 mode="lines+markers", line=dict(color="#C73E1D", width=2)))
        fig.add_trace(go.Scatter(x=daily["日期"], y=daily["tmin"], name="最低温",
                                 mode="lines+markers", line=dict(color="#2E86AB", width=2)))
        fig.update_layout(height=340, margin=dict(l=10, r=10, t=20, b=10),
                          yaxis=dict(title="气温(℃)"),
                          yaxis2=dict(title="降水概率(%)", overlaying="y", side="right", range=[0, 100]),
                          legend=dict(orientation="h", y=1.12))
        st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)
        st.caption("实时天气来自 Open-Meteo，预报会变化，出行前请再看一次。")
    else:
        st.warning("实时天气接口暂时不可用，下面显示历史气候。")

    st.markdown("#### 历史气候（2019–2025）")
    w = agent.weather[agent.weather.city == city_en].sort_values("month")
    months = [f"{int(m)}月" for m in w.month]
    fig = make_subplots(specs=[[{"secondary_y": True}]])
    fig.add_trace(go.Bar(x=months, y=w.precip_mm, name="月降水(mm)",
                         marker_color="#9ECAE1"), secondary_y=False)
    fig.add_trace(go.Scatter(x=months, y=w.temp_mean, name="均温(℃)", mode="lines+markers",
                             line=dict(color="#C73E1D", width=2)), secondary_y=True)
    fig.add_vline(x=f"{month}月", line_dash="dash", line_color="#333")
    fig.update_layout(height=340, margin=dict(l=10, r=10, t=20, b=10),
                      legend=dict(orientation="h", y=1.12), xaxis_title="")
    fig.update_yaxes(title_text="降水(mm)", secondary_y=False)
    fig.update_yaxes(title_text="气温(℃)", secondary_y=True)
    st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)
    st.info(f"最佳月份：{plan['weather']['best_month']} 月。你选择的 {month} 月均温 "
            f"{plan['weather']['temp']}℃，月降水 {plan['weather']['precip']} mm，"
            f"雨天约 {plan['weather']['rainy_days']} 天。{plan['weather']['advice']}。")

with tabs[4]:
    st.markdown("#### 小众备选")
    if plan["gems"]:
        gdf = pd.DataFrame(plan["gems"]).rename(columns={
            "name": "景点", "category": "类型", "price_eur": "参考门票(€)", "gem_score": "宝藏指数"})
        gdf["参考门票(€)"] = gdf["参考门票(€)"].map(lambda x: "价格待查" if pd.isna(x) else f"{x:.0f}")
        st.dataframe(gdf, use_container_width=True, hide_index=True)
    else:
        st.info("暂无小众候选。")
    st.markdown("#### 避坑提醒")
    for t in plan["tips"]:
        st.write("• " + t)
    if agent.traps is not None and not agent.traps.empty:
        tr = agent.traps[agent.traps.city == city_en].copy()
        tr["名称"] = tr.name.map(lambda x: agent.zh.get(x, x))
        tr["类型"] = tr.category.map(lambda x: CAT_ZH.get(x, x))
        st.dataframe(tr[["名称", "类型", "price_eur", "pop"]].rename(columns={
            "price_eur": "门票(€)", "pop": "热度"}),
            use_container_width=True, hide_index=True)

with tabs[5]:
    dfc = city_df.dropna(subset=["pop"]).copy()
    dfc["价格"] = dfc.price_eur.clip(0, 120)
    sel_names = {i["name"] for day in plan["itinerary"] for i in day["items"]}
    dfc["是否选中"] = dfc.name.isin(sel_names).map({True: "本行程", False: "其他"})
    fig = px.scatter(dfc, x="pop", y="价格", color="类别", hover_name="名称",
                     color_discrete_sequence=CAT_COLORS,
                     labels={"pop": "热度（log）", "价格": "门票（欧元，上限 120）"},
                     title="热度—价格分布：本行程景点被高亮")
    sel = dfc[dfc["是否选中"] == "本行程"]
    fig.add_trace(go.Scatter(x=sel["pop"], y=sel["价格"], mode="markers",
                             marker=dict(size=14, color="black", symbol="star"),
                             name="本行程", hovertext=sel["名称"]))
    fig.update_layout(height=420, margin=dict(l=10, r=10, t=50, b=10))
    st.plotly_chart(fig, use_container_width=True, config=PLOTLY_CONFIG)

    cnt = dfc["类别"].value_counts().reset_index()
    cnt.columns = ["类别", "数量"]
    fig2 = px.bar(cnt, x="数量", y="类别", orientation="h", color="类别",
                  color_discrete_sequence=CAT_COLORS, title="该城市候选池的类别构成")
    fig2.update_layout(height=320, showlegend=False, margin=dict(l=10, r=10, t=40, b=10))
    st.plotly_chart(fig2, use_container_width=True, config=PLOTLY_CONFIG)
    st.caption("数据说明：热度为 QRank/sitelinks 的城市内相对值；门票覆盖率约 42%，"
               "价格为 Wikivoyage 参考价，实际以官网为准。")

with tabs[6]:
    st.markdown("#### 和 AI 助手聊行程")
    st.caption("可以问：把行程改成 5 天 / 预算降到 500 欧 / 今天天气 / 推荐小众景点 / 这个景点值得去吗")
    if not api_key:
        st.info("在左侧“AI 设置”填入 DeepSeek API Key 后即可对话；密钥只保存在当前会话。")
    if st.session_state.chat_key != (api_key, model):
        st.session_state.chat_key = (api_key, model)
        st.session_state.chat_agent = TravelChatAgent(api_key, model) if api_key else None
        st.session_state.chat_messages = []

    for msg in st.session_state.chat_messages:
        with st.chat_message(msg["role"]):
            st.markdown(msg["content"])

    quick = None
    qcols = st.columns(4)
    quick_prompts = ["把行程改成 5 天，预算 1500 欧", "预算降到 500 欧怎么玩",
                     "今天天气怎么样", "推荐 3 个小众景点"]
    for col, text in zip(qcols, quick_prompts):
        if col.button(text, use_container_width=True):
            quick = text

    prompt = st.chat_input("问行程、预算、天气、景点...") or quick
    if prompt:
        st.session_state.chat_messages.append({"role": "user", "content": prompt})
        with st.chat_message("user"):
            st.markdown(prompt)
        context = {"city": city_zh, "days": days, "month": month, "pace": pace,
                   "budget": budget, "interests": interests,
                   "level": plan["budget_level"], "total": c["total"],
                   "category_mix": plan["category_mix"],
                   "itinerary": [{"day": d["day"],
                                  "stops": [agent.display_name(i) for i in d["items"]]}
                                 for d in plan["itinerary"]]}
        if st.session_state.chat_agent is None:
            st.warning("没有可用的 API Key，无法调用大模型。")
        else:
            with st.spinner("AI 正在查数据并组织回答..."):
                reply, traces = st.session_state.chat_agent.chat(
                    prompt, history=st.session_state.chat_messages[:-1], context=context)
            with st.chat_message("assistant"):
                st.markdown(reply)
                if traces:
                    with st.expander("工具调用"):
                        st.json(traces)
            st.session_state.chat_messages.append({"role": "assistant", "content": reply})

with tabs[7]:
    st.markdown("#### 模型在哪个集上评估？")
    st.markdown("12 座城市分层留出：**训练 966 条、验证 242 条、测试 302 条**（20% holdout）。"
                "三分类随机基线 Macro-F1 约 0.333。")
    met = pd.read_csv(OUT_TAB / "model_metrics.csv")
    met["model"] = met.model.replace({"GatedGAT": "Gated-GAT", "GAT_no_edges": "GAT（无图边）",
                                      "GAT_no_text": "GAT（无文本）", "Ensemble": "集成",
                                      "XGB_v4": "XGBoost v4"})
    met = met.rename(columns={"model": "模型", "accuracy": "准确率", "macro_f1": "Macro-F1",
                              "weighted_f1": "加权 F1", "auc_ovr": "AUC"})
    st.dataframe(met, use_container_width=True, hide_index=True)
    st.image(str(OUT_FIG / "fig_confusion.png"), caption="测试集混淆矩阵（LightGBM 与 XGBoost v4）")
    st.markdown("**优化后：XGBoost v4 的 0.530 Macro-F1 / 0.566 准确率。** "
                "测试集多数类基线为 0.503（152/302），XGBoost v4 高 6.3 个百分点；"
                "相对 GraphSAGE 的 0.504 / 0.540 提升约 2.6 个点。"
                "5 折交叉验证为 0.490 ± 0.024，高于 LightGBM 的 0.463 ± 0.027。"
                "302 条测试集的 bootstrap 95% 区间约为 [0.473, 0.584]，与 GraphSAGE 有重叠，"
                "所以更稳妥的说法是“约 2–3 个点的提升”，而不是显著超越。"
                "标签是 QRank 的城市内相对分位，50%/80% 的边界有噪声；首尔、悉尼测试集每类只有 3–5 条。")
    pc = pd.read_csv(OUT_TAB / "per_city_f1.csv")
    pc["city"] = pc.city.map(lambda x: CITY_BY_NAME.get(x, {}).get("zh", x))
    pc = pc.rename(columns={"city": "城市", "lgb": "LightGBM", "gat": "GAT", "xgb": "XGBoost v4"})
    st.dataframe(pc, use_container_width=True, hide_index=True)
    st.markdown("**这次实际做的优化：** ①新增名称/介绍字符级 TF-IDF、关键词标志、城市内相对排名等 131 维特征；"
                "②用 XGBoost 的增益重要性筛选 Top-100 特征；③用逆频率类权重、正则和固定学习率控制过拟合。"
                "**下一步：** 二分类/有序回归、补评论数据、leave-one-city-out 验证。")

st.caption("行程为规则化 Agent 生成的建议；门票、开放时间和预约要求请出行前用官方渠道复核。")
