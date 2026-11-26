(() => {
  const reduced = window.matchMedia('(prefers-reduced-motion: reduce)');
  if (reduced.matches) {
    document.documentElement.classList.add('motion-reduced');
    return;
  }

  const root = document.documentElement;
  const finePointer = window.matchMedia('(hover: hover) and (pointer: fine)');
  let pointerFrame = 0;
  let lastX = window.innerWidth / 2;
  let lastY = window.innerHeight / 2;

  // Keep the cursor glow in its own node so the site's full-screen grain
  // layer (styles.css ::before) remains intact.
  const cursor = document.createElement('span');
  cursor.className = 'motion-cursor';
  cursor.setAttribute('aria-hidden', 'true');
  document.body.appendChild(cursor);

  const paintPointer = () => {
    pointerFrame = 0;
    root.style.setProperty('--motion-cursor-x', `${lastX}px`);
    root.style.setProperty('--motion-cursor-y', `${lastY}px`);
  };
  if (finePointer.matches) {
    window.addEventListener('pointermove', (event) => {
      lastX = event.clientX;
      lastY = event.clientY;
      root.classList.add('motion-active');
      if (!pointerFrame) pointerFrame = window.requestAnimationFrame(paintPointer);
    }, { passive: true });
    window.addEventListener('pointerleave', () => root.classList.remove('motion-active'));
  }

  const cardSelector = '.motion-card, .space-card, .adjacent-card, .page-card, .note-card, .district-card, .space-inventory > div, .night-index-teaser, .index-interlude';
  const cards = Array.from(document.querySelectorAll(cardSelector));
  cards.forEach((card, index) => {
    card.classList.add('motion-card');
    if (finePointer.matches) card.addEventListener('pointermove', (event) => {
      const rect = card.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      card.style.setProperty('--spot-x', `${((event.clientX - rect.left) / rect.width) * 100}%`);
      card.style.setProperty('--spot-y', `${((event.clientY - rect.top) / rect.height) * 100}%`);
      // Keep the tilt deliberately tiny; existing page transforms remain intact.
      const tilt = Math.max(-1.2, Math.min(1.2, ((event.clientX - rect.left) / rect.width - .5) * 2.4));
      card.style.rotate = `${tilt}deg`;
    }, { passive: true });
    card.addEventListener('pointerleave', () => { card.style.rotate = ''; card.style.removeProperty('--spot-x'); card.style.removeProperty('--spot-y'); });
    card.style.setProperty('--motion-delay', `${Math.min(index * 35, 420)}ms`);
  });

  // The archive inventory is a quiet catalogue interaction: a cabinet can
  // be held in focus so the visitor can mark a trace without leaving the room.
  document.querySelectorAll('.space-inventory > div[role="button"]').forEach((item) => {
    const toggle = () => {
      const active = item.getAttribute('aria-pressed') === 'true';
      item.setAttribute('aria-pressed', String(!active));
      item.classList.toggle('is-selected', !active);
    };
    item.addEventListener('click', toggle);
    item.addEventListener('keydown', (event) => {
      if (event.key !== 'Enter' && event.key !== ' ') return;
      event.preventDefault();
      toggle();
    });
  });

  const mediaSelector = '.space-card img, .adjacent-card img, .art-panel img, .interior-image img, .space-visual img, .twin-scene-image, .atlas-threshold-city, .atlas-threshold-figure';
  document.querySelectorAll(mediaSelector).forEach((media) => {
    media.classList.add('motion-media');
    const host = media.closest('.space-card, .adjacent-card, .art-panel, .interior-stage, .space-stage, .twin-room, .atlas-threshold');
    if (!host) return;
    if (finePointer.matches) host.addEventListener('pointermove', (event) => {
      const rect = host.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      const x = ((event.clientX - rect.left) / rect.width - .5) * 10;
      const y = ((event.clientY - rect.top) / rect.height - .5) * 10;
      media.style.setProperty('--media-x', `${x.toFixed(2)}px`);
      media.style.setProperty('--media-y', `${y.toFixed(2)}px`);
    }, { passive: true });
    host.addEventListener('pointerleave', () => { media.style.setProperty('--media-x', '0px'); media.style.setProperty('--media-y', '0px'); });
  });

  // Let the small editorial surfaces carry the same pointer-following glow as
  // cards. Their layout stays fixed; only the light source moves.
  const glowSurfaces = document.querySelectorAll('.space-essay aside, .space-stage .space-copy, .space-stage .space-stamp, .space-stage .space-index-mark, .space-stage .space-caption');
  glowSurfaces.forEach((surface) => {
    if (finePointer.matches) surface.addEventListener('pointermove', (event) => {
      const rect = surface.getBoundingClientRect();
      if (!rect.width || !rect.height) return;
      surface.style.setProperty('--spot-x', `${((event.clientX - rect.left) / rect.width) * 100}%`);
      surface.style.setProperty('--spot-y', `${((event.clientY - rect.top) / rect.height) * 100}%`);
    }, { passive: true });
    surface.addEventListener('pointerleave', () => {
      surface.style.removeProperty('--spot-x');
      surface.style.removeProperty('--spot-y');
    });
  });

  const revealTargets = document.querySelectorAll('main > section, .space-card, .adjacent-card, .district-card, .note-card, .space-inventory > div');
  revealTargets.forEach((node) => node.classList.add('motion-reveal'));
  if ('IntersectionObserver' in window) {
    const observer = new IntersectionObserver((entries, instance) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add('is-visible');
        instance.unobserve(entry.target);
      });
    }, { threshold: .08, rootMargin: '0px 0px -5% 0px' });
    revealTargets.forEach((node) => observer.observe(node));
  } else revealTargets.forEach((node) => node.classList.add('is-visible'));
})();
