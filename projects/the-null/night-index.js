(() => {
  const stage = document.querySelector('#night-stage');
  if (!stage) return;
  const nodes = [...stage.querySelectorAll('.ni-node')];
  const paths = document.querySelector('#route-paths');
  const title = document.querySelector('#reading-title');
  const copy = document.querySelector('#reading-copy');
  const kind = document.querySelector('#reading-kind');
  const image = document.querySelector('#reading-image');
  const number = document.querySelector('#reading-number');
  const coordinate = document.querySelector('#reading-coordinate');
  const reading = document.querySelector('#reading');
  const readingLink = document.querySelector('#reading-link');
  const routeCaption = document.querySelector('#route-caption');
  const routeProgress = document.querySelector('#route-progress');
  const undo = document.querySelector('#undo-route');
  const clear = document.querySelector('#clear-route');
  const soundToggle = document.querySelector('#sound-toggle');
  const data = {
    window: { no: 'PLATE 01', kind: 'a census of lit windows', title: 'The lights<br>that stayed.', copy: 'A register of rooms still awake after the avenue went dark. Look long enough and one becomes yours.', coordinate: 'WINDOW / 37° 44′ N', img: 'assets/violet-city.svg', href: 'city.html#census', color: '#b498ff' },
    blue: { no: 'PLATE 02', kind: 'borrowed light / room 02', title: 'The first<br>room.', copy: 'The lamp is still waiting for the first visitor. Returning is another form of entering.', coordinate: 'ROOM / 01:40', img: 'assets/borrowed-light.svg', href: 'room.html', color: '#9ab5ff' },
    red: { no: 'PLATE 03', kind: 'last song / red + blue', title: 'After<br>hours.', copy: 'One last song is trapped between the red wall and the blue glass. It has forgotten the chorus.', coordinate: 'ROOM / 02:17', img: 'assets/after-hours.svg', href: 'after-hours.html', color: '#fa688c' },
    gold: { no: 'PLATE 04', kind: 'residence / black + gold', title: 'A table<br>for one.', copy: 'A chandelier spends the night lighting an empty table. The city gleams outside, politely.', coordinate: 'ROOM / 03:09', img: 'assets/deco-residence.svg', href: 'residence.html', color: '#edc980' },
    elevator: { no: 'PLATE 05', kind: 'floor without a plan', title: 'No<br>arrival.', copy: 'The elevator has opened on a floor missing from the plans. The doors remember your weight.', coordinate: 'ROOM / 04:08', img: 'assets/no-arrival.svg', href: 'no-arrival.html', color: '#d1caff' },
    rain: { no: 'PLATE 06', kind: 'paper / weather archive', title: 'The shape<br>of rain.', copy: 'What the city cannot remember, it files under weather. Every drawer keeps a different silence.', coordinate: 'ROOM / 04:32', img: 'assets/archive-of-rain.svg', href: 'archive.html', color: '#dfb974' },
    tide: { no: 'PLATE 07', kind: 'cyan / below the avenue', title: 'The water<br>returns.', copy: 'Below the noise, a small sea moves inside a building. There are no swimmers. Only light practising its return.', coordinate: 'ROOM / 05:47', img: 'assets/tidal-room.svg', href: 'tidal-room.html', color: '#66d5da' },
    star: { no: 'PLATE 08', kind: 'observatory / distance', title: 'A room<br>above rooms.', copy: 'Above the last occupied floor, a lens measures the distance between things that never meet.', coordinate: 'ROOM / 05:11', img: 'assets/observatory-00.svg', href: 'observatory.html', color: '#ded0ff' }
  };
  let route = [];
  let audio = null;

  const stagePoint = (node) => {
    const stageRect = stage.getBoundingClientRect();
    const rect = node.getBoundingClientRect();
    return { x: rect.left + rect.width / 2 - stageRect.left, y: rect.top + rect.height / 2 - stageRect.top };
  };
  const drawRoute = () => {
    if (!paths) return;
    paths.replaceChildren();
    if (route.length < 2) return;
    const points = route.map((id) => stagePoint(nodes.find((node) => node.dataset.id === id)));
    const path = document.createElementNS('http://www.w3.org/2000/svg', 'path');
    const d = points.map((point, index) => `${index ? 'L' : 'M'} ${point.x.toFixed(1)} ${point.y.toFixed(1)}`).join(' ');
    path.setAttribute('d', d);
    path.style.stroke = data[route[route.length - 1]].color;
    paths.appendChild(path);
    if (route.length > 2) {
      const echo = document.createElementNS('http://www.w3.org/2000/svg', 'path');
      echo.setAttribute('d', d);
      echo.style.stroke = '#9b77ee';
      echo.style.opacity = '.23';
      echo.style.strokeWidth = '4';
      paths.appendChild(echo);
    }
  };
  const updateRoute = () => {
    nodes.forEach((node) => node.setAttribute('aria-pressed', String(route.includes(node.dataset.id))));
    routeProgress.textContent = `${route.length} / 5 traces`;
    routeCaption.textContent = route.length ? route.map((id) => data[id].no.replace('PLATE ', '#')).join('  →  ') : 'a light, then somewhere else';
    drawRoute();
  };
  const showNode = (id) => {
    const item = data[id];
    if (!item) return;
    number.textContent = item.no;
    kind.textContent = item.kind;
    title.innerHTML = item.title;
    copy.textContent = item.copy;
    coordinate.textContent = item.coordinate;
    image.src = item.img;
    image.alt = item.kind;
    readingLink.href = item.href;
    reading.style.setProperty('--reading-glow', item.color);
    reading.classList.remove('updated');
    window.requestAnimationFrame(() => reading.classList.add('updated'));
  };
  nodes.forEach((node) => node.addEventListener('click', () => {
    const id = node.dataset.id;
    if (route.includes(id)) route = route.filter((item) => item !== id);
    else { route.push(id); if (route.length > 5) route.shift(); }
    showNode(id);
    updateRoute();
  }));
  undo?.addEventListener('click', () => { route.pop(); updateRoute(); showNode(route.at(-1) || 'window'); });
  clear?.addEventListener('click', () => { route = []; updateRoute(); number.textContent = 'PLATE 00'; kind.textContent = 'choose an afterimage'; title.innerHTML = 'Nothing<br>is north.'; copy.textContent = 'Select a light. Then another. Connect three places that may never have shared a street.'; coordinate.textContent = '— / —'; image.src = 'assets/empty-figure.svg'; image.alt = 'A distant figure beneath violet light'; readingLink.href = 'interiors-atlas.html'; reading.classList.remove('updated'); });
  window.addEventListener('resize', drawRoute);
  // A quiet three-note drone makes the map feel inhabited without becoming a music player.
  soundToggle?.addEventListener('click', () => {
    if (!audio) {
      const AudioContext = window.AudioContext || window.webkitAudioContext;
      if (!AudioContext) return;
      const ctx = new AudioContext();
      const master = ctx.createGain(); master.gain.value = 0.018; master.connect(ctx.destination);
      [110, 164.81, 246.94].forEach((frequency, index) => { const oscillator = ctx.createOscillator(); oscillator.type = index === 1 ? 'triangle' : 'sine'; oscillator.frequency.value = frequency; const gain = ctx.createGain(); gain.gain.value = index === 0 ? .45 : .25; oscillator.connect(gain).connect(master); oscillator.start(); });
      audio = { ctx, master };
    }
    if (audio.ctx.state === 'suspended') audio.ctx.resume();
    const active = soundToggle.getAttribute('aria-pressed') !== 'true';
    soundToggle.setAttribute('aria-pressed', String(active));
    soundToggle.classList.toggle('active', active);
    soundToggle.innerHTML = `<span class="sound-mark">${active ? '◉' : '◌'}</span> ${active ? 'let the hum fade' : 'begin the hum'}`;
    audio.master.gain.cancelScheduledValues(audio.ctx.currentTime);
    audio.master.gain.linearRampToValueAtTime(active ? .018 : 0, audio.ctx.currentTime + .8);
  });
  updateRoute();
})();
