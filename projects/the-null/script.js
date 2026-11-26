(() => {
  const toast = document.querySelector('#toast');
  const showToast = (message) => {
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add('show');
    window.setTimeout(() => toast.classList.remove('show'), 2600);
  };

  document.querySelectorAll('[data-action="light-city"]').forEach((button) => {
    button.addEventListener('click', () => {
      const scene = document.querySelector('.scene-board');
      if (!scene) return;
      scene.classList.toggle('lit');
      button.classList.toggle('active');
      button.textContent = scene.classList.contains('lit') ? 'let the city fade' : 'wake the city';
      showToast(scene.classList.contains('lit') ? 'The skyline is awake.' : 'The skyline returns to distance.');
    });
  });

  document.querySelectorAll('[data-action="lamp"]').forEach((button) => {
    button.addEventListener('click', () => {
      const room = document.querySelector('.room-scene');
      if (!room) return;
      room.classList.toggle('lit');
      button.textContent = room.classList.contains('lit') ? 'leave the lamp' : 'touch the lamp';
      showToast(room.classList.contains('lit') ? 'A small pool of gold.' : 'The room keeps its blue.');
    });
  });

  // Space hotspots also use data-note for their index; only the editorial
  // note cards should produce the global note toast.
  document.querySelectorAll('.note-card[data-note]').forEach((note) => {
    note.addEventListener('click', () => showToast(note.dataset.note));
  });

  const galleryStage = document.querySelector('#gallery-stage');
  const galleryWorld = document.querySelector('#gallery-world');
  if (galleryStage && galleryWorld) {
    let dragging = false;
    let startX = 0;
    let startY = 0;
    let downX = 0;
    let downY = 0;
    let rotX = 8;
    let rotY = -19;
    let galleryMoved = false;
    let suppressNextGalleryClick = false;
    let raf = 0;
    const paint = () => {
      raf = 0;
      galleryWorld.style.transform = `translate(-50%,-50%) rotateX(${rotX}deg) rotateY(${rotY}deg) rotateZ(-1deg)`;
    };
    galleryStage.addEventListener('pointerdown', (event) => {
      dragging = true;
      galleryMoved = false;
      startX = event.clientX;
      startY = event.clientY;
      downX = event.clientX;
      downY = event.clientY;
      galleryStage.setPointerCapture(event.pointerId);
    });
    galleryStage.addEventListener('pointermove', (event) => {
      if (!dragging) return;
      if (Math.abs(event.clientX - downX) + Math.abs(event.clientY - downY) > 3) galleryMoved = true;
      rotY += (event.clientX - startX) * .24;
      rotX -= (event.clientY - startY) * .16;
      rotX = Math.max(-12, Math.min(28, rotX));
      startX = event.clientX;
      startY = event.clientY;
      if (!raf) raf = window.requestAnimationFrame(paint);
    });
    const endGalleryDrag = (event) => {
      if (!dragging) return;
      dragging = false;
      if (galleryMoved && event?.type === 'pointerup') {
        suppressNextGalleryClick = true;
        window.setTimeout(() => { suppressNextGalleryClick = false; }, 450);
      }
      if (event?.pointerId != null && galleryStage.hasPointerCapture?.(event.pointerId)) {
        galleryStage.releasePointerCapture(event.pointerId);
      }
    };
    ['pointerup', 'pointercancel'].forEach((type) => galleryStage.addEventListener(type, endGalleryDrag));
    // Capture the generated click before it reaches a fragment's own listener.
    galleryStage.addEventListener('click', (event) => {
      if (!suppressNextGalleryClick) return;
      suppressNextGalleryClick = false;
      event.preventDefault();
      event.stopImmediatePropagation();
    }, true);
    document.addEventListener('keydown', (event) => {
      if (event.key !== 'Escape') return;
      rotX = 8;
      rotY = -19;
      paint();
    });
    const galleryProgress = document.querySelector('.gallery-progress span');
    let autoGallery = false;
    const galleryPaintProgress = () => {
      if (!galleryProgress) return;
      galleryProgress.style.width = `${Math.min(100, Math.max(0, ((rotY + 180) % 360) / 360 * 100))}%`;
    };
    const galleryReset = () => { rotX = 8; rotY = -19; paint(); galleryPaintProgress(); };
    document.querySelectorAll('[data-gallery-action]').forEach((button) => {
      button.addEventListener('click', () => {
        const action = button.dataset.galleryAction;
        if (action === 'reset') { autoGallery = false; galleryReset(); showToast('The sculpture room has returned to its first angle.'); }
        if (action === 'auto') { autoGallery = !autoGallery; button.textContent = autoGallery ? 'stop orbit' : 'auto orbit'; button.classList.toggle('active', autoGallery); showToast(autoGallery ? 'The fragments are turning by themselves.' : 'The fragments are holding still.'); }
        if (action === 'close') { document.querySelector('#art-modal')?.classList.remove('open'); document.querySelector('#art-modal')?.setAttribute('aria-hidden', 'true'); }
      });
    });
    galleryStage.addEventListener('click', (event) => {
      const panel = event.target.closest('.art-panel');
      if (!panel || dragging) return;
      const modal = document.querySelector('#art-modal');
      if (!modal) return;
      const image = panel.querySelector('img');
      const modalImage = document.querySelector('#art-modal-image');
      modalImage.src = image?.src || '';
      modalImage.alt = image?.alt || panel.dataset.artTitle || '';
      document.querySelector('#art-modal-title').textContent = panel.dataset.artTitle || 'Fragment';
      document.querySelector('#art-modal-text').textContent = panel.dataset.artCopy || '';
      modal.classList.add('open');
      modal.setAttribute('aria-hidden', 'false');
    });
    // Direct listeners keep fragment selection reliable when a transformed panel is clicked.
    document.querySelectorAll('#gallery-world .art-panel').forEach((panel) => {
      panel.addEventListener('pointerup', () => {
        if (galleryMoved) return;
        window.setTimeout(() => panel.dispatchEvent(new MouseEvent('click', { bubbles: true })), 0);
      });
      panel.addEventListener('click', () => {
        const modal = document.querySelector('#art-modal');
        if (!modal) return;
        const image = panel.querySelector('img');
        document.querySelector('#art-modal-image').src = image?.src || '';
        document.querySelector('#art-modal-image').alt = image?.alt || panel.dataset.artTitle || '';
        document.querySelector('#art-modal-title').textContent = panel.dataset.artTitle || 'Fragment';
        document.querySelector('#art-modal-text').textContent = panel.dataset.artCopy || '';
        modal.classList.add('open');
        modal.setAttribute('aria-hidden', 'false');
      });
    });
    const galleryTick = () => { if (autoGallery && !dragging) { rotY += .13; paint(); galleryPaintProgress(); } window.requestAnimationFrame(galleryTick); };
    galleryTick();
    galleryPaintProgress();
  }

  // The city atlas: a generated, oversized 3D district with drag orbit, zoom and building fragments.
  const cityOrbit = document.querySelector('#city-orbit');
  const cityWorld = document.querySelector('#city-world');
  const cityBuildings = document.querySelector('#city-buildings');
  if (cityOrbit && cityWorld && cityBuildings) {
    const names = [
      ['Violet Exchange', 'The tallest block keeps every light on after midnight.'],
      ['Bluewater Annex', 'A glass office above the canal, empty since 03:17.'],
      ['Red Room District', 'Music leaks through the facade, although the streets are quiet.'],
      ['House of Small Weather', 'A residence with twelve windows and no recorded address.'],
      ['The Archive', 'The city stores its unfinished thoughts here.'],
      ['Night Market 08', 'Closed stalls, warm signs, one chair facing the road.'],
      ['Cloudline Housing', 'Somewhere above this block, someone is still awake.'],
      ['Hotel Unnamed', 'Every room has the same view of the violet water.'],
      ['Morrow Terminal', 'A station where every train arrives from a different memory.'],
      ['Glass Orchard', 'Transparent terraces hold trees that only bloom after rain.'],
      ['The Meridian', 'A civic tower calibrated to a sun this city never sees.'],
      ['Nocturne Arcade', 'Screens glow behind shutters; the games have no final level.'],
      ['East Floodworks', 'Pumps hum beneath the boulevard and keep the low city afloat.'],
      ['The Listening House', 'A narrow tower tuned to the frequency of distant rooms.'],
      ['Cinder Hotel', 'Its red elevators stop at floors that do not exist.'],
      ['Aurora Commons', 'A public square assembled from borrowed pieces of other cities.'],
    ];
    const kinds = ['kind-glass', 'kind-needle', 'kind-red', 'kind-low', 'kind-gold', ''];
    const seed = (n) => { const x = Math.sin(n * 78.233) * 43758.5453; return x - Math.floor(x); };
    const districts = 24;
    let count = 0;
    const buildingBatch = document.createDocumentFragment();
    // A broad 26 × 22 urban mesh. The deliberate gaps read as boulevards,
    // plazas and the canal rather than a wall of identical towers.
    const rows = 24;
    const cols = 30;
    for (let row = 0; row < rows; row += 1) {
      for (let col = 0; col < cols; col += 1) {
        const n = row * cols + col;
        const avenue = (col === 6 || col === 13 || col === 20 || col === 27) && row % 3 !== 1;
        const plaza = (row === 8 || row === 15 || row === 21) && col > 9 && col < 16;
        const canalBuffer = col >= 13 && col <= 15 && row % 4 !== 0;
        if (avenue || plaza || canalBuffer) continue;
        const height = 48 + Math.round(seed(n + 2) * 258);
        const width = 29 + Math.round(seed(n + 7) * 39);
        const depth = 20 + Math.round(seed(n + 11) * 34);
        const left = 1.8 + col * 3.18 + (row % 2 ? 1.05 : 0) + (seed(n + 15) * 1.15);
        const top = 2.2 + row * 4.03 + seed(n + 21) * 2.05;
        const el = document.createElement('button');
        el.type = 'button';
        el.className = `atlas-building ${kinds[Math.floor(seed(n + 26) * kinds.length)]}`;
        el.dataset.title = names[Math.floor(seed(n + 31) * names.length)][0];
        el.dataset.copy = names[Math.floor(seed(n + 32) * names.length)][1];
        el.dataset.district = String((n % districts) + 1).padStart(2, '0');
        el.setAttribute('aria-label', `${el.dataset.title}: ${el.dataset.copy}`);
        el.style.left = `${left}%`;
        el.style.top = `${top}%`;
        el.style.width = `${width}px`;
        el.style.height = `${height}px`;
        el.style.setProperty('--height', `${height}px`);
        el.style.setProperty('--depth', `${depth}px`);
        el.style.zIndex = String(20 + Math.round(height));
        el.innerHTML = '<span class="tower-body"></span><span class="tower-side"></span><span class="tower-roof"></span>' + (height > 195 ? '<span class="antenna"></span>' : '');
        buildingBatch.appendChild(el);
        count += 1;
      }
    }
    cityBuildings.appendChild(buildingBatch);
    const countNode = document.querySelector('#building-count');
    if (countNode) countNode.textContent = String(count).padStart(3, '0');
    const tooltip = document.querySelector('#city-tooltip');
    const tooltipTitle = document.querySelector('#city-tooltip-title');
    const tooltipCopy = document.querySelector('#city-tooltip-copy');
    const allBuildings = Array.from(cityBuildings.querySelectorAll('.atlas-building'));

    /* ------------------------------------------------------------------
       WINDOW CENSUS
       A small, explicit game layer: twelve warm windows, twelve voices,
       four rooms. Progress is kept in localStorage so a visitor can leave
       and come back without losing the thread.
       ------------------------------------------------------------------ */
    const CENSUS_KEY = 'the-null-window-census-v2';
    const LEGACY_CENSUS_KEY = 'the-null-window-census-v1';
    const censusVoices = [
      { title: 'The Unsent', quote: 'I still write your name in the search bar. I delete it before the city can decide what it means.', district: 'Violet Exchange / 03:12' },
      { title: 'A Cup for Two', quote: 'The kettle remembers the exact distance between two cups. I have not moved the second one.', district: 'Bluewater Annex / 04:06' },
      { title: 'The Borrowed Face', quote: 'On the train I practise looking interested. My reflection is better at it than I am.', district: 'Morrow Terminal / last service' },
      { title: 'Weather Inside', quote: 'It rained in the dream again. I woke up dry, with the feeling of having left someone outside.', district: 'Cloudline Housing / floor 18' },
      { title: 'A Small Rebellion', quote: 'At 2:00 a.m. I turn every screen off and wait for the dark to tell me something first.', district: 'Nocturne Arcade / 02:00' },
      { title: 'The Apricot', quote: 'I bought one because it smelled like the kitchen where my mother used to hum. It was not the same, but I ate it slowly.', district: 'Glass Orchard / still warm' },
      { title: 'Night Shift', quote: 'I know which windows are awake because I clean the glass around their fingerprints.', district: 'East Floodworks / night crew' },
      { title: 'The Blue Thread', quote: 'Someone left a scarf on the station bench. I carry it now. It is the first thing I have chosen without a reason.', district: 'Morrow Terminal / platform 6' },
      { title: 'Almost a Song', quote: 'The neighbour above me plays four notes, stops, then starts again. Tonight I played the fifth.', district: 'Red Room District / 03:17' },
      { title: 'Unscheduled Light', quote: 'I missed my stop on purpose. For three stations I was going somewhere I had not been asked to go.', district: 'South Ring / outbound' },
      { title: 'The Window Opens', quote: 'I opened the window. The city sounded less like a machine when I let one real breath in.', district: 'The Listening House / east side' },
      { title: 'Still Here', quote: 'I thought I had gone quiet. Then somebody listened, and the part of me I buried answered.', district: 'Cloudline Housing / dawn' }
    ];
    const unlockStages = [
      { at: 3, number: '01', title: 'After Hours', href: 'after-hours.html', copy: 'A room where the night shift leaves its coat.' },
      { at: 6, number: '02', title: 'Archive of Rain', href: 'archive.html', copy: 'A library for the names the city misplaced.' },
      { at: 9, number: '03', title: 'Observatory 00', href: 'observatory.html', copy: 'A roof above the city noise.' },
      { at: 12, number: '04', title: 'No Arrival', href: 'no-arrival.html', copy: 'The last room has no departure board.' }
    ];
    const pad = (value) => String(value).padStart(2, '0');
    const readSaved = (key) => {
      try { return JSON.parse(localStorage.getItem(key) || 'null'); } catch (_) { return null; }
    };
    const savedCensus = readSaved(CENSUS_KEY);
    const legacyCensus = readSaved(LEGACY_CENSUS_KEY);
    const savedFound = savedCensus && Array.isArray(savedCensus.found) ? savedCensus.found : (legacyCensus && Array.isArray(legacyCensus.found) ? legacyCensus.found : []);
    const foundSet = new Set(savedFound.filter((id) => Number.isInteger(id) && id >= 0 && id < censusVoices.length));
    let censusIntroSeen = Boolean(savedCensus && savedCensus.introSeen);
    // Demo convenience: ?fresh=1 clears the census once, then removes the
    // query so a normal refresh does not wipe progress again.
    const freshDemo = new URLSearchParams(window.location.search).get('fresh') === '1';
    if (freshDemo) { foundSet.clear(); censusIntroSeen = false; }
    let censusActive = false;
    let pendingFinal = false;
    let focusTimer = 0;
    let resetTimer = 0;
    let resetArmed = false;

    // A hand-picked, deterministic spread of central towers. These stay in
    // frame at the default camera and on phones, so the game never depends on
    // finding a window that is hidden behind the viewport edge.
    const censusTargetIndices = [215, 336, 269, 110, 342, 313, 315, 242, 187, 114, 370, 287];
    const censusTargets = censusTargetIndices.map((index) => allBuildings[index]).filter(Boolean);
    censusTargets.forEach((building, index) => {
      building.dataset.voiceId = String(index);
      building.classList.add('is-census-target');
      const beam = document.createElement('span');
      beam.className = 'census-beam';
      beam.setAttribute('aria-hidden', 'true');
      building.appendChild(beam);
      building.tabIndex = -1;
    });
    allBuildings.forEach((building) => {
      building.tabIndex = -1;
    });

    const cityViewport = cityOrbit;
    // Optional recording fallback for machines without a usable GPU. The
    // twelve census towers are never culled; every fourth empty tower is.
    // The choice is kept for the rest of the tab so navigating away and back
    // does not drop the visitor into the heavier scene again.
    let cityLite = new URLSearchParams(window.location.search).get('lite') === '1';
    try {
      if (cityLite) sessionStorage.setItem('the-null-city-lite', '1');
      else cityLite = sessionStorage.getItem('the-null-city-lite') === '1';
    } catch (_) { /* storage disabled */ }
    if (cityLite) {
      cityViewport.classList.add('city-lite');
      allBuildings.forEach((building, index) => {
        if (building.classList.contains('is-census-target')) return;
        if (index % 4 === 0) building.classList.add('is-lite-hidden');
      });
    }
    const censusFlag = document.querySelector('.census-flag');
    const censusFlagCopy = document.querySelector('#census-flag-copy');
    const censusFlagCta = document.querySelector('#census-flag-cta');
    const censusHud = document.querySelector('#census-hud');
    const censusCount = document.querySelector('#census-count');
    const censusHint = document.querySelector('#census-hud-hint');
    const censusDots = document.querySelector('#census-dots');
    const censusDrawer = document.querySelector('#census-drawer');
    const censusNotesButton = document.querySelector('#census-hud [data-census-action="open-drawer"]');
    const censusDrawerCount = document.querySelector('#census-drawer-count');
    const censusDrawerMeter = document.querySelector('#census-drawer-meter');
    const censusJournalList = document.querySelector('#census-journal-list');
    const censusUnlocks = document.querySelector('#census-unlocks');
    const censusResetButton = document.querySelector('#census-reset');
    const censusBrief = document.querySelector('#census-brief');
    const censusBriefNote = document.querySelector('#census-brief-note');
    const censusBeginButton = document.querySelector('#census-begin');
    const censusVoice = document.querySelector('#census-voice');
    const voiceKicker = document.querySelector('#voice-kicker');
    const voiceTitle = document.querySelector('#voice-title');
    const voiceQuote = document.querySelector('#voice-quote');
    const voiceDistrict = document.querySelector('#voice-district');
    const voiceUnlock = document.querySelector('#voice-unlock');
    const voicePrimary = document.querySelector('#voice-primary');
    const censusFinal = document.querySelector('#census-final');
    const censusFinalRooms = document.querySelector('#census-final-rooms');
    const censusPins = document.querySelector('#census-pins');
    const heroCensusLabels = document.querySelectorAll('[data-census-label]');
    const censusLaunchButtons = document.querySelectorAll('.census-launch');

    if (censusDots) {
      for (let index = 0; index < censusVoices.length; index += 1) {
        censusDots.appendChild(document.createElement('i'));
      }
    }

    const pinNodes = [];
    if (censusPins) {
      censusTargets.forEach((building, index) => {
        const pin = document.createElement('button');
        pin.type = 'button';
        pin.className = 'census-pin';
        pin.dataset.voiceId = String(index);
        pin.tabIndex = -1;
        const number = document.createElement('span');
        number.className = 'pin-no';
        number.textContent = pad(index + 1);
        pin.appendChild(number);
        pin.setAttribute('aria-label', `Warm window ${pad(index + 1)}. Click to listen.`);
        censusPins.appendChild(pin);
        pinNodes.push(pin);
      });
    }

    const saveCensus = () => {
      try {
        localStorage.setItem(CENSUS_KEY, JSON.stringify({ found: Array.from(foundSet).sort((a, b) => a - b), introSeen: censusIntroSeen }));
      } catch (_) { /* private mode / storage disabled */ }
    };
    if (freshDemo) {
      saveCensus();
      const cleanUrl = new URL(window.location.href);
      cleanUrl.searchParams.delete('fresh');
      window.history.replaceState({}, '', cleanUrl.href);
    }

    const buildRoom = (stage, unlocked) => {
      const node = document.createElement(unlocked ? 'a' : 'div');
      node.className = `census-room${unlocked ? '' : ' is-locked'}`;
      if (unlocked) node.href = stage.href;
      if (!unlocked) node.setAttribute('aria-disabled', 'true');
      const number = document.createElement('span');
      number.className = 'no';
      number.textContent = stage.number;
      const title = document.createElement('b');
      title.textContent = stage.title;
      const copy = document.createElement('small');
      copy.textContent = unlocked ? stage.copy : `locked / ${stage.at} voices`;
      const arrow = document.createElement('span');
      arrow.className = 'arrow';
      arrow.textContent = unlocked ? '↗' : '·';
      node.append(number, title, copy, arrow);
      return node;
    };

    const renderDrawer = () => {
      if (!censusJournalList || !censusUnlocks) return;
      censusJournalList.replaceChildren();
      const found = Array.from(foundSet).sort((a, b) => a - b);
      if (!found.length) {
        const empty = document.createElement('li');
        empty.className = 'is-locked';
        empty.innerHTML = '<span class="no">00</span><b>No voices yet</b><span>find a warm window in the atlas</span>';
        censusJournalList.appendChild(empty);
      } else {
        found.forEach((id) => {
          const voice = censusVoices[id];
          if (!voice) return;
          const item = document.createElement('li');
          const button = document.createElement('button');
          button.type = 'button';
          button.dataset.voiceId = String(id);
          const number = document.createElement('span');
          number.className = 'no';
          number.textContent = pad(id + 1);
          const title = document.createElement('b');
          title.textContent = voice.title;
          const district = document.createElement('span');
          district.textContent = voice.district;
          button.append(number, title, district);
          item.appendChild(button);
          censusJournalList.appendChild(item);
        });
        if (found.length < censusVoices.length) {
          const remaining = document.createElement('li');
          const note = document.createElement('div');
          note.className = 'is-locked';
          note.innerHTML = `<span class="no">${pad(found.length)}</span><b>${censusVoices.length - found.length} still warm</b><span>keep looking for the amber beams</span>`;
          remaining.appendChild(note);
          censusJournalList.appendChild(remaining);
        }
      }

      censusUnlocks.replaceChildren();
      const label = document.createElement('span');
      label.className = 'census-label';
      label.textContent = 'rooms that answer';
      censusUnlocks.appendChild(label);
      unlockStages.forEach((stage) => censusUnlocks.appendChild(buildRoom(stage, found.length >= stage.at)));

      if (censusDrawerCount) censusDrawerCount.textContent = pad(found.length);
      if (censusDrawerMeter) censusDrawerMeter.style.width = `${(found.length / censusVoices.length) * 100}%`;
    };

    const updateCensusUI = () => {
      const found = Array.from(foundSet).sort((a, b) => a - b);
      const count = found.length;
      if (censusCount) censusCount.textContent = pad(count);
      if (censusDots) {
        Array.from(censusDots.children).forEach((dot, index) => dot.classList.toggle('is-on', index < count));
      }
      if (censusHint) {
        const nextStage = unlockStages.find((stage) => stage.at > count);
        censusHint.textContent = count >= censusVoices.length
          ? 'all twelve voices heard'
          : (nextStage ? `next room at ${pad(nextStage.at)} voices` : 'click a warm window');
      }
      if (censusFlag) {
        censusFlag.hidden = censusActive;
        censusFlag.classList.toggle('has-progress', count > 0 && count < censusVoices.length);
        censusFlag.classList.toggle('is-complete', count >= censusVoices.length);
        censusFlag.setAttribute('aria-label', count >= censusVoices.length
          ? 'Window Census complete. All twelve voices heard. Revisit the rooms.'
          : (count ? `Window Census. ${count} of 12 voices heard. Resume the game.` : 'Play the Window Census. Find twelve warm windows.'));
      }
      if (censusFlagCopy) {
        censusFlagCopy.textContent = count >= censusVoices.length
          ? 'All twelve voices heard. Four rooms are open; the windows stay warm.'
          : (count ? `${pad(count)} voices heard. ${censusVoices.length - count} windows are still warm.` : 'Twelve windows are still warm. Find them, listen, and open four rooms.');
      }
      if (censusFlagCta) censusFlagCta.innerHTML = count >= censusVoices.length ? 'revisit <b aria-hidden="true">↗</b>' : (count ? 'resume <b aria-hidden="true">↗</b>' : 'play <b aria-hidden="true">↗</b>');
      heroCensusLabels.forEach((label) => {
        label.textContent = censusActive
          ? `census in progress · ${pad(count)} / 12`
          : (count >= censusVoices.length ? 'walk the census again' : (count ? `resume the census · ${pad(count)} / 12` : 'play the window census'));
      });
      censusLaunchButtons.forEach((button) => {
        button.textContent = count ? `▶ window census · ${pad(count)}` : '▶ window census';
      });
      if (censusResetButton && !resetArmed) censusResetButton.textContent = 'erase field notes';
      if (censusBriefNote && censusBriefNote.dataset.mode === 'resume') {
        censusBriefNote.textContent = `You have already heard ${pad(count)} of ${censusVoices.length} voices. The city kept your notes.`;
      }
      if (censusBeginButton) {
        censusBeginButton.innerHTML = count >= censusVoices.length
          ? 'see the four rooms <span aria-hidden="true">↗</span>'
          : (count ? 'resume the census <span aria-hidden="true">↗</span>' : 'begin the census <span aria-hidden="true">↗</span>');
      }
    };

    let pinFrame = 0;
    const updateCensusPins = () => {
      if (!censusPins) return;
      if (!censusActive) {
        censusPins.hidden = true;
        pinNodes.forEach((pin) => { pin.tabIndex = -1; });
        return;
      }
      censusPins.hidden = false;
      const viewportRect = cityViewport.getBoundingClientRect();
      const mobile = window.innerWidth <= 600;
      const compact = window.innerWidth <= 850;
      const guardTop = mobile ? 128 : (compact ? 132 : 82);
      const guardBottom = Math.max(guardTop + 40, viewportRect.height - (mobile ? 172 : 92));
      // Read every tower rect first, then write every pin. Interleaving reads
      // and writes here would force a layout pass per pin on every frame.
      const measurements = pinNodes.map((pin, index) => {
        const building = censusTargets[index];
        if (!building) return null;
        const rect = building.getBoundingClientRect();
        return { pin, index, building, rect };
      });
      measurements.forEach((measurement) => {
        if (!measurement) return;
        const { pin, index, building, rect } = measurement;
        let x = rect.left + rect.width / 2 - viewportRect.left;
        let y = rect.top - viewportRect.top - 12;
        const offscreen = x < 22 || x > viewportRect.width - 22 || y < guardTop || y > guardBottom;
        x = Math.max(22, Math.min(viewportRect.width - 22, x));
        y = Math.max(guardTop, Math.min(guardBottom, y));
        const xValue = `${Math.round(x)}px`;
        const yValue = `${Math.round(y)}px`;
        if (pin.style.getPropertyValue('--x') !== xValue) pin.style.setProperty('--x', xValue);
        if (pin.style.getPropertyValue('--y') !== yValue) pin.style.setProperty('--y', yValue);
        if (pin.classList.contains('is-edge') !== offscreen) pin.classList.toggle('is-edge', offscreen);
        const heard = foundSet.has(index);
        if (pin.classList.contains('is-heard') !== heard) pin.classList.toggle('is-heard', heard);
        const isNext = building.classList.contains('is-next');
        if (pin.classList.contains('is-next') !== isNext) pin.classList.toggle('is-next', isNext);
        if (pin.tabIndex !== 0) pin.tabIndex = 0;
        const stateKey = `${heard ? 1 : 0}${offscreen ? 1 : 0}`;
        if (pin.dataset.stateKey !== stateKey) {
          pin.dataset.stateKey = stateKey;
          pin.setAttribute('aria-label', heard
            ? `Recorded window ${pad(index + 1)}: ${censusVoices[index].title}. Activate to hear it again.`
            : `Warm window ${pad(index + 1)}${offscreen ? ', outside the current frame' : ''}. Activate to listen.`);
          pin.title = heard ? `${censusVoices[index].title} — already recorded` : `Warm window ${pad(index + 1)} — click to listen`;
        }
      });
    };
    const queueCensusPins = () => {
      if (pinFrame) return;
      pinFrame = window.requestAnimationFrame(() => {
        pinFrame = 0;
        updateCensusPins();
      });
    };

    const applyTargetState = () => {
      censusTargets.forEach((building, index) => {
        const heard = foundSet.has(index);
        building.classList.toggle('is-heard', heard);
        building.classList.remove('is-next');
        building.tabIndex = -1;
        if (heard) {
          building.setAttribute('aria-label', `Recorded window ${pad(index + 1)}: ${censusVoices[index].title}. Activate to hear this voice again.`);
        } else if (censusActive) {
          building.setAttribute('aria-label', `Unheard warm window ${pad(index + 1)}. Activate to listen.`);
        } else {
          building.setAttribute('aria-label', `Warm window ${pad(index + 1)}. Play the Window Census to listen.`);
        }
      });
      if (censusActive) updateCensusPins();
    };

    const hideTooltip = () => tooltip?.classList.remove('open');

    const showBuildingTooltip = (building) => {
      if (!tooltip || !building) return;
      if (censusDrawer?.classList.contains('open')) return;
      const voiceId = Number(building.dataset.voiceId);
      const isTarget = Number.isInteger(voiceId) && building.classList.contains('is-census-target');
      if (censusActive && !isTarget) { hideTooltip(); return; }
      if (isTarget && censusActive) {
        const heard = foundSet.has(voiceId);
        tooltipTitle.textContent = heard ? censusVoices[voiceId].title : 'A warm window';
        tooltipCopy.textContent = heard
          ? 'Recorded. Click to hear this voice again.'
          : 'Someone is still awake behind this light. Click to listen.';
      } else if (isTarget) {
        tooltipTitle.textContent = 'A warm window';
        tooltipCopy.textContent = 'This one is part of the Window Census. Start the game to listen.';
      } else {
        tooltipTitle.textContent = building.dataset.title || 'District fragment';
        tooltipCopy.textContent = building.dataset.copy || 'The building is keeping its light.';
      }
      tooltip.classList.add('open');
    };

    const openDrawer = () => {
      if (!censusDrawer) return;
      renderDrawer();
      censusDrawer.classList.add('open');
      censusDrawer.setAttribute('aria-hidden', 'false');
      hideTooltip();
      window.setTimeout(() => censusDrawer.querySelector('.census-icon-btn')?.focus({ preventScroll: true }), 60);
    };

    const closeDrawer = () => {
      if (!censusDrawer) return;
      const hadFocus = censusDrawer.contains(document.activeElement);
      censusDrawer.classList.remove('open');
      censusDrawer.setAttribute('aria-hidden', 'true');
      if (hadFocus && censusActive) censusNotesButton?.focus({ preventScroll: true });
    };

    const showVoice = (voiceId, options = {}) => {
      const voice = censusVoices[voiceId];
      if (!voice || !censusVoice) return;
      const reread = Boolean(options.reread);
      if (voiceKicker) voiceKicker.textContent = `voice ${pad(voiceId + 1)} / 12 · ${reread ? 'already recorded' : 'new transmission'}`;
      if (voiceTitle) voiceTitle.textContent = voice.title;
      if (voiceQuote) voiceQuote.textContent = `“${voice.quote}”`;
      if (voiceDistrict) voiceDistrict.textContent = voice.district;

      const stage = options.unlock;
      if (voiceUnlock) {
        voiceUnlock.replaceChildren();
        if (stage) {
          const label = document.createElement('span');
          label.className = 'census-label';
          label.textContent = stage.at >= 12 ? 'census complete / four rooms open' : `a room has answered / ${pad(stage.at)} voices`;
          const room = buildRoom(stage, true);
          const note = document.createElement('p');
          note.textContent = stage.at >= 12
            ? 'The last window has a room behind it. All four doors are open now.'
            : 'You can enter now, or stay in the city and keep listening.';
          voiceUnlock.append(label, room, note);
          voiceUnlock.hidden = false;
        } else {
          voiceUnlock.hidden = true;
        }
      }
      if (voicePrimary) {
        voicePrimary.innerHTML = pendingFinal
          ? 'see the four rooms <span aria-hidden="true">↗</span>'
          : (reread ? 'back to the city <span aria-hidden="true">↗</span>' : 'keep listening <span aria-hidden="true">↗</span>');
      }
      if (censusVoice.open) censusVoice.close();
      censusVoice.showModal();
      window.setTimeout(() => voicePrimary?.focus({ preventScroll: true }), 40);
    };

    const openFinal = () => {
      if (!censusFinal) return;
      if (censusVoice.open) censusVoice.close();
      closeDrawer();
      censusActive = false;
      cityViewport.classList.remove('census-active', 'census-focusing');
      if (censusHud) censusHud.hidden = true;
      censusTargets.forEach((building) => building.classList.remove('is-next'));
      updateCensusPins();
      updateCensusUI();
      if (censusFinalRooms) {
        censusFinalRooms.replaceChildren();
        unlockStages.forEach((stage) => censusFinalRooms.appendChild(buildRoom(stage, true)));
      }
      if (!censusFinal.open) censusFinal.showModal();
    };

    const openBrief = () => {
      if (!censusBrief) return;
      if (censusActive) { openDrawer(); return; }
      if (foundSet.size >= censusVoices.length) { openFinal(); return; }
      if (censusBriefNote) {
        const hasProgress = foundSet.size > 0;
        censusBriefNote.hidden = !hasProgress;
        censusBriefNote.dataset.mode = hasProgress ? 'resume' : '';
        censusBriefNote.textContent = hasProgress ? `You have already heard ${pad(foundSet.size)} of ${censusVoices.length} voices. The city kept your notes.` : '';
      }
      updateCensusUI();
      if (!censusBrief.open) censusBrief.showModal();
      window.setTimeout(() => censusBeginButton?.focus({ preventScroll: true }), 40);
    };

    const startCensus = () => {
      if (foundSet.size >= censusVoices.length) { openFinal(); return; }
      censusIntroSeen = true;
      censusActive = true;
      saveCensus();
      cityViewport.classList.add('census-active');
      resetCity();
      if (censusHud) censusHud.hidden = false;
      if (censusBrief.open) censusBrief.close();
      applyTargetState();
      updateCensusUI();
      closeDrawer();
      hideTooltip();
      if (cityViewport.getBoundingClientRect().top < 0 || cityViewport.getBoundingClientRect().bottom > window.innerHeight) {
        cityViewport.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
      showToast('Twelve windows are warm. Click an amber window to listen.');
    };

    const exitCensus = () => {
      censusActive = false;
      cityViewport.classList.remove('census-active', 'census-focusing');
      if (censusHud) censusHud.hidden = true;
      closeDrawer();
      censusTargets.forEach((building) => building.classList.remove('is-next'));
      updateCensusPins();
      updateCensusUI();
      showToast('The census is paused. Your notes are saved.');
    };

    const focusNextTarget = () => {
      if (!censusActive) { openBrief(); return; }
      const target = censusTargets.find((building) => !foundSet.has(Number(building.dataset.voiceId)));
      if (!target) { showToast('Every window has been heard.'); openFinal(); return; }
      censusTargets.forEach((building) => building.classList.remove('is-next'));
      target.classList.add('is-next');
      zoom = minZoom;
      queuePaint();
      updateCensusPins();
      closeDrawer();
      cityViewport.classList.add('census-focusing');
      window.clearTimeout(focusTimer);
      focusTimer = window.setTimeout(() => cityViewport.classList.remove('census-focusing'), 2400);
      if (cityViewport.getBoundingClientRect().top < 0 || cityViewport.getBoundingClientRect().bottom > window.innerHeight) {
        cityViewport.scrollIntoView({ behavior: 'smooth', block: 'center' });
      }
      showToast('The city pulls back. Follow the tallest amber beam.');
    };

    const collectCensus = (voiceId) => {
      if (!censusActive) return;
      if (!Number.isInteger(voiceId) || !censusVoices[voiceId]) return;
      if (foundSet.has(voiceId)) { showVoice(voiceId, { reread: true }); return; }
      foundSet.add(voiceId);
      const stage = unlockStages.find((item) => item.at === foundSet.size);
      pendingFinal = foundSet.size >= censusVoices.length;
      saveCensus();
      applyTargetState();
      updateCensusUI();
      renderDrawer();
      showVoice(voiceId, { unlock: stage });
    };

    const resetCensus = (restart) => {
      foundSet.clear();
      pendingFinal = false;
      saveCensus();
      applyTargetState();
      updateCensusUI();
      renderDrawer();
      resetArmed = false;
      if (censusFinal.open) censusFinal.close();
      if (censusResetButton) {
        censusResetButton.classList.remove('is-armed');
        censusResetButton.textContent = 'erase field notes';
      }
      window.clearTimeout(resetTimer);
      if (restart) {
        startCensus();
      } else {
        showToast('The census has been cleared. Twelve windows are warm again.');
      }
    };

    const armReset = () => {
      if (!foundSet.size) { resetCensus(false); return; }
      if (resetArmed) { resetCensus(false); return; }
      resetArmed = true;
      if (censusResetButton) {
        censusResetButton.classList.add('is-armed');
        censusResetButton.textContent = `sure? erase ${pad(foundSet.size)} voices`;
      }
      window.clearTimeout(resetTimer);
      resetTimer = window.setTimeout(() => {
        resetArmed = false;
        if (censusResetButton) {
          censusResetButton.classList.remove('is-armed');
          censusResetButton.textContent = 'erase field notes';
        }
      }, 4000);
    };

    // Hover / focus fragments for the whole atlas and click handling for the census.
    cityBuildings.addEventListener('pointerover', (event) => {
      const building = event.target.closest('.atlas-building');
      if (!building || building.contains(event.relatedTarget)) return;
      showBuildingTooltip(building);
    });
    cityBuildings.addEventListener('pointerout', (event) => {
      const building = event.target.closest('.atlas-building');
      if (!building || building.contains(event.relatedTarget)) return;
      hideTooltip();
    });
    cityBuildings.addEventListener('focusin', (event) => {
      const building = event.target.closest('.atlas-building');
      if (building) showBuildingTooltip(building);
    });
    cityBuildings.addEventListener('focusout', (event) => {
      const building = event.target.closest('.atlas-building');
      if (building && !building.contains(event.relatedTarget)) hideTooltip();
    });
    cityBuildings.addEventListener('click', (event) => {
      const building = event.target.closest('.atlas-building');
      if (!building) return;
      if (censusActive && building.classList.contains('is-census-target')) {
        collectCensus(Number(building.dataset.voiceId));
        return;
      }
      if (censusActive) {
        hideTooltip();
        showToast('That window is dark. Follow one of the amber numbered windows.');
        return;
      }
      showBuildingTooltip(building);
      if (!window.matchMedia('(hover: hover)').matches) {
        showToast(`${building.dataset.title || 'District fragment'} — ${building.dataset.copy || 'The building is keeping its light.'}`);
      }
    });
    censusPins?.addEventListener('click', (event) => {
      const pin = event.target.closest('.census-pin');
      if (!pin) return;
      collectCensus(Number(pin.dataset.voiceId));
    });
    censusJournalList?.addEventListener('click', (event) => {
      const button = event.target.closest('button[data-voice-id]');
      if (!button) return;
      const voiceId = Number(button.dataset.voiceId);
      if (Number.isInteger(voiceId)) showVoice(voiceId, { reread: true });
    });

    document.addEventListener('click', (event) => {
      const actionButton = event.target.closest('[data-census-action]');
      if (actionButton) {
        const action = actionButton.dataset.censusAction;
        if (action === 'open-brief') openBrief();
        if (action === 'close-brief') censusBrief?.close();
        if (action === 'begin') { if (foundSet.size >= censusVoices.length) { censusBrief?.close(); openFinal(); } else startCensus(); }
        if (action === 'close-voice') censusVoice?.close();
        if (action === 'close-final') censusFinal?.close();
        if (action === 'open-drawer') {
          if (censusVoice?.open) {
            censusVoice.close();
            if (pendingFinal) return;
          }
          if (censusBrief?.open) censusBrief.close();
          openDrawer();
        }
        if (action === 'close-drawer') closeDrawer();
        if (action === 'focus') focusNextTarget();
        if (action === 'exit') exitCensus();
        if (action === 'reset') armReset();
        if (action === 'walk-again') { censusFinal?.close(); resetCensus(true); }
      }
      const roomLink = event.target.closest('a.census-room[href]');
      if (roomLink && !event.metaKey && !event.ctrlKey) {
        event.preventDefault();
        document.body.classList.add('leaving');
        const href = roomLink.getAttribute('href');
        window.setTimeout(() => { window.location.href = href; }, 220);
      }
    }, true);

    if (censusVoice) {
      censusVoice.addEventListener('close', () => {
        if (!pendingFinal) return;
        pendingFinal = false;
        window.setTimeout(openFinal, 60);
      });
    }
    [censusBrief, censusVoice, censusFinal].forEach((dialog) => {
      if (!dialog) return;
      dialog.addEventListener('click', (event) => {
        if (event.target !== dialog) return;
        const rect = dialog.getBoundingClientRect();
        const outside = event.clientX < rect.left || event.clientX > rect.right || event.clientY < rect.top || event.clientY > rect.bottom;
        if (outside) dialog.close();
      });
    });

    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && censusDrawer?.classList.contains('open')) closeDrawer();
      if ((event.key === 'n' || event.key === 'N') && censusActive && !document.querySelector('dialog[open]')) {
        const tag = document.activeElement?.tagName;
        if (tag !== 'INPUT' && tag !== 'TEXTAREA') {
          event.preventDefault();
          focusNextTarget();
        }
      }
    });

    // City orbit / zoom. A small drag threshold lets a building be both a
    // clickable fragment and part of the draggable city.
    let dragging = false;
    let autoSpin = false;
    let startX = 0;
    let startY = 0;
    let downX = 0;
    let downY = 0;
    let cityMoved = false;
    let suppressCityClick = false;
    let rotX = 61;
    let rotY = -13;
    let rotZ = -4;
    const compactMap = window.matchMedia('(max-width: 850px)').matches;
    const tinyMap = window.matchMedia('(max-width: 600px)').matches;
    const baseZoom = tinyMap ? .44 : (compactMap ? .68 : 1.02);
    const minZoom = tinyMap ? .32 : (compactMap ? .46 : .58);
    const maxZoom = tinyMap ? .9 : (compactMap ? 1.25 : 1.7);
    let zoom = baseZoom;
    let frame = 0;
    const paintCity = () => {
      frame = 0;
      cityWorld.style.transform = `translate(-50%,-50%) rotateX(${rotX}deg) rotateZ(${rotZ}deg) rotateY(${rotY}deg) scale(${zoom})`;
      if (censusActive) updateCensusPins();
    };
    const queuePaint = () => { if (!frame) frame = window.requestAnimationFrame(paintCity); };
    cityOrbit.addEventListener('pointerdown', (event) => {
      if (event.button != null && event.button !== 0) return;
      if (event.target.closest('[data-city-action], [data-census-action], .census-pin, .census-hud, .census-flag, .census-drawer, .census-dialog')) return;
      if (censusDrawer?.classList.contains('open')) { closeDrawer(); return; }
      hideTooltip();
      dragging = true;
      cityMoved = false;
      autoSpin = false;
      document.querySelectorAll('[data-city-action="spin"]').forEach((button) => { button.classList.remove('active'); button.textContent = 'auto orbit'; });
      cityOrbit.classList.add('is-orbit');
      startX = event.clientX;
      startY = event.clientY;
      downX = event.clientX;
      downY = event.clientY;
    });
    window.addEventListener('pointermove', (event) => {
      if (!dragging) return;
      if (Math.abs(event.clientX - downX) + Math.abs(event.clientY - downY) > 4) cityMoved = true;
      rotY += (event.clientX - startX) * .3;
      rotX -= (event.clientY - startY) * .18;
      rotX = Math.max(47, Math.min(76, rotX));
      startX = event.clientX;
      startY = event.clientY;
      queuePaint();
    }, { passive: true });
    const endCityDrag = () => {
      if (!dragging) return;
      dragging = false;
      cityOrbit.classList.remove('is-orbit');
      if (cityMoved) {
        suppressCityClick = true;
        window.setTimeout(() => { suppressCityClick = false; }, 450);
      }
    };
    ['pointerup', 'pointercancel'].forEach((type) => window.addEventListener(type, endCityDrag));
    window.addEventListener('blur', endCityDrag);
    cityOrbit.addEventListener('click', (event) => {
      if (!suppressCityClick) return;
      suppressCityClick = false;
      event.preventDefault();
      event.stopImmediatePropagation();
    }, true);
    cityOrbit.addEventListener('wheel', (event) => {
      if (censusDrawer?.classList.contains('open')) return;
      if (event.target.closest('.census-drawer, .census-dialog, .census-hud, .census-flag')) return;
      event.preventDefault();
      zoom += event.deltaY > 0 ? -.055 : .055;
      zoom = Math.max(minZoom, Math.min(maxZoom, zoom));
      queuePaint();
    }, { passive: false });
    const resetCity = () => { rotX = 61; rotY = -13; rotZ = -4; zoom = baseZoom; queuePaint(); };
    document.querySelectorAll('[data-city-action]').forEach((button) => {
      button.addEventListener('click', () => {
        const action = button.dataset.cityAction;
        if (action === 'reset') { autoSpin = false; document.querySelectorAll('[data-city-action="spin"]').forEach((spinButton) => { spinButton.classList.remove('active'); spinButton.textContent = 'auto orbit'; }); resetCity(); showToast('The atlas has returned to its first angle.'); }
        if (action === 'spin') { autoSpin = !autoSpin; button.classList.toggle('active', autoSpin); button.textContent = autoSpin ? 'stop orbit' : 'auto orbit'; showToast(autoSpin ? 'The city is turning by itself.' : 'The city is holding still.'); }
        if (action === 'night') { cityOrbit.classList.toggle('city-awake'); button.classList.toggle('active'); showToast(cityOrbit.classList.contains('city-awake') ? 'Windows are answering from every district.' : 'The city has gone quiet again.'); }
      });
    });
    let spinFrame = 0;
    const animateCity = () => {
      if (!autoSpin || dragging || document.hidden) { spinFrame = 0; return; }
      rotY += .12;
      queuePaint();
      spinFrame = window.requestAnimationFrame(animateCity);
    };
    const startCitySpin = () => { if (autoSpin && !spinFrame) spinFrame = window.requestAnimationFrame(animateCity); };
    document.querySelector('[data-city-action="spin"]')?.addEventListener('click', startCitySpin);
    document.addEventListener('visibilitychange', () => {
      if (document.hidden) { endCityDrag(); return; }
      if (autoSpin) startCitySpin();
    });

    applyTargetState();
    updateCensusUI();
    renderDrawer();
    const handleCensusHash = () => {
      if (window.location.hash !== '#census') return;
      // The hash jump is made deterministic before the modal opens. Letting
      // the browser smooth-scroll under a just-opened modal makes native
      // dialogs appear off-centre for a second.
      const anchor = document.querySelector('#census');
      if (anchor) {
        const root = document.documentElement;
        const previousBehavior = root.style.scrollBehavior;
        root.style.scrollBehavior = 'auto';
        const top = anchor.getBoundingClientRect().top + window.scrollY - 8;
        window.scrollTo(0, Math.max(0, top));
        root.style.scrollBehavior = previousBehavior;
      }
      window.setTimeout(() => {
        if (document.querySelector('dialog[open]')) return;
        if (foundSet.size >= censusVoices.length) openFinal();
        else openBrief();
      }, 320);
    };
    handleCensusHash();
    window.addEventListener('hashchange', handleCensusHash);
    window.addEventListener('resize', () => { if (censusActive) queueCensusPins(); });
    window.addEventListener('scroll', () => { if (censusActive) queueCensusPins(); }, { passive: true });
    paintCity();
  }

  document.querySelectorAll('a[data-transition]').forEach((link) => {
    link.addEventListener('click', (event) => {
      const href = link.getAttribute('href');
      if (!href || href.startsWith('#') || event.metaKey || event.ctrlKey) return;
      event.preventDefault();
      document.body.classList.add('leaving');
      window.setTimeout(() => { window.location.href = href; }, 220);
    });
  });

  document.addEventListener('keydown', (event) => {
    if (event.key === 'Escape') {
      document.querySelectorAll('.scene-board.lit,.room-scene.lit').forEach((scene) => scene.classList.remove('lit'));
      document.querySelectorAll('[data-action="light-city"]').forEach((button) => { button.textContent = 'wake the city'; button.classList.remove('active'); });
      document.querySelectorAll('[data-action="lamp"]').forEach((button) => { button.textContent = 'touch the lamp'; });
    }
  });

  // Interior fragments share one quiet control language across the additional rooms.
  document.querySelectorAll('[data-interior-action]').forEach((button) => {
    button.addEventListener('click', () => {
      const stage = button.closest('.interior-stage');
      if (!stage) return;
      const action = button.dataset.interiorAction;
      if (action === 'neon') {
        stage.classList.toggle('neon-on');
        button.classList.toggle('active', stage.classList.contains('neon-on'));
        showToast(stage.classList.contains('neon-on') ? 'The room is breathing colour.' : 'The colour has gone quiet.');
      }
      if (action === 'quiet') {
        stage.classList.toggle('noise-on');
        button.classList.toggle('active', stage.classList.contains('noise-on'));
        showToast(stage.classList.contains('noise-on') ? 'The room has lowered its voice.' : 'A little sound returns.');
      }
    });
  });


})();
