/* ==========================================================================
   THE NIGHT ATLAS — an isometric art-deco city, drawn once, explored by hand.
   ========================================================================== */
(() => {
  const app = window.THE_NULL;
  if (!app) return;
  const { $, $$, toast, Sound, reduced } = app;
  const canvas = $('[data-atlas-canvas]');
  if (!canvas) return;
  const stage = $('[data-atlas-stage]');
  const viewEl = $('[data-atlas-view]');
  const ctx = canvas.getContext('2d');
  const VOICES = window.NULL_VOICES || [];

  /* ------------------------------------------------------------------------
     geometry
     ------------------------------------------------------------------------ */
  const CW = 3200;
  const CH = 2200;
  const S = 0.82;
  const COS = Math.cos(Math.PI / 6);
  const SIN = 0.5;
  const COLS = 15;
  const ROWS = 13;
  const BLOCK = 128;
  const STREET = 26;
  const XMAX = COLS * BLOCK + (COLS - 1) * STREET;
  const YMAX = ROWS * BLOCK + (ROWS - 1) * STREET;
  const MAXH = 360;
  const PLAZA = { x: 1142, y: 680, r: 205 };
  const RIVER = { y0: 1120, y1: 1260 };
  const PLACES = [
    { name: 'Violet Exchange', x: 250, y: 470, tone: 'gold' },
    { name: 'Bluewater Annex', x: 1510, y: 1100, tone: 'blue' },
    { name: 'Morrow Terminal', x: 330, y: 1200, tone: 'gold' },
    { name: 'Red Room District', x: 1740, y: 1570, tone: 'red' },
    { name: 'The Null', x: PLAZA.x, y: PLAZA.y + 300, tone: 'gold' }
  ];
  const WARM_BLOCKS = [
    [1, 1], [4, 1], [9, 1], [12, 2], [2, 4], [5, 3],
    [10, 5], [13, 6], [2, 9], [5, 10], [9, 11], [12, 10]
  ];

  const sxMin = -YMAX * COS * S;
  const sxMax = XMAX * COS * S;
  const syMin = -MAXH * S;
  const syMax = (XMAX + YMAX) * SIN * S;
  const PADX = (CW - (sxMax - sxMin)) / 2 - sxMin;
  const PADY = (CH - (syMax - syMin)) / 2 - syMin;

  const P = (x, y, z = 0) => ({
    x: PADX + (x - y) * COS * S,
    y: PADY + (x + y) * SIN * S - z * S
  });

  const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
  const mulberry = (seed) => () => {
    seed |= 0;
    seed = (seed + 0x6d2b79f5) | 0;
    let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
    t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };

  const inPlaza = (x, y, pad = 0) => Math.hypot(x - PLAZA.x, y - PLAZA.y) < PLAZA.r + pad;
  const inRiver = (y, pad = 0) => y > RIVER.y0 - pad && y < RIVER.y1 + pad;
  const blockSkipped = (gx, gy) => {
    const cx = gx * (BLOCK + STREET) + BLOCK / 2;
    const cy = gy * (BLOCK + STREET) + BLOCK / 2;
    return inPlaza(cx, cy, 40) || inRiver(cy, BLOCK / 2 + 20);
  };

  /* ------------------------------------------------------------------------
     city data
     ------------------------------------------------------------------------ */
  const buildings = [];
  const warmSlots = [];

  const buildCity = () => {
    const rnd = mulberry(0x7a11e);
    const warmByBlock = new Map(WARM_BLOCKS.map(([gx, gy], i) => [`${gx},${gy}`, i]));

    for (let gy = 0; gy < ROWS; gy += 1) {
      for (let gx = 0; gx < COLS; gx += 1) {
        if (blockSkipped(gx, gy)) continue;
        const bx0 = gx * (BLOCK + STREET);
        const by0 = gy * (BLOCK + STREET);
        const warmIndex = warmByBlock.get(`${gx},${gy}`);
        const count = warmIndex !== undefined ? 1 : (rnd() < 0.4 ? 2 : 1);

        for (let k = 0; k < count; k += 1) {
          const w = 46 + rnd() * 36;
          const d = 46 + rnd() * 36;
          const px = bx0 + BLOCK * 0.3 + rnd() * BLOCK * 0.4;
          const py = by0 + BLOCK * 0.3 + rnd() * BLOCK * 0.4;
          if (inPlaza(px, py, 46)) continue;
          if (inRiver(py, 34)) continue;

          const dist = Math.hypot(px - PLAZA.x, py - PLAZA.y);
          let h = 68 + rnd() * 76 + Math.max(0, (430 - dist) * 0.32);
          if (rnd() > 0.93) h += 70 + rnd() * 90;
          h = Math.min(h, MAXH);

          const isWarm = warmIndex !== undefined && k === 0;
          buildings.push({
            x: px,
            y: py,
            w,
            d,
            h,
            warm: isWarm ? warmIndex : -1,
            seed: Math.floor(rnd() * 0xffffff),
            crown: rnd() > 0.42,
            spire: rnd() > 0.7,
            tall: h > 250,
            landmark: false
          });
        }
      }
    }

    // The monument at the centre of the plaza.
    buildings.push({
      x: PLAZA.x, y: PLAZA.y, w: 78, d: 78, h: MAXH,
      warm: -1, seed: 9091, crown: true, spire: true, tall: true, landmark: true
    });

    buildings.sort((a, b) => (a.x + a.y) - (b.x + b.y) || a.y - b.y);

    // Guarantee twelve warm buildings even if a lot was skipped.
    const usedWarm = new Set(buildings.filter((b) => b.warm >= 0).map((b) => b.warm));
    for (let i = 0; i < 12; i += 1) {
      if (usedWarm.has(i)) continue;
      const candidate = buildings.find((b) => b.warm < 0 && !b.landmark);
      if (candidate) candidate.warm = i;
    }

    // Projected bounds (for hit-testing) and the warm-window anchor.
    buildings.forEach((b) => {
      const base = [
        P(b.x - b.w / 2, b.y + b.d / 2),
        P(b.x + b.w / 2, b.y + b.d / 2),
        P(b.x + b.w / 2, b.y - b.d / 2),
        P(b.x - b.w / 2, b.y - b.d / 2),
        P(b.x - b.w / 2, b.y + b.d / 2, b.h),
        P(b.x + b.w / 2, b.y + b.d / 2, b.h),
        P(b.x + b.w / 2, b.y - b.d / 2, b.h),
        P(b.x - b.w / 2, b.y - b.d / 2, b.h)
      ];
      const xs = base.map((p) => p.x);
      const ys = base.map((p) => p.y);
      b.box = { x0: Math.min(...xs), x1: Math.max(...xs), y0: Math.min(...ys), y1: Math.max(...ys) };
      if (b.warm >= 0) {
        b.spot = P(b.x, b.y, Math.min(b.h * 0.56, b.h - 30));
      }
    });

    warmSlots.length = 0;
    buildings.filter((b) => b.warm >= 0).forEach((b) => { warmSlots[b.warm] = b; });
  };

  /* ------------------------------------------------------------------------
     city painting
     ------------------------------------------------------------------------ */
  const city = document.createElement('canvas');
  city.width = CW;
  city.height = CH;
  const g = city.getContext('2d');

  const GOLD = '#c9a15a';
  const COL = {
    faceS: '#050a13',
    faceE: '#0a1628',
    top: '#101e34',
    crownS: '#07101c',
    crownE: '#0d1c30',
    crownTop: '#162845',
    dim: 'rgba(70,118,214,.4)',
    dim2: 'rgba(126,175,255,.72)',
    warm: 'rgba(255,198,118,.94)',
    warmSoft: 'rgba(255,170,70,.55)'
  };

  const diamond = (x0, y0, x1, y1, pad = 0) => {
    const a = P(x0 - pad, y0 - pad);
    const b = P(x1 + pad, y0 - pad);
    const c = P(x1 + pad, y1 + pad);
    const d = P(x0 - pad, y1 + pad);
    g.beginPath();
    g.moveTo(a.x, a.y);
    g.lineTo(b.x, b.y);
    g.lineTo(c.x, c.y);
    g.lineTo(d.x, d.y);
    g.closePath();
  };

  const drawGround = () => {
    const glow = g.createRadialGradient(CW / 2, CH * 0.54, 80, CW / 2, CH * 0.54, CW * 0.52);
    glow.addColorStop(0, 'rgba(30,66,132,.46)');
    glow.addColorStop(0.5, 'rgba(10,24,52,.28)');
    glow.addColorStop(1, 'rgba(2,4,10,0)');
    g.fillStyle = glow;
    g.fillRect(0, 0, CW, CH);

    diamond(0, 0, XMAX, YMAX);
    const fill = g.createLinearGradient(P(0, 0).x, P(0, 0).y, P(XMAX, YMAX).x, P(XMAX, YMAX).y);
    fill.addColorStop(0, '#0b1526');
    fill.addColorStop(0.5, '#070e1a');
    fill.addColorStop(1, '#040912');
    g.fillStyle = fill;
    g.fill();
    g.save();
    g.shadowColor = 'rgba(64,116,224,.42)';
    g.shadowBlur = 34;
    g.strokeStyle = 'rgba(201,161,90,.62)';
    g.lineWidth = 2;
    g.stroke();
    g.restore();

    diamond(0, 0, XMAX, YMAX, -26);
    g.strokeStyle = 'rgba(201,161,90,.28)';
    g.lineWidth = 1;
    g.stroke();
  };

  const drawBlocks = () => {
    for (let gy = 0; gy < ROWS; gy += 1) {
      for (let gx = 0; gx < COLS; gx += 1) {
        if (blockSkipped(gx, gy)) continue;
        const x0 = gx * (BLOCK + STREET);
        const y0 = gy * (BLOCK + STREET);
        diamond(x0, y0, x0 + BLOCK, y0 + BLOCK);
        g.fillStyle = 'rgba(11,19,34,.86)';
        g.fill();
        g.strokeStyle = 'rgba(201,161,90,.1)';
        g.lineWidth = 0.9;
        g.stroke();
      }
    }

    // major avenues
    g.strokeStyle = 'rgba(201,161,90,.2)';
    g.lineWidth = 1.3;
    for (let gx = 3; gx < COLS; gx += 4) {
      const x = gx * (BLOCK + STREET) - STREET / 2;
      const a = P(x, 0);
      const b = P(x, YMAX);
      g.beginPath(); g.moveTo(a.x, a.y); g.lineTo(b.x, b.y); g.stroke();
    }
    for (let gy = 3; gy < ROWS; gy += 4) {
      const y = gy * (BLOCK + STREET) - STREET / 2;
      const a = P(0, y);
      const b = P(XMAX, y);
      g.beginPath(); g.moveTo(a.x, a.y); g.lineTo(b.x, b.y); g.stroke();
    }
  };

  const drawRiver = () => {
    const a = P(0, RIVER.y0);
    const b = P(XMAX, RIVER.y0);
    const c = P(XMAX, RIVER.y1);
    const d = P(0, RIVER.y1);
    g.beginPath();
    g.moveTo(a.x, a.y); g.lineTo(b.x, b.y); g.lineTo(c.x, c.y); g.lineTo(d.x, d.y); g.closePath();
    const grad = g.createLinearGradient(a.x, a.y, d.x, d.y);
    grad.addColorStop(0, '#081e40');
    grad.addColorStop(0.45, '#10386c');
    grad.addColorStop(1, '#061328');
    g.fillStyle = grad;
    g.fill();
    g.strokeStyle = 'rgba(201,161,90,.55)';
    g.lineWidth = 1.6;
    g.stroke();

    // quay highlights
    [RIVER.y0 + 7, RIVER.y1 - 7].forEach((yy, i) => {
      const p1 = P(0, yy);
      const p2 = P(XMAX, yy);
      g.strokeStyle = i ? 'rgba(120,180,255,.2)' : 'rgba(240,211,160,.22)';
      g.lineWidth = 1;
      g.beginPath(); g.moveTo(p1.x, p1.y); g.lineTo(p2.x, p2.y); g.stroke();
    });

    g.save();
    g.globalCompositeOperation = 'lighter';
    const rnd = mulberry(4411);
    for (let i = 0; i < 34; i += 1) {
      const x = rnd() * XMAX;
      const y = RIVER.y0 + rnd() * (RIVER.y1 - RIVER.y0);
      const p = P(x, y);
      g.strokeStyle = rnd() > 0.5 ? 'rgba(120,170,255,.28)' : 'rgba(255,190,110,.2)';
      g.lineWidth = 1.1;
      g.beginPath(); g.moveTo(p.x, p.y); g.lineTo(p.x + 20 + rnd() * 30, p.y); g.stroke();
    }
    g.restore();

    // bridges
    [420, 1120, 1820].forEach((bx) => {
      const p0 = P(bx - 42, RIVER.y0);
      const p1 = P(bx + 42, RIVER.y0);
      const p2 = P(bx + 42, RIVER.y1);
      const p3 = P(bx - 42, RIVER.y1);
      g.beginPath();
      g.moveTo(p0.x, p0.y); g.lineTo(p1.x, p1.y); g.lineTo(p2.x, p2.y); g.lineTo(p3.x, p3.y); g.closePath();
      g.fillStyle = '#0b1424';
      g.fill();
      g.strokeStyle = 'rgba(201,161,90,.6)';
      g.lineWidth = 1.4;
      g.stroke();
      g.strokeStyle = 'rgba(255,196,123,.35)';
      g.beginPath();
      const midA = P(bx, RIVER.y0);
      const midB = P(bx, RIVER.y1);
      g.moveTo(midA.x, midA.y); g.lineTo(midB.x, midB.y); g.stroke();
      [0.2, 0.8].forEach((t) => {
        const y = RIVER.y0 + (RIVER.y1 - RIVER.y0) * t;
        const lp = P(bx - 36, y);
        const rp = P(bx + 36, y);
        g.fillStyle = 'rgba(255,214,160,.9)';
        g.beginPath(); g.arc(lp.x, lp.y, 2, 0, Math.PI * 2); g.fill();
        g.beginPath(); g.arc(rp.x, rp.y, 2, 0, Math.PI * 2); g.fill();
      });
    });
  };

  const drawPlaza = () => {
    const c = P(PLAZA.x, PLAZA.y);
    const rx = PLAZA.r * Math.SQRT2 * COS * S;
    const ry = PLAZA.r * Math.SQRT2 * SIN * S;

    g.beginPath(); g.ellipse(c.x, c.y, rx, ry, 0, 0, Math.PI * 2);
    g.fillStyle = '#071022'; g.fill();
    g.strokeStyle = 'rgba(201,161,90,.55)'; g.lineWidth = 1.6; g.stroke();

    for (let ring = 1; ring <= 3; ring += 1) {
      g.beginPath(); g.ellipse(c.x, c.y, rx * (ring / 4), ry * (ring / 4), 0, 0, Math.PI * 2);
      g.strokeStyle = `rgba(201,161,90,${0.3 - ring * 0.06})`; g.lineWidth = 1.1; g.stroke();
    }

    g.save();
    g.globalCompositeOperation = 'lighter';
    for (let i = 0; i < 32; i += 1) {
      const a = (i / 32) * Math.PI * 2;
      const p = { x: c.x + Math.cos(a) * rx, y: c.y + Math.sin(a) * ry };
      g.strokeStyle = 'rgba(201,161,90,.12)';
      g.beginPath(); g.moveTo(c.x, c.y); g.lineTo(p.x, p.y); g.stroke();
    }
    const halo = g.createRadialGradient(c.x, c.y, 0, c.x, c.y, rx);
    halo.addColorStop(0, 'rgba(255,196,118,.24)');
    halo.addColorStop(1, 'rgba(255,196,118,0)');
    g.fillStyle = halo;
    g.beginPath(); g.arc(c.x, c.y, rx, 0, Math.PI * 2); g.fill();
    g.restore();
  };

  const spacedText = (text, x, y, size, spacing, color, angle) => {
    g.save();
    g.translate(x, y);
    g.rotate(angle);
    g.fillStyle = color;
    g.font = `${size}px Bahnschrift, "Arial Narrow", Arial, sans-serif`;
    g.textBaseline = 'middle';
    let cx = 0;
    for (const ch of text) {
      g.fillText(ch, cx, 0);
      cx += g.measureText(ch).width + spacing;
    }
    g.restore();
  };

  const drawLabels = () => {
    const labels = [
      { text: 'VIOLET EXCHANGE', x: 240, y: 360, angle: Math.PI / 6, color: 'rgba(201,161,90,.38)' },
      { text: 'BLUEWATER ANNEX', x: 1460, y: 280, angle: -Math.PI / 6, color: 'rgba(120,170,255,.3)' },
      { text: 'MORROW TERMINAL', x: 300, y: 1600, angle: Math.PI / 6, color: 'rgba(201,161,90,.28)' },
      { text: 'RED ROOM DISTRICT', x: 1560, y: 1780, angle: -Math.PI / 6, color: 'rgba(255,90,99,.28)' },
      { text: 'THE NULL', x: PLAZA.x - 56, y: PLAZA.y + 330, angle: 0, color: 'rgba(240,211,160,.4)' }
    ];
    labels.forEach((l) => {
      const p = P(l.x, l.y);
      spacedText(l.text, p.x, p.y, 26, 5, l.color, l.angle);
    });
  };

  const prism = (b, z0, z1, w, d, colors) => {
    const x0 = b.x - w / 2;
    const x1 = b.x + w / 2;
    const y0 = b.y - d / 2;
    const y1 = b.y + d / 2;

    const A = P(x0, y1, z0);
    const B = P(x1, y1, z0);
    const C = P(x1, y0, z0);
    const At = P(x0, y1, z1);
    const Bt = P(x1, y1, z1);
    const Ct = P(x1, y0, z1);
    const Nt = P(x0, y0, z1);

    g.beginPath();
    g.moveTo(A.x, A.y); g.lineTo(B.x, B.y); g.lineTo(Bt.x, Bt.y); g.lineTo(At.x, At.y); g.closePath();
    g.fillStyle = colors.sideS; g.fill();

    g.beginPath();
    g.moveTo(B.x, B.y); g.lineTo(C.x, C.y); g.lineTo(Ct.x, Ct.y); g.lineTo(Bt.x, Bt.y); g.closePath();
    g.fillStyle = colors.sideE; g.fill();

    g.beginPath();
    g.moveTo(At.x, At.y); g.lineTo(Bt.x, Bt.y); g.lineTo(Ct.x, Ct.y); g.lineTo(Nt.x, Nt.y); g.closePath();
    g.fillStyle = colors.top; g.fill();
    g.strokeStyle = colors.edge;
    g.lineWidth = 0.9;
    g.stroke();

    return { A, B, C, At, Bt, Ct, Nt, x0, x1, y0, y1 };
  };

  const faceWindows = (origin, ex, ez, width, height, warm) => {
    const cols = Math.max(2, Math.round(width / 17));
    const rows = Math.max(2, Math.round(height / 23));
    const cw = width / cols;
    const rh = height / rows;
    const ww = cw * 0.44;
    const wh = rh * 0.34;

    g.save();
    g.setTransform(ex.x, ex.y, ez.x, ez.y, origin.x, origin.y);
    g.fillStyle = warm ? COL.warm : COL.dim;
    for (let r = 0; r < rows; r += 1) {
      for (let c = 0; c < cols; c += 1) {
        const hash = (Math.imul(r + 3, 73856093) ^ Math.imul(c + 7, 19349663) ^ warm) >>> 0;
        const lit = hash % 100 < (warm ? 60 : 15);
        if (!lit) g.fillRect(c * cw + cw * 0.28, r * rh + rh * 0.3, ww, wh);
      }
    }
    g.fillStyle = warm ? '#fff0cf' : COL.dim2;
    for (let r = 0; r < rows; r += 1) {
      for (let c = 0; c < cols; c += 1) {
        const hash = (Math.imul(r + 3, 73856093) ^ Math.imul(c + 7, 19349663) ^ warm) >>> 0;
        const lit = hash % 100 < (warm ? 60 : 15);
        if (lit) g.fillRect(c * cw + cw * 0.28, r * rh + rh * 0.3, ww, wh);
      }
    }
    g.restore();
  };

  const drawBuilding = (b) => {
    const warmSeed = b.warm >= 0 ? b.warm + 11 : 0;
    const base = prism(b, 0, b.h, b.w, b.d, {
      sideS: COL.faceS, sideE: COL.faceE, top: COL.top, edge: 'rgba(201,161,90,.18)'
    });

    const southEx = { x: (base.B.x - base.A.x) / b.w, y: (base.B.y - base.A.y) / b.w };
    const southEz = { x: 0, y: -S };
    const eastEx = { x: (base.C.x - base.B.x) / b.d, y: (base.C.y - base.B.y) / b.d };
    const eastEz = { x: 0, y: -S };

    faceWindows(base.A, southEx, southEz, b.w, b.h, warmSeed);
    faceWindows(base.B, eastEx, eastEz, b.d, b.h, warmSeed);

    // gold cornice
    g.strokeStyle = 'rgba(201,161,90,.2)';
    g.lineWidth = 1;
    g.beginPath();
    g.moveTo(base.At.x, base.At.y); g.lineTo(base.Bt.x, base.Bt.y); g.lineTo(base.Ct.x, base.Ct.y);
    g.stroke();

    if (b.crown || b.landmark) {
      const tiers = b.landmark ? 3 : (b.tall ? 2 : 1);
      let z = b.h;
      let w = b.w;
      let d = b.d;
      for (let t = 0; t < tiers; t += 1) {
        w *= 0.66;
        d *= 0.66;
        const hh = b.landmark ? 34 : Math.max(16, b.h * 0.13);
        prism(b, z, z + hh, w, d, {
          sideS: COL.crownS, sideE: COL.crownE, top: COL.crownTop, edge: 'rgba(240,211,160,.28)'
        });
        z += hh;
      }
      if (b.spire || b.landmark) {
        const top = P(b.x, b.y, z);
        const tip = P(b.x, b.y, z + (b.landmark ? 130 : 62));
        g.strokeStyle = b.landmark ? 'rgba(240,211,160,.7)' : 'rgba(201,161,90,.4)';
        g.lineWidth = b.landmark ? 1.6 : 1;
        g.beginPath(); g.moveTo(top.x, top.y); g.lineTo(tip.x, tip.y); g.stroke();
        if (b.landmark) {
          g.save();
          g.globalCompositeOperation = 'lighter';
          const beam = g.createLinearGradient(tip.x, tip.y, top.x, top.y + 120);
          beam.addColorStop(0, 'rgba(255,214,160,.65)');
          beam.addColorStop(1, 'rgba(255,214,160,0)');
          g.strokeStyle = beam;
          g.lineWidth = 8;
          g.beginPath(); g.moveTo(tip.x, tip.y); g.lineTo(top.x, top.y + 120); g.stroke();
          g.restore();
        }
      }
    }

    if (b.landmark) {
      g.strokeStyle = 'rgba(240,211,160,.34)';
      g.lineWidth = 1.4;
      [b.h * 0.52, b.h * 0.68, b.h * 0.82].forEach((z) => {
        const s1 = P(b.x - b.w / 2, b.y + b.d / 2, z);
        const s2 = P(b.x + b.w / 2, b.y + b.d / 2, z);
        g.beginPath(); g.moveTo(s1.x, s1.y); g.lineTo(s2.x, s2.y); g.stroke();
        const e1 = P(b.x + b.w / 2, b.y + b.d / 2, z);
        const e2 = P(b.x + b.w / 2, b.y - b.d / 2, z);
        g.beginPath(); g.moveTo(e1.x, e1.y); g.lineTo(e2.x, e2.y); g.stroke();
      });
      const base = P(b.x + b.w / 2, b.y + b.d / 2, 0);
      const top = P(b.x + b.w / 2, b.y + b.d / 2, b.h);
      g.strokeStyle = 'rgba(240,211,160,.42)';
      g.lineWidth = 1.6;
      g.beginPath(); g.moveTo(base.x, base.y); g.lineTo(top.x, top.y); g.stroke();
    }
  };

  const drawShadows = () => {
    g.save();
    g.globalCompositeOperation = 'source-over';
    buildings.forEach((b) => {
      const p = P(b.x, b.y);
      const rx = (b.w + b.d) * 0.34 * S;
      const ry = (b.w + b.d) * 0.15 * S;
      g.fillStyle = 'rgba(0,0,0,.32)';
      g.beginPath(); g.ellipse(p.x + 5, p.y + 2, rx, ry, 0, 0, Math.PI * 2); g.fill();
    });
    g.restore();
  };

  const drawCityLights = () => {
    g.save();
    g.globalCompositeOperation = 'lighter';

    warmSlots.forEach((b) => {
      if (!b) return;
      const p = b.spot || P(b.x, b.y, b.h * 0.5);
      const halo = g.createRadialGradient(p.x, p.y, 0, p.x, p.y, 78);
      halo.addColorStop(0, 'rgba(255,200,130,.34)');
      halo.addColorStop(0.45, 'rgba(255,150,60,.12)');
      halo.addColorStop(1, 'rgba(255,120,30,0)');
      g.fillStyle = halo;
      g.beginPath(); g.arc(p.x, p.y, 78, 0, Math.PI * 2); g.fill();
    });

    // beacons
    buildings.forEach((b) => {
      if (!(b.tall || b.landmark)) return;
      const z = b.h + (b.crown ? (b.landmark ? 102 : 30) : 0) + (b.spire ? (b.landmark ? 130 : 62) : 0);
      const p = P(b.x, b.y, z);
      g.fillStyle = 'rgba(255,42,61,.85)';
      g.beginPath(); g.arc(p.x, p.y, 2.1, 0, Math.PI * 2); g.fill();
      const halo = g.createRadialGradient(p.x, p.y, 0, p.x, p.y, 14);
      halo.addColorStop(0, 'rgba(255,50,60,.32)');
      halo.addColorStop(1, 'rgba(255,50,60,0)');
      g.fillStyle = halo;
      g.beginPath(); g.arc(p.x, p.y, 14, 0, Math.PI * 2); g.fill();
    });
    g.restore();
  };

  const drawStreetLamps = () => {
    const rnd = mulberry(99);
    g.save();
    g.globalCompositeOperation = 'lighter';
    for (let i = 0; i < 140; i += 1) {
      const gx = Math.floor(rnd() * COLS);
      const gy = Math.floor(rnd() * ROWS);
      if (blockSkipped(gx, gy)) continue;
      const x = gx * (BLOCK + STREET) - STREET / 2;
      const y = gy * (BLOCK + STREET) - STREET / 2;
      const p = P(x, y);
      g.fillStyle = 'rgba(255,196,123,.9)';
      g.beginPath(); g.arc(p.x, p.y, 2, 0, Math.PI * 2); g.fill();
      const halo = g.createRadialGradient(p.x, p.y, 0, p.x, p.y, 12);
      halo.addColorStop(0, 'rgba(255,170,80,.26)');
      halo.addColorStop(1, 'rgba(255,170,80,0)');
      g.fillStyle = halo;
      g.beginPath(); g.arc(p.x, p.y, 12, 0, Math.PI * 2); g.fill();
    }
    g.restore();
  };

  const drawFrameMarks = () => {
    // a small printed scale bar in the corner of the map plate
    const a = P(60, YMAX - 60);
    const b = P(360, YMAX - 60);
    g.strokeStyle = 'rgba(240,211,160,.4)';
    g.lineWidth = 1.5;
    g.beginPath(); g.moveTo(a.x, a.y); g.lineTo(b.x, b.y); g.stroke();
    g.beginPath(); g.moveTo(a.x, a.y - 5); g.lineTo(a.x, a.y + 5); g.stroke();
    g.beginPath(); g.moveTo(b.x, b.y - 5); g.lineTo(b.x, b.y + 5); g.stroke();
    spacedText('300 M', a.x + 4, a.y + 16, 12, 2, 'rgba(240,211,160,.35)', 0);
  };

  const renderCity = () => {
    g.clearRect(0, 0, CW, CH);
    drawGround();
    drawBlocks();
    drawRiver();
    drawPlaza();
    drawLabels();
    drawShadows();
    buildings.forEach(drawBuilding);
    drawCityLights();
    drawStreetLamps();
    drawFrameMarks();
  };

  /* ------------------------------------------------------------------------
     view, pan and zoom
     ------------------------------------------------------------------------ */
  const view = { x: 0, y: 0, scale: 0.3, min: 0.12, max: 1.6 };
  let fitted = false;
  let anim = 0;

  const viewSize = () => ({ w: viewEl.clientWidth, h: viewEl.clientHeight });

  const clampView = () => {
    const { w, h } = viewSize();
    const margin = 90;
    const mapW = CW * view.scale;
    const mapH = CH * view.scale;
    view.x = clamp(view.x, margin - mapW, w - margin);
    view.y = clamp(view.y, margin - mapH, h - margin);
  };

  const resize = () => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const { w, h } = viewSize();
    if (canvas.width !== Math.round(w * dpr) || canvas.height !== Math.round(h * dpr)) {
      canvas.width = Math.max(1, Math.round(w * dpr));
      canvas.height = Math.max(1, Math.round(h * dpr));
    }
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
  };

  const draw = () => {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const { w, h } = viewSize();
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);
    ctx.imageSmoothingEnabled = true;
    ctx.drawImage(city, view.x, view.y, CW * view.scale, CH * view.scale);
    layoutSpots();
    layoutPlaces();
  };

  const applyView = () => {
    clampView();
    draw();
  };

  const zoomAt = (px, py, factor) => {
    const next = clamp(view.scale * factor, view.min, view.max);
    if (next === view.scale) return;
    const wx = (px - view.x) / view.scale;
    const wy = (py - view.y) / view.scale;
    view.scale = next;
    view.x = px - wx * next;
    view.y = py - wy * next;
    applyView();
  };

  const fitView = (animate = false) => {
    const { w, h } = viewSize();
    const pad = { t: 92, b: 72, l: 18, r: 18 };
    const availW = w - pad.l - pad.r;
    const availH = h - pad.t - pad.b;
    let fit = Math.min(availW / CW, availH / CH);
    let scale = fit * 1.08;
    if (w < 720) scale = Math.max(0.29, scale);
    scale = clamp(scale, view.min, view.max);
    const target = {
      scale,
      x: pad.l + (availW - CW * scale) / 2,
      y: pad.t + (availH - CH * scale) / 2
    };
    if (animate) animateTo(target);
    else {
      view.x = target.x; view.y = target.y; view.scale = target.scale;
      applyView();
    }
  };

  const centerOn = (bx, by, scale = 0.52, animate = true) => {
    const { w, h } = viewSize();
    const s = clamp(scale, view.min, view.max);
    const target = { scale: s, x: w / 2 - bx * s, y: h / 2 - by * s };
    if (animate) animateTo(target);
    else { view.x = target.x; view.y = target.y; view.scale = target.scale; applyView(); }
  };

  const cancelAnim = () => {
    window.cancelAnimationFrame(anim);
    window.clearTimeout(anim);
  };

  const animateTo = (target, duration = 850) => {
    cancelAnim();
    if (reduced) {
      view.x = target.x; view.y = target.y; view.scale = target.scale;
      applyView();
      return;
    }
    const start = { ...view };
    const t0 = performance.now();
    const step = (now) => {
      const t = Math.min(1, (now - t0) / duration);
      const e = 1 - Math.pow(1 - t, 3);
      view.x = start.x + (target.x - start.x) * e;
      view.y = start.y + (target.y - start.y) * e;
      view.scale = start.scale + (target.scale - start.scale) * e;
      applyView();
      if (t < 1) anim = window.requestAnimationFrame(step);
    };
    anim = window.requestAnimationFrame(step);
  };

  /* ------------------------------------------------------------------------
     warm windows in the DOM
     ------------------------------------------------------------------------ */
  const hotspots = $('[data-hotspots]');
  const spots = [];

  const labelsEl = $('[data-labels]');
  const placeEls = [];

  const createPlaces = () => {
    if (!labelsEl) return;
    PLACES.forEach((p) => {
      const el = document.createElement('span');
      el.className = 'atlas-place';
      el.dataset.tone = p.tone || '';
      el.textContent = p.name;
      labelsEl.append(el);
      placeEls.push({ ...p, el });
    });
  };

  const layoutPlaces = () => {
    placeEls.forEach((p) => {
      const bp = P(p.x, p.y);
      const x = view.x + bp.x * view.scale;
      const y = view.y + bp.y * view.scale;
      p.el.style.transform = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0) translate(-50%, -50%)`;
    });
  };

  const createSpots = () => {
    if (!hotspots) return;
    warmSlots.forEach((b, i) => {
      if (!b) return;
      const voice = VOICES[i];
      if (!voice) return;
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'atlas-spot';
      btn.dataset.voice = String(i);
      btn.setAttribute('aria-label', `${voice.title} — a warm window in ${voice.district}. Listen.`);
      const label = document.createElement('span');
      label.className = 'atlas-spot-label';
      label.textContent = 'listen';
      btn.append(label);
      btn.addEventListener('pointerdown', (event) => event.stopPropagation());
      btn.addEventListener('click', () => openVoice(i));
      hotspots.append(btn);
      spots[i] = { btn, building: b, voice: i };
    });
  };

  const layoutSpots = () => {
    spots.forEach((spot) => {
      if (!spot) return;
      const p = spot.building.spot;
      if (!p) return;
      const x = view.x + p.x * view.scale;
      const y = view.y + p.y * view.scale;
      const s = clamp(view.scale * 2.1, 0.72, 1.45);
      spot.btn.style.transform = `translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0) scale(${s.toFixed(3)})`;
      spot.btn.style.opacity = String(clamp(view.scale * 1.45, 0.5, 1));
    });
  };

  /* ------------------------------------------------------------------------
     interactions — pan, pinch, wheel, click
     ------------------------------------------------------------------------ */
  const pointers = new Map();
  let panning = false;
  let last = { x: 0, y: 0 };
  let moved = 0;
  let pinch = null;

  const localPoint = (event) => {
    const rect = canvas.getBoundingClientRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top };
  };

  canvas.addEventListener('pointerdown', (event) => {
    if (event.button !== undefined && event.button !== 0) return;
    cancelAnim();
    const p = localPoint(event);
    pointers.set(event.pointerId, p);
    try { canvas.setPointerCapture(event.pointerId); } catch (_) {}
    if (pointers.size === 1) {
      panning = true;
      moved = 0;
      last = p;
      canvas.classList.add('is-grabbing');
    } else if (pointers.size === 2) {
      panning = false;
      const [a, b] = Array.from(pointers.values());
      pinch = {
        dist: Math.hypot(a.x - b.x, a.y - b.y),
        mid: { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 }
      };
    }
  });

  canvas.addEventListener('pointermove', (event) => {
    if (!pointers.has(event.pointerId)) return;
    const p = localPoint(event);
    pointers.set(event.pointerId, p);

    if (pointers.size === 2 && pinch) {
      const [a, b] = Array.from(pointers.values());
      const dist = Math.hypot(a.x - b.x, a.y - b.y);
      const mid = { x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
      const factor = dist / Math.max(1, pinch.dist);
      zoomAt(mid.x, mid.y, factor);
      view.x += mid.x - pinch.mid.x;
      view.y += mid.y - pinch.mid.y;
      applyView();
      pinch = { dist, mid };
      return;
    }

    if (!panning) return;
    const dx = p.x - last.x;
    const dy = p.y - last.y;
    moved += Math.abs(dx) + Math.abs(dy);
    view.x += dx;
    view.y += dy;
    last = p;
    applyView();
  });

  const endPointer = (event) => {
    if (pointers.has(event.pointerId)) pointers.delete(event.pointerId);
    if (pointers.size === 0) {
      const wasPanning = panning;
      const travel = moved;
      panning = false;
      canvas.classList.remove('is-grabbing');
      pinch = null;
      if (wasPanning && travel < 6) handleCanvasClick(event);
    } else if (pointers.size === 1) {
      const [only] = Array.from(pointers.values());
      last = only;
      panning = true;
      moved = 0;
      pinch = null;
    }
  };
  canvas.addEventListener('pointerup', endPointer);
  canvas.addEventListener('pointercancel', endPointer);
  canvas.addEventListener('pointerleave', (event) => {
    if (pointers.size === 0) canvas.classList.remove('is-grabbing');
  });

  canvas.addEventListener('wheel', (event) => {
    event.preventDefault();
    const p = localPoint(event);
    const factor = Math.exp(-event.deltaY * 0.0014);
    zoomAt(p.x, p.y, factor);
  }, { passive: false });

  const COLD_LINES = [
    'Sector 04 — a boardroom with the lights on a timer.',
    'Sector 11 — a television on for no one.',
    'Sector 07 — the cleaners have already been here.',
    'Sector 19 — a lamp left on for a plant that died in spring.',
    'Sector 02 — a laptop sleeps with the screen open.',
    'Sector 16 — the meeting that could have been an email is still going.',
    'Sector 23 — someone moved out. The curtains stayed.',
    'Sector 09 — the lights are on a sensor. When you stand still, they go out.'
  ];

  const handleCanvasClick = (event) => {
    const p = localPoint(event);
    const bx = (p.x - view.x) / view.scale;
    const by = (p.y - view.y) / view.scale;

    for (let i = buildings.length - 1; i >= 0; i -= 1) {
      const b = buildings[i];
      const box = b.box;
      if (!box) continue;
      if (bx >= box.x0 && bx <= box.x1 && by >= box.y0 && by <= box.y1) {
        if (b.warm >= 0) {
          openVoice(b.warm);
        } else {
          const line = COLD_LINES[Math.abs(Math.round(b.x + b.y)) % COLD_LINES.length];
          toast(line, 2800);
          Sound.tone(150 + (b.seed % 7) * 14, { dur: 0.4, gain: 0.015, type: 'triangle', send: 0.25 });
        }
        return;
      }
    }
    toast('Empty ground. No address, no light.', 2200);
  };

  /* ------------------------------------------------------------------------
     census / voices / drawer / doors
     ------------------------------------------------------------------------ */
  const KEY = 'the-null-atlas-census-v1';
  const found = new Set();
  let pendingFinal = false;
  let armed = false;
  let armTimer = 0;

  const els = {
    found: $('[data-found]'),
    dots: $('[data-dots]'),
    toggleCount: $('[data-toggle-count]'),
    drawer: $('[data-drawer]'),
    drawerList: $('[data-drawer-list]'),
    doors: $('[data-doors]'),
    dialog: $('[data-dialog]'),
    district: $('[data-voice-district]'),
    title: $('[data-voice-title]'),
    quote: $('[data-voice-quote]'),
    count: $('[data-voice-count]'),
    close: $('[data-close]'),
    final: $('[data-final]'),
    walk: $('[data-walk]'),
    reset: $('[data-reset]'),
    drawerOpen: $('[data-drawer-open]'),
    drawerClose: $('[data-drawer-close]'),
    focus: $('[data-focus]'),
    resetView: $('[data-reset-view]'),
    zoomIn: $('[data-zoom-in]'),
    zoomOut: $('[data-zoom-out]'),
    zoomFit: $('[data-zoom-fit]')
  };

  const DOORS = [
    { title: 'Last Call', href: 'club.html', at: 3, note: 'the bar' },
    { title: 'The Ascent', href: 'ascent.html', at: 6, note: 'the lift' },
    { title: 'Twelve Windows', href: 'windows.html', at: 9, note: 'the facade' },
    { title: 'No Arrival', href: 'film.html', at: 12, note: 'the film' }
  ];

  try {
    const raw = JSON.parse(localStorage.getItem(KEY) || '[]');
    if (Array.isArray(raw)) raw.forEach((i) => { if (Number.isInteger(i) && i >= 0 && i < 12) found.add(i); });
  } catch (_) {}

  const save = () => {
    try { localStorage.setItem(KEY, JSON.stringify([...found].sort((a, b) => a - b))); } catch (_) {}
  };

  const pad = (n) => String(n).padStart(2, '0');

  const renderHud = () => {
    if (els.found) els.found.textContent = pad(found.size);
    if (els.toggleCount) els.toggleCount.textContent = pad(found.size);
    if (els.dots) {
      Array.from(els.dots.children).forEach((d, i) => d.classList.toggle('is-on', i < found.size));
    }
    spots.forEach((spot, i) => {
      if (!spot) return;
      spot.btn.classList.toggle('is-found', found.has(i));
      spot.btn.classList.toggle('is-unfound', !found.has(i));
    });
  };

  const renderDrawer = () => {
    if (!els.drawerList) return;
    els.drawerList.replaceChildren();
    if (!found.size) {
      const li = document.createElement('li');
      li.className = 'drawer-empty';
      li.innerHTML = 'No voices yet.<br><span>The windows are still deciding.</span>';
      els.drawerList.append(li);
      return;
    }
    [...found].sort((a, b) => a - b).forEach((i) => {
      const v = VOICES[i];
      if (!v) return;
      const li = document.createElement('li');
      const no = document.createElement('b');
      no.textContent = pad(i + 1);
      const body = document.createElement('div');
      const title = document.createElement('strong');
      title.textContent = v.title;
      const meta = document.createElement('span');
      meta.textContent = v.district;
      const quote = document.createElement('em');
      quote.textContent = `\u201C${v.quote}\u201D`;
      body.append(title, meta, quote);
      li.append(no, body);
      els.drawerList.append(li);
    });
  };

  const renderDoors = () => {
    if (!els.doors) return;
    els.doors.replaceChildren();
    DOORS.forEach((door) => {
      const open = found.size >= door.at;
      const a = document.createElement('a');
      a.className = `door-chip${open ? '' : ' is-locked'}`;
      a.href = door.href;
      a.dataset.at = String(door.at);
      const b = document.createElement('b');
      b.textContent = door.title;
      const span = document.createElement('span');
      span.textContent = open ? door.note : `${door.at} voices to open`;
      a.append(b, span);
      a.addEventListener('click', (event) => {
        if (found.size >= door.at) return;
        event.preventDefault();
        toast(`Not yet. ${door.at} warm windows open this door.`, 2600);
      });
      els.doors.append(a);
    });
  };

  const renderAll = () => {
    renderHud();
    renderDrawer();
    renderDoors();
  };

  const openVoice = (index) => {
    const voice = VOICES[index];
    if (!voice) return;
    const isNew = !found.has(index);
    if (isNew) {
      found.add(index);
      save();
      pendingFinal = found.size === 12;
      Sound.chime();
      const door = DOORS.find((d) => d.at === found.size);
      if (door) toast(`A door has answered. ${door.title} is open.`, 4200);
    } else {
      Sound.tone(880, { dur: 1.1, gain: 0.018, send: 0.8 });
    }
    if (els.district) els.district.textContent = voice.district;
    if (els.title) els.title.textContent = voice.title;
    if (els.quote) els.quote.textContent = `\u201C${voice.quote}\u201D`;
    if (els.count) els.count.textContent = `${pad(found.size)} / 12`;
    renderAll();
    if (els.dialog && !els.dialog.open) {
      els.dialog.showModal();
      window.setTimeout(() => els.close?.focus({ preventScroll: true }), 60);
    }
  };

  const showFinal = () => {
    if (els.final && !els.final.open) els.final.showModal();
    Sound.chime();
  };

  const setDrawer = (open) => {
    if (!els.drawer) return;
    els.drawer.classList.toggle('is-open', open);
    els.drawer.setAttribute('aria-hidden', String(!open));
    els.drawer.inert = !open;
    els.drawerOpen?.setAttribute('aria-expanded', String(open));
    document.body.classList.toggle('is-locked', open);
    if (open) window.setTimeout(() => els.drawerClose?.focus({ preventScroll: true }), 120);
  };

  const reset = () => {
    found.clear();
    pendingFinal = false;
    localStorage.removeItem(KEY);
    spots.forEach((spot) => spot?.btn.classList.remove('is-found', 'is-unfound', 'is-focused'));
    if (els.reset) {
      els.reset.classList.remove('is-armed');
      els.reset.textContent = 'Erase the night census';
    }
    armed = false;
    renderAll();
    if (els.dialog?.open) els.dialog.close();
    if (els.final?.open) els.final.close();
    toast('The night census has been erased. Twelve windows are warm again.', 3200);
    Sound.thud();
  };

  els.close?.addEventListener('click', () => els.dialog?.close());
  els.dialog?.addEventListener('click', (event) => { if (event.target === els.dialog) els.dialog.close(); });
  els.dialog?.addEventListener('close', () => {
    if (!pendingFinal) return;
    pendingFinal = false;
    window.setTimeout(showFinal, 450);
  });
  els.walk?.addEventListener('click', reset);
  els.final?.addEventListener('click', (event) => { if (event.target === els.final) els.final.close(); });

  els.drawerOpen?.addEventListener('click', () => setDrawer(true));
  els.drawerClose?.addEventListener('click', () => setDrawer(false));
  els.drawer?.addEventListener('click', (event) => {
    if (event.target === els.drawer) setDrawer(false);
  });
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && els.drawer?.classList.contains('is-open')) setDrawer(false);
  });

  els.reset?.addEventListener('click', () => {
    if (!armed) {
      armed = true;
      els.reset.classList.add('is-armed');
      els.reset.textContent = 'sure? erase the night census';
      window.clearTimeout(armTimer);
      armTimer = window.setTimeout(() => {
        armed = false;
        els.reset.classList.remove('is-armed');
        els.reset.textContent = 'Erase the night census';
      }, 3200);
      return;
    }
    reset();
  });

  let focusCursor = 0;
  const findNext = () => {
    if (!spots.length) return;
    const unfound = spots.filter((s, i) => s && !found.has(i));
    const pool = unfound.length ? unfound : spots;
    const spot = pool[focusCursor % pool.length];
    focusCursor += 1;
    if (!spot) return;
    const b = spot.building;
    const s = clamp(Math.max(view.scale, 0.55), 0.55, 1.2);
    centerOn(b.spot.x, b.spot.y, s);
    spot.btn.classList.add('is-focused');
    window.setTimeout(() => spot.btn.classList.remove('is-focused'), 4200);
    toast(unfound.length ? `Somewhere near ${VOICES[spot.voice].district.split(' / ')[0]}. Look for the amber light.` : 'You have heard them all. The rest is just light.', 3200);
    Sound.ping();
  };

  els.focus?.addEventListener('click', findNext);
  els.resetView?.addEventListener('click', () => fitView(true));
  els.zoomIn?.addEventListener('click', () => {
    const { w, h } = viewSize();
    zoomAt(w / 2, h / 2, 1.35);
  });
  els.zoomOut?.addEventListener('click', () => {
    const { w, h } = viewSize();
    zoomAt(w / 2, h / 2, 1 / 1.35);
  });
  els.zoomFit?.addEventListener('click', () => fitView(true));

  document.addEventListener('keydown', (event) => {
    if (document.querySelector('dialog[open]')) return;
    if (els.drawer?.classList.contains('is-open')) return;
    if (event.key === '+' || event.key === '=') {
      const { w, h } = viewSize(); event.preventDefault(); zoomAt(w / 2, h / 2, 1.3);
    }
    if (event.key === '-' || event.key === '_') {
      const { w, h } = viewSize(); event.preventDefault(); zoomAt(w / 2, h / 2, 1 / 1.3);
    }
    if (event.key === '0') { event.preventDefault(); fitView(true); }
    if (event.key === 'f' || event.key === 'F') { event.preventDefault(); findNext(); }
    if (event.key.startsWith('Arrow')) {
      const step = 70;
      event.preventDefault();
      if (event.key === 'ArrowLeft') view.x += step;
      if (event.key === 'ArrowRight') view.x -= step;
      if (event.key === 'ArrowUp') view.y += step;
      if (event.key === 'ArrowDown') view.y -= step;
      applyView();
    }
  });

  /* ------------------------------------------------------------------------
     boot
     ------------------------------------------------------------------------ */
  const init = () => {
    buildCity();
    renderCity();
    createSpots();
    createPlaces();

    if (els.dots) {
      for (let i = 0; i < 12; i += 1) els.dots.append(document.createElement('i'));
    }
    if (els.drawer) els.drawer.inert = true;
    renderAll();

    resize();
    fitView(false);
    fitted = true;

    const params = new URLSearchParams(location.search);
    const jump = Number(params.get('voice'));
    if (Number.isInteger(jump) && jump >= 1 && jump <= 12) {
      const spot = spots[jump - 1];
      if (spot) window.setTimeout(() => {
        centerOn(spot.building.spot.x, spot.building.spot.y, 0.72);
        openVoice(jump - 1);
      }, 700);
    }

    const ro = 'ResizeObserver' in window ? new ResizeObserver(() => {
      const before = view.scale;
      resize();
      if (!fitted) return;
      view.scale = before;
      applyView();
    }) : null;
    ro?.observe(viewEl);

    window.addEventListener('resize', () => { resize(); applyView(); });
    // keep the rendered map crisp if the browser moves between screens
    window.addEventListener('pageshow', () => { resize(); applyView(); });
  };

  init();
})();
