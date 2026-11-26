/* =========================================================
   LifeCircleMap — 无依赖的离线 Web GIS 渲染与交互引擎
   投影：局部等距圆柱（米制世界坐标） / 交互：SVG + HTML overlay
   ========================================================= */
(function () {
  "use strict";

  const CATEGORY_ICON = {
    market: "i-market",
    pharmacy: "i-pharmacy",
    park: "i-park",
    school: "i-school",
  };

  const easeInOutCubic = (t) =>
    t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;

  function svgIcon(name, cls = "icon") {
    return `<svg class="${cls}"><use href="#${name}"/></svg>`;
  }

  function pathFromRing(ring) {
    if (!ring || !ring.length) return "";
    let d = `M${ring[0][0].toFixed(2)},${ring[0][1].toFixed(2)}`;
    for (let i = 1; i < ring.length; i++) {
      d += `L${ring[i][0].toFixed(2)},${ring[i][1].toFixed(2)}`;
    }
    return d + "Z";
  }

  function polygonCentroid(ring) {
    let twiceArea = 0;
    let cx = 0;
    let cy = 0;
    for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
      const x0 = ring[j][0];
      const y0 = ring[j][1];
      const x1 = ring[i][0];
      const y1 = ring[i][1];
      const f = x0 * y1 - x1 * y0;
      twiceArea += f;
      cx += (x0 + x1) * f;
      cy += (y0 + y1) * f;
    }
    if (Math.abs(twiceArea) < 1e-6) {
      const xs = ring.map((p) => p[0]);
      const ys = ring.map((p) => p[1]);
      return [(Math.min(...xs) + Math.max(...xs)) / 2, (Math.min(...ys) + Math.max(...ys)) / 2];
    }
    return [cx / (3 * twiceArea), cy / (3 * twiceArea)];
  }

  class LifeCircleMap {
    constructor(container, callbacks) {
      this.container = container;
      this.mapEl = container.querySelector("#map");
      this.svg = container.querySelector("#map-svg");
      this.world = container.querySelector("#world");
      this.markerLayer = container.querySelector("#marker-layer");
      this.labelLayer = container.querySelector("#label-layer");
      this.callbacks = callbacks || {};
      this.data = null;
      this.scale = 1;
      this.tx = 0;
      this.ty = 0;
      this.fitScale = 1;
      this.worldW = 1000;
      this.worldH = 1000;
      this.activeCommunity = null;
      this.activeCategories = new Set(["market", "pharmacy", "park", "school"]);
      this.layers = {
        facilities: true,
        communities: true,
        isochrone: true,
        service: false,
        heatmap: false,
        buildings: true,
        labels: true,
      };
      this.band = 900;
      this.mode = "community";
      this.clickIntent = null;
      this.queryTool = null;
      this.queryRadius = 300;
      this.draw = { start: null, points: [], drafting: false };
      this.markers = [];
      this.labels = [];
      this.normalMarkers = [];
      this.isoMarkers = [];
      this.originMarker = null;
      this.simMarker = null;
      this.activeFacility = null;
      this._suppressClick = false;
      this._dragMoved = false;
      this._pointer = null;
      this._animation = null;
      this._lastHover = 0;

      this._bindEvents();
      this._createTooltip();
      this.resizeObserver = new ResizeObserver(() => this._onResize());
      this.resizeObserver.observe(this.mapEl);
      this._onResize();
    }

    // ----------------------------------------------------------------
    // Data + projection
    // ----------------------------------------------------------------
    setData(data) {
      this.data = data;
      this.meta = data.meta;
      const [[w, s], [e, n]] = data.meta.bounds;
      this.bounds = { w, s, e, n };
      this.midLat = (s + n) / 2;
      this.mPerDegLon = 111320 * Math.cos((this.midLat * Math.PI) / 180);
      this.mPerDegLat = 111132;
      this.worldW = (e - w) * this.mPerDegLon;
      this.worldH = (n - s) * this.mPerDegLat;
      this.categories = data.meta.categories;
      this._renderBase();
      this._buildMarkers();
      this._buildLabels();
      this._applyLayerVisibility();
      requestAnimationFrame(() => this.fitAll(false));
    }

    lonToWorld(lon, lat) {
      return [
        (lon - this.bounds.w) * this.mPerDegLon,
        (this.bounds.n - lat) * this.mPerDegLat,
      ];
    }

    worldToLonLat(x, y) {
      return [
        this.bounds.w + x / this.mPerDegLon,
        this.bounds.n - y / this.mPerDegLat,
      ];
    }

    screenToWorld(sx, sy) {
      return [(sx - this.tx) / this.scale, (sy - this.ty) / this.scale];
    }

    screenToLonLat(sx, sy) {
      const [x, y] = this.screenToWorld(sx, sy);
      return this.worldToLonLat(x, y);
    }

    worldToScreen(x, y) {
      return [x * this.scale + this.tx, y * this.scale + this.ty];
    }

    _geomPath(geom) {
      if (!geom) return "";
      if (geom.type === "Polygon") {
        return this._polygonPath(geom.coordinates);
      }
      if (geom.type === "MultiPolygon") {
        return geom.coordinates.map((p) => this._polygonPath(p)).join(" ");
      }
      if (geom.type === "LineString") {
        return this._linePath(geom.coordinates);
      }
      if (geom.type === "MultiLineString") {
        return geom.coordinates.map((l) => this._linePath(l)).join(" ");
      }
      return "";
    }

    _polygonPath(rings) {
      return rings.map((ring) => this._linePath(ring) + "Z").join(" ");
    }

    _linePath(coords) {
      if (!coords || !coords.length) return "";
      let d = "";
      for (let i = 0; i < coords.length; i++) {
        const p = this.lonToWorld(coords[i][0], coords[i][1]);
        d += (i === 0 ? "M" : "L") + p[0].toFixed(2) + "," + p[1].toFixed(2);
      }
      return d;
    }

    _bboxOfGeom(geom) {
      let minX = Infinity;
      let minY = Infinity;
      let maxX = -Infinity;
      let maxY = -Infinity;
      const walk = (coords) => {
        if (typeof coords[0] === "number") {
          const [x, y] = this.lonToWorld(coords[0], coords[1]);
          minX = Math.min(minX, x);
          minY = Math.min(minY, y);
          maxX = Math.max(maxX, x);
          maxY = Math.max(maxY, y);
          return;
        }
        coords.forEach(walk);
      };
      walk(geom.coordinates);
      return [minX, minY, maxX, maxY];
    }

    // ----------------------------------------------------------------
    // Base rendering
    // ----------------------------------------------------------------
    _renderBase() {
      const district = this.data.district;
      const dPath = this._geomPath(district.geometry);
      this.container.querySelector("#district-shape").setAttribute("d", dPath);
      const shadow = this.container.querySelector("#district-shadow");
      shadow.setAttribute("d", dPath);

      // Blocks by land use
      const blockGroups = { residential: [], commercial: [], public: [], courtyard: [] };
      this.data.blocks.features.forEach((f) => {
        const lu = f.properties.landuse in blockGroups ? f.properties.landuse : "residential";
        blockGroups[lu].push(this._geomPath(f.geometry));
      });
      const blockLayer = this.container.querySelector("#layer-blocks");
      blockLayer.innerHTML = Object.entries(blockGroups)
        .map(
          ([lu, paths]) =>
            `<path class="block ${lu}" d="${paths.join(" ")}" fill-rule="evenodd"/>`
        )
        .join("");

      // Buildings
      const bldLayer = this.container.querySelector("#layer-buildings");
      const resB = [];
      const comB = [];
      this.data.buildings.features.forEach((f) => {
        (f.properties.landuse === "commercial" ? comB : resB).push(this._geomPath(f.geometry));
      });
      bldLayer.innerHTML = `<path class="building" d="${resB.join(" ")}"/><path class="building commercial" d="${comB.join(" ")}"/>`;

      // Parks + water
      const parkLayer = this.container.querySelector("#layer-parks");
      const parkD = this.data.parks.features.map((f) => this._geomPath(f.geometry)).join(" ");
      parkLayer.innerHTML = `<path class="park-shape" d="${parkD}" fill-rule="evenodd"/><path d="${parkD}" fill="url(#hatch-park)" fill-rule="evenodd" opacity=".8"/>`;
      const waterLayer = this.container.querySelector("#layer-water");
      waterLayer.innerHTML = this.data.water.features
        .map((f) => `<path class="water-shape" d="${this._geomPath(f.geometry)}" fill-rule="evenodd"/>`)
        .join("");

      // Roads: casing then fill, grouped by class
      const kinds = ["primary", "secondary", "local"];
      const casingLayer = this.container.querySelector("#layer-roads-casing");
      const roadLayer = this.container.querySelector("#layer-roads");
      casingLayer.innerHTML = "";
      roadLayer.innerHTML = "";
      kinds.forEach((kind) => {
        const features = this.data.roads.features.filter((f) => f.properties.kind === kind);
        if (!features.length) return;
        const d = features.map((f) => this._geomPath(f.geometry)).join(" ");
        const width = this._roadWidth(kind);
        const casing = document.createElementNS("http://www.w3.org/2000/svg", "path");
        casing.setAttribute("class", `road-casing ${kind}`);
        casing.setAttribute("d", d);
        casing.setAttribute("stroke-width", String(width + (kind === "primary" ? 3.2 : 2.2)));
        casingLayer.appendChild(casing);
        const fill = document.createElementNS("http://www.w3.org/2000/svg", "path");
        fill.setAttribute("class", `road-fill ${kind}`);
        fill.setAttribute("d", d);
        fill.setAttribute("stroke-width", String(width));
        roadLayer.appendChild(fill);
      });
      const pathLayer = this.container.querySelector("#layer-paths");
      pathLayer.innerHTML = this.data.paths.features
        .map((f) => `<path class="path-line" d="${this._geomPath(f.geometry)}"/>`)
        .join("");

      // Community outlines
      const commLayer = this.container.querySelector("#layer-communities");
      commLayer.innerHTML = this.data.communities.features
        .map((f) => {
          const id = f.properties.id;
          return `<path class="community-shape" data-community="${id}" d="${this._geomPath(f.geometry)}" fill-rule="evenodd"><title>${f.properties.name}</title></path>`;
        })
        .join("");
      commLayer.querySelectorAll(".community-shape").forEach((el) => {
        el.addEventListener("click", (e) => {
          e.stopPropagation();
          if (this._suppressClick) return;
          const id = el.dataset.community;
          this.setActiveCommunity(id);
          if (this.callbacks.onCommunitySelect) this.callbacks.onCommunitySelect(id);
        });
      });
    }

    _roadWidth(kind) {
      if (kind === "primary") return 22;
      if (kind === "secondary") return 14;
      return 7;
    }

    // ----------------------------------------------------------------
    // Markers + labels
    // ----------------------------------------------------------------
    _buildMarkers() {
      this.markerLayer.innerHTML = "";
      this.markers = [];

      this.data.facilities.features.forEach((f) => {
        const p = f.properties;
        const [lon, lat] = f.geometry.coordinates;
        const el = document.createElement("button");
        el.className = `poi-marker ${p.category}`;
        el.dataset.id = p.id;
        el.dataset.cat = p.category;
        el.style.setProperty("--c", this.categories[p.category].color);
        el.innerHTML = svgIcon(CATEGORY_ICON[p.category]);
        el.setAttribute("aria-label", `${p.category_name}：${p.name}`);
        el.addEventListener("click", (e) => {
          e.stopPropagation();
          if (this.queryTool) return;
          this.highlightFacility(p.id);
          if (this.callbacks.onFacilitySelect) this.callbacks.onFacilitySelect(f);
        });
        el.addEventListener("mouseenter", (e) => {
          this._showTooltip(
            `<b>${p.name}</b><span>${p.category_name} · ${p.address}</span>`,
            e.clientX,
            e.clientY
          );
        });
        el.addEventListener("mousemove", (e) => this._moveTooltip(e.clientX, e.clientY));
        el.addEventListener("mouseleave", () => this._hideTooltip());
        this.markerLayer.appendChild(el);
        this.markers.push({ el, lon, lat, type: "facility", category: p.category, id: p.id });
      });

      this.data.communities.features.forEach((f) => {
        const p = f.properties;
        const [lon, lat] = p.center || p.label;
        const el = document.createElement("button");
        el.className = "community-marker";
        el.dataset.id = p.id;
        el.innerHTML = `<span class="cm-dot"></span><span class="cm-name">${p.name}</span><span class="cm-score">${p.score ?? "--"}</span>`;
        el.addEventListener("click", (e) => {
          e.stopPropagation();
          if (this.queryTool) return;
          this.setActiveCommunity(p.id);
          if (this.callbacks.onCommunitySelect) this.callbacks.onCommunitySelect(p.id);
        });
        el.addEventListener("mouseenter", (e) => {
          this._showTooltip(
            `<b>${p.name}</b><span>综合可达指数 ${p.score ?? "--"} · 覆盖率 ${p.coverage ?? "--"}%</span>`,
            e.clientX,
            e.clientY
          );
        });
        el.addEventListener("mousemove", (e) => this._moveTooltip(e.clientX, e.clientY));
        el.addEventListener("mouseleave", () => this._hideTooltip());
        this.markerLayer.appendChild(el);
        this.markers.push({ el, lon, lat, type: "community", id: p.id });
      });
      this._updateOverlayPositions();
    }

    _buildLabels() {
      this.labelLayer.innerHTML = "";
      this.labels = [];
      const meta = this.meta;
      (this.data.labels || []).forEach((label) => {
        if (label.type === "road") {
          const [lon, lat] = label.x;
          const el = document.createElement("div");
          const cls =
            label.kind === "primary" ? "primary" : label.kind === "local" ? "local" : "";
          el.className = `road-label ${cls}`;
          el.textContent = label.text;
          let rot = -label.angle;
          while (rot > 90) rot -= 180;
          while (rot < -90) rot += 180;
          el.dataset.rot = String(rot);
          el.dataset.kind = label.kind;
          this.labelLayer.appendChild(el);
          this.labels.push({ el, lon, lat, type: "road", kind: label.kind, rot });
        } else if (label.type === "water") {
          const [lon, lat] = label.x;
          const el = document.createElement("div");
          el.className = "water-label";
          el.textContent = label.text;
          this.labelLayer.appendChild(el);
          this.labels.push({ el, lon, lat, type: "water" });
        } else if (label.type === "park") {
          const [lon, lat] = label.x;
          const el = document.createElement("div");
          el.className = "park-label";
          el.textContent = label.text;
          this.labelLayer.appendChild(el);
          this.labels.push({ el, lon, lat, type: "park" });
        }
      });
      this._updateOverlayPositions();
    }

    _updateOverlayPositions() {
      if (!this.data) return;
      const rect = this.mapEl.getBoundingClientRect();
      this.markers.forEach((m) => {
        const [x, y] = this.worldToScreen(...this.lonToWorld(m.lon, m.lat));
        if (x < -80 || y < -80 || x > rect.width + 80 || y > rect.height + 80) {
          m.el.style.display = "none";
          return;
        }
        m.el.style.display = "";
        if (m.type === "facility") {
          m.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -50%)`;
        } else {
          m.el.style.transform = `translate(${x}px, ${y}px) translate(-9px, -50%)`;
        }
      });
      this.labels.forEach((l) => {
        const [x, y] = this.worldToScreen(...this.lonToWorld(l.lon, l.lat));
        const visible = x > -120 && y > -60 && x < rect.width + 120 && y < rect.height + 60;
        l.el.style.display = visible ? "" : "none";
        if (!visible) return;
        if (l.type === "road") {
          l.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -50%) rotate(${l.rot}deg)`;
          const dim = l.kind === "local" && this.scale < this.fitScale * 1.25;
          l.el.classList.toggle("dim", dim);
        } else {
          l.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -50%)`;
        }
      });
      this.isoMarkers.forEach((m) => {
        const [x, y] = this.worldToScreen(...this.lonToWorld(m.lon, m.lat));
        m.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -50%)`;
      });
      if (this.originMarker) {
        const [x, y] = this.worldToScreen(
          ...this.lonToWorld(this.originMarker.lon, this.originMarker.lat)
        );
        this.originMarker.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -50%)`;
      }
      if (this.simMarker) {
        const [x, y] = this.worldToScreen(...this.lonToWorld(this.simMarker.lon, this.simMarker.lat));
        this.simMarker.el.style.transform = `translate(${x}px, ${y}px) translate(-50%, -100%)`;
      }
    }

    // ----------------------------------------------------------------
    // Transform + zoom
    // ----------------------------------------------------------------
    _applyTransform() {
      this.world.setAttribute(
        "transform",
        `translate(${this.tx.toFixed(2)} ${this.ty.toFixed(2)}) scale(${this.scale.toFixed(4)})`
      );
      this._updateOverlayPositions();
      this._updateScaleBar();
      this.container.classList.toggle("zoom-far", this.scale < this.fitScale * 1.2);
      if (this.callbacks.onViewChange) {
        this.callbacks.onViewChange({ scale: this.scale, tx: this.tx, ty: this.ty });
      }
    }

    fitAll(animate = true) {
      if (!this.data) return;
      this._hasFit = true;
      const rect = this.mapEl.getBoundingClientRect();
      const padX = Math.max(55, rect.width * 0.055);
      const padY = Math.max(55, rect.height * 0.07);
      const scale = Math.min(
        (rect.width - padX * 2) / this.worldW,
        (rect.height - padY * 2) / this.worldH
      );
      this.fitScale = scale;
      const target = {
        scale,
        tx: (rect.width - this.worldW * scale) / 2,
        ty: (rect.height - this.worldH * scale) / 2,
      };
      if (animate) this._animateTo(target);
      else {
        Object.assign(this, target);
        this._applyTransform();
      }
    }

    zoomBy(factor, center) {
      const rect = this.mapEl.getBoundingClientRect();
      const cx = center ? center[0] : rect.width / 2;
      const cy = center ? center[1] : rect.height / 2;
      const minScale = this.fitScale * 0.8;
      const maxScale = this.fitScale * 9;
      const next = Math.max(minScale, Math.min(maxScale, this.scale * factor));
      const k = next / this.scale;
      this.scale = next;
      this.tx = cx - (cx - this.tx) * k;
      this.ty = cy - (cy - this.ty) * k;
      this._stopAnimation();
      this._applyTransform();
    }

    flyTo(lon, lat, targetScale, animate = true) {
      const rect = this.mapEl.getBoundingClientRect();
      const [x, y] = this.lonToWorld(lon, lat);
      const scale = Math.max(this.fitScale * 0.9, Math.min(this.fitScale * 8, targetScale || this.scale));
      const target = {
        scale,
        tx: rect.width / 2 - x * scale,
        ty: rect.height / 2 - y * scale,
      };
      if (animate) this._animateTo(target);
      else {
        Object.assign(this, target);
        this._applyTransform();
      }
    }

    fitCommunity(id, animate = true) {
      const feature = this.data.communities.features.find((f) => f.properties.id === id);
      if (!feature) return;
      const rect = this.mapEl.getBoundingClientRect();
      const [minX, minY, maxX, maxY] = this._bboxOfGeom(feature.geometry);
      const pad = 95;
      const w = Math.max(1, maxX - minX);
      const h = Math.max(1, maxY - minY);
      const scale = Math.max(
        this.fitScale * 0.9,
        Math.min(this.fitScale * 3.2, (rect.width - pad * 2) / w, (rect.height - pad * 2) / h)
      );
      const target = {
        scale,
        tx: rect.width / 2 - ((minX + maxX) / 2) * scale,
        ty: rect.height / 2 - ((minY + maxY) / 2) * scale,
      };
      if (animate) this._animateTo(target);
      else {
        Object.assign(this, target);
        this._applyTransform();
      }
    }

    fitToAnalysis(analysis) {
      if (!analysis || !analysis.isochrones) return;
      const iso = analysis.isochrones.find((i) => i.band === 900) || analysis.isochrones[0];
      if (!iso) return;
      const [minX, minY, maxX, maxY] = this._bboxOfGeom(iso.geometry);
      const rect = this.mapEl.getBoundingClientRect();
      const pad = 90;
      const w = Math.max(1, maxX - minX);
      const h = Math.max(1, maxY - minY);
      const scale = Math.max(
        this.fitScale * 0.92,
        Math.min(this.fitScale * 2.1, (rect.width - pad * 2) / w, (rect.height - pad * 2) / h)
      );
      const target = {
        scale,
        tx: rect.width / 2 - ((minX + maxX) / 2) * scale,
        ty: rect.height / 2 - ((minY + maxY) / 2) * scale,
      };
      this._animateTo(target);
    }

    _animateTo(target) {
      this._stopAnimation();
      const from = { scale: this.scale, tx: this.tx, ty: this.ty };
      const start = performance.now();
      const duration = 560;
      const step = (now) => {
        const t = Math.min(1, (now - start) / duration);
        const e = easeInOutCubic(t);
        this.scale = from.scale + (target.scale - from.scale) * e;
        this.tx = from.tx + (target.tx - from.tx) * e;
        this.ty = from.ty + (target.ty - from.ty) * e;
        this._applyTransform();
        if (t < 1) this._animation = requestAnimationFrame(step);
        else this._animation = null;
      };
      this._animation = requestAnimationFrame(step);
    }

    _stopAnimation() {
      if (this._animation) {
        cancelAnimationFrame(this._animation);
        this._animation = null;
      }
    }

    _onResize() {
      if (!this.data) return;
      const prevFit = this.fitScale;
      if (!this._hasFit) {
        this._hasFit = true;
        this.fitAll(false);
        return;
      }
      // 保持视图中心，按比例修正缩放
      const rect = this.mapEl.getBoundingClientRect();
      if (rect.width < 300 || rect.height < 200) return;
      if (Math.abs(prevFit - this.fitScale) < 0.0001 && this._lastW === rect.width && this._lastH === rect.height) {
        this._updateOverlayPositions();
        return;
      }
      this._lastW = rect.width;
      this._lastH = rect.height;
      this._updateOverlayPositions();
    }

    _updateScaleBar() {
      const choices = [50, 100, 200, 300, 500, 1000, 2000];
      let best = 200;
      for (const c of choices) {
        if (c * this.scale >= 54 && c * this.scale <= 122) {
          best = c;
          break;
        }
        if (c * this.scale < 54) best = c;
      }
      const px = Math.max(28, Math.min(140, best * this.scale));
      const line = this.container.querySelector("#scale-line");
      const label = this.container.querySelector("#scale-label");
      if (line) line.style.width = px.toFixed(0) + "px";
      if (label) label.textContent = best >= 1000 ? best / 1000 + " km" : best + " m";
    }

    // ----------------------------------------------------------------
    // Interaction
    // ----------------------------------------------------------------
    _bindEvents() {
      const svg = this.svg;
      svg.addEventListener("pointerdown", (e) => this._onPointerDown(e));
      svg.addEventListener("pointermove", (e) => this._onPointerMove(e));
      svg.addEventListener("pointerup", (e) => this._onPointerUp(e));
      svg.addEventListener("pointercancel", () => this._cancelPointer());
      svg.addEventListener("pointerleave", () => {
        if (!this._pointer) this._hideTooltip();
      });
      svg.addEventListener("wheel", (e) => {
        e.preventDefault();
        const rect = this.mapEl.getBoundingClientRect();
        const factor = e.deltaY < 0 ? 1.18 : 1 / 1.18;
        this.zoomBy(factor, [e.clientX - rect.left, e.clientY - rect.top]);
      }, { passive: false });
      svg.addEventListener("dblclick", (e) => {
        if (this.queryTool === "polygon") {
          e.preventDefault();
          this.finishQuery();
        } else if (!this.queryTool) {
          const rect = this.mapEl.getBoundingClientRect();
          this.zoomBy(1.55, [e.clientX - rect.left, e.clientY - rect.top]);
        }
      });
      svg.addEventListener("click", (e) => {
        if (this._suppressClick || this._dragMoved) return;
        if (e.target.closest && e.target.closest(".community-shape")) return;
        const rect = this.mapEl.getBoundingClientRect();
        const lonlat = this.screenToLonLat(e.clientX - rect.left, e.clientY - rect.top);
        this._handleClick(lonlat);
      });
      svg.addEventListener("mousemove", (e) => {
        const now = performance.now();
        if (now - this._lastHover < 40) return;
        this._lastHover = now;
        const rect = this.mapEl.getBoundingClientRect();
        const [lon, lat] = this.screenToLonLat(e.clientX - rect.left, e.clientY - rect.top);
        const el = this.container.querySelector("#map-coord");
        if (el) el.textContent = `${lon.toFixed(4)}°E, ${lat.toFixed(4)}°N`;
      });
    }

    _onPointerDown(e) {
      if (e.button !== 0) return;
      if (this.queryTool === "rect") {
        const rect = this.mapEl.getBoundingClientRect();
        const [wx, wy] = this.screenToWorld(e.clientX - rect.left, e.clientY - rect.top);
        this.draw.start = [wx, wy];
        this.draw.drafting = true;
        this._suppressClick = true;
        this.svg.setPointerCapture(e.pointerId);
        this._renderDraftRect(wx, wy, wx, wy);
        return;
      }
      if (this.queryTool) return;
      this._pointer = { x: e.clientX, y: e.clientY, tx: this.tx, ty: this.ty, moved: false };
      this._dragMoved = false;
      this.svg.classList.add("dragging");
      this.svg.setPointerCapture(e.pointerId);
    }

    _onPointerMove(e) {
      if (this.queryTool === "rect" && this.draw.drafting && this.draw.start) {
        const rect = this.mapEl.getBoundingClientRect();
        const [wx, wy] = this.screenToWorld(e.clientX - rect.left, e.clientY - rect.top);
        this._renderDraftRect(this.draw.start[0], this.draw.start[1], wx, wy);
        return;
      }
      if (!this._pointer) return;
      const dx = e.clientX - this._pointer.x;
      const dy = e.clientY - this._pointer.y;
      if (Math.abs(dx) + Math.abs(dy) > 4) {
        this._pointer.moved = true;
        this._dragMoved = true;
      }
      this.tx = this._pointer.tx + dx;
      this.ty = this._pointer.ty + dy;
      this._stopAnimation();
      this._applyTransform();
    }

    _onPointerUp(e) {
      if (this.queryTool === "rect" && this.draw.drafting) {
        this.draw.drafting = false;
        const rect = this.mapEl.getBoundingClientRect();
        const [wx, wy] = this.screenToWorld(e.clientX - rect.left, e.clientY - rect.top);
        const [sx, sy] = this.draw.start || [wx, wy];
        if (Math.abs(wx - sx) * this.scale > 5 && Math.abs(wy - sy) * this.scale > 5) {
          const [lon1, lat1] = this.worldToLonLat(sx, sy);
          const [lon2, lat2] = this.worldToLonLat(wx, wy);
          const geom = {
            type: "Polygon",
            coordinates: [[
              [lon1, lat1],
              [lon2, lat1],
              [lon2, lat2],
              [lon1, lat2],
              [lon1, lat1],
            ]],
          };
          this._completeQuery(geom);
        } else {
          this._clearDraft();
        }
        this.draw.start = null;
        setTimeout(() => (this._suppressClick = false), 10);
        return;
      }
      if (this._pointer) {
        const moved = this._pointer.moved;
        this._pointer = null;
        this.svg.classList.remove("dragging");
        if (moved) {
          this._suppressClick = true;
          setTimeout(() => (this._suppressClick = false), 20);
        }
      }
    }

    _cancelPointer() {
      this._pointer = null;
      this.svg.classList.remove("dragging");
      if (this.queryTool === "rect") {
        this.draw.drafting = false;
        this.draw.start = null;
        this._clearDraft();
      }
    }

    _handleClick(lonlat) {
      if (this.queryTool === "polygon") {
        this.draw.points.push(lonlat);
        this._renderDraftPolygon();
        return;
      }
      if (this.queryTool === "circle") {
        const geom = this._circleGeometry(lonlat, this.queryRadius);
        this._completeQuery(geom);
        return;
      }
      if (this.queryTool) return;
      if (this.clickIntent === "pick" || this.clickIntent === "simulate") {
        if (this.callbacks.onMapClick) this.callbacks.onMapClick(lonlat, this.clickIntent);
      } else if (this.callbacks.onMapClick) {
        this.callbacks.onMapClick(lonlat, null);
      }
    }

    _circleGeometry(center, radius) {
      const [lon, lat] = center;
      const dLat = radius / this.mPerDegLat;
      const dLon = radius / (this.mPerDegLon * Math.cos((lat * Math.PI) / 180));
      const coords = [];
      for (let i = 0; i <= 64; i++) {
        const a = (i / 64) * Math.PI * 2;
        coords.push([lon + Math.cos(a) * dLon, lat + Math.sin(a) * dLat]);
      }
      return { type: "Polygon", coordinates: [coords] };
    }

    _renderDraftRect(x1, y1, x2, y2) {
      const lonlat = [
        this.worldToLonLat(x1, y1),
        this.worldToLonLat(x2, y1),
        this.worldToLonLat(x2, y2),
        this.worldToLonLat(x1, y2),
      ];
      const d = lonlat.map((p) => this.lonToWorld(...p)).map((p, i) => `${i ? "L" : "M"}${p[0]},${p[1]}`).join("") + "Z";
      let layer = this.container.querySelector("#layer-query");
      layer.innerHTML = `<path class="query-draft" d="${d}"/>`;
    }

    _renderDraftPolygon() {
      if (!this.draw.points.length) return;
      let d = "";
      this.draw.points.forEach((p, i) => {
        const [x, y] = this.lonToWorld(...p);
        d += `${i ? "L" : "M"}${x},${y}`;
      });
      const pts = this.draw.points
        .map((p) => {
          const [x, y] = this.lonToWorld(...p);
          return `<circle cx="${x}" cy="${y}" r="4" fill="#fffdf8" stroke="#245e49" stroke-width="1.5"/>`;
        })
        .join("");
      this.container.querySelector("#layer-query").innerHTML = `<path class="query-draft" d="${d}"/>${pts}`;
    }

    finishQuery() {
      if (this.draw.points.length < 3) {
        if (this.callbacks.onNotify) this.callbacks.onNotify("至少需要 3 个顶点才能组成多边形", "error");
        return;
      }
      const coords = this.draw.points.slice();
      coords.push(coords[0]);
      const geom = { type: "Polygon", coordinates: [coords] };
      this.draw.points = [];
      this._completeQuery(geom);
    }

    _completeQuery(geom) {
      this._clearDraft();
      this.renderQueryGeometry(geom);
      this.setQueryTool(null);
      if (this.callbacks.onQueryComplete) this.callbacks.onQueryComplete(geom);
    }

    _clearDraft() {
      this.draw.points = [];
      this.draw.drafting = false;
      const layer = this.container.querySelector("#layer-query");
      if (layer && !this._committedQuery) layer.innerHTML = "";
    }

    setQueryTool(tool) {
      this.queryTool = tool || null;
      this.draw.points = [];
      this.draw.start = null;
      this.draw.drafting = false;
      this.svg.classList.toggle("draw-mode", !!tool);
      this.mapEl.classList.toggle("draw-mode", !!tool);
      if (tool !== "rect" && tool !== "polygon" && tool !== "circle") {
        this._clearDraft();
      } else {
        this.container.querySelector("#layer-query").innerHTML = "";
        this._committedQuery = null;
      }
    }

    setRadius(m) {
      this.queryRadius = Number(m) || 300;
    }

    setClickIntent(intent) {
      this.clickIntent = intent || null;
      this.svg.classList.toggle("pick-mode", !!intent);
      this.mapEl.classList.toggle("pick-mode", !!intent);
    }

    // ----------------------------------------------------------------
    // Analysis layers
    // ----------------------------------------------------------------
    renderAnalysis(analysis) {
      const layer = this.container.querySelector("#layer-isochrone");
      if (!analysis || !analysis.isochrones) {
        layer.innerHTML = "";
        this._clearIsoMarkers();
        return;
      }
      const sorted = [...analysis.isochrones].sort((a, b) => b.band - a.band);
      layer.innerHTML = sorted
        .map(
          (iso) =>
            `<path class="iso-shape iso-${iso.minutes}" d="${this._geomPath(iso.geometry)}" fill-rule="evenodd"/>`
        )
        .join("");
      this._clearIsoMarkers();
      const labelPositions = {
        300: [-0.2, -0.1],
        600: [0.1, 0.15],
        900: [0.25, 0.35],
      };
      const markers = [];
      sorted.forEach((iso) => {
        const ring = iso.geometry.type === "Polygon" ? iso.geometry.coordinates[0] : iso.geometry.coordinates[0][0];
        let [cx, cy] = polygonCentroid(ring);
        const off = labelPositions[iso.band] || [0, 0];
        const [x, y] = this.lonToWorld(cx, cy);
        const b = this._bboxOfGeom(iso.geometry);
        const px = x + (b[2] - b[0]) * off[0];
        const py = y + (b[3] - b[1]) * off[1];
        const [lon, lat] = this.worldToLonLat(px, py);
        markers.push({ lon, lat, band: iso.band, minutes: iso.minutes });
      });
      // 展示 5 / 10 / 15 分钟小标签
      markers
        .forEach((m) => {
          const el = document.createElement("div");
          el.className = `iso-label iso-label-${m.minutes}`;
          el.textContent = `${m.minutes} 分钟`;
          this.labelLayer.appendChild(el);
          this.isoMarkers.push({ ...m, el });
        });
      this.originMarker?.el.remove();
      this.originMarker = null;
      if (analysis.origin) {
        const el = document.createElement("div");
        el.className = "origin-marker";
        el.innerHTML = `<span class="origin-ring"></span><span class="origin-core"></span>`;
        this.markerLayer.appendChild(el);
        this.originMarker = { lon: analysis.origin.lon, lat: analysis.origin.lat, el };
      }
      this._updateOverlayPositions();
      if (this.activeCommunity) this.setActiveCommunity(this.activeCommunity);
      this._applyLayerVisibility();
    }

    _clearIsoMarkers() {
      this.isoMarkers.forEach((m) => m.el.remove());
      this.isoMarkers = [];
    }

    clearAnalysis() {
      this.container.querySelector("#layer-isochrone").innerHTML = "";
      this._clearIsoMarkers();
      this.originMarker?.el.remove();
      this.originMarker = null;
    }

    renderServiceAreas(fc) {
      const layer = this.container.querySelector("#layer-service");
      const feats = (fc.features || []).filter((f) => this.activeCategories.has(f.properties.category));
      const single = feats.length === 1;
      layer.innerHTML = feats
        .map((f) => {
          const color = this.categories[f.properties.category].color;
          const fillOpacity = single ? 0.16 : 0.025;
          const strokeOpacity = single ? 0.9 : 0.55;
          const dash = single ? "" : "4 4";
          return `<path class="service-shape" d="${this._geomPath(f.geometry)}" style="fill:${color};fill-opacity:${fillOpacity};stroke:${color};stroke-opacity:${strokeOpacity};stroke-width:${single ? 1.6 : 1.05};stroke-dasharray:${dash}" fill-rule="evenodd"/>`;
        })
        .join("");
      this._serviceData = fc;
      this._applyLayerVisibility();
    }

    renderHeatmap(fc) {
      const layer = this.container.querySelector("#layer-heatmap");
      const groups = { 0: [], 1: [], 2: [], 3: [] };
      (fc.features || []).forEach((f) => {
        const lv = Math.max(0, Math.min(3, Number(f.properties.level)));
        groups[lv].push(this._geomPath(f.geometry));
      });
      layer.innerHTML = Object.entries(groups)
        .map(([lv, paths]) => {
          if (!paths.length) return "";
          return `<path class="heat-cell heat-level-${lv}" d="${paths.join(" ")}" fill-rule="evenodd"/>`;
        })
        .join("");
      this._heatData = fc;
      this._applyLayerVisibility();
    }

    clearHeatmap() {
      this.container.querySelector("#layer-heatmap").innerHTML = "";
    }

    renderQueryGeometry(geom) {
      const layer = this.container.querySelector("#layer-query");
      layer.innerHTML = `<path class="query-shape" d="${this._geomPath(geom)}" fill-rule="evenodd"/>`;
      this._committedQuery = geom;
    }

    clearQuery() {
      this._committedQuery = null;
      this.container.querySelector("#layer-query").innerHTML = "";
      this.draw.points = [];
      this.draw.drafting = false;
      this.setQueryTool(null);
    }

    renderSimulation(result) {
      const layer = this.container.querySelector("#layer-sim");
      const paths = (result.new_cells?.features || []).map((f) => this._geomPath(f.geometry));
      layer.innerHTML = paths.length
        ? `<path class="sim-cell" d="${paths.join(" ")}" fill-rule="evenodd"/>`
        : "";
      if (result.candidate) {
        const [x, y] = this.lonToWorld(result.candidate.lon, result.candidate.lat);
        const ring = document.createElementNS("http://www.w3.org/2000/svg", "circle");
        ring.setAttribute("class", "sim-candidate-ring");
        ring.setAttribute("cx", x);
        ring.setAttribute("cy", y);
        ring.setAttribute("r", String(24 / this.scale));
        layer.appendChild(ring);
        this.simMarker?.el.remove();
        const el = document.createElement("div");
        el.className = "sim-marker";
        el.innerHTML = `${svgIcon("i-pin")}<span>拟新增${result.category_name}</span>`;
        this.markerLayer.appendChild(el);
        this.simMarker = { lon: result.candidate.lon, lat: result.candidate.lat, el };
      }
      this._updateOverlayPositions();
      this._applyLayerVisibility();
    }

    clearSimulation() {
      this.container.querySelector("#layer-sim").innerHTML = "";
      this.simMarker?.el.remove();
      this.simMarker = null;
    }

    _applyLayerVisibility() {
      if (!this.data) return;
      this.container.querySelector("#layer-buildings").style.display = this.layers.buildings ? "" : "none";
      this.container.querySelector("#layer-communities").style.display = this.layers.communities ? "" : "none";
      this.container.querySelector("#layer-heatmap").style.display = this.layers.heatmap ? "" : "none";
      this.container.querySelector("#layer-service").style.display = this.layers.service ? "" : "none";
      this.container.querySelector("#layer-isochrone").style.display = this.layers.isochrone ? "" : "none";
      this.markerLayer.querySelectorAll(".poi-marker").forEach((el) => {
        const visible =
          this.layers.facilities && this.activeCategories.has(el.dataset.cat);
        el.style.display = visible ? "" : "none";
      });
      this.markerLayer.querySelectorAll(".community-marker").forEach((el) => {
        el.style.display = this.layers.communities ? "" : "none";
      });
      this.labelLayer.querySelectorAll(".road-label").forEach((el) => {
        el.style.opacity = this.layers.labels ? "" : "0";
      });
      this.labelLayer.querySelectorAll(".water-label,.park-label").forEach((el) => {
        el.style.opacity = this.layers.labels ? "" : "0";
      });
      this.labelLayer.querySelectorAll(".iso-label").forEach((el) => {
        el.style.display = this.layers.isochrone ? "" : "none";
      });
      if (this.originMarker) {
        this.originMarker.el.style.display = this.layers.facilities || this.layers.isochrone ? "" : "none";
      }
      if (this.simMarker) this.simMarker.el.style.display = "";
    }

    setLayer(name, visible) {
      this.layers[name] = !!visible;
      this._applyLayerVisibility();
    }

    setCategories(cats) {
      this.activeCategories = new Set(cats);
      this.markerLayer.querySelectorAll(".poi-marker").forEach((el) => {
        const visible = this.layers.facilities && this.activeCategories.has(el.dataset.cat);
        el.style.display = visible ? "" : "none";
      });
      if (this._serviceData) this.renderServiceAreas(this._serviceData);
      this._applyLayerVisibility();
    }

    setActiveCommunity(id) {
      this.activeCommunity = id || null;
      this.container.querySelectorAll(".community-shape").forEach((el) => {
        el.classList.toggle("active", el.dataset.community === id);
      });
      this.markerLayer.querySelectorAll(".community-marker").forEach((el) => {
        el.classList.toggle("active", el.dataset.id === id);
      });
    }

    highlightFacility(id) {
      this.activeFacility = id || null;
      this.markerLayer.querySelectorAll(".poi-marker").forEach((el) => {
        el.classList.toggle("highlight", el.dataset.id === id);
      });
    }

    setMode(mode) {
      this.mode = mode;
      if (mode !== "query") {
        this.setQueryTool(null);
      }
      this.setClickIntent(mode === "simulate" ? "simulate" : null);
    }

    setBand(band) {
      this.band = band;
      this.container.dataset.band = band;
    }

    // ----------------------------------------------------------------
    // Tooltip
    // ----------------------------------------------------------------
    _createTooltip() {
      this.tooltip = document.createElement("div");
      this.tooltip.className = "map-tooltip";
      this.tooltip.hidden = true;
      this.mapEl.appendChild(this.tooltip);
    }

    _showTooltip(html, clientX, clientY) {
      this.tooltip.innerHTML = html;
      this.tooltip.hidden = false;
      this._moveTooltip(clientX, clientY);
    }

    _moveTooltip(clientX, clientY) {
      const rect = this.mapEl.getBoundingClientRect();
      let x = clientX - rect.left + 13;
      let y = clientY - rect.top - 12;
      const w = 220;
      if (x + w > rect.width - 12) x -= w + 25;
      this.tooltip.style.transform = `translate(${x}px, ${y}px)`;
    }

    _hideTooltip() {
      this.tooltip.hidden = true;
    }

    // ----------------------------------------------------------------
    // Public helpers
    // ----------------------------------------------------------------
    focusFacility(lon, lat) {
      this.flyTo(lon, lat, Math.max(this.scale, this.fitScale * 3.4));
    }

    getQueryGeometry() {
      return this._committedQuery || null;
    }

    canvasPoint(lon, lat) {
      const [x, y] = this.worldToScreen(...this.lonToWorld(lon, lat));
      return [x, y];
    }
  }

  window.LifeCircleMap = LifeCircleMap;
})();
