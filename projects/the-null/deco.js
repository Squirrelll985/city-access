/* ==========================================================================
   THE NULL / DECO NOIR — shared behaviour + room logic
   ========================================================================== */
(() => {
  'use strict';

  const $ = (sel, root = document) => root.querySelector(sel);
  const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  const finePointer = window.matchMedia('(pointer:fine)').matches;
  const body = document.body;

  /* ------------------------------------------------------------------------
     sound — generated in the browser, never autoplayed
     ------------------------------------------------------------------------ */
  const Sound = (() => {
    let ctx = null;
    let master = null;
    let verb = null;
    let ambience = null;
    let ambientTimer = 0;
    let enabled = false;

    const build = () => {
      if (ctx) return ctx;
      const AC = window.AudioContext || window.webkitAudioContext;
      if (!AC) return null;
      ctx = new AC();
      master = ctx.createGain();
      master.gain.value = 0.5;
      master.connect(ctx.destination);

      const len = Math.floor(ctx.sampleRate * 2.4);
      const buf = ctx.createBuffer(2, len, ctx.sampleRate);
      for (let ch = 0; ch < 2; ch += 1) {
        const data = buf.getChannelData(ch);
        for (let i = 0; i < len; i += 1) {
          data[i] = (Math.random() * 2 - 1) * Math.pow(1 - i / len, 3.4);
        }
      }
      const conv = ctx.createConvolver();
      conv.buffer = buf;
      verb = ctx.createGain();
      verb.gain.value = 0.32;
      conv.connect(verb).connect(master);
      ctx._conv = conv;
      return ctx;
    };

    const now = () => (ctx ? ctx.currentTime : 0);

    const voice = (freq, { dur = 0.7, type = 'sine', gain = 0.05, delay = 0, pan = 0, glide = 0, send = 0.4 } = {}) => {
      if (!ctx || !enabled) return;
      const t = now() + delay;
      const osc = ctx.createOscillator();
      osc.type = type;
      osc.frequency.setValueAtTime(freq, t);
      if (glide) osc.frequency.exponentialRampToValueAtTime(Math.max(20, glide), t + dur);
      const g = ctx.createGain();
      g.gain.setValueAtTime(0.0001, t);
      g.gain.linearRampToValueAtTime(gain, t + 0.012);
      g.gain.exponentialRampToValueAtTime(0.0001, t + dur);
      const p = ctx.createStereoPanner ? ctx.createStereoPanner() : null;
      if (p) p.pan.value = pan;
      const out = p || g;
      osc.connect(g);
      if (p) g.connect(p);
      out.connect(master);
      if (send > 0) {
        const s = ctx.createGain();
        s.gain.value = send;
        out.connect(s).connect(ctx._conv);
      }
      osc.start(t);
      osc.stop(t + dur + 0.05);
    };

    const noise = ({ dur = 0.2, gain = 0.03, hp = 2400, delay = 0 } = {}) => {
      if (!ctx || !enabled) return;
      const t = now() + delay;
      const len = Math.floor(ctx.sampleRate * dur);
      const buf = ctx.createBuffer(1, len, ctx.sampleRate);
      const data = buf.getChannelData(0);
      for (let i = 0; i < len; i += 1) data[i] = (Math.random() * 2 - 1) * (1 - i / len);
      const src = ctx.createBufferSource();
      src.buffer = buf;
      const f = ctx.createBiquadFilter();
      f.type = 'highpass';
      f.frequency.value = hp;
      const g = ctx.createGain();
      g.gain.value = gain;
      src.connect(f).connect(g).connect(master);
      const s = ctx.createGain();
      s.gain.value = 0.25;
      g.connect(s).connect(ctx._conv);
      src.start(t);
    };

    const startAmbience = () => {
      if (!ctx || ambience) return;
      const g = ctx.createGain();
      g.gain.value = 0.0001;
      g.gain.linearRampToValueAtTime(0.05, now() + 4);
      const lp = ctx.createBiquadFilter();
      lp.type = 'lowpass';
      lp.frequency.value = 260;
      lp.Q.value = 0.6;

      const freqs = [55, 55.35, 82.5, 110.2];
      const oscs = freqs.map((f, i) => {
        const o = ctx.createOscillator();
        o.type = i % 2 ? 'triangle' : 'sine';
        o.frequency.value = f;
        const og = ctx.createGain();
        og.gain.value = i > 1 ? 0.22 : 0.5;
        o.connect(og).connect(lp);
        o.start();
        return o;
      });

      const lfo = ctx.createOscillator();
      lfo.frequency.value = 0.045;
      const lfoGain = ctx.createGain();
      lfoGain.gain.value = 90;
      lfo.connect(lfoGain).connect(lp.frequency);
      lfo.start();

      const noiseBuf = ctx.createBuffer(1, ctx.sampleRate * 4, ctx.sampleRate);
      const nd = noiseBuf.getChannelData(0);
      for (let i = 0; i < nd.length; i += 1) nd[i] = (Math.random() * 2 - 1) * 0.22;
      const ns = ctx.createBufferSource();
      ns.buffer = noiseBuf;
      ns.loop = true;
      const nf = ctx.createBiquadFilter();
      nf.type = 'bandpass';
      nf.frequency.value = 420;
      nf.Q.value = 0.5;
      const ng = ctx.createGain();
      ng.gain.value = 0.05;
      ns.connect(nf).connect(ng).connect(g);

      lp.connect(g).connect(master);
      ns.start();
      ambience = { g, oscs, lfo, ns };

      const notes = [220, 261.63, 293.66, 329.63, 392, 440];
      const tick = () => {
        if (!enabled) return;
        const f = notes[Math.floor(Math.random() * notes.length)];
        voice(f, { dur: 2.8, type: 'sine', gain: 0.012, pan: (Math.random() - 0.5) * 0.8, send: 0.9 });
        voice(f * 2.005, { dur: 2.2, type: 'sine', gain: 0.004, pan: 0, send: 0.9 });
        ambientTimer = window.setTimeout(tick, 7000 + Math.random() * 9000);
      };
      ambientTimer = window.setTimeout(tick, 5000);
    };

    const stopAmbience = () => {
      window.clearTimeout(ambientTimer);
      if (!ambience) return;
      try {
        ambience.g.gain.cancelScheduledValues(now());
        ambience.g.gain.setTargetAtTime(0.0001, now(), 0.4);
        window.setTimeout(() => {
          ambience?.oscs.forEach((o) => { try { o.stop(); } catch (_) {} });
          try { ambience?.lfo.stop(); } catch (_) {}
          try { ambience?.ns.stop(); } catch (_) {}
          ambience = null;
        }, 900);
      } catch (_) { ambience = null; }
    };

    const api = {
      get enabled() { return enabled; },
      async set(value) {
        enabled = Boolean(value);
        if (enabled) {
          build();
          if (ctx.state === 'suspended') await ctx.resume();
          startAmbience();
          api.ding();
        } else {
          stopAmbience();
          if (ctx && ctx.state === 'running') await ctx.suspend();
        }
        return enabled;
      },
      ping() { if (enabled) voice(1568, { dur: 1.4, gain: 0.045, send: 0.8 }); },
      ding() {
        if (!enabled) return;
        voice(1568, { dur: 1.6, gain: 0.05, send: 0.9 });
        voice(2093, { dur: 1.1, gain: 0.022, send: 0.9 });
        voice(784, { dur: 1.9, gain: 0.018, send: 0.9 });
      },
      clink() {
        if (!enabled) return;
        noise({ dur: 0.18, gain: 0.05, hp: 3200 });
        voice(2637, { dur: 0.22, gain: 0.02, send: 0.7 });
        voice(3520, { dur: 0.18, gain: 0.012, send: 0.6 });
      },
      pour() {
        if (!enabled) return;
        noise({ dur: 0.5, gain: 0.018, hp: 700 });
        voice(320, { dur: 0.5, gain: 0.014, glide: 420, type: 'triangle', send: 0.3 });
      },
      thud() {
        if (!enabled) return;
        voice(64, { dur: 0.9, gain: 0.07, glide: 42, send: 0.3 });
        voice(128, { dur: 0.4, gain: 0.02, glide: 70, send: 0.2 });
      },
      chime() {
        if (!enabled) return;
        [523.25, 659.25, 783.99].forEach((f, i) => voice(f, { dur: 3.2, gain: 0.02, delay: i * 0.18, send: 1 }));
      },
      tone: (f, o) => voice(f, o)
    };
    return api;
  })();

  /* ------------------------------------------------------------------------
     toast
     ------------------------------------------------------------------------ */
  const toastEl = $('[data-toast]');
  let toastTimer = 0;
  const toast = (message, duration = 3600) => {
    if (!toastEl) return;
    toastEl.textContent = message;
    toastEl.classList.add('is-on');
    window.clearTimeout(toastTimer);
    toastTimer = window.setTimeout(() => toastEl.classList.remove('is-on'), duration);
  };

  /* ------------------------------------------------------------------------
     sound toggle
     ------------------------------------------------------------------------ */
  const soundButtons = $$('[data-sound]');
  const paintSound = () => {
    const on = Sound.enabled;
    body.classList.toggle('is-sound', on);
    soundButtons.forEach((btn) => {
      btn.setAttribute('aria-pressed', String(on));
      const label = btn.querySelector('.sound-label');
      if (label) label.textContent = on ? 'Sound on' : 'Sound off';
      if (btn.classList.contains('foot-sound')) btn.textContent = on ? 'Sound on' : 'Sound off';
    });
  };
  soundButtons.forEach((btn) => {
    btn.addEventListener('click', async () => {
      const on = await Sound.set(!Sound.enabled);
      paintSound();
      if (on) toast('Room tone on. A very quiet city.');
    });
  });
  paintSound();

  /* ------------------------------------------------------------------------
     header + menu
     ------------------------------------------------------------------------ */
  const head = $('[data-head]');
  const onScroll = () => {
    if (!head) return;
    head.classList.toggle('is-stuck', window.scrollY > 32);
  };
  onScroll();
  window.addEventListener('scroll', onScroll, { passive: true });

  const menu = $('[data-menu-panel]');
  const menuBtn = $('[data-menu]');
  const setMenu = (open) => {
    if (!menu || !menuBtn) return;
    if (open) menu.hidden = false;
    requestAnimationFrame(() => menu.classList.toggle('is-open', open));
    menuBtn.setAttribute('aria-expanded', String(open));
    menuBtn.setAttribute('aria-label', open ? 'Close menu' : 'Open menu');
    body.classList.toggle('is-locked', open);
    if (open) {
      window.setTimeout(() => $('a', menu)?.focus({ preventScroll: true }), 320);
    } else {
      window.setTimeout(() => { if (menu.hidden === false) menu.hidden = true; }, 620);
    }
  };
  menuBtn?.addEventListener('click', () => setMenu(menuBtn.getAttribute('aria-expanded') !== 'true'));
  menu?.addEventListener('click', (event) => {
    if (event.target.closest('a')) setMenu(false);
  });
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && menuBtn?.getAttribute('aria-expanded') === 'true') {
      setMenu(false);
      menuBtn.focus({ preventScroll: true });
    }
  });

  /* ------------------------------------------------------------------------
     reveal on scroll
     ------------------------------------------------------------------------ */
  const revealItems = $$('[data-reveal]');
  if ('IntersectionObserver' in window && !reduced) {
    const io = new IntersectionObserver((entries) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        const el = entry.target;
        const siblings = Array.from(el.parentElement?.children || []).filter((n) => n.hasAttribute('data-reveal'));
        const index = Math.max(0, siblings.indexOf(el));
        el.style.transitionDelay = `${Math.min(index * 70, 280)}ms`;
        el.classList.add('is-in');
        io.unobserve(el);
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
    revealItems.forEach((el) => io.observe(el));
  } else {
    revealItems.forEach((el) => el.classList.add('is-in'));
  }
  requestAnimationFrame(() => {
    $$('.hero [data-reveal]').forEach((el) => el.classList.add('is-in'));
  });

  /* ------------------------------------------------------------------------
     page transition veil
     ------------------------------------------------------------------------ */
  const veil = document.createElement('div');
  veil.className = 'veil';
  veil.setAttribute('aria-hidden', 'true');
  veil.innerHTML = '<span>∅</span><i></i>';
  document.body.appendChild(veil);
  document.addEventListener('click', (event) => {
    if (event.defaultPrevented) return;
    const link = event.target.closest('a[href]');
    if (!link) return;
    const href = link.getAttribute('href');
    if (!href || href.startsWith('#') || href.startsWith('mailto:') || href.startsWith('tel:')) return;
    if (event.metaKey || event.ctrlKey || event.shiftKey || event.altKey || link.target === '_blank') return;
    const url = new URL(link.href, location.href);
    if (url.origin !== location.origin) return;
    if (reduced) return;
    event.preventDefault();
    veil.classList.add('is-on');
    window.setTimeout(() => { location.href = link.href; }, 330);
  });
  window.addEventListener('pageshow', () => veil.classList.remove('is-on'));

  /* ------------------------------------------------------------------------
     lobby — parallax, chandelier, service bell
     ------------------------------------------------------------------------ */
  const hero = $('.hero');
  if (hero) {
    const scene = $('[data-parallax]', hero);
    const note = $('[data-hero-note]');
    if (scene && finePointer && !reduced) {
      let raf = 0;
      let tx = 0;
      let ty = 0;
      const apply = () => {
        raf = 0;
        scene.style.setProperty('--px', `${tx.toFixed(2)}px`);
        scene.style.setProperty('--py', `${ty.toFixed(2)}px`);
      };
      hero.addEventListener('pointermove', (event) => {
        const rect = hero.getBoundingClientRect();
        const nx = (event.clientX - rect.left) / rect.width - 0.5;
        const ny = (event.clientY - rect.top) / rect.height - 0.5;
        tx = -nx * 18;
        ty = -ny * 12;
        if (!raf) raf = requestAnimationFrame(apply);
      }, { passive: true });
    }

    const dim = $('[data-dim]');
    const dimNote = 'You dim the chandelier. The room does not notice.';
    const defaultNote = 'The chandelier is on. Somebody paid for the electricity.';
    dim?.addEventListener('click', () => {
      const next = !body.classList.contains('is-dim');
      body.classList.toggle('is-dim', next);
      dim.setAttribute('aria-pressed', String(next));
      dim.querySelector('.control-val').textContent = next ? 'turn the lights up' : 'dim the chandelier';
      if (note) note.textContent = next ? dimNote : defaultNote;
      Sound.thud();
    });

    $('[data-ring]')?.addEventListener('click', () => {
      Sound.ding();
      if (note) note.textContent = 'No one is at the desk. The bell rings twice anyway.';
      toast('No one is at the desk. The city keeps its hours.');
      window.setTimeout(() => Sound.ding(), 900);
    });
  }

  /* expose for the room modules appended below */
  window.THE_NULL = { $, $$, toast, Sound, reduced, finePointer };
})();

/* ==========================================================================
   ROOM 01 — LAST CALL
   ========================================================================== */
(() => {
  const app = window.THE_NULL;
  if (!app) return;
  const { $, $$, toast, Sound } = app;
  const stage = $('.club-stage');
  if (!stage) return;

  const ING = {
    gin: { name: 'Cold gin', adj: 'Cold', noun: 'Martini', color: '#9fc0e8' },
    vermouth: { name: 'Sweet vermouth', adj: 'Bitter', noun: 'Americano', color: '#c1122b' },
    bitters: { name: 'Old bitters', adj: 'Burnt', noun: 'Old Fashioned', color: '#d07a2a' },
    champagne: { name: 'House champagne', adj: 'Golden', noun: 'Coupe', color: '#f0d3a0' },
    silence: { name: 'Silence', adj: 'Quiet', noun: 'Glass of Nothing', color: '#8a7ab8' }
  };

  const GUESTS = [
    {
      order: 'Something that tastes like a promotion.',
      name: 'the man in the good suit',
      answer: 'It looks expensive. I will photograph it and leave.',
      secret: 'You did not make me a drink. I will remember that.'
    },
    {
      order: 'The usual. But colder.',
      name: 'the woman with the phone face',
      answer: 'Perfect. I cannot feel it.',
      secret: 'It is cold. It is honest. I do not know what to do with it.'
    },
    {
      order: 'Whatever everyone else is having.',
      name: 'the boy from the twelfth floor',
      answer: 'It looks like everyone else\u2019s. That is the point.',
      secret: 'If I drink this, nobody will see me. Maybe that is why I came.'
    },
    {
      order: 'Something with no sugar.',
      name: 'the night manager',
      answer: 'Bitter. Beautiful. I will be gone before the ice melts.',
      secret: 'I thought I wanted another one. I wanted the room to stop asking.'
    },
    {
      order: 'Surprise me.',
      name: 'the one who came alone',
      answer: 'It is beautiful. I have already forgotten what I ordered.',
      secret: 'You listened. You did not mix anything. I will stay until the ice melts.'
    }
  ];

  const els = {
    guest: $('[data-guest-card]'),
    guestNo: $('[data-guest-no]'),
    guestTime: $('[data-guest-time]'),
    order: $('[data-guest-order]'),
    name: $('[data-guest-name]'),
    answer: $('[data-guest-answer]'),
    servedTag: $('[data-guest-served]'),
    servedDrink: $('[data-guest-drink]'),
    served: $('[data-served]'),
    convos: $('[data-convos]'),
    clock: $('[data-clock]'),
    hint: $('[data-hint]'),
    shaker: $('[data-shaker]'),
    layers: $$('[data-layer]', $('[data-shaker]') || document),
    shake: $('[data-shake]'),
    serve: $('[data-serve]'),
    empty: $('[data-empty]'),
    bottles: $$('[data-pour]'),
    tab: $('[data-tab]'),
    closing: $('[data-closing]'),
    closingCopy: $('[data-closing-copy]'),
    closingServed: $('[data-closing-served]'),
    closingConvos: $('[data-closing-convos]'),
    again: $('[data-again]')
  };

  let picks = [];
  let guestIndex = 0;
  let servedCount = 0;
  let convoCount = 0;
  let state = 'order';
  let timers = [];

  const later = (fn, ms) => {
    const id = window.setTimeout(fn, ms);
    timers.push(id);
    return id;
  };
  const clearTimers = () => { timers.forEach((id) => window.clearTimeout(id)); timers = []; };
  const pad = (n) => String(n).padStart(2, '0');

  const clockText = () => {
    const total = 107 + servedCount * 3;
    return `${pad(Math.floor(total / 60) % 24)}:${pad(total % 60)}`;
  };

  const paintHud = () => {
    if (els.served) els.served.textContent = pad(servedCount);
    if (els.convos) els.convos.textContent = pad(convoCount);
    if (els.clock) els.clock.textContent = clockText();
    if (els.guestTime) els.guestTime.textContent = clockText();
  };

  const hintText = () => {
    if (state === 'closing') return 'The guest is leaving. The glass stays full.';
    if (state === 'ready') return 'Shaken. Serve it before the ice knows.';
    if (!picks.length) return 'Choose up to three pours.';
    if (picks.length === 3) return 'Three pours is already too many. Shake it.';
    if (picks.includes('silence') && picks.length === 1) return 'One pour. Nothing to hide behind.';
    return `${picks.length} pour${picks.length > 1 ? 's' : ''}. You can stop at any time.`;
  };

  const paintShaker = () => {
    const heights = [34, 24, 18];
    let offset = 0;
    els.layers.forEach((layer, i) => {
      const id = picks[i];
      if (id) {
        layer.style.height = `${heights[i]}%`;
        layer.style.bottom = `${offset}%`;
        layer.style.background = ING[id].color;
        offset += heights[i];
      } else {
        layer.style.height = '0%';
        layer.style.bottom = '0%';
      }
    });
  };

  const paint = () => {
    els.bottles.forEach((btn) => {
      const id = btn.dataset.pour;
      const picked = picks.includes(id);
      btn.classList.toggle('is-picked', picked);
      btn.setAttribute('aria-pressed', String(picked));
      btn.disabled = state === 'closing';
    });
    if (els.hint) els.hint.textContent = hintText();
    if (els.shake) els.shake.disabled = !picks.length || state !== 'order';
    if (els.serve) els.serve.disabled = state !== 'ready';
    paintShaker();
    paintHud();
  };

  const paintGuest = () => {
    const guest = GUESTS[guestIndex];
    if (!guest) return;
    if (els.guestNo) els.guestNo.textContent = `Guest ${pad(guestIndex + 1)} / ${pad(GUESTS.length)}`;
    if (els.order) els.order.textContent = `\u201C${guest.order}\u201D`;
    if (els.name) els.name.textContent = `\u2014 ${guest.name}`;
    if (els.answer) { els.answer.hidden = true; els.answer.textContent = ''; }
    if (els.servedTag) els.servedTag.hidden = true;
    paintHud();
  };

  const drinkName = () => {
    if (!picks.length) return 'The Empty Glass';
    if (picks.length === 1) return `The ${ING[picks[0]].adj} ${ING[picks[0]].noun}`;
    return `The ${ING[picks[0]].adj} ${ING[picks[1]].noun}${picks.length === 3 ? ` No. ${servedCount + 1}` : ''}`;
  };

  const beauty = () => 84 + picks.length * 4 + (picks.includes('champagne') ? 3 : 0) + Math.floor(Math.random() * 4);

  const addTab = (name, score) => {
    if (!els.tab) return;
    const empty = $('.tab-empty', els.tab);
    if (empty) empty.remove();
    const li = document.createElement('li');
    const label = document.createElement('span');
    label.textContent = name;
    const value = document.createElement('b');
    value.textContent = score;
    li.append(label, value);
    els.tab.prepend(li);
  };

  const pour = (id) => {
    if (state !== 'order' || !ING[id]) return;
    if (picks.includes(id)) { toast('One pour of each. The rest is decoration.'); return; }
    if (picks.length >= 3) { toast('Three pours is already too many.'); return; }
    picks.push(id);
    Sound.pour();
    paint();
  };

  const shake = () => {
    if (state !== 'order' || !picks.length) return;
    state = 'shaking';
    els.shaker?.classList.add('is-shaking');
    if (els.shake) els.shake.disabled = true;
    if (els.hint) els.hint.textContent = 'Shaking. This is the part that feels like work.';
    Sound.clink();
    later(() => Sound.clink(), 260);
    later(() => Sound.clink(), 520);
    later(() => {
      els.shaker?.classList.remove('is-shaking');
      state = 'ready';
      paint();
    }, 1180);
  };

  const serve = () => {
    if (state !== 'ready') return;
    state = 'closing';
    const guest = GUESTS[guestIndex];
    const secret = picks.length === 1 && picks[0] === 'silence';
    const name = drinkName();
    const score = secret ? '\u2014' : String(beauty());

    servedCount += 1;
    if (secret) convoCount += 1;
    addTab(name, score);
    if (els.answer) {
      els.answer.hidden = false;
      els.answer.textContent = secret ? guest.secret : guest.answer;
    }
    if (els.servedTag) els.servedTag.hidden = false;
    if (els.servedDrink) els.servedDrink.textContent = name;
    if (els.hint) els.hint.textContent = secret ? 'The glass is still full. Nobody noticed.' : 'Beauty, served. Nothing else changes.';
    paintHud();
    paint();
    Sound.clink();
    if (secret) Sound.chime();

    later(() => {
      if (guestIndex >= GUESTS.length - 1) {
        close();
      } else {
        els.guest?.classList.add('is-out');
        later(() => {
          guestIndex += 1;
          picks = [];
          state = 'order';
          paintGuest();
          els.guest?.classList.remove('is-out');
          paint();
        }, 520);
      }
    }, 2600);
  };

  const close = () => {
    state = 'done';
    if (els.closingCopy) {
      els.closingCopy.textContent = convoCount > 0
        ? `You served ${servedCount} beautiful drinks. One person stayed until the ice melted. You did not charge them.`
        : `You served ${servedCount} beautiful drinks. Nobody finished one. The last call was yours.`;
    }
    if (els.closingServed) els.closingServed.textContent = pad(servedCount);
    if (els.closingConvos) els.closingConvos.textContent = pad(convoCount);
    if (els.closing) {
      els.closing.hidden = false;
      requestAnimationFrame(() => els.closing.classList.add('is-on'));
    }
    Sound.chime();
  };

  const reset = () => {
    clearTimers();
    picks = [];
    guestIndex = 0;
    servedCount = 0;
    convoCount = 0;
    state = 'order';
    if (els.closing) {
      els.closing.classList.remove('is-on');
      later(() => { els.closing.hidden = true; }, 500);
    }
    if (els.tab) els.tab.innerHTML = '<li class="tab-empty">No drinks yet.<br><span>The night is young, which is the problem.</span></li>';
    paintGuest();
    paint();
  };

  els.bottles.forEach((btn) => btn.addEventListener('click', () => pour(btn.dataset.pour)));
  els.shake?.addEventListener('click', shake);
  els.serve?.addEventListener('click', serve);
  els.empty?.addEventListener('click', () => {
    if (state !== 'order' || !picks.length) return;
    picks = [];
    Sound.thud();
    if (els.hint) els.hint.textContent = 'Emptied. The glass does not remember.';
    paint();
  });
  els.again?.addEventListener('click', reset);

  document.addEventListener('keydown', (event) => {
    if (event.metaKey || event.ctrlKey || event.altKey) return;
    if (document.querySelector('dialog[open]')) return;
    const map = { 1: 'gin', 2: 'vermouth', 3: 'bitters', 4: 'champagne', 5: 'silence' };
    if (map[event.key]) { pour(map[event.key]); event.preventDefault(); }
    if (event.key === 'Enter' && state === 'ready') { serve(); event.preventDefault(); }
  });

  paintGuest();
  paint();
})();

/* ==========================================================================
   ROOM 02 — THE ASCENT
   ========================================================================== */
(() => {
  const app = window.THE_NULL;
  if (!app) return;
  const { $, $$, toast, Sound, reduced } = app;
  const cabin = $('[data-cabin]');
  if (!cabin) return;

  const els = {
    floor: $('[data-floor]'),
    name: $('[data-floor-name]'),
    occupants: $('[data-occupants]'),
    meter: $('[data-meter]'),
    up: $('[data-up]'),
    down: $('[data-down]'),
    log: $('[data-log-list]'),
    hint: $('[data-hint]'),
    end: $('[data-end]'),
    stay: $('[data-stay]'),
    downEnd: $('[data-down-end]'),
    sky: $('[data-sky]')
  };

  const MILESTONES = {
    0: { name: 'Lobby', line: 'The doorman holds the door. He is not coming in.' },
    3: { name: 'Residences', line: 'Someone is cooking. The smell does not travel through glass.' },
    8: { name: 'The Gym', line: 'The treadmills face the window. Everyone runs toward the view.' },
    14: { name: 'Legal', line: 'The lights are on a timer now.' },
    20: { name: 'Marketing', line: 'A meeting that could have been an email is still happening.' },
    26: { name: 'The Cloud', line: 'The servers are warmer than the people.' },
    32: { name: 'Open plan', line: 'Forty desks. Three coats.' },
    40: { name: 'Sky garden', line: 'The plants are real. The people are not.' },
    48: { name: 'Finance', line: 'The view is the only thing that was not downsized.' },
    56: { name: 'Break room', line: 'A birthday card. Still sealed. It has been three weeks.' },
    64: { name: 'The stairwell', line: 'Someone is crying two floors down. The elevator does not stop.' },
    72: { name: 'Executive', line: 'The carpet is thicker than the silence.' },
    79: { name: 'The sensor floor', line: 'When you stand still, the lights go out.' },
    84: { name: 'Window cleaning', line: 'A note on the glass: I can see you.' },
    88: { name: 'Penthouse', line: 'One chair. One window. The city is very far below.' }
  };
  const DISTRICTS = ['Residences', 'Offices', 'The Cloud', 'Service floor', 'Sky garden', 'Archive'];
  const pad = (n) => String(n).padStart(2, '0');

  let floor = 0;
  let holding = false;
  let timer = 0;
  let reachedTop = false;
  let stayed = false;

  const nameFor = (f) => MILESTONES[f]?.name || (f === 88 ? 'Penthouse' : DISTRICTS[Math.floor(f / 9) % DISTRICTS.length]);
  const lineFor = (f) => MILESTONES[f]?.line || `Floor ${pad(f)} — ${DISTRICTS[Math.floor(f / 9) % DISTRICTS.length].toLowerCase()}. New carpet. No one to walk on it.`;
  const occupantsFor = (f) => Math.max(0, 14 - Math.ceil(f / 6.2));

  const addLog = (f) => {
    if (!els.log) return;
    if (f !== 0 && f % 5 !== 0 && !MILESTONES[f]) return;
    const li = document.createElement('li');
    const no = document.createElement('b');
    no.textContent = pad(f);
    const copy = document.createElement('span');
    copy.textContent = lineFor(f);
    li.append(no, copy);
    els.log.prepend(li);
    while (els.log.children.length > 6) els.log.lastElementChild.remove();
  };

  const paint = () => {
    cabin.style.setProperty('--alt', (floor / 88).toFixed(3));
    if (els.floor) els.floor.textContent = pad(floor);
    if (els.name) els.name.textContent = nameFor(floor);
    if (els.occupants) {
      const n = occupantsFor(floor);
      els.occupants.textContent = n ? `${pad(n)} people still inside` : 'no one else is inside';
    }
    if (els.meter) els.meter.style.width = `${(floor / 88) * 100}%`;
    if (els.up) els.up.disabled = reachedTop || floor >= 88;
    if (els.down) els.down.disabled = floor < 88;
    if (els.hint) {
      els.hint.textContent = reachedTop
        ? 'The button does not go higher.'
        : floor < 12
          ? 'Press and hold the button. The city will get smaller.'
          : floor < 44
            ? 'Keep holding. The elevator does not need your permission.'
            : floor < 74
              ? 'There are fewer people above this line.'
              : 'Almost no one works this high.';
    }
  };

  const stop = () => {
    holding = false;
    window.clearTimeout(timer);
    els.up?.classList.remove('is-holding');
  };

  const showEnd = () => {
    if (els.end) {
      els.end.hidden = false;
      requestAnimationFrame(() => els.end.classList.add('is-on'));
    }
    document.body.classList.add('is-locked');
    Sound.chime();
  };

  const hideEnd = () => {
    if (!els.end) return;
    els.end.classList.remove('is-on');
    window.setTimeout(() => { els.end.hidden = true; }, 600);
    document.body.classList.remove('is-locked');
  };

  const arrive = () => {
    if (floor < 88) return;
    reachedTop = true;
    stop();
    paint();
    window.setTimeout(showEnd, 900);
  };

  const climb = () => {
    if (!holding || reachedTop) return;
    if (floor >= 88) { arrive(); return; }
    floor += 1;
    if (floor % 2 === 0) Sound.tone(240 + floor * 1.6, { dur: 0.09, gain: 0.014, type: 'triangle', send: 0.2 });
    if (floor % 8 === 0) Sound.ding();
    if (floor % 5 === 0 || MILESTONES[floor]) addLog(floor);
    paint();
    if (floor === 88) { arrive(); return; }
    const delay = Math.max(72, 210 - floor * 1.4);
    timer = window.setTimeout(climb, delay);
  };

  const start = (event) => {
    if (reachedTop || floor >= 88) return;
    if (event && event.cancelable) event.preventDefault();
    if (holding) return;
    holding = true;
    els.up?.classList.add('is-holding');
    Sound.tone(120, { dur: 0.35, gain: 0.02, type: 'sine', send: 0.2 });
    climb();
  };

  const reset = () => {
    stop();
    hideEnd();
    floor = 0;
    reachedTop = false;
    stayed = false;
    if (els.log) els.log.replaceChildren();
    paint();
    Sound.thud();
    toast('Down. The lobby is exactly as you left it.');
  };

  const goDown = () => {
    if (floor >= 88 || reachedTop) reset();
  };

  els.up?.addEventListener('pointerdown', (event) => {
    try { els.up.setPointerCapture(event.pointerId); } catch (_) {}
    start(event);
  });
  ['pointerup', 'pointercancel', 'pointerleave'].forEach((type) => {
    els.up?.addEventListener(type, stop);
  });
  els.up?.addEventListener('keydown', (event) => {
    if (event.repeat) { if (event.key === 'ArrowUp' || event.key === ' ') event.preventDefault(); return; }
    if (event.key === 'ArrowUp' || event.key === ' ' || event.key === 'Enter') {
      event.preventDefault();
      start(event);
    }
  });
  els.up?.addEventListener('keyup', stop);
  els.up?.addEventListener('blur', stop);
  els.down?.addEventListener('click', goDown);
  els.downEnd?.addEventListener('click', reset);
  els.stay?.addEventListener('click', () => {
    stayed = true;
    hideEnd();
    toast('You stay. The room does not mind.');
    if (els.hint) els.hint.textContent = 'The doors stay open. The city waits.';
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape' && els.end && !els.end.hidden) hideEnd();
    if (event.key === 'ArrowUp' && !event.repeat && document.activeElement !== els.up) {
      event.preventDefault();
      start(event);
    }
  });
  document.addEventListener('keyup', (event) => {
    if (event.key === 'ArrowUp') stop();
  });
  window.addEventListener('blur', stop);

  addLog(0);
  paint();
})();

/* ==========================================================================
   ROOM 03 — TWELVE WINDOWS
   ========================================================================== */
(() => {
  const app = window.THE_NULL;
  if (!app) return;
  const { $, $$, toast, Sound } = app;
  const grid = $('[data-grid]');
  if (!grid) return;

  const VOICES = window.NULL_VOICES || [];

  const WARM = [2, 7, 9, 11, 15, 20, 24, 27, 33, 39, 44, 47];
  const KEY = 'the-null-deco-census-v1';
  const pad = (n) => String(n).padStart(2, '0');
  const coldLines = [
    'a television is on for no one.',
    'a lamp left on for a plant that died in spring.',
    'the room is being cleaned. It is always being cleaned.',
    'someone moved out. The curtains stayed.',
    'a laptop sleeps with the screen open.'
  ];

  const els = {
    found: $('[data-found]'),
    dots: $('[data-dots]'),
    meter: $('[data-meter]'),
    hint: $('[data-hint]'),
    ledger: $('[data-ledger]'),
    reset: $('[data-reset]'),
    dialog: $('[data-dialog]'),
    dialogDistrict: $('[data-voice-district]'),
    dialogTitle: $('[data-voice-title]'),
    dialogQuote: $('[data-voice-quote]'),
    dialogCount: $('[data-voice-count]'),
    close: $('[data-close]'),
    final: $('[data-final]'),
    walk: $('[data-walk]')
  };

  let found = new Set();
  let checked = 0;
  let pendingFinal = false;
  let armed = false;
  let armTimer = 0;

  try {
    const raw = JSON.parse(localStorage.getItem(KEY) || '[]');
    if (Array.isArray(raw)) {
      found = new Set(raw.filter((i) => Number.isInteger(i) && WARM.includes(i)));
    }
  } catch (_) { found = new Set(); }

  if (els.dots) {
    for (let i = 0; i < VOICES.length; i += 1) els.dots.append(document.createElement('i'));
  }

  const save = () => {
    try { localStorage.setItem(KEY, JSON.stringify([...found])); } catch (_) {}
  };

  const addLedger = (windowIndex) => {
    if (!els.ledger) return;
    const voice = VOICES[WARM.indexOf(windowIndex)];
    const empty = $('.ledger-empty', els.ledger);
    if (empty) empty.remove();
    const li = document.createElement('li');
    const no = document.createElement('b');
    no.textContent = pad(windowIndex + 1);
    const wrap = document.createElement('div');
    const title = document.createElement('strong');
    title.textContent = voice.title;
    title.style.fontWeight = '400';
    title.style.color = 'rgba(242,233,218,.8)';
    const meta = document.createElement('span');
    meta.textContent = voice.district;
    wrap.append(title, meta);
    li.append(no, wrap);
    els.ledger.prepend(li);
  };

  const paint = () => {
    if (els.found) els.found.textContent = pad(found.size);
    if (els.dots) {
      Array.from(els.dots.children).forEach((dot, i) => dot.classList.toggle('is-on', i < found.size));
    }
    if (els.meter) els.meter.style.width = `${(found.size / VOICES.length) * 100}%`;
    if (els.hint) {
      els.hint.classList.toggle('is-warm', found.size > 0);
      els.hint.textContent = found.size === VOICES.length
        ? 'All twelve voices heard. The building has nothing left to say.'
        : found.size
          ? `${VOICES.length - found.size} windows are still warm. Keep looking.`
          : 'Some windows are warmer than others. Look for the amber ones.';
    }
    $$('.win', grid).forEach((btn) => {
      btn.classList.toggle('is-found', found.has(Number(btn.dataset.index)));
    });
  };

  const build = () => {
    for (let i = 0; i < 48; i += 1) {
      const warm = WARM.includes(i);
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = `win${warm ? ' is-warm' : ''}`;
      btn.dataset.index = String(i);
      btn.setAttribute('aria-label', `Window ${pad(i + 1)} — ${warm ? 'warm, someone is home' : 'dark'}`);
      const figure = document.createElement('span');
      figure.className = 'win-figure';
      figure.setAttribute('aria-hidden', 'true');
      const no = document.createElement('span');
      no.className = 'win-no';
      no.textContent = pad(i + 1);
      btn.append(figure, no);
      grid.append(btn);
    }
    found.forEach((windowIndex) => addLedger(windowIndex));
    paint();
  };

  const openVoice = (windowIndex) => {
    const voice = VOICES[WARM.indexOf(windowIndex)];
    const isNew = !found.has(windowIndex);
    if (isNew) {
      found.add(windowIndex);
      save();
      addLedger(windowIndex);
      pendingFinal = found.size === VOICES.length;
      Sound.chime();
    } else {
      Sound.tone(880, { dur: 1.2, gain: 0.02, send: 0.8 });
    }
    if (els.dialogDistrict) els.dialogDistrict.textContent = voice.district;
    if (els.dialogTitle) els.dialogTitle.textContent = voice.title;
    if (els.dialogQuote) els.dialogQuote.textContent = `\u201C${voice.quote}\u201D`;
    if (els.dialogCount) els.dialogCount.textContent = `${pad(found.size)} / 12`;
    if (els.dialog && !els.dialog.open) els.dialog.showModal();
    paint();
  };

  const showFinal = () => {
    if (els.final && !els.final.open) els.final.showModal();
    Sound.chime();
  };

  const reset = () => {
    found.clear();
    checked = 0;
    pendingFinal = false;
    localStorage.removeItem(KEY);
    $$('.win', grid).forEach((btn) => btn.classList.remove('is-found', 'is-checked'));
    if (els.ledger) els.ledger.innerHTML = '<li class="ledger-empty">No voices yet.<br><span>The building is keeping them.</span></li>';
    if (els.reset) {
      els.reset.classList.remove('is-armed');
      els.reset.textContent = 'Erase the census';
    }
    armed = false;
    paint();
    if (els.dialog?.open) els.dialog.close();
    if (els.final?.open) els.final.close();
    toast('The census has been erased. Twelve windows are warm again.');
  };

  grid.addEventListener('click', (event) => {
    const btn = event.target.closest('.win');
    if (!btn) return;
    const index = Number(btn.dataset.index);
    if (WARM.includes(index)) {
      openVoice(index);
      return;
    }
    checked += 1;
    btn.classList.add('is-checked');
    window.setTimeout(() => btn.classList.remove('is-checked'), 700);
    Sound.tone(150 + (index % 7) * 12, { dur: 0.5, gain: 0.018, type: 'triangle', send: 0.3 });
    if (els.hint) {
      els.hint.classList.remove('is-warm');
      els.hint.textContent = `Window ${pad(index + 1)} — ${coldLines[checked % coldLines.length]}`;
    }
  });

  els.close?.addEventListener('click', () => els.dialog?.close());
  els.dialog?.addEventListener('click', (event) => {
    if (event.target === els.dialog) els.dialog.close();
  });
  els.dialog?.addEventListener('close', () => {
    if (!pendingFinal) return;
    pendingFinal = false;
    window.setTimeout(showFinal, 450);
  });

  els.walk?.addEventListener('click', reset);
  els.final?.addEventListener('click', (event) => {
    if (event.target === els.final) els.final.close();
  });

  els.reset?.addEventListener('click', () => {
    if (!armed) {
      armed = true;
      els.reset.classList.add('is-armed');
      els.reset.textContent = found.size ? `sure? erase ${pad(found.size)} voices` : 'sure? erase the census';
      window.clearTimeout(armTimer);
      armTimer = window.setTimeout(() => {
        armed = false;
        els.reset.classList.remove('is-armed');
        els.reset.textContent = 'Erase the census';
      }, 3200);
      return;
    }
    reset();
  });

  build();
})();

/* ==========================================================================
   ROOM 04 — NO ARRIVAL / the film
   ========================================================================== */
(() => {
  const app = window.THE_NULL;
  if (!app) return;
  const { $, $$, toast, Sound, reduced } = app;
  const stage = $('[data-stage]');
  if (!stage) return;

  const WARM = [2, 7, 9, 11, 15, 20, 24, 27, 33, 39, 44, 47];
  const CHAIR = `<svg viewBox="0 0 120 160" aria-hidden="true"><path d="M28 148V70h64v78M28 96h64M36 148v10M84 148v10M38 70V34h44v36" fill="none" stroke="currentColor" stroke-width="1.2"/><path d="M20 62h80M30 20h60" fill="none" stroke="currentColor" stroke-width=".6" opacity=".5"/></svg>`;

  const SHOTS = [
    { kind: 'title', dur: 4.4, label: 'THE NULL', short: 'Title', title: 'THE NULL', sub: 'a city with no one in it' },
    { kind: 'scene', dur: 6.0, label: 'LOBBY', short: 'Lobby', bg: 'assets/deco/lobby.svg', pos: '50% 54%', caption: 'A hotel with no guests.', kx: '-2%', ky: '-1%' },
    { kind: 'scene', dur: 5.4, label: 'CLUB', short: 'Club', bg: 'assets/deco/club.svg', pos: '50% 44%', caption: 'A bar with no last call.', kx: '2%', ky: '-1.5%' },
    { kind: 'scene', dur: 5.4, label: 'SHAFT', short: 'Ascent', bg: 'assets/deco/skyline.svg', pos: '50% 84%', caption: 'Eighty-eight floors. Nobody at the top.', kx: '0%', ky: '-3%' },
    { kind: 'facade', dur: 5.0, label: 'FACADE', short: 'Windows', caption: 'Twelve windows are still warm.', kx: '0%', ky: '-2%' },
    { kind: 'scene', dur: 4.6, label: 'CHANDELIER', short: 'Light', bg: 'assets/deco/lobby.svg', pos: '88% 24%', size: '160%', caption: 'The crystal has never asked how you are.', kx: '-1%', ky: '-1%' },
    { kind: 'chair', dur: 5.6, label: 'PENTHOUSE', short: 'Chair', caption: 'The doors open onto a room with one chair.', kx: '0%', ky: '-1%' },
    { kind: 'scene', dur: 4.6, label: 'LAST CALL', short: 'Bar', bg: 'assets/deco/club.svg', pos: '50% 100%', size: '110%', caption: 'Two glasses. One of them is yours.', kx: '1%', ky: '-1%' },
    { kind: 'title', dur: 7.0, label: 'NO ARRIVAL', short: 'End', title: 'NO ARRIVAL', sub: 'a film for no one · 48 seconds' }
  ];

  const TOTAL = SHOTS.reduce((sum, shot) => sum + shot.dur, 0);
  const layers = $$('.film-shot', stage);
  const els = {
    play: $('[data-play]'),
    bigplay: $('[data-bigplay]'),
    track: $('[data-track]'),
    progress: $('[data-progress]'),
    ticks: $('[data-ticks]'),
    time: $('[data-time]'),
    shotLabel: $('[data-shot-label]'),
    chapters: $('[data-chapters]'),
    restart: $('[data-restart]'),
    full: $('[data-full]'),
    frame: $('[data-frame]')
  };

  const fmt = (value) => {
    const v = Math.max(0, Math.min(TOTAL, value));
    return `${String(Math.floor(v / 60)).padStart(2, '0')}:${String(Math.floor(v % 60)).padStart(2, '0')}`;
  };

  const shotStart = (index) => SHOTS.slice(0, index).reduce((sum, shot) => sum + shot.dur, 0);
  const indexAt = (time) => {
    let acc = 0;
    for (let i = 0; i < SHOTS.length; i += 1) {
      acc += SHOTS[i].dur;
      if (time < acc) return i;
    }
    return SHOTS.length - 1;
  };

  const caption = (shot) => (shot.caption
    ? `<p class="film-caption"><span>${String(SHOTS.indexOf(shot) + 1).padStart(2, '0')}</span>${shot.caption}</p>`
    : '');

  const html = (shot) => {
    if (shot.kind === 'title') {
      return `<div class="film-card"><span class="card-mark">∅</span><span class="card-rule"></span><h2>${shot.title}</h2><p>${shot.sub}</p></div>`;
    }
    if (shot.kind === 'facade') {
      const windows = Array.from({ length: 48 }, (_, i) => `<i class="${WARM.includes(i) ? 'on' : ''}"></i>`).join('');
      return `<div class="film-facade" aria-hidden="true">${windows}</div>${caption(shot)}`;
    }
    if (shot.kind === 'chair') {
      return `<div class="film-chair" aria-hidden="true">${CHAIR}</div>${caption(shot)}`;
    }
    return `<div class="film-bg" style="background-image:url('${shot.bg}');background-position:${shot.pos};background-size:${shot.size || 'cover'};--kx:${shot.kx || '0%'};--ky:${shot.ky || '0%'}"></div>${caption(shot)}`;
  };

  let current = -1;
  let activeLayer = 0;
  let elapsed = 0;
  let playing = false;
  let last = performance.now();
  let replay = false;

  const paint = () => {
    if (els.progress) els.progress.style.width = `${(elapsed / TOTAL) * 100}%`;
    if (els.time) els.time.textContent = `${fmt(elapsed)} / ${fmt(TOTAL)}`;
    if (els.track) els.track.setAttribute('aria-valuenow', String(Math.round(elapsed)));
  };

  const updateChapter = () => {
    if (!els.chapters) return;
    Array.from(els.chapters.children).forEach((btn, i) => btn.classList.toggle('is-current', i === current));
  };

  const hideTimers = new Map();

  const render = (index) => {
    const shot = SHOTS[index];
    if (!shot) return;
    const nextLayer = activeLayer === 0 ? 1 : 0;
    const incoming = layers[nextLayer];
    const outgoing = layers[activeLayer];
    if (hideTimers.has(nextLayer)) window.clearTimeout(hideTimers.get(nextLayer));
    incoming.innerHTML = html(shot);
    incoming.style.setProperty('--kx', shot.kx || '0%');
    incoming.style.setProperty('--ky', shot.ky || '0%');
    incoming.classList.remove('is-active');
    void incoming.offsetWidth;
    incoming.classList.add('is-active');
    const prev = activeLayer;
    hideTimers.set(prev, window.setTimeout(() => {
      if (activeLayer === prev) return;
      layers[prev].classList.remove('is-active');
    }, 1450));
    activeLayer = nextLayer;
    current = index;
    if (els.shotLabel) els.shotLabel.textContent = `${String(index + 1).padStart(2, '0')} / ${shot.label}`;
    updateChapter();
    if (Sound.enabled) Sound.tone(196 + index * 18, { dur: 2.4, gain: 0.01, send: 0.9, type: 'sine' });
  };

  const setPlaying = (value) => {
    playing = value;
    stage.dataset.paused = String(!value);
    els.play?.classList.toggle('is-paused', !value);
    if (els.play) {
      els.play.setAttribute('aria-label', value ? 'Pause' : 'Play');
      const text = els.play.querySelector('.film-btn-text');
      if (text) text.textContent = value ? 'Pause' : 'Play';
    }
    if (els.bigplay) {
      els.bigplay.classList.toggle('is-replay', replay && !value);
      els.bigplay.setAttribute('aria-label', replay && !value ? 'Replay' : 'Play');
      const mark = els.bigplay.querySelector('span');
      if (mark) mark.textContent = replay && !value ? '↺' : '';
    }
  };

  const play = () => {
    if (replay || elapsed >= TOTAL - 0.05) {
      elapsed = 0;
      replay = false;
      current = -1;
      render(0);
    }
    last = performance.now();
    setPlaying(true);
    stage.focus?.({ preventScroll: true });
  };

  const pause = () => {
    setPlaying(false);
  };

  const seek = (time, force = false) => {
    elapsed = Math.max(0, Math.min(TOTAL - 0.02, time));
    const index = indexAt(elapsed);
    if (force || index !== current) render(index);
    replay = false;
    paint();
  };

  const frame = (now) => {
    const dt = Math.min(0.25, (now - last) / 1000);
    last = now;
    if (playing) {
      elapsed += dt;
      if (elapsed >= TOTAL) {
        elapsed = TOTAL;
        replay = true;
        pause();
      } else {
        const index = indexAt(elapsed);
        if (index !== current) render(index);
      }
      paint();
    }
    requestAnimationFrame(frame);
  };

  const buildChapters = () => {
    if (!els.chapters) return;
    SHOTS.forEach((shot, i) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.innerHTML = `<b>${String(i + 1).padStart(2, '0')}</b><span>${shot.short}</span>`;
      btn.addEventListener('click', () => {
        seek(shotStart(i), true);
        if (!playing) play();
      });
      els.chapters.append(btn);
    });
    updateChapter();
  };

  const buildTicks = () => {
    if (!els.ticks) return;
    SHOTS.forEach((shot, i) => {
      const tick = document.createElement('i');
      tick.style.left = `${(shotStart(i) / TOTAL) * 100}%`;
      els.ticks.append(tick);
    });
  };

  const seekFromEvent = (event) => {
    if (!els.track) return;
    const rect = els.track.getBoundingClientRect();
    const ratio = Math.max(0, Math.min(1, (event.clientX - rect.left) / rect.width));
    seek(ratio * TOTAL);
  };

  let dragging = false;
  els.track?.addEventListener('pointerdown', (event) => {
    dragging = true;
    try { els.track.setPointerCapture(event.pointerId); } catch (_) {}
    seekFromEvent(event);
  });
  els.track?.addEventListener('pointermove', (event) => {
    if (dragging) seekFromEvent(event);
  });
  ['pointerup', 'pointercancel'].forEach((type) => els.track?.addEventListener(type, () => { dragging = false; }));

  els.play?.addEventListener('click', () => (playing ? pause() : play()));
  els.bigplay?.addEventListener('click', play);
  els.restart?.addEventListener('click', () => {
    elapsed = 0;
    replay = false;
    current = -1;
    render(0);
    setPlaying(true);
    last = performance.now();
  });
  els.full?.addEventListener('click', async () => {
    try {
      if (document.fullscreenElement) await document.exitFullscreen();
      else await els.frame?.requestFullscreen();
    } catch (_) { toast('Fullscreen is not available here.'); }
  });

  document.addEventListener('keydown', (event) => {
    const tag = document.activeElement?.tagName;
    if (tag === 'INPUT' || tag === 'TEXTAREA') return;
    if (event.code === 'Space') {
      event.preventDefault();
      playing ? pause() : play();
    }
    if (event.key === 'ArrowRight') { event.preventDefault(); seek(elapsed + 5); }
    if (event.key === 'ArrowLeft') { event.preventDefault(); seek(elapsed - 5); }
    if (event.key === 'r' || event.key === 'R') { elapsed = 0; replay = false; current = -1; render(0); setPlaying(true); }
  });

  document.addEventListener('visibilitychange', () => {
    if (document.hidden && playing) pause();
  });

  buildChapters();
  buildTicks();

  const params = new URLSearchParams(location.search);
  const jump = Number(params.get('shot'));
  if (Number.isInteger(jump) && jump >= 1 && jump <= SHOTS.length) {
    elapsed = shotStart(jump - 1) + 0.02;
    render(jump - 1);
    setPlaying(false);
    paint();
  } else if (reduced) {
    render(0);
    setPlaying(false);
    paint();
  } else {
    render(0);
    paint();
    setPlaying(true);
    last = performance.now();
  }
  requestAnimationFrame(frame);
})();
