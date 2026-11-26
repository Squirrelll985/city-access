/* =========================================================
   城市社区生活圈可达性分析系统 — UI 控制器
   ========================================================= */
(function () {
  "use strict";

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const icon = (name, cls = "icon") => `<svg class="${cls}"><use href="#${name}"/></svg>`;
  const CAT_ICON = { market: "i-market", pharmacy: "i-pharmacy", park: "i-park", school: "i-school" };
  const CAT_ORDER = ["market", "pharmacy", "park", "school"];
  const CAT_NAME = { market: "菜场", pharmacy: "药店", park: "公园", school: "学校" };
  const CAT_COLOR = { market: "#C96A3D", pharmacy: "#3E7CB1", park: "#4E8C5A", school: "#8A6AAE" };

  const state = {
    mapData: null,
    overview: null,
    analysis: null,
    communityId: null,
    reportCommunityId: null,
    mode: "community",
    categories: new Set(CAT_ORDER),
    queryCategories: new Set(CAT_ORDER),
    queryTool: null,
    queryGeometry: null,
    queryResult: null,
    simCategory: "market",
    simResult: null,
    simCandidate: null,
    pickMode: false,
    layers: {
      facilities: true,
      communities: true,
      isochrone: true,
      service: false,
      heatmap: false,
      buildings: true,
      labels: true,
    },
    serviceLoaded: false,
    serviceData: null,
    heatLoaded: false,
    heatData: null,
    placeFeature: null,
    loadingCommunity: false,
  };

  let map = null;

  // ---------------------------------------------------------------
  // Bootstrap
  // ---------------------------------------------------------------
  document.addEventListener("DOMContentLoaded", init);

  async function init() {
    bindStaticUI();
    map = new window.LifeCircleMap($("#map-area"), {
      onCommunitySelect: (id) => selectCommunity(id),
      onFacilitySelect: (feature) => handleFacilitySelect(feature),
      onMapClick: (lonlat, intent) => handleMapClick(lonlat, intent),
      onQueryComplete: (geom) => handleQueryComplete(geom),
      onNotify: (msg, type) => toast(msg, type),
      onViewChange: () => {},
    });

    try {
      const [mapData, overview] = await Promise.all([
        api("/api/map"),
        api("/api/overview"),
      ]);
      state.mapData = mapData;
      state.overview = overview;
      map.setData(mapData);
      renderOverview(overview);
      setTimeout(() => $("#map-loading").classList.add("done"), 350);
      const params = new URLSearchParams(location.search);
      const cid = params.get("community") || "C06";
      await selectCommunity(cid, { focus: false, initial: true });
      updateURL(cid);
    } catch (err) {
      console.error(err);
      const loading = $("#map-loading");
      loading.innerHTML = `<div style="max-width:320px;text-align:center;line-height:1.8"><b style="color:#7b3e26">系统加载失败</b><br><span style="font-size:10px">${escapeHtml(err.message || "请检查后端服务")}</span><br><span style="font-size:9px;color:#aaa">请确认已在项目目录运行 python app.py</span></div>`;
      toast(err.message || "加载失败", "error");
    }
  }

  // ---------------------------------------------------------------
  // API helper
  // ---------------------------------------------------------------
  async function api(url, options = {}) {
    const opts = { ...options };
    opts.headers = { ...(options.headers || {}) };
    if (opts.body && typeof opts.body !== "string") {
      opts.headers["Content-Type"] = "application/json";
      opts.body = JSON.stringify(opts.body);
    }
    const res = await fetch(url, opts);
    let data = null;
    try {
      data = await res.json();
    } catch (e) {
      data = null;
    }
    if (!res.ok) {
      throw new Error((data && data.error) || `请求失败 (${res.status})`);
    }
    return data;
  }

  function updateURL(cid) {
    try {
      const url = new URL(location.href);
      url.searchParams.delete("point");
      if (cid) url.searchParams.set("community", cid);
      history.replaceState({}, "", url);
    } catch (e) {
      /* ignore */
    }
  }

  // ---------------------------------------------------------------
  // Static UI bindings
  // ---------------------------------------------------------------
  function bindStaticUI() {
    $$(".mode-tab").forEach((btn) => {
      btn.addEventListener("click", () => setMode(btn.dataset.mode));
    });

    $("#btn-help").addEventListener("click", () => openModal("help-modal"));
    $("#btn-about-data").addEventListener("click", () => openModal("data-modal"));
    $$("[data-close]").forEach((btn) => {
      btn.addEventListener("click", () => closeModal(btn.dataset.close));
    });
    $$(".modal-backdrop").forEach((backdrop) => {
      backdrop.addEventListener("click", (e) => {
        if (e.target === backdrop) backdrop.hidden = true;
      });
    });

    $("#btn-report").addEventListener("click", openReport);
    $("#btn-report-2").addEventListener("click", openReport);
    $("#btn-export").addEventListener("click", (e) => {
      e.stopPropagation();
      const pop = $("#export-popover");
      pop.hidden = !pop.hidden;
    });
    $("#export-popover").addEventListener("click", (e) => e.stopPropagation());

    $("#btn-pick-point").addEventListener("click", togglePickMode);
    $("#hint-cancel").addEventListener("click", cancelPickMode);
    $("#place-close").addEventListener("click", closePlaceCard);
    $("#place-analyze").addEventListener("click", () => {
      if (!state.placeFeature) return;
      const [lon, lat] = state.placeFeature.geometry.coordinates;
      closePlaceCard();
      analyzePoint(lon, lat);
    });

    $("#community-switch").addEventListener("click", toggleCommunityPicker);

    $("#zoom-in").addEventListener("click", () => map.zoomBy(1.3));
    $("#zoom-out").addEventListener("click", () => map.zoomBy(1 / 1.3));
    $("#zoom-fit").addEventListener("click", () => {
      map.setActiveCommunity(null);
      map.fitAll();
    });
    $("#zoom-locate").addEventListener("click", locateCurrent);
    $("#btn-fullscreen").addEventListener("click", toggleFullscreen);

    $("#btn-layers").addEventListener("click", (e) => {
      e.stopPropagation();
      const pop = $("#layer-popover");
      pop.hidden = !pop.hidden;
    });
    $("#layer-popover").addEventListener("click", (e) => e.stopPropagation());
    $$('#layer-popover input[data-layer]').forEach((input) => {
      input.addEventListener("change", () => setLayer(input.dataset.layer, input.checked));
    });

    $$("#hud-cats .hud-cat").forEach((btn) => {
      btn.addEventListener("click", () => toggleCategory(btn.dataset.cat));
    });

    $("#btn-show-heatmap").addEventListener("click", showHeatmap);

    // Search
    const searchInput = $("#search-input");
    let searchTimer = null;
    searchInput.addEventListener("input", () => {
      clearTimeout(searchTimer);
      const q = searchInput.value.trim();
      if (!q) {
        hideSearch();
        return;
      }
      searchTimer = setTimeout(() => runSearch(q), 180);
    });
    searchInput.addEventListener("focus", () => {
      if (searchInput.value.trim()) runSearch(searchInput.value.trim());
    });
    searchInput.addEventListener("keydown", (e) => {
      if (e.key === "Escape") {
        hideSearch();
        searchInput.blur();
      }
    });

    // Global close popovers
    document.addEventListener("click", (e) => {
      if (!e.target.closest("#search-box")) hideSearch();
      if (!e.target.closest("#layer-popover") && !e.target.closest("#btn-layers")) {
        $("#layer-popover").hidden = true;
      }
      if (!e.target.closest("#export-popover") && !e.target.closest("#btn-export")) {
        $("#export-popover").hidden = true;
      }
      if (!e.target.closest(".community-picker") && !e.target.closest("#community-switch")) {
        const picker = $(".community-picker");
        if (picker) picker.remove();
      }
    });

    document.addEventListener("keydown", (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === "k") {
        e.preventDefault();
        $("#search-input").focus();
      }
      if (e.key === "Escape") {
        if (!helpModalOpen()) {
          cancelPickMode();
          closePlaceCard();
          $("#layer-popover").hidden = true;
          hideSearch();
          if (state.queryTool) setQueryTool(null);
        } else {
          $$(".modal-backdrop").forEach((m) => (m.hidden = true));
        }
      }
    });

    bindQueryUI();
    bindSimulationUI();
    bindSearchResults();

    document.addEventListener("fullscreenchange", () => {
      setTimeout(() => map.fitAll(false), 260);
    });
  }

  function helpModalOpen() {
    return $$(".modal-backdrop").some((m) => !m.hidden);
  }

  function openModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = false;
  }

  function closeModal(id) {
    const el = document.getElementById(id);
    if (el) el.hidden = true;
  }

  // ---------------------------------------------------------------
  // Mode switching
  // ---------------------------------------------------------------
  function setMode(mode) {
    if (!mode) return;
    const previous = state.mode;
    state.mode = mode;
    if (previous === "query" && mode !== "query") {
      clearQueryAll();
    }
    $$(".mode-tab").forEach((btn) => btn.classList.toggle("active", btn.dataset.mode === mode));
    $$(".panel").forEach((panel) => panel.classList.toggle("active", panel.id === `panel-${mode}`));
    $("#panel-scroll").scrollTop = 0;
    $("#map-toolrail").hidden = mode !== "query";
    map.setMode(mode);
    if (mode === "query") {
      map.setClickIntent(null);
      setQueryTool(null);
    } else if (mode === "simulate") {
      map.setClickIntent("simulate");
    } else if (mode === "community") {
      map.setClickIntent(state.pickMode ? "pick" : null);
    }
    if (mode !== "query") {
      $("#map-toolrail").hidden = true;
      state.queryTool = null;
    }
  }

  // ---------------------------------------------------------------
  // Community selection & rendering
  // ---------------------------------------------------------------
  async function selectCommunity(id, opts = {}) {
    if (!id) return;
    state.communityId = id;
    state.pickMode = false;
    $("#map-hint-pill").hidden = true;
    map.setClickIntent(null);
    updatePickButton();
    if (state.mode !== "community") setMode("community");
    map.setActiveCommunity(id);
    closePlaceCard();
    const nameEl = $("#current-community");
    const prevName = nameEl.textContent;
    nameEl.textContent = "分析中…";
    state.loadingCommunity = true;
    try {
      const analysis = await api(`/api/community/${encodeURIComponent(id)}/analysis?band=900`);
      state.analysis = analysis;
      state.reportCommunityId = id;
      renderCommunity(analysis);
      map.renderAnalysis(analysis);
      if (opts.focus !== false) map.fitToAnalysis(analysis);
      if (!opts.initial) updateURL(id);
    } catch (err) {
      nameEl.textContent = prevName;
      toast(err.message || "社区分析失败", "error");
    } finally {
      state.loadingCommunity = false;
    }
  }

  function renderCommunity(a) {
    const isPoint = a.type === "point";
    $("#current-community").textContent = isPoint ? "自定义位置" : a.community.name;
    $("#kpi-score").textContent = a.score.toFixed(1);
    $("#kpi-grade").textContent = a.grade;
    $("#hero-status").textContent = `${a.grade} 级 · ${gradeText(a.score)}`;
    $("#hero-desc").textContent = a.narrative;
    $("#kpi-coverage").textContent = a.coverage.all.toFixed(1);
    $("#kpi-coverage-label").textContent = isPoint
      ? "设施类型 15 分钟覆盖率"
      : "四类设施 15 分钟覆盖率";
    $("#kpi-facilities").textContent = a.walk15_count;
    $("#kpi-nearest").textContent = a.mean_nearest_minutes.toFixed(1);
    if (isPoint) {
      $("#hero-population").textContent = a.nearest_community
        ? `最近社区 ${a.nearest_community.name}`
        : "自定义位置";
    } else {
      $("#hero-population").textContent = `${formatInt(a.community.population)} 人 · ${a.community.density || "--"} 人/km²`;
    }
    $("#hero-all-cats").textContent = isPoint
      ? `设施类型覆盖 ${a.all_categories_15}/4`
      : `四类设施 ${a.all_categories_15}/4 可达`;

    const ring = $("#score-ring-value");
    const circumference = 307.9;
    ring.style.strokeDashoffset = String(circumference * (1 - Math.max(0, Math.min(100, a.score)) / 100));
    ring.style.stroke = a.score >= 75 ? "#2F7A5D" : a.score >= 60 ? "#C99A53" : "#C26A3F";

    renderCategoryList(a);
    renderCommunityGaps(a);

    const advice = (a.recommendations || [])
      .slice(0, 2)
      .map((r) => r.text)
      .join(" ");
    $("#community-advice").textContent = advice || "现状设施配置较为均衡，建议持续优化步行环境与无障碍接驳。";

    state.reportCommunityId = isPoint ? (a.nearest_community ? a.nearest_community.id : null) : a.community.id;
    updateReportLinks();
  }

  function gradeText(score) {
    if (score >= 85) return "均衡覆盖";
    if (score >= 75) return "总体良好";
    if (score >= 65) return "基本达标";
    return "短板明显";
  }

  function renderCategoryList(a) {
    const cats = CAT_ORDER.map((key) => ({ key, ...a.categories[key] })).sort(
      (x, y) => x.coverage - y.coverage
    );
    $("#category-list").innerHTML = cats
      .map((c) => {
        const nearest = c.nearest;
        const nearestText = nearest && nearest.time_min != null
          ? `最近 ${nearest.time_min.toFixed(1)} 分钟 · ${escapeHtml(nearest.name)}`
          : "15 分钟以外";
        const status = c.coverage >= 80 ? "达标" : "待补强";
        return `
          <div class="category-row" style="--c:${c.color}">
            <div class="cat-icon">${icon(CAT_ICON[c.key])}</div>
            <div class="cat-main">
              <div class="cat-line">
                <span class="cat-name">${c.name}</span>
                <span class="cat-nearest">${nearestText}</span>
              </div>
              <div class="cat-bar-track"><div class="cat-bar-fill" style="width:${clamp(c.coverage)}%"></div></div>
            </div>
            <div>
              <div class="cat-rate">${c.coverage.toFixed(1)}<small>%</small></div>
              <span class="cat-status ${c.coverage < 80 ? "warn" : ""}">${status}</span>
            </div>
          </div>`;
      })
      .join("");
  }

  function renderCommunityGaps(a) {
    const gaps = a.gaps || [];
    $("#gap-count").textContent = gaps.length ? `${gaps.length} 项待补强` : "无明显短板";
    if (!gaps.length) {
      $("#gap-list").innerHTML = `<div class="gap-empty">${icon("i-check")} 四类设施覆盖率均达到目标值</div>`;
      return;
    }
    $("#gap-list").innerHTML = gaps
      .slice(0, 3)
      .map(
        (g) => `
        <div class="gap-card">
          <span class="gap-mark" style="background:${CAT_COLOR[g.category] || "#C26A3F"}"></span>
          <div class="gap-body">
            <div class="gap-title"><span>${g.name}覆盖不足</span><span>${g.coverage.toFixed(1)}%</span></div>
            <p class="gap-desc">${g.nearest_minutes == null ? "15 分钟步行范围内无设施" : `最近设施 ${g.nearest_minutes.toFixed(1)} 分钟`} · ${escapeHtml(g.advice)}</p>
          </div>
        </div>`
      )
      .join("");
  }

  function updateReportLinks() {
    const cid = state.reportCommunityId;
    const geo = $("#export-geojson");
    const csv = $("#export-csv");
    if (cid) {
      geo.href = `/api/export/community/${cid}.geojson`;
      csv.href = `/api/export/community/${cid}.csv`;
    } else {
      geo.href = "#";
      csv.href = "#";
    }
  }

  function openReport() {
    if (!state.reportCommunityId) {
      toast("请先选择一个社区", "error");
      return;
    }
    window.open(`/report/${state.reportCommunityId}`, "_blank", "noopener");
  }

  // ---------------------------------------------------------------
  // Community picker
  // ---------------------------------------------------------------
  function toggleCommunityPicker(e) {
    e.stopPropagation();
    const existing = $(".community-picker");
    if (existing) {
      existing.remove();
      return;
    }
    if (!state.overview) return;
    const wrap = document.createElement("div");
    wrap.className = "community-picker";
    const rows = state.overview.community_rows || [];
    wrap.innerHTML = `
      <div class="cp-head"><b>选择社区</b><span>${rows.length} 个社区</span></div>
      ${rows
        .map(
          (r, i) => `
        <button class="cp-row" data-id="${r.id}">
          <span class="cp-index">${String(i + 1).padStart(2, "0")}</span>
          <span class="cp-name">${r.name}</span>
          <span class="cp-score">${r.score.toFixed(1)}</span>
          <span class="cp-grade">${r.grade}</span>
        </button>`
        )
        .join("")}`;
    $(".object-head").appendChild(wrap);
    wrap.addEventListener("click", (ev) => {
      const btn = ev.target.closest(".cp-row");
      if (!btn) return;
      wrap.remove();
      selectCommunity(btn.dataset.id);
    });
  }

  // ---------------------------------------------------------------
  // Overview panel
  // ---------------------------------------------------------------
  function renderOverview(data) {
    $("#ov-composite").textContent = data.composite_coverage.toFixed(1);
    $("#ov-catmean").textContent = data.category_mean.toFixed(1);
    $("#ov-gaps").textContent = data.blind_spot_count;
    $("#overview-grade").textContent = data.grade;

    const bands = data.bands;
    const cats = CAT_ORDER;
    const chart = $("#coverage-chart");
    chart.innerHTML = cats
      .map((key) => {
        const c = data.meta.categories[key];
        const v5 = bands[300].categories[key].coverage * 100;
        const v10 = bands[600].categories[key].coverage * 100;
        const v15 = bands[900].categories[key].coverage * 100;
        return `
          <div class="cov-row" style="--c:${c.color}">
            <div class="cov-label"><i></i>${c.name}</div>
            <div class="cov-track">
              <div class="cov-bar" style="width:${clamp(v15)}%"></div>
              <span class="cov-dot" style="left:${clamp(v5)}%" title="5分钟 ${v5.toFixed(1)}%"></span>
              <span class="cov-dot" style="left:${clamp(v10)}%;opacity:.75" title="10分钟 ${v10.toFixed(1)}%"></span>
              <span class="cov-dot" style="left:${clamp(v15)}%;opacity:.95" title="15分钟 ${v15.toFixed(1)}%"></span>
            </div>
            <div class="cov-rate">${v15.toFixed(0)}%</div>
          </div>`;
      })
      .join("") +
      `<div class="cov-legend"><span><i></i>5 分钟</span><span><i></i>10 分钟</span><span><i></i>15 分钟</span></div>`;

    const ranking = $("#ranking-list");
    ranking.innerHTML = data.community_rows
      .map(
        (r, i) => `
        <button class="ranking-row" data-id="${r.id}">
          <span class="rank-index ${i < 3 ? "top" : ""}">${String(i + 1).padStart(2, "0")}</span>
          <span class="rank-name">${r.name}</span>
          <span class="rank-bar"><i style="width:${clamp(r.score)}%;${i === 0 ? "background:#C26A3F" : ""}"></i></span>
          <span class="rank-score">${r.score.toFixed(1)}<small>${r.grade}</small></span>
        </button>`
      )
      .join("");
    $$(".ranking-row", ranking).forEach((row) => {
      row.addEventListener("click", () => selectCommunity(row.dataset.id));
    });

    const gaps = data.gaps || [];
    $("#overview-gaps").innerHTML = gaps.length
      ? gaps
          .slice(0, 4)
          .map(
            (g) => `
          <div class="gap-card">
            <span class="gap-mark" style="background:${CAT_COLOR[g.category] || "#C26A3F"}"></span>
            <div class="gap-body">
              <div class="gap-title"><span>${g.community_name} · ${g.category_name}</span><span>${g.coverage.toFixed(1)}%</span></div>
              <p class="gap-desc">约 ${formatInt(g.uncovered_population)} 人未在 15 分钟内覆盖</p>
            </div>
          </div>`
          )
          .join("")
      : `<div class="gap-empty">${icon("i-check")} 全域未发现明显服务盲区</div>`;
  }

  // ---------------------------------------------------------------
  // Category filters
  // ---------------------------------------------------------------
  function toggleCategory(cat) {
    if (state.categories.has(cat)) state.categories.delete(cat);
    else state.categories.add(cat);
    $$("#hud-cats .hud-cat").forEach((btn) => {
      btn.classList.toggle("active", state.categories.has(btn.dataset.cat));
    });
    map.setCategories(Array.from(state.categories));
    if (state.layers.service) loadServiceAreas();
  }

  // ---------------------------------------------------------------
  // Layer controls
  // ---------------------------------------------------------------
  async function setLayer(name, visible) {
    state.layers[name] = visible;
    if (name === "heatmap" && visible && state.layers.service) {
      state.layers.service = false;
      syncLayerInput("service", false);
      map.setLayer("service", false);
    }
    if (name === "service" && visible && state.layers.heatmap) {
      state.layers.heatmap = false;
      syncLayerInput("heatmap", false);
      map.setLayer("heatmap", false);
    }
    map.setLayer(name, visible);
    if (name === "service" && visible) await loadServiceAreas();
    if (name === "heatmap" && visible) await loadHeatmap();
    updateLegend();
  }

  function syncLayerInput(name, checked) {
    const input = $(`#layer-popover input[data-layer="${name}"]`);
    if (input) input.checked = checked;
  }

  async function loadServiceAreas() {
    const firstLoad = !state.serviceLoaded;
    if (firstLoad) {
      toast("正在计算设施服务范围…");
      try {
        const data = await api("/api/service-areas?band=900");
        state.serviceData = data;
        state.serviceLoaded = true;
      } catch (err) {
        toast(err.message, "error");
        return;
      }
    }
    map.renderServiceAreas(state.serviceData);
    if (firstLoad) {
      setTimeout(
        () => toast("可在顶部设施图层中只保留一个类型，查看单一设施服务范围"),
        900
      );
    }
  }

  async function loadHeatmap() {
    if (!state.heatLoaded) {
      toast("正在生成 15 分钟覆盖热力…");
      try {
        const data = await api("/api/heatmap?band=900");
        state.heatData = data;
        state.heatLoaded = true;
      } catch (err) {
        toast(err.message, "error");
        return;
      }
    }
    map.renderHeatmap(state.heatData);
  }

  async function showHeatmap() {
    if (!state.layers.heatmap) {
      syncLayerInput("heatmap", true);
      await setLayer("heatmap", true);
    }
    toast("已叠加 15 分钟综合覆盖热力图");
  }

  function updateLegend() {
    const box = $("#legend-isos");
    if (state.layers.heatmap) {
      box.innerHTML = `
        <span><i style="background:#cfa88e"></i>0 类</span>
        <span><i style="background:#e7c797"></i>1–2 类</span>
        <span><i style="background:#a9c49a"></i>3 类</span>
        <span><i style="background:#4f8a6c"></i>4 类</span>`;
    } else if (state.layers.service) {
      box.innerHTML = CAT_ORDER.map(
        (c) => `<span><i style="background:${CAT_COLOR[c]}33;border:1px solid ${CAT_COLOR[c]}"></i>${CAT_NAME[c]}</span>`
      ).join("");
    } else {
      box.innerHTML = `
        <span><i style="background:#2F7A5D33;border:1px solid #2F7A5D66"></i>5 分钟</span>
        <span><i style="background:#2F7A5D1f;border:1px solid #2F7A5D44"></i>10 分钟</span>
        <span><i style="background:#2F7A5D10;border:1px solid #2F7A5D33"></i>15 分钟</span>`;
    }
  }

  // ---------------------------------------------------------------
  // Search
  // ---------------------------------------------------------------
  function bindSearchResults() {
    $("#search-results").addEventListener("click", async (e) => {
      const btn = e.target.closest(".search-result");
      if (!btn) return;
      hideSearch();
      $("#search-input").value = "";
      if (btn.dataset.type === "community") {
        await selectCommunity(btn.dataset.id);
      } else if (btn.dataset.type === "facility") {
        const feature = state.mapData.facilities.features.find((f) => f.properties.id === btn.dataset.id);
        if (feature) {
          if (!state.categories.has(feature.properties.category)) {
            state.categories.add(feature.properties.category);
            $$("#hud-cats .hud-cat").forEach((b) =>
              b.classList.toggle("active", state.categories.has(b.dataset.cat))
            );
            map.setCategories(Array.from(state.categories));
          }
          const cid = feature.properties.community_id;
          if (cid && cid !== state.communityId) {
            await selectCommunity(cid, { focus: false });
          }
          setMode("community");
          map.focusFacility(feature.geometry.coordinates[0], feature.geometry.coordinates[1]);
          map.highlightFacility(feature.properties.id);
          openPlaceCard(feature);
        }
      }
    });
  }

  let searchAbort = null;
  async function runSearch(q) {
    if (searchAbort) searchAbort.abort();
    searchAbort = new AbortController();
    try {
      const data = await api(`/api/search?q=${encodeURIComponent(q)}`, { signal: searchAbort.signal });
      renderSearchResults(data.results || []);
    } catch (err) {
      if (err.name !== "AbortError") console.warn(err);
    }
  }

  function renderSearchResults(results) {
    const box = $("#search-results");
    if (!results.length) {
      box.hidden = false;
      box.innerHTML = `<div class="search-empty">没有找到匹配的社区或设施</div>`;
      return;
    }
    box.hidden = false;
    box.innerHTML = results
      .map((r) => {
        const isCommunity = r.type === "community";
        const ic = isCommunity ? "i-pin" : CAT_ICON[r.category] || "i-pin";
        return `
          <button class="search-result" data-type="${r.type}" data-id="${r.id}">
            <span class="sr-icon ${isCommunity ? "" : "facility"}">${icon(ic)}</span>
            <span class="sr-body"><b>${escapeHtml(r.name)}</b><span>${escapeHtml(r.subtitle)}</span></span>
          </button>`;
      })
      .join("");
  }

  function hideSearch() {
    $("#search-results").hidden = true;
  }

  // ---------------------------------------------------------------
  // Place card
  // ---------------------------------------------------------------
  function handleFacilitySelect(feature) {
    if (state.mode === "query" || state.mode === "simulate") return;
    openPlaceCard(feature);
  }

  function openPlaceCard(feature) {
    const p = feature.properties;
    state.placeFeature = feature;
    $("#place-card").hidden = false;
    $("#place-name").textContent = p.name;
    $("#place-cat").textContent = `${p.category_name} · ${p.community_name || ""}`;
    $("#place-address").textContent = p.address || "";
    $("#place-icon").style.setProperty("--c", CAT_COLOR[p.category]);
    $("#place-icon").innerHTML = icon(CAT_ICON[p.category]);
    const row = (state.analysis?.facilities || []).find((f) => f.id === p.id);
    const timeText = row && row.time_min != null ? `${row.time_min.toFixed(1)} 分钟` : "—";
    $("#place-meta").innerHTML = `
      <span>开放时间 <b>${escapeHtml(p.hours || "—")}</b></span>
      <span>步行用时 <b>${timeText}</b></span>
      <span>所属社区 <b>${escapeHtml(p.community_name || "—")}</b></span>`;
    const reportId = p.community_id || state.reportCommunityId;
    $("#place-export").href = reportId ? `/report/${reportId}` : "#";
    $("#place-export").textContent = "查看社区";
  }

  function closePlaceCard() {
    $("#place-card").hidden = true;
    state.placeFeature = null;
    if (map) map.highlightFacility(null);
  }

  // ---------------------------------------------------------------
  // Picking a custom point
  // ---------------------------------------------------------------
  function togglePickMode() {
    if (state.pickMode) {
      cancelPickMode();
      return;
    }
    if (state.mode !== "community") setMode("community");
    state.pickMode = true;
    map.setClickIntent("pick");
    $("#map-hint-pill").hidden = false;
    updatePickButton();
    toast("请在地图上点击任意位置，生成该位置的生活圈");
  }

  function cancelPickMode() {
    state.pickMode = false;
    if (map) map.setClickIntent(state.mode === "simulate" ? "simulate" : null);
    $("#map-hint-pill").hidden = true;
    updatePickButton();
  }

  function updatePickButton() {
    const btn = $("#btn-pick-point");
    btn.classList.toggle("active", state.pickMode);
    btn.innerHTML = state.pickMode
      ? `${icon("i-close")} 取消选点`
      : `${icon("i-target")} 地图选点`;
  }

  async function analyzePoint(lon, lat) {
    cancelPickMode();
    closePlaceCard();
    try {
      const analysis = await api(`/api/analysis?lon=${lon.toFixed(6)}&lat=${lat.toFixed(6)}&band=900`);
      state.analysis = analysis;
      state.communityId = null;
      state.reportCommunityId = analysis.nearest_community?.id || null;
      if (state.mode !== "community") setMode("community");
      map.setActiveCommunity(null);
      renderCommunity(analysis);
      map.renderAnalysis(analysis);
      map.fitToAnalysis(analysis);
      const url = new URL(location.href);
      url.searchParams.delete("community");
      url.searchParams.set("point", `${lon.toFixed(6)},${lat.toFixed(6)}`);
      history.replaceState({}, "", url);
      toast(`已生成自定义位置生活圈（综合指数 ${analysis.score.toFixed(1)}）`);
    } catch (err) {
      toast(err.message || "位置分析失败", "error");
      updatePickButton();
    }
  }

  function handleMapClick(lonlat, intent) {
    if (intent === "pick") {
      analyzePoint(lonlat[0], lonlat[1]);
      return;
    }
    if (intent === "simulate" || state.mode === "simulate") {
      state.simCandidate = lonlat;
      runSimulation(lonlat[0], lonlat[1]);
    }
  }

  // ---------------------------------------------------------------
  // Query tools & spatial query
  // ---------------------------------------------------------------
  function bindQueryUI() {
    $$(".tool-card[data-tool]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tool = state.queryTool === btn.dataset.tool ? null : btn.dataset.tool;
        setQueryTool(tool);
      });
    });
    $$("#map-toolrail button[data-tool]").forEach((btn) => {
      btn.addEventListener("click", () => {
        const tool = state.queryTool === btn.dataset.tool ? null : btn.dataset.tool;
        setQueryTool(tool);
      });
    });
    $("#map-toolrail button[data-action='clear']").addEventListener("click", clearQueryAll);
    $("#btn-query-finish").addEventListener("click", () => map.finishQuery());
    $("#btn-query-clear").addEventListener("click", clearQueryAll);
    $("#btn-query-reset").addEventListener("click", () => {
      clearQueryAll();
      setQueryTool("rect");
    });
    $("#btn-query-export").addEventListener("click", exportQueryResult);
    $$("#query-categories .filter-chip").forEach((btn) => {
      btn.addEventListener("click", () => {
        const cat = btn.dataset.cat;
        if (state.queryCategories.has(cat)) state.queryCategories.delete(cat);
        else state.queryCategories.add(cat);
        btn.classList.toggle("active", state.queryCategories.has(cat));
        if (state.queryGeometry) runQuery(state.queryGeometry);
      });
    });
    const radius = $("#radius-slider");
    const initialPct = ((radius.value - radius.min) / (radius.max - radius.min)) * 100;
    radius.style.background = `linear-gradient(90deg,var(--green) 0 ${initialPct}%,#ddd4c4 ${initialPct}% 100%)`;
    radius.addEventListener("input", () => {
      $("#radius-value").textContent = radius.value;
      map.setRadius(Number(radius.value));
      const pct = ((radius.value - radius.min) / (radius.max - radius.min)) * 100;
      radius.style.background = `linear-gradient(90deg,var(--green) 0 ${pct}%,#ddd4c4 ${pct}% 100%)`;
    });
  }

  function setQueryTool(tool) {
    if (state.mode !== "query") setMode("query");
    state.queryTool = tool;
    $$(".tool-card[data-tool]").forEach((btn) =>
      btn.classList.toggle("active", btn.dataset.tool === tool)
    );
    $$("#map-toolrail button[data-tool]").forEach((btn) =>
      btn.classList.toggle("active", btn.dataset.tool === tool)
    );
    $("#radius-row").hidden = tool !== "circle";
    $("#btn-query-finish").disabled = tool !== "polygon";
    map.setQueryTool(tool);
    if (tool) {
      $("#query-hint").innerHTML = `${icon("i-info")}<span>${queryHint(tool)}</span>`;
    } else {
      $("#query-hint").innerHTML = `${icon("i-info")}<span>选择上方工具，在地图上绘制查询范围。双击或点击“完成绘制”结束多边形。</span>`;
    }
  }

  function queryHint(tool) {
    if (tool === "rect") return "按住鼠标左键拖拽出矩形范围，松开后自动执行空间查询。";
    if (tool === "polygon") return "在地图上逐点单击绘制多边形，双击或点击“完成绘制”结束并查询。";
    return "在地图上单击圆心，按当前缓冲半径生成圆形范围并自动查询。";
  }

  async function handleQueryComplete(geom) {
    state.queryGeometry = geom;
    state.queryTool = null;
    $$(".tool-card[data-tool]").forEach((btn) => btn.classList.remove("active"));
    $$("#map-toolrail button[data-tool]").forEach((btn) => btn.classList.remove("active"));
    $("#btn-query-finish").disabled = true;
    await runQuery(geom);
  }

  async function runQuery(geom) {
    const cats = Array.from(state.queryCategories);
    if (!cats.length) {
      toast("请至少选择一种设施类型", "error");
      return;
    }
    $("#query-empty").hidden = true;
    $("#query-result").hidden = false;
    $("#query-list").innerHTML = `<div class="empty-state" style="padding:16px"><div class="spinner" style="margin:0 auto 8px;width:22px;height:22px"></div><span>正在执行空间查询…</span></div>`;
    try {
      const cid = state.analysis?.community?.id || null;
      const data = await api("/api/spatial-query", {
        method: "POST",
        body: { geometry: geom, categories: cats, community_id: cid },
      });
      state.queryResult = data;
      renderQueryResult(data);
    } catch (err) {
      toast(err.message || "空间查询失败", "error");
      $("#query-list").innerHTML = "";
    }
  }

  function renderQueryResult(data) {
    $("#q-area").textContent = data.area_ha.toFixed(2);
    $("#q-pop").textContent = formatInt(data.population);
    $("#q-total").textContent = data.total;
    $("#q-from").textContent = data.from_community ? `步行时间相对 ${data.from_community}` : "空间范围统计";
    $("#q-cat-row").innerHTML = CAT_ORDER.map((cat) => {
      const c = data.by_category[cat];
      return `<div class="q-cat" style="--c:${c.color}"><b>${c.count}</b><span>${c.name}</span></div>`;
    }).join("");
    const list = $("#query-list");
    if (!data.facilities.length) {
      list.innerHTML = `<div class="empty-state" style="padding:18px 8px"><b>范围内没有匹配设施</b><span>尝试扩大范围或勾选更多设施类型</span></div>`;
      return;
    }
    list.innerHTML = data.facilities
      .map((f) => {
        const walk = f.walk_minutes != null ? `${f.walk_minutes.toFixed(1)}′<small>步行</small>` : "—";
        return `
          <button class="result-row" style="--c:${CAT_COLOR[f.category]}" data-id="${f.id}">
            <span class="r-icon">${icon(CAT_ICON[f.category])}</span>
            <span>
              <span class="r-name">${escapeHtml(f.name)}</span>
              <span class="r-addr">${escapeHtml(f.address)}</span>
            </span>
            <span class="r-time">${walk}</span>
          </button>`;
      })
      .join("");
    $$(".result-row", list).forEach((row) => {
      row.addEventListener("click", () => {
        const f = state.mapData.facilities.features.find((x) => x.properties.id === row.dataset.id);
        if (f) {
          map.focusFacility(f.geometry.coordinates[0], f.geometry.coordinates[1]);
          map.highlightFacility(f.properties.id);
          openPlaceCard(f);
        }
      });
    });
  }

  function clearQueryAll() {
    map.clearQuery();
    state.queryTool = null;
    state.queryGeometry = null;
    state.queryResult = null;
    $("#query-result").hidden = true;
    $("#query-empty").hidden = false;
    $("#query-list").innerHTML = "";
    $("#btn-query-finish").disabled = true;
    $$(".tool-card[data-tool]").forEach((btn) => btn.classList.remove("active"));
    $$("#map-toolrail button[data-tool]").forEach((btn) => btn.classList.remove("active"));
    $("#query-hint").innerHTML = `${icon("i-info")}<span>选择上方工具，在地图上绘制查询范围。双击或点击“完成绘制”结束多边形。</span>`;
  }

  function exportQueryResult() {
    if (!state.queryResult) {
      toast("暂无可导出的查询结果", "error");
      return;
    }
    const features = state.queryResult.facilities.map((f) => ({
      type: "Feature",
      properties: {
        id: f.id,
        name: f.name,
        category: f.category,
        category_name: f.category_name,
        address: f.address,
        walk_minutes: f.walk_minutes ?? null,
      },
      geometry: { type: "Point", coordinates: [f.lon, f.lat] },
    }));
    const data = {
      type: "FeatureCollection",
      name: "生活圈空间查询结果",
      query_geometry: state.queryGeometry,
      summary: {
        area_ha: state.queryResult.area_ha,
        population: state.queryResult.population,
        facility_count: state.queryResult.total,
      },
      features,
    };
    downloadJSON(data, "spatial_query_result.geojson");
    toast("查询结果已导出为 GeoJSON");
  }

  // ---------------------------------------------------------------
  // Simulation
  // ---------------------------------------------------------------
  function bindSimulationUI() {
    $$(".sim-cat").forEach((btn) => {
      btn.addEventListener("click", () => setSimCategory(btn.dataset.cat));
    });
    $("#btn-sim-repick").addEventListener("click", () => {
      state.simResult = null;
      state.simCandidate = null;
      $("#sim-result").hidden = true;
      $("#sim-pick-card").hidden = false;
      map.clearSimulation();
      map.setClickIntent("simulate");
      toast("请在地图上点击新的拟选址位置");
    });
    $("#btn-suggest-site").addEventListener("click", suggestSite);
  }

  function setSimCategory(cat) {
    state.simCategory = cat;
    $$(".sim-cat").forEach((btn) => btn.classList.toggle("active", btn.dataset.cat === cat));
    if (state.simCandidate) {
      runSimulation(state.simCandidate[0], state.simCandidate[1]);
    }
  }

  async function runSimulation(lon, lat) {
    state.simCandidate = [lon, lat];
    const pick = $("#sim-pick-card");
    const old = pick.innerHTML;
    pick.innerHTML = `<div class="spinner" style="width:22px;height:22px;margin:4px 8px"></div><div><b>正在模拟新增设施效益…</b><span>沿步行网络重新计算覆盖人口</span></div>`;
    try {
      const data = await api("/api/simulate", {
        method: "POST",
        body: { category: state.simCategory, lon, lat, band: 900 },
      });
      state.simResult = data;
      renderSimulation(data);
      map.renderSimulation(data);
      pick.innerHTML = old;
      $("#sim-pick-card").hidden = true;
      $("#sim-result").hidden = false;
      const targetScale = Math.max(map.scale, map.fitScale * 1.22);
      map.flyTo(lon, lat, targetScale);
      toast(`模拟完成：覆盖率提升 ${data.delta_pp.toFixed(2)} 个百分点`);
    } catch (err) {
      pick.innerHTML = old;
      toast(err.message || "模拟失败", "error");
    }
  }

  function renderSimulation(data) {
    const loc = data.candidate;
    $("#sim-location span").textContent = `${loc.lon.toFixed(5)}, ${loc.lat.toFixed(5)} · ${data.nearest_community?.name || "示范片区"}`;
    $("#sim-before").textContent = data.before.coverage.toFixed(1);
    $("#sim-after").textContent = data.after.coverage.toFixed(1);
    const delta = data.delta_pp;
    $("#sim-delta").textContent = `${delta >= 0 ? "+" : ""}${delta.toFixed(2)} pp`;
    $("#sim-newpop").textContent = formatInt(data.newly_covered_population);
    $("#sim-newcells").textContent = data.newly_covered_cells;
    $("#sim-count").textContent = data.after.count;
    const affected = data.affected_communities || [];
    $("#sim-affected").innerHTML = affected.length
      ? affected
          .slice(0, 5)
          .map(
            (a) => `<div class="affected-row"><span><b>${escapeHtml(a.name)}</b></span><span>新增覆盖人口 <b>${formatInt(a.newly_covered_population)}</b></span></div>`
          )
          .join("")
      : `<div class="gap-empty">该位置未带来明显的新增覆盖</div>`;
  }

  async function suggestSite() {
    const btn = $("#btn-suggest-site");
    const old = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner" style="width:11px;height:11px;border-width:1.5px"></span> 计算中`;
    try {
      const data = await api(`/api/suggest-site?category=${state.simCategory}&band=900`);
      state.simCandidate = [data.candidate.lon, data.candidate.lat];
      await runSimulation(data.candidate.lon, data.candidate.lat);
      toast(data.message);
    } catch (err) {
      toast(err.message || "智能推荐失败", "error");
    } finally {
      btn.disabled = false;
      btn.innerHTML = old;
    }
  }

  // ---------------------------------------------------------------
  // Map controls
  // ---------------------------------------------------------------
  function locateCurrent() {
    if (state.analysis?.community) {
      map.fitToAnalysis(state.analysis);
    } else if (state.analysis?.origin) {
      map.flyTo(state.analysis.origin.lon, state.analysis.origin.lat, map.fitScale * 2.4);
    } else {
      map.fitAll();
    }
  }

  function toggleFullscreen() {
    const area = $("#map-area");
    if (!document.fullscreenElement) {
      area.requestFullscreen?.().catch(() => toast("当前浏览器不支持全屏", "error"));
    } else {
      document.exitFullscreen?.();
    }
  }

  // ---------------------------------------------------------------
  // Utilities
  // ---------------------------------------------------------------
  function toast(message, type) {
    if (!message) return;
    const stack = $("#toast-stack");
    const el = document.createElement("div");
    el.className = `toast ${type === "error" ? "error" : ""}`;
    el.innerHTML = `${icon(type === "error" ? "i-info" : "i-check")}<span>${escapeHtml(message)}</span>`;
    stack.appendChild(el);
    setTimeout(() => {
      el.style.opacity = "0";
      el.style.transform = "translateY(5px)";
      el.style.transition = ".25s";
      setTimeout(() => el.remove(), 280);
    }, 3600);
  }

  function formatInt(n) {
    if (n == null || isNaN(n)) return "—";
    return Number(n).toLocaleString("zh-CN");
  }

  function clamp(n) {
    return Math.max(0, Math.min(100, Number(n) || 0)).toFixed(2);
  }

  function escapeHtml(str) {
    return String(str == null ? "" : str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;")
      .replace(/'/g, "&#039;");
  }

  function downloadJSON(obj, filename) {
    const blob = new Blob([JSON.stringify(obj, null, 2)], { type: "application/geo+json;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
})();
