(() => {
  const stage = document.querySelector('.space-stage');
  if (!stage) return;
  const note = stage.querySelector('.space-note');
  const noteCopy = [
    'A name was spoken here once, then catalogued as weather.',
    'The light has been waiting longer than the building.',
    'Somewhere below, a room is still rehearsing its silence.',
    'This is what the city kept when it forgot the visitor.'
  ];
  stage.querySelectorAll('[data-note]').forEach((spot) => {
    spot.addEventListener('click', () => {
      if (!note) return;
      const index = Number(spot.dataset.note) || 0;
      note.querySelector('b').textContent = `Recovered trace / 0${index + 1}`;
      note.querySelector('p').textContent = noteCopy[index % noteCopy.length];
      note.classList.add('open');
      stage.querySelectorAll('.space-hotspot').forEach((item) => item.setAttribute('aria-expanded', String(item === spot)));
    });
  });
  stage.querySelectorAll('[data-space-mood]').forEach((button) => {
    button.addEventListener('click', () => {
      const mood = button.dataset.spaceMood;
      const current = stage.dataset.mood === mood;
      stage.dataset.mood = current ? '' : mood;
      stage.querySelectorAll('[data-space-mood]').forEach((item) => item.setAttribute('aria-pressed', String(!current && item === button)));
      const words = { awake: 'The room lets its colour return.', still: 'The room holds its breath.', echo: 'A second version of the room appears.' };
      const toast = document.querySelector('#toast');
      if (toast) {
        toast.textContent = current ? 'The room has returned to its first light.' : words[mood];
        toast.classList.add('show');
        window.setTimeout(() => toast.classList.remove('show'), 2400);
      }
    });
  });

  // Sound controls are intentionally tactile rather than a real audio player:
  // toggling one makes the room "listen" and gives the button a persistent
  // listening state that the motion layer can animate.
  stage.querySelectorAll('[data-space-sound]').forEach((button) => {
    const label = button.textContent.trim();
    button.addEventListener('click', () => {
      const listening = button.getAttribute('aria-pressed') !== 'true';
      stage.dataset.sound = listening ? (button.dataset.spaceSound || 'room') : '';
      button.setAttribute('aria-pressed', String(listening));
      button.classList.toggle('is-listening', listening);
      button.dataset.listening = String(listening);
      button.setAttribute('aria-label', listening ? `${label} / listening` : label);

      // A small DOM ripple lets CSS animate the pulse without requiring a
      // second sound element or an audio permission prompt.
      let ripple = button.querySelector('.space-sound-ripple');
      if (!ripple) {
        ripple = document.createElement('span');
        ripple.className = 'space-sound-ripple';
        ripple.setAttribute('aria-hidden', 'true');
        button.appendChild(ripple);
      }
      ripple.classList.remove('pulse');
      // Reflow restarts the animation each time the listener is toggled.
      void ripple.offsetWidth;
      if (listening) ripple.classList.add('pulse');

      const toast = document.querySelector('#toast');
      if (toast) {
        toast.textContent = listening ? 'The room is listening with you.' : 'The room has returned to quiet.';
        toast.classList.add('show');
        window.setTimeout(() => toast.classList.remove('show'), 2200);
      }
    });
  });
  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      note?.classList.remove('open');
      stage.querySelectorAll('[data-space-sound]').forEach((button) => {
        button.setAttribute('aria-pressed', 'false');
        button.classList.remove('is-listening');
        button.dataset.listening = 'false';
        button.setAttribute('aria-label', button.textContent.trim());
      });
      delete stage.dataset.sound;
    }
  });
})();
