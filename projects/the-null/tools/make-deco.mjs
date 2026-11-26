/**
 * THE NULL / DECO NOIR — scene plates.
 *
 * Draws the three original scene illustrations used by the new pages:
 *   assets/deco/lobby.svg     the Grand Lobby (landing + film)
 *   assets/deco/club.svg      the Last Call bar
 *   assets/deco/skyline.svg   a transparent skyline strip (elevator + film)
 *
 * Everything is generated vector artwork. No reference photography is used.
 * Run: node tools/make-deco.mjs
 */
import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

const OUT = resolve(fileURLToPath(new URL('../assets/deco/', import.meta.url)));
mkdirSync(OUT, { recursive: true });

const C = {
  ink: '#04050a',
  ink2: '#070a14',
  navy: '#071226',
  navy2: '#0a1b36',
  cobalt: '#0b2a6b',
  blue: '#1d46cf',
  azure: '#3f74ff',
  ice: '#a8c6ff',
  crimson: '#a30f24',
  red: '#ff2438',
  deepRed: '#4d0712',
  wine: '#2a0710',
  violet: '#3a2070',
  gold: '#c9a15a',
  goldL: '#f0d3a0',
  bone: '#f2e9da',
  chrome: '#cfd8e6',
};

/* ---------- tiny deterministic toolkit ---------- */
const mulberry = (seed) => () => {
  seed |= 0;
  seed = (seed + 0x6d2b79f5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
};
const n = (value) => Math.round(value * 100) / 100;

function defsCommon() {
  return `
  <filter id="soft" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="18"/></filter>
  <filter id="soft8" x="-80%" y="-80%" width="260%" height="260%"><feGaussianBlur stdDeviation="8"/></filter>
  <filter id="soft3" x="-60%" y="-60%" width="220%" height="220%"><feGaussianBlur stdDeviation="3.2"/></filter>
  <filter id="grain"><feTurbulence type="fractalNoise" baseFrequency=".9" numOctaves="3" stitchTiles="stitch"/><feColorMatrix type="saturate" values="0"/></filter>
  <radialGradient id="warmHalo"><stop stop-color="#ffcf8a" stop-opacity=".85"/><stop offset=".42" stop-color="#ff9a3c" stop-opacity=".26"/><stop offset="1" stop-color="#ff7a18" stop-opacity="0"/></radialGradient>
  <radialGradient id="blueHalo"><stop stop-color="#8fb7ff" stop-opacity=".8"/><stop offset=".5" stop-color="#2458ff" stop-opacity=".22"/><stop offset="1" stop-color="#0a2a80" stop-opacity="0"/></radialGradient>
  <radialGradient id="redHalo"><stop stop-color="#ff5a63" stop-opacity=".72"/><stop offset=".5" stop-color="#c1102a" stop-opacity=".24"/><stop offset="1" stop-color="#6b0714" stop-opacity="0"/></radialGradient>
  <linearGradient id="chrome" x1="0" y1="0" x2="1" y2="0">
    <stop stop-color="#5f6d80"/><stop offset=".22" stop-color="#e8eef7"/><stop offset=".42" stop-color="#9ba8ba"/>
    <stop offset=".6" stop-color="#f7fbff"/><stop offset=".82" stop-color="#7b8899"/><stop offset="1" stop-color="#d6dfeb"/>
  </linearGradient>
  <linearGradient id="goldLine" x1="0" y1="0" x2="1" y2="0"><stop stop-color="#7d5a27"/><stop offset=".5" stop-color="#f0d3a0"/><stop offset="1" stop-color="#7d5a27"/></linearGradient>
  <linearGradient id="mirror" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#9fc0e8"/><stop offset=".28" stop-color="#42658f"/><stop offset=".62" stop-color="#101a2e"/><stop offset="1" stop-color="#05070d"/></linearGradient>
  <linearGradient id="martiniBody" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#eaf2ff" stop-opacity=".4"/><stop offset=".5" stop-color="#7fa5d8" stop-opacity=".16"/><stop offset="1" stop-color="#eaf2ff" stop-opacity=".06"/></linearGradient>
  <linearGradient id="martiniBodyRed" x1="0" y1="0" x2="1" y2="1"><stop stop-color="#ffd7a0" stop-opacity=".35"/><stop offset=".5" stop-color="#ff5a63" stop-opacity=".14"/><stop offset="1" stop-color="#ffd7a0" stop-opacity=".05"/></linearGradient>
  <linearGradient id="martiniBlue" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#bcd6ff"/><stop offset=".5" stop-color="#3f74ff"/><stop offset="1" stop-color="#0b2a6b"/></linearGradient>
  <linearGradient id="martiniWine" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#ffb3a8"/><stop offset=".5" stop-color="#c1122b"/><stop offset="1" stop-color="#4d0712"/></linearGradient>
  <linearGradient id="velvet" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#7d1424"/><stop offset=".4" stop-color="#3c0812"/><stop offset="1" stop-color="#170409"/></linearGradient>
  <linearGradient id="glassBlue" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#0a1a3d"/><stop offset=".45" stop-color="#0e2f78"/><stop offset=".8" stop-color="#2a5bd6"/><stop offset="1" stop-color="#5d8cff"/></linearGradient>
  <linearGradient id="glassRed" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#170309"/><stop offset=".42" stop-color="#5c0a18"/><stop offset=".8" stop-color="#c4142c"/><stop offset="1" stop-color="#ff4a3d"/></linearGradient>`;
}

function stars(seed, x, y, w, h, count = 40) {
  const rnd = mulberry(seed);
  let out = '';
  for (let i = 0; i < count; i += 1) {
    const sx = x + rnd() * w;
    const sy = y + rnd() * h * 0.55;
    const r = rnd() * 1.3 + 0.35;
    out += `<circle cx="${n(sx)}" cy="${n(sy)}" r="${n(r)}" fill="#dce8ff" opacity="${n(0.15 + rnd() * 0.55)}"/>`;
  }
  return out;
}

/** A stepped art-deco skyline with lit windows, clipped by the caller. */
function skyline({ x, y, w, h, seed = 7, body = '#040914', lit = '#ffc46b', dim = '#3d6fd8', density = 1 }) {
  const rnd = mulberry(seed);
  let out = '';
  let cx = x - 30;
  while (cx < x + w + 30) {
    const bw = 22 + rnd() * 62;
    const bh = h * (0.42 + rnd() * 0.58);
    const top = y + h - bh;
    out += `<rect x="${n(cx)}" y="${n(top)}" width="${n(bw)}" height="${n(bh)}" fill="${body}"/>`;
    // stepped crown / setbacks
    const step = bw * (0.28 + rnd() * 0.22);
    out += `<rect x="${n(cx + (bw - step) / 2)}" y="${n(top - 10 - rnd() * 26)}" width="${n(step)}" height="30" fill="${body}"/>`;
    if (rnd() > 0.72) {
      const sw = Math.max(1.4, bw * 0.045);
      out += `<rect x="${n(cx + bw / 2 - sw / 2)}" y="${n(top - 46 - rnd() * 40)}" width="${n(sw)}" height="48" fill="${body}"/>`;
    }
    // windows
    const cols = Math.max(2, Math.floor(bw / 8));
    const rows = Math.max(2, Math.floor(bh / 13));
    const padX = bw * 0.14;
    const cellW = (bw - padX * 2) / cols;
    const cellH = (bh - 12) / rows;
    for (let r = 0; r < rows; r += 1) {
      for (let c = 0; c < cols; c += 1) {
        if (rnd() > 0.46 * density + 0.28) continue;
        const warm = rnd() > 0.72;
        out += `<rect x="${n(cx + padX + c * cellW + cellW * 0.16)}" y="${n(top + 8 + r * cellH)}" width="${n(Math.max(1.3, cellW * 0.52))}" height="${n(Math.max(1.6, cellH * 0.42))}" fill="${warm ? lit : dim}" opacity="${n(warm ? 0.55 + rnd() * 0.45 : 0.12 + rnd() * 0.3)}"/>`;
      }
    }
    cx += bw + 3 + rnd() * 12;
  }
  return out;
}

/** Perspective checkerboard. */
function checkerFloor({ top, bottom, left = 0, right = 2000, vpx = 1000, rows = 7, cols = 26 }) {
  const yAt = (k) => top + (bottom - top) * Math.pow(k / rows, 1.55);
  const xAt = (j, y) => {
    const t = (y - top) / (bottom - top);
    const bottomX = left + ((right - left) * j) / cols;
    return vpx + (bottomX - vpx) * (0.18 + t * 0.82);
  };
  let out = '';
  for (let k = 0; k < rows; k += 1) {
    const y0 = yAt(k);
    const y1 = yAt(k + 1);
    for (let j = 0; j < cols; j += 1) {
      const p = [
        [xAt(j, y0), y0],
        [xAt(j + 1, y0), y0],
        [xAt(j + 1, y1), y1],
        [xAt(j, y1), y1],
      ];
      const d = p.map(([px, py]) => `${n(px)} ${n(py)}`).join(' L');
      const light = (k + j) % 2 === 0;
      out += `<path d="M${d} Z" fill="${light ? '#cdc5b6' : '#08080e'}" opacity="${light ? 0.5 : 0.86}"/>`;
    }
  }
  return out;
}

/* =====================================================================
   LOBBY — 2000 x 1200
   ===================================================================== */
function lobby() {
  const W = 2000;
  const H = 1200;
  const windows = [
    { x: 130, y: 118, w: 480, h: 742, seed: 31, tone: 'red', glow: 'redHalo' },
    { x: 760, y: 86, w: 480, h: 774, seed: 12, tone: 'blue', glow: 'blueHalo', figure: true },
    { x: 1390, y: 118, w: 480, h: 742, seed: 44, tone: 'blue', glow: 'blueHalo' },
  ];

  const arch = (x, y, w, h) => {
    const r = w / 2;
    return `M${x} ${y + r} A${r} ${r} 0 0 1 ${x + w} ${y + r} L${x + w} ${y + h} L${x} ${y + h} Z`;
  };

  let out = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" width="${W}" height="${H}">
  <defs>${defsCommon()}`;

  windows.forEach((win, i) => {
    out += `
      <clipPath id="win${i}"><path d="${arch(win.x, win.y, win.w, win.h)}"/></clipPath>
      <linearGradient id="sky${i}" x1="0" y1="0" x2="0" y2="1">
        <stop stop-color="${win.tone === 'red' ? '#0b0205' : '#03060f'}"/>
        <stop offset=".42" stop-color="${win.tone === 'red' ? '#3d060f' : '#071a3f'}"/>
        <stop offset=".78" stop-color="${win.tone === 'red' ? '#8c1020' : '#123b8f'}"/>
        <stop offset="1" stop-color="${win.tone === 'red' ? '#e0332f' : '#4f7dff'}"/>
      </linearGradient>
      <radialGradient id="winGlow${i}" cx=".5" cy=".82" r=".62">
        <stop stop-color="${win.tone === 'red' ? '#ff4a3d' : '#6f9bff'}" stop-opacity=".55"/>
        <stop offset="1" stop-color="${win.tone === 'red' ? '#8c1020' : '#123b8f'}" stop-opacity="0"/>
      </radialGradient>`;
  });

  out += `</defs>`;

  // room shell
  out += `<rect width="${W}" height="${H}" fill="url(#roomBg)"/>`;
  out += `<defs><linearGradient id="roomBg" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#020308"/><stop offset=".55" stop-color="#070a14"/><stop offset="1" stop-color="#020307"/></linearGradient>
    <radialGradient id="roomGlow" cx=".62" cy=".55" r=".7"><stop stop-color="#12234a" stop-opacity=".55"/><stop offset="1" stop-color="#04050a" stop-opacity="0"/></radialGradient>
    <linearGradient id="wallPanel" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#080b15"/><stop offset="1" stop-color="#05070d"/></linearGradient></defs>`;
  out += `<rect width="${W}" height="${H}" fill="url(#roomGlow)"/>`;

  // wall panel seams + hairlines
  for (let x = 60; x < W; x += 106) {
    out += `<rect x="${x}" y="0" width="1" height="880" fill="#c9a15a" opacity=".05"/>`;
  }
  out += `<rect x="0" y="852" width="${W}" height="2" fill="url(#goldLine)" opacity=".28"/>`;

  // windows
  windows.forEach((win, i) => {
    const { x, y, w, h, seed, tone } = win;
    const r = w / 2;
    out += `<g clip-path="url(#win${i})">`;
    out += `<rect x="${x}" y="${y}" width="${w}" height="${h}" fill="url(#sky${i})"/>`;
    out += `<rect x="${x}" y="${y + h * 0.45}" width="${w}" height="${h * 0.55}" fill="url(#winGlow${i})"/>`;
    out += stars(seed, x, y + 10, w, h * 0.5, 56);
    out += `<g opacity=".97">${skyline({
      x,
      y: y + h * 0.32,
      w,
      h: h * 0.68,
      seed,
      body: tone === 'red' ? '#120208' : '#03070f',
      lit: tone === 'red' ? '#ffd08a' : '#ffc46b',
      dim: tone === 'red' ? '#ff8a6a' : '#4d7dff',
      density: 0.9,
    })}</g>`;
    // ground haze
    out += `<rect x="${x}" y="${y + h * 0.72}" width="${w}" height="${h * 0.28}" fill="${tone === 'red' ? '#ff3a2f' : '#3f74ff'}" opacity=".12" filter="url(#soft)"/>`;
    // glass reflection
    out += `<path d="M${x + 20} ${y + h} L${x + w * 0.55} ${y + 40} L${x + w * 0.72} ${y + 40} L${x + 30} ${y + h} Z" fill="#dce9ff" opacity=".035"/>`;
    out += `</g>`;
    // mullions
    const transom = y + r + (h - r) * 0.16;
    out += `<g fill="none" stroke="#b9c6d8" stroke-opacity=".5">`;
    out += `<path d="${arch(x, y, w, h)}" stroke-width="4"/>`;
    out += `<path d="${arch(x + 8, y + 8, w - 16, h - 12)}" stroke-width="1.2" stroke-opacity=".35"/>`;
    out += `<path d="M${x + w / 2} ${y + 2} V${y + h}" stroke-width="3"/>`;
    out += `<path d="M${x + w * 0.27} ${y + r * 0.55} V${y + h} M${x + w * 0.73} ${y + r * 0.55} V${y + h}" stroke-width="1.6" stroke-opacity=".4"/>`;
    out += `<path d="M${x + 4} ${transom} H${x + w - 4}" stroke-width="2.4" stroke-opacity=".55"/>`;
    out += `</g>`;
    // stone reveal
    out += `<path d="${arch(x - 10, y - 10, w + 20, h + 10)}" fill="none" stroke="#0a0d16" stroke-width="14"/>`;
    out += `<path d="${arch(x - 12, y - 12, w + 24, h + 12)}" fill="none" stroke="#c9a15a" stroke-opacity=".16" stroke-width="1.4"/>`;
    // pilaster capitals between windows
    if (i < windows.length - 1) {
      const px = x + w + 55;
      out += `<g opacity=".9"><rect x="${px}" y="${y - 30}" width="10" height="${h + 60}" fill="url(#chrome)" opacity=".22"/>
        <path d="M${px - 18} ${y - 30}h46M${px - 18} ${y + 26}h46M${px - 13} ${y + 44}h36" stroke="#c9a15a" stroke-opacity=".4" stroke-width="1.4"/>
        <path d="M${px - 18} ${y - 30}l18 -14 18 14" fill="none" stroke="#c9a15a" stroke-opacity=".3" stroke-width="1.2"/></g>`;
    }
  });

  // lone figure at the centre window, facing out
  const fx = 1000;
  const fy = 858;
  out += `<g opacity=".92">
    <ellipse cx="${fx}" cy="${fy + 4}" rx="46" ry="7" fill="#000" opacity=".55"/>
    <path d="M${fx - 17} ${fy - 96} q17 -22 34 0 l10 40 -7 56 h-40 l-7 -56 z" fill="#010205"/>
    <path d="M${fx - 17} ${fy - 96} q17 -22 34 0" fill="none" stroke="#8fb7ff" stroke-opacity=".5" stroke-width="1.4"/>
    <circle cx="${fx}" cy="${fy - 112}" r="12.5" fill="#010205"/>
    <path d="M${fx - 12} ${fy - 116} a13 13 0 0 1 24 0" fill="none" stroke="#ff5a63" stroke-opacity=".35" stroke-width="1.2"/>
    <path d="M${fx - 6} ${fy - 57} l-7 57 m20 -57 7 57" stroke="#010205" stroke-width="9" stroke-linecap="round"/>
  </g>`;

  // banquette — long, low, upholstered, with pleats and tufting
  out += `<g>
    <path d="M-20 882 Q420 866 1000 876 T2020 882 V968 H-20 Z" fill="url(#velvet)"/>
    <path d="M-20 882 Q420 866 1000 876 T2020 882" fill="none" stroke="#ff7a86" stroke-opacity=".26" stroke-width="2"/>
    <path d="M-20 968 Q420 954 1000 962 T2020 968 V1006 H-20 Z" fill="#1b0409"/>
    <path d="M-20 968 Q420 954 1000 962 T2020 968" fill="none" stroke="#c9a15a" stroke-opacity=".22" stroke-width="1.2"/>
    ${Array.from({ length: 43 }, (_, i) => `<path d="M${-6 + i * 47} ${896 + Math.sin(i * 0.9) * 3} V${962}" stroke="#120208" stroke-opacity=".38" stroke-width="2"/>`).join('')}
    ${Array.from({ length: 22 }, (_, i) => `<ellipse cx="${20 + i * 92}" cy="${928 + Math.sin(i * 1.3) * 4}" rx="2.6" ry="3.4" fill="#ff9aa2" opacity=".16"/>`).join('')}
    <g opacity=".9">
      <rect x="106" y="922" width="196" height="54" rx="27" fill="#22050b"/>
      <rect x="106" y="922" width="196" height="54" rx="27" fill="none" stroke="#ff7a86" stroke-opacity=".2"/>
      <rect x="106" y="928" width="196" height="8" rx="4" fill="#ff7a86" opacity=".08"/>
      <rect x="1638" y="918" width="212" height="58" rx="29" fill="#22050b"/>
      <rect x="1638" y="918" width="212" height="58" rx="29" fill="none" stroke="#ff7a86" stroke-opacity=".2"/>
      <rect x="1638" y="924" width="212" height="8" rx="4" fill="#ff7a86" opacity=".08"/>
    </g>
  </g>`;

  // floor
  out += `<g>
    <rect x="0" y="1000" width="${W}" height="200" fill="#05060b"/>
    ${checkerFloor({ top: 1000, bottom: 1200, left: -320, right: 2320, vpx: 1000, rows: 6, cols: 20 })}
    <rect x="0" y="1000" width="${W}" height="200" fill="#04050a" opacity=".32"/>
    <ellipse cx="370" cy="1140" rx="330" ry="130" fill="#c1122b" opacity=".22" filter="url(#soft)"/>
    <ellipse cx="1000" cy="1130" rx="430" ry="140" fill="#1d46cf" opacity=".24" filter="url(#soft)"/>
    <ellipse cx="1560" cy="1120" rx="380" ry="130" fill="#ffb35c" opacity=".16" filter="url(#soft)"/>
    <rect x="0" y="1000" width="${W}" height="16" fill="#03040a"/>
    <path d="M0 1000 H2000" stroke="#c9a15a" stroke-opacity=".32" stroke-width="1"/>
    <path d="M0 1014 H2000" stroke="#000" stroke-opacity=".6" stroke-width="10" filter="url(#soft8)"/>
  </g>`;

  // mirrored table, bottle, martini
  out += `<g>
    <ellipse cx="1548" cy="1136" rx="342" ry="74" fill="#05070d" opacity=".85"/>
    <ellipse cx="1548" cy="1128" rx="330" ry="70" fill="url(#mirror)" opacity=".95"/>
    <ellipse cx="1548" cy="1128" rx="330" ry="70" fill="none" stroke="#c9a15a" stroke-opacity=".55" stroke-width="1.6"/>
    <ellipse cx="1548" cy="1128" rx="314" ry="60" fill="none" stroke="#dce9ff" stroke-opacity=".14"/>
    <path d="M1250 1128 q150 -34 298 -34 t298 34" fill="none" stroke="#dce9ff" stroke-opacity=".18"/>
    <ellipse cx="1548" cy="1120" rx="190" ry="34" fill="#ffb35c" opacity=".1" filter="url(#soft8)"/>
    ${bottle(1420, 1128, 1.16)}
    ${martini(1668, 1128, 1.12)}
    <ellipse cx="1668" cy="1128" rx="46" ry="8" fill="#05070d" opacity=".5"/>
  </g>`;

  // chandelier
  out += chandelier(1560, -30);

  // light beams + vignette
  out += `<g opacity=".5">
    <ellipse cx="1560" cy="560" rx="250" ry="470" fill="url(#warmHalo)" opacity=".35" filter="url(#soft)"/>
  </g>`;
  out += `<defs><radialGradient id="vig" cx=".5" cy=".45" r=".78"><stop offset=".45" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".85"/></radialGradient></defs>`;
  out += `<rect width="${W}" height="${H}" fill="url(#vig)"/>`;

  // gold frame
  out += `<rect x="26" y="26" width="${W - 52}" height="${H - 52}" fill="none" stroke="#c9a15a" stroke-opacity=".3" stroke-width="1.2"/>
  <rect x="34" y="34" width="${W - 68}" height="${H - 68}" fill="none" stroke="#c9a15a" stroke-opacity=".12" stroke-width=".8"/>`;
  out += cornerMarks(W, H);

  out += `</svg>`;
  return out;
}

function cornerMarks(W, H) {
  const m = 44;
  const s = 60;
  const g = (x, y, dx, dy) => `<g stroke="#c9a15a" stroke-opacity=".55" stroke-width="1.4" fill="none">
    <path d="M${x} ${y + dy * s} V${y} H${x + dx * s}"/>
    <path d="M${x + dx * 12} ${y + dy * (s - 12)} V${y + dy * 12} H${x + dx * (s - 12)}" stroke-opacity=".3"/>
    <path d="M${x + dx * 4} ${y + dy * 14} l${dx * 10} ${dy * 10}" stroke-opacity=".5"/>
  </g>`;
  return g(m, m, 1, 1) + g(W - m, m, -1, 1) + g(m, H - m, 1, -1) + g(W - m, H - m, -1, -1);
}

function bottle(x, y, s = 1) {
  return `<g transform="translate(${x} ${y}) scale(${s})">
    <ellipse cx="0" cy="2" rx="26" ry="6" fill="#000" opacity=".5"/>
    <path d="M-21 0 V-88 Q-21 -106 -8 -114 V-136 H8 V-114 Q21 -106 21 -88 V0 Z" fill="#04060b"/>
    <path d="M20 0 V-88 Q20 -106 8 -114 V-136" fill="none" stroke="#ff5a63" stroke-opacity=".5" stroke-width="1.4"/>
    <path d="M-19 -4 V-84" stroke="#dce9ff" stroke-opacity=".22" stroke-width="1.2"/>
    <rect x="-9" y="-145" width="18" height="10" rx="2" fill="#c9a15a" opacity=".75"/>
    <rect x="-15" y="-62" width="30" height="36" fill="#efe2c4" opacity=".17"/>
    <path d="M-15 -54 h30 M-15 -38 h30" stroke="#c9a15a" stroke-opacity=".35" stroke-width=".8"/>
    <path d="M-12 -66 q12 -6 24 0" fill="none" stroke="#c9a15a" stroke-opacity=".3"/>
  </g>`;
}

function martini(x, y, scale = 1, tone = 'blue') {
  const liquid = tone === 'red' ? 'martiniWine' : 'martiniBlue';
  const body = tone === 'red' ? 'martiniBodyRed' : 'martiniBody';
  return `<g transform="translate(${x} ${y}) scale(${scale})">
    <ellipse cx="0" cy="0" rx="30" ry="6" fill="#05070d" opacity=".6"/>
    <ellipse cx="0" cy="-2" rx="30" ry="6" fill="none" stroke="#dce9ff" stroke-opacity=".5" stroke-width="1.3"/>
    <path d="M0 -8 V-64" stroke="#dce9ff" stroke-opacity=".55" stroke-width="1.7"/>
    <path d="M0 -8 V-64" stroke="#ffffff" stroke-opacity=".25" stroke-width=".7" transform="translate(1 0)"/>
    <path d="M-62 -128 H62 L0 -64 Z" fill="url(#${body})" opacity=".55"/>
    <path d="M-55 -122 H55 L0 -69 Z" fill="url(#${liquid})"/>
    <path d="M-55 -122 H55" stroke="#eaf2ff" stroke-opacity=".8" stroke-width="1.6"/>
    <path d="M-62 -128 H62 L0 -64 Z" fill="none" stroke="#eaf2ff" stroke-opacity=".7" stroke-width="1.4"/>
    <path d="M-62 -128 H-38 L-8 -74" fill="none" stroke="#ffffff" stroke-opacity=".28" stroke-width="2"/>
    <path d="M14 -124 l10 -26" stroke="#d9b477" stroke-opacity=".8" stroke-width="1.4"/>
    <circle cx="14" cy="-121" r="5" fill="#6d8a3a"/>
    <circle cx="12.4" cy="-122.6" r="1.6" fill="#c8e08a" opacity=".7"/>
    <path d="M-58 -126 q6 -10 18 -8 q-10 2 -12 10 z" fill="#f0c987" opacity=".85"/>
  </g>`;
}

function chandelier(cx, top) {
  const tiers = [
    { y: 214, rx: 158, count: 21, w: 62 },
    { y: 300, rx: 122, count: 17, w: 56 },
    { y: 380, rx: 88, count: 13, w: 50 },
    { y: 452, rx: 54, count: 9, w: 44 },
  ];
  let out = `<g>`;
  out += `<ellipse cx="${cx}" cy="330" rx="330" ry="300" fill="url(#warmHalo)" opacity=".5" filter="url(#soft)"/>`;
  out += `<g stroke="url(#chrome)" stroke-width="3" opacity=".8">
    <path d="M${cx - 60} 0 V150 M${cx} 0 V120 M${cx + 60} 0 V150"/>
  </g>`;
  out += `<path d="M${cx - 74} 148 h148" stroke="#c9a15a" stroke-opacity=".5" stroke-width="1.4"/>`;
  tiers.forEach((tier, ti) => {
    const rx = tier.rx;
    const ry = rx * 0.3;
    for (let i = 0; i < tier.count; i += 1) {
      const a = (i / tier.count) * Math.PI * 2 + 0.12;
      const x = cx + Math.cos(a) * rx;
      const y = tier.y + Math.sin(a) * ry;
      const depth = (Math.sin(a) + 1) / 2;
      const op = 0.45 + depth * 0.55;
      out += `<g opacity="${n(op)}">
        <rect x="${n(x - 3.4)}" y="${n(y - tier.w - 6)}" width="6.8" height="${tier.w}" rx="3.4" fill="url(#chrome)"/>
        <circle cx="${n(x)}" cy="${n(y)}" r="9" fill="#fff7e6" opacity=".18" filter="url(#soft8)"/>
        <circle cx="${n(x)}" cy="${n(y)}" r="4.4" fill="#fff4dc"/>
      </g>`;
    }
    out += `<ellipse cx="${cx}" cy="${tier.y}" rx="${rx}" ry="${ry}" fill="none" stroke="#c9a15a" stroke-opacity=".2" stroke-width="1"/>`;
  });
  // central stem + finial
  out += `<rect x="${cx - 2}" y="120" width="4" height="360" fill="url(#chrome)" opacity=".55"/>`;
  out += `<path d="M${cx} 480 v34" stroke="#c9a15a" stroke-width="2" opacity=".7"/><circle cx="${cx}" cy="520" r="6" fill="#f0d3a0"/>`;
  out += `</g>`;
  return out;
}

/* =====================================================================
   CLUB — 1600 x 1200
   ===================================================================== */
function club() {
  const W = 1600;
  const H = 1200;
  let out = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" width="${W}" height="${H}"><defs>${defsCommon()}`;
  out += `<linearGradient id="clubSky" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#03040a"/><stop offset=".5" stop-color="#0a0d1c"/><stop offset="1" stop-color="#05060c"/></linearGradient>
  <linearGradient id="clubBack" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#14020a"/><stop offset=".55" stop-color="#570b1c"/><stop offset="1" stop-color="#1a0309"/></linearGradient>
  <linearGradient id="barTop" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#4b2a22"/><stop offset=".3" stop-color="#1a0d0b"/><stop offset="1" stop-color="#080505"/></linearGradient>
  <radialGradient id="ceiling" cx=".5" cy=".1" r=".75"><stop stop-color="#7fb0ff" stop-opacity=".95"/><stop offset=".45" stop-color="#1d46cf" stop-opacity=".5"/><stop offset="1" stop-color="#05070d" stop-opacity="0"/></radialGradient>
  <radialGradient id="redPool" cx=".5" cy=".5" r=".5"><stop stop-color="#ff2438" stop-opacity=".45"/><stop offset="1" stop-color="#a30f24" stop-opacity="0"/></radialGradient>
  <radialGradient id="goldPool" cx=".5" cy=".5" r=".5"><stop stop-color="#ffc46b" stop-opacity=".38"/><stop offset="1" stop-color="#c9a15a" stop-opacity="0"/></radialGradient></defs>`;
  out += `<rect width="${W}" height="${H}" fill="url(#clubSky)"/>`;

  // ceiling light well
  out += `<ellipse cx="800" cy="20" rx="470" ry="150" fill="#05070d"/>`;
  out += `<ellipse cx="800" cy="14" rx="430" ry="120" fill="url(#ceiling)"/>`;
  out += `<ellipse cx="800" cy="14" rx="430" ry="120" fill="none" stroke="#8fb7ff" stroke-opacity=".55" stroke-width="2"/>`;
  out += `<ellipse cx="800" cy="14" rx="452" ry="140" fill="none" stroke="#c9a15a" stroke-opacity=".3"/>`;
  // light cone
  out += `<path d="M420 60 L1080 60 L980 760 L500 760 Z" fill="#5d8cff" opacity=".07" filter="url(#soft)"/>`;
  out += `<path d="M620 70 L900 70 L860 700 L660 700 Z" fill="#9fc0e8" opacity=".06" filter="url(#soft)"/>`;

  // sweeping deco arches
  out += `<g fill="none" stroke="#c1122b" stroke-opacity=".55">
    <path d="M-40 900 Q120 260 800 230 Q1480 260 1640 900" stroke-width="26" opacity=".35"/>
    <path d="M40 940 Q180 330 800 300 Q1420 330 1560 940" stroke-width="3"/>
    <path d="M110 960 Q240 400 800 372 Q1360 400 1490 960" stroke-width="1.2" opacity=".6"/>
  </g>`;
  out += `<g fill="none" stroke="#7d0d1c" stroke-opacity=".5">
    <path d="M240 1000 Q320 520 800 490 Q1280 520 1360 1000" stroke-width="2"/>
  </g>`;

  // side red walls
  out += `<path d="M0 0 H250 Q150 460 190 1000 H0 Z" fill="url(#clubBack)" opacity=".85"/>`;
  out += `<path d="M1600 0 H1350 Q1450 460 1410 1000 H1600 Z" fill="url(#clubBack)" opacity=".85"/>`;
  out += `<path d="M250 0 Q150 460 190 1000" stroke="#ff5a63" stroke-opacity=".25" stroke-width="2" fill="none"/>`;
  out += `<path d="M1350 0 Q1450 460 1410 1000" stroke="#ff5a63" stroke-opacity=".25" stroke-width="2" fill="none"/>`;

  // wall sconces
  out += sconce(150, 470, 1);
  out += sconce(1450, 470, -1);

  // back bar niche with bottles
  out += `<g>
    <path d="M420 760 V470 q0 -170 380 -170 t380 170 v290 z" fill="#05070e"/>
    <path d="M440 752 V480 q0 -150 360 -150 t360 150 v272" fill="none" stroke="#c9a15a" stroke-opacity=".28" stroke-width="1.4"/>
    <path d="M452 742 V490 q0 -138 348 -138 t348 138 v252" fill="none" stroke="#ff5a63" stroke-opacity=".18" stroke-width="1"/>
    <rect x="470" y="360" width="660" height="392" fill="#0b1020" opacity=".7"/>
    <ellipse cx="800" cy="560" rx="300" ry="180" fill="#5d8cff" opacity=".14" filter="url(#soft)"/>
    <rect x="470" y="520" width="660" height="232" fill="#ff7a18" opacity=".08" filter="url(#soft)"/>
  </g>`;

  // bottle wall
  const rnd = mulberry(88);
  for (let row = 0; row < 3; row += 1) {
    const shelfY = 700 - row * 96;
    out += `<rect x="480" y="${shelfY + 6}" width="640" height="4" fill="#c9a15a" opacity=".28"/>`;
    for (let i = 0; i < 17; i += 1) {
      const bx = 500 + i * 37 + rnd() * 6;
      const bh = 48 + rnd() * 30;
      const bw = 10 + rnd() * 5;
      const tone = rnd();
      const top = shelfY + 6 - bh;
      const neckH = bh * 0.3;
      const bodyY = top + neckH;
      const bodyH = bh - neckH;
      const color = tone > 0.66 ? '#ff3a2f' : tone > 0.33 ? '#ffb35c' : '#5d8cff';
      out += `<g opacity=".9">
        <rect x="${bx}" y="${bodyY}" width="${bw}" height="${bodyH}" rx="${bw * 0.34}" fill="#0b0a10"/>
        <rect x="${bx}" y="${bodyY}" width="${bw}" height="${bodyH}" rx="${bw * 0.34}" fill="${color}" opacity=".22"/>
        <rect x="${bx + bw * 0.32}" y="${top}" width="${bw * 0.36}" height="${neckH + 6}" fill="#0b0a10"/>
        <rect x="${bx + bw * 0.32}" y="${top}" width="${bw * 0.36}" height="${neckH + 6}" fill="${color}" opacity=".18"/>
        <rect x="${bx + bw * 0.3}" y="${top - 3}" width="${bw * 0.4}" height="4" fill="#c9a15a" opacity=".5"/>
        <rect x="${bx + 1.5}" y="${bodyY + 5}" width="1.6" height="${bodyH - 10}" fill="#fff" opacity=".16"/>
        <rect x="${bx + 2}" y="${bodyY + bodyH * 0.42}" width="${bw - 4}" height="${bodyH * 0.24}" fill="#efe2c4" opacity=".12"/>
      </g>`;
    }
  }

  // bar counter
  out += `<g>
    <path d="M180 940 H1420 V1010 q0 26 -26 26 H206 q-26 0 -26 -26 z" fill="url(#barTop)"/>
    <path d="M180 940 H1420" stroke="#e0b986" stroke-opacity=".55" stroke-width="2"/>
    <path d="M180 1012 H1420" stroke="#ff2438" stroke-opacity=".8" stroke-width="3"/>
    <rect x="180" y="1020" width="1240" height="70" fill="#140306"/>
    <rect x="180" y="1080" width="1240" height="26" fill="#ff2438" opacity=".16" filter="url(#soft8)"/>
    <path d="M180 1044 H1420" stroke="#c1122b" stroke-opacity=".35" stroke-width="1"/>
    ${Array.from({ length: 8 }, (_, i) => `<path d="M${260 + i * 150} 940 v86" stroke="#c9a15a" stroke-opacity=".07" stroke-width="1"/>`).join('')}
  </g>`;

  // bartender
  const bx = 1040;
  out += `<g>
    <ellipse cx="${bx}" cy="760" rx="220" ry="250" fill="#5d8cff" opacity=".1" filter="url(#soft)"/>
    <ellipse cx="${bx}" cy="944" rx="150" ry="18" fill="#000" opacity=".55"/>
    <path d="M${bx - 78} 944 L${bx - 72} 806 Q${bx - 66} 758 ${bx - 30} 744 L${bx - 21} 700 H${bx + 21} L${bx + 30} 744 Q${bx + 66} 758 ${bx + 72} 806 L${bx + 78} 944 Z" fill="#04050a"/>
    <path d="M${bx - 72} 806 Q${bx - 66} 758 ${bx - 30} 744" fill="none" stroke="#8fb7ff" stroke-opacity=".28" stroke-width="1.6"/>
    <path d="M${bx + 72} 806 Q${bx + 66} 758 ${bx + 30} 744" fill="none" stroke="#ff5a63" stroke-opacity=".18" stroke-width="1.6"/>
    <!-- neck + collar -->
    <path d="M${bx - 12} 690 H${bx + 12} V706 H${bx - 12} Z" fill="#04050a"/>
    <path d="M${bx - 17} 700 L${bx - 2} 716 L${bx - 12} 722 Z M${bx + 17} 700 L${bx + 2} 716 L${bx + 12} 722 Z" fill="#e9e2d4" opacity=".88"/>
    <!-- shirt + lapels -->
    <path d="M${bx - 17} 704 H${bx + 17} L${bx + 6} 768 H${bx - 6} Z" fill="#e9e2d4" opacity=".82"/>
    <path d="M${bx - 17} 704 H${bx} V770 H${bx - 6} Z" fill="#0a0b12" opacity=".22"/>
    <path d="M${bx - 43} 748 L${bx - 18} 702 L${bx} 772 L${bx - 26} 816 Z" fill="#080a11"/>
    <path d="M${bx + 43} 748 L${bx + 18} 702 L${bx} 772 L${bx + 26} 816 Z" fill="#080a11"/>
    <path d="M${bx - 43} 748 L${bx - 18} 702 M${bx + 43} 748 L${bx + 18} 702" stroke="#c9a15a" stroke-opacity=".22" stroke-width="1"/>
    <!-- waistcoat -->
    <path d="M${bx - 26} 816 L${bx - 6} 772 H${bx + 6} L${bx + 26} 816 L${bx + 34} 900 H${bx - 34} Z" fill="#090810"/>
    <path d="M${bx - 20} 822 L${bx} 884 L${bx + 20} 822" fill="none" stroke="#c9a15a" stroke-opacity=".13"/>
    <path d="M${bx} 884 V930" stroke="#7a0c1a" stroke-opacity=".5" stroke-width="2"/>
    <!-- bow tie -->
    <path d="M${bx - 15} 708 L${bx - 3} 714 L${bx - 15} 720 Z M${bx + 15} 708 L${bx + 3} 714 L${bx + 15} 720 Z" fill="#7a0c1a"/>
    <rect x="${bx - 3.5}" y="710.5" width="7" height="6" rx="1.4" fill="#a30f24"/>
    <!-- head -->
    <rect x="${bx - 21}" y="632" width="42" height="66" rx="9" fill="#04050a"/>
    <path d="M${bx - 21} 648 Q${bx} 632 ${bx + 21} 648" fill="none" stroke="#a8c6ff" stroke-opacity=".22" stroke-width="1.6"/>
    <path d="M${bx + 16} 638 q10 26 0 54" fill="none" stroke="#ff5a63" stroke-opacity=".28" stroke-width="1.4"/>
    <g fill="#ff8a3c">
      <path d="M${bx - 13} 660 l7 7 -7 7 -7 -7 z"/>
      <path d="M${bx + 13} 660 l7 7 -7 7 -7 -7 z"/>
    </g>
    <g fill="#ffd7a0" opacity=".55" filter="url(#soft3)">
      <path d="M${bx - 13} 660 l7 7 -7 7 -7 -7 z"/>
      <path d="M${bx + 13} 660 l7 7 -7 7 -7 -7 z"/>
    </g>
    <!-- raised arm + shaker -->
    <path d="M${bx + 58} 772 Q${bx + 108} 738 ${bx + 118} 676" stroke="#04050a" stroke-width="27" stroke-linecap="round" fill="none"/>
    <path d="M${bx + 62} 764 Q${bx + 104} 736 ${bx + 112} 686" stroke="#8fb7ff" stroke-opacity=".2" stroke-width="2" fill="none"/>
    <path d="M${bx + 68} 786 q26 -8 34 -34" stroke="#e9e2d4" stroke-width="16" stroke-linecap="round" fill="none" opacity=".14"/>
    <g transform="translate(${bx + 122} 640) rotate(16)">
      <path d="M-23 0 h46 l-7 52 h-32 z" fill="url(#chrome)"/>
      <path d="M-27 -13 h54 v14 h-54 z" fill="#e8eef7"/>
      <path d="M-27 -13 h54" stroke="#5f6d80" stroke-opacity=".6"/>
      <path d="M-16 -8 v56" stroke="#fff" stroke-opacity=".28" stroke-width="2"/>
      <path d="M-23 0 h46" stroke="#5f6d80" stroke-width="1"/>
    </g>
    <!-- left arm resting on the bar -->
    <path d="M${bx - 64} 790 Q${bx - 106} 848 ${bx - 96} 918" stroke="#04050a" stroke-width="24" stroke-linecap="round" fill="none"/>
    <path d="M${bx - 100} 918 q14 10 26 0" stroke="#04050a" stroke-width="18" stroke-linecap="round" fill="none"/>
  </g>`;

  // bar props: glasses on the counter
  out += `<g opacity=".9">
    <path d="M420 906 h34 l-17 20 z" fill="#9fc0e8" opacity=".35"/>
    <path d="M420 906 h34 l-17 20 z" fill="none" stroke="#dce9ff" stroke-opacity=".5"/>
    <path d="M437 926 v12" stroke="#dce9ff" stroke-opacity=".4"/><ellipse cx="437" cy="939" rx="10" ry="2" fill="none" stroke="#dce9ff" stroke-opacity=".3"/>
    <path d="M1260 900 h30 l-15 18 z" fill="#ff3a2f" opacity=".35"/>
    <path d="M1260 900 h30 l-15 18 z" fill="none" stroke="#ffd7a0" stroke-opacity=".5"/>
    <path d="M1275 918 v12" stroke="#ffd7a0" stroke-opacity=".4"/>
  </g>`;

  // floor pools
  out += `<ellipse cx="300" cy="1120" rx="380" ry="130" fill="url(#goldPool)" filter="url(#soft)"/>`;
  out += `<ellipse cx="1200" cy="1120" rx="400" ry="130" fill="url(#redPool)" filter="url(#soft)"/>`;
  out += `<rect x="0" y="1020" width="${W}" height="180" fill="#04050a" opacity=".3"/>`;
  out += `<path d="M0 1020 H1600" stroke="#ff2438" stroke-opacity=".28"/>`;

  // foreground cocktail table
  out += `<g>
    <ellipse cx="500" cy="1122" rx="300" ry="58" fill="url(#mirror)" opacity=".62"/>
    <ellipse cx="500" cy="1122" rx="300" ry="58" fill="none" stroke="#c9a15a" stroke-opacity=".4" stroke-width="1.4"/>
    <path d="M500 1178 V1200" stroke="#c9a15a" stroke-opacity=".22" stroke-width="4"/>
    <ellipse cx="500" cy="1200" rx="90" ry="12" fill="#05070d" opacity=".8"/>
    ${martini(430, 1126, 1.08, 'red')}
    ${martini(570, 1128, 1.08, 'red')}
    <path d="M360 1118 q90 -20 170 -16" fill="none" stroke="#dce9ff" stroke-opacity=".2"/>
    <ellipse cx="430" cy="1126" rx="44" ry="6" fill="#05070d" opacity=".4"/>
    <ellipse cx="570" cy="1128" rx="44" ry="6" fill="#05070d" opacity=".4"/>
  </g>`;

  // vignette + frame
  out += `<defs><radialGradient id="vig2" cx=".5" cy=".42" r=".8"><stop offset=".4" stop-color="#000" stop-opacity="0"/><stop offset="1" stop-color="#000" stop-opacity=".9"/></radialGradient></defs>`;
  out += `<rect width="${W}" height="${H}" fill="url(#vig2)"/>`;
  out += `<rect x="22" y="22" width="${W - 44}" height="${H - 44}" fill="none" stroke="#c9a15a" stroke-opacity=".28"/>`;
  out += cornerMarks(W, H);
  out += `</svg>`;
  return out;
}

function sconce(x, y, dir) {
  return `<g>
    <ellipse cx="${x}" cy="${y}" rx="90" ry="120" fill="#ffb35c" opacity=".13" filter="url(#soft)"/>
    <path d="M${x} ${y - 170} V${y + 250}" stroke="#c9a15a" stroke-opacity=".5" stroke-width="2"/>
    <path d="M${x - 26} ${y - 6} q26 -22 52 0 l-8 30 q-18 12 -36 0 z" fill="#f2d7a0" opacity=".18"/>
    <path d="M${x - 20} ${y} q20 -18 40 0 l-6 22 q-14 10 -28 0 z" fill="#ffd9a0"/>
    <path d="M${x - 20} ${y} q20 -18 40 0" fill="none" stroke="#fff4dc" stroke-width="1.4"/>
    <path d="M${x} ${y - 14} v-56" stroke="#7d5a27" stroke-width="4" opacity=".8"/>
    <path d="M${x - 34} ${y + 34} h68" stroke="#c9a15a" stroke-opacity=".4" stroke-width="1.2"/>
    <path d="M${x - 24} ${y + 44} h48" stroke="#c9a15a" stroke-opacity=".18" stroke-width="1"/>
  </g>`;
}

function fanPlant(x, y, scale, dir) {
  let out = `<g transform="translate(${x} ${y}) scale(${scale * dir} ${scale})" fill="#020409">`;
  // pot
  out += `<path d="M-46 0 h92 l-12 54 h-68 z" fill="#080b12"/><path d="M-46 0 h92" stroke="#c9a15a" stroke-opacity=".3" stroke-width="1.2"/>`;
  // stems
  for (let i = 0; i < 9; i += 1) {
    const a = (-168 + i * 16) * Math.PI / 180;
    const len = 190 + (i % 3) * 55;
    const tipX = Math.cos(a) * len;
    const tipY = Math.sin(a) * len * 0.92;
    const w = 16 + (i % 4) * 4;
    const sideX = Math.cos(a + Math.PI / 2) * w;
    const sideY = Math.sin(a + Math.PI / 2) * w;
    out += `<path d="M0 -6 Q${n(tipX * 0.5 + sideX)} ${n(tipY * 0.55 + sideY)} ${n(tipX)} ${n(tipY)} Q${n(tipX * 0.55 - sideX)} ${n(tipY * 0.6 - sideY)} 0 -6 Z" opacity="${n(0.85 + (i % 3) * 0.05)}"/>`;
    out += `<path d="M0 -6 Q${n(tipX * 0.5)} ${n(tipY * 0.55)} ${n(tipX)} ${n(tipY)}" stroke="#0a0f1c" stroke-width="1.4" fill="none" opacity=".7"/>`;
  }
  out += `</g>`;
  return out;
}

/* =====================================================================
   SKYLINE STRIP — 2400 x 1100, transparent
   ===================================================================== */
function skylineScene() {
  const W = 2400;
  const H = 1100;
  const layers = [
    { seed: 17, y: 340, h: 700, body: '#02040a', dim: '#2a4fa8', warm: '#8a6a3a', alpha: 0.55 },
    { seed: 91, y: 130, h: 910, body: '#040814', dim: '#4d7dff', warm: '#ffc46b', alpha: 0.9 },
  ];

  let out = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 ${W} ${H}" width="${W}" height="${H}"><defs>
  <linearGradient id="haze" x1="0" y1="0" x2="0" y2="1"><stop stop-color="#3f74ff" stop-opacity="0"/><stop offset="1" stop-color="#3f74ff" stop-opacity=".3"/></linearGradient>
  <radialGradient id="cityGlow" cx=".5" cy=".86" r=".55"><stop stop-color="#5d8cff" stop-opacity=".4"/><stop offset="1" stop-color="#0a2a80" stop-opacity="0"/></radialGradient>
  <pattern id="dimWin" width="11" height="15" patternUnits="userSpaceOnUse">
    <rect x="2" y="3" width="3" height="4.5" fill="#4d7dff" opacity=".55"/>
    <rect x="2" y="10" width="3" height="1.4" fill="#4d7dff" opacity=".2"/>
  </pattern>
  <pattern id="warmWin" width="86" height="58" patternUnits="userSpaceOnUse">
    <rect x="8" y="9" width="4" height="5" fill="#ffc46b" opacity=".85"/>
    <rect x="36" y="30" width="3" height="4" fill="#ffc46b" opacity=".6"/>
    <rect x="64" y="14" width="4" height="5" fill="#9fc0e8" opacity=".55"/>
    <rect x="22" y="44" width="3" height="4" fill="#ffc46b" opacity=".4"/>
  </pattern>
  </defs>`;
  out += `<ellipse cx="1200" cy="930" rx="1050" ry="250" fill="url(#cityGlow)"/>`;

  layers.forEach((layer, li) => {
    const rnd = mulberry(layer.seed);
    const rects = [];
    let cx = -60;
    while (cx < W + 60) {
      const bw = 40 + rnd() * 90;
      const bh = layer.h * (0.4 + rnd() * 0.6);
      const top = layer.y + layer.h - bh;
      rects.push(`M${n(cx)} ${n(top)}h${n(bw)}v${n(bh)}h${n(-bw)}Z`);
      // stepped crown
      const cw = bw * (0.34 + rnd() * 0.2);
      rects.push(`M${n(cx + (bw - cw) / 2)} ${n(top - 10 - rnd() * 24)}h${n(cw)}v30h${n(-cw)}Z`);
      // spire
      if (rnd() > 0.7) {
        const sw = 3;
        rects.push(`M${n(cx + bw / 2 - sw / 2)} ${n(top - 44 - rnd() * 46)}h${sw}v50h${n(-sw)}Z`);
      }
      cx += bw + 2 + rnd() * 10;
    }
    const d = rects.join('');
    out += `<g opacity="${layer.alpha}"><path d="${d}" fill="${layer.body}"/>`;
    if (li === 1) {
      out += `<clipPath id="cityClip"><path d="${d}"/></clipPath>`;
      out += `<g clip-path="url(#cityClip)"><rect x="0" y="0" width="${W}" height="${H}" fill="url(#dimWin)"/><rect x="0" y="0" width="${W}" height="${H}" fill="url(#warmWin)" opacity=".8"/></g>`;
    }
    out += `</g>`;
  });

  out += `<rect x="0" y="760" width="${W}" height="340" fill="url(#haze)"/>`;
  out += `<rect x="0" y="1040" width="${W}" height="60" fill="#020409"/>`;
  out += `</svg>`;
  return out;
}

writeFileSync(resolve(OUT, 'lobby.svg'), lobby());
writeFileSync(resolve(OUT, 'club.svg'), club());
writeFileSync(resolve(OUT, 'skyline.svg'), skylineScene());
console.log('deco plates written to', OUT);
