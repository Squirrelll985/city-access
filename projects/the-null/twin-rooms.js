(() => {
  const stage = document.querySelector('.twin-stage');
  if (!stage) return;
  const dialog = document.querySelector('#twin-dialog');
  const memoryTitle = document.querySelector('#memory-title');
  const memoryFragments = document.querySelector('#memory-fragments');
  const resetButton = document.querySelector('#twin-reset');
  const objects = [...stage.querySelectorAll('.twin-object')];
  const memories = {
    glass: ['The last drink was still cold.', 'A glass left a circle in the moonlight.'],
    chair: ['Someone turned the chair toward the wall.', 'The seat remembered the warmth, not the person.'],
    lamp: ['The room kept one color after the music stopped.', 'A small sun was hiding in the hallway.'],
    door: ['The doorway opened onto the same street.', 'The house had learned the club’s red light.'],
    note: ['The handwriting changed halfway through.', '“I was here,” read the part no one signed.']
  };
  let selection = null;
  let found = new Set();

  const announce = (message) => { dialog.textContent = message; };
  const clearSelections = () => objects.forEach((object) => object.classList.remove('is-selected'));

  const choose = (object) => {
    const room = object.closest('.twin-room').dataset.room;
    const key = object.dataset.object;
    if (found.has(key)) return;

    if (!selection) {
      selection = { key, room, object };
      object.classList.add('is-selected');
      announce('Now find the same object in the other room.');
      return;
    }

    if (selection.room === room) {
      clearSelections();
      selection = { key, room, object };
      object.classList.add('is-selected');
      announce('Try the other room. The first object can still move.');
      return;
    }

    if (selection.key === key) {
      const pairKey = key;
      found.add(pairKey);
      objects.filter((item) => item.dataset.object === pairKey).forEach((item) => item.classList.add('is-found'));
      const first = selection.object;
      const second = object;
      clearSelections();
      selection = null;
      stage.classList.add('has-pair');
      window.setTimeout(() => stage.classList.remove('has-pair'), 900);
      const quoteIndex = found.size === 1 ? 0 : 1;
      const fragment = document.createElement('article');
      fragment.className = 'memory-fragment';
      fragment.style.setProperty('--lean', `${(found.size % 3 - 1) * 1.6}deg`);
      fragment.innerHTML = `<small>${String(found.size).padStart(2,'0')} / ${pairKey}</small><p>${memories[pairKey][quoteIndex]}</p>`;
      if (found.size === 1) memoryFragments.innerHTML = '';
      memoryFragments.appendChild(fragment);
      memoryTitle.textContent = found.size < 5 ? 'A little of one room has crossed over.' : 'For one moment, there is only one room.';
      announce(`${pairKey[0].toUpperCase()}${pairKey.slice(1)} / the rooms remembered the same thing.`);
      if (found.size === 5) {
        stage.classList.add('is-shared');
        window.setTimeout(() => announce('The light has settled. You can leave whenever you like.'), 1300);
      }
      first.setAttribute('aria-pressed', 'false');
      second.setAttribute('aria-pressed', 'false');
      return;
    }

    // A mismatched object changes the lead without taking away the visitor's trace.
    clearSelections();
    selection = { key, room, object };
    object.classList.add('is-selected');
    announce('Those two remember different nights. Find another echo.');
  };

  objects.forEach((object) => object.addEventListener('click', () => choose(object)));
  resetButton?.addEventListener('click', () => {
    selection = null;
    found = new Set();
    stage.classList.remove('has-pair', 'is-shared');
    objects.forEach((object) => {
      object.classList.remove('is-found', 'is-selected');
      object.setAttribute('aria-pressed', 'false');
    });
    memoryFragments.innerHTML = '<span class="memory-empty">The objects are still where they were left.</span>';
    memoryTitle.textContent = 'A shared room has not happened yet.';
    announce('Choose one object in either room.');
  });
})();
