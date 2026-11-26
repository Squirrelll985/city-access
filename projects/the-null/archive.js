(() => {
  const timelineData = [
    { label: 'observation / 00:17', title: 'One window stayed lit.', copy: 'At the eastern edge of the map, a single square of amber appeared above the water. The building had not been drawn yet. By morning, three streets had grown around it.', aside: 'No key was found beneath the door.' },
    { label: 'report / 02:41', title: 'The room opened softly.', copy: 'A red room and a blue room were found sharing one wall. The table was set for a guest who had already become part of the furniture.', aside: 'The reservation was made in a handwriting no one recognised.' },
    { label: 'weather / 04:06', title: 'The quiet district moved.', copy: 'By first light, the district had shifted three degrees south. Its buildings remained in the same arrangement, but every window looked toward the river.', aside: 'Residents reported a beautiful view of nowhere.' },
    { label: 'unsent / ∞:12', title: 'Someone almost arrived.', copy: 'A signal reached the last platform and waited there, perfectly intact. It contained no voice, only the pressure of a person standing just outside the frame.', aside: 'The train left without closing its doors.' }
  ];
  const $ = (selector, root = document) => root.querySelector(selector);
  const $$ = (selector, root = document) => [...root.querySelectorAll(selector)];

  // The timeline is deliberately a small act of selection: no progress bar, no solution.
  const timeMarks = $$('.time-mark');
  timeMarks.forEach((mark) => mark.addEventListener('click', () => {
    const index = Number(mark.dataset.time) || 0;
    const item = timelineData[index];
    timeMarks.forEach((other) => { other.classList.toggle('is-selected', other === mark); other.setAttribute('aria-selected', other === mark ? 'true' : 'false'); });
    $('#time-number').textContent = String(index + 1).padStart(2, '0');
    $('#time-label').textContent = item.label;
    $('#time-title').textContent = item.title;
    $('#time-copy').textContent = item.copy;
    $('#time-aside').textContent = item.aside;
  }));

  const signalInfo = {
    window: { title: 'The light across the canal', hz: '41.8', note: 'a room listening back' },
    elevator: { title: 'Floor 00 / no arrival', hz: '00.7', note: 'the lift is between floors' },
    room: { title: 'An empty room tone', hz: '18.2', note: 'leave the door unlatched' }
  };
  let audioContext = null;
  let oscillator = null;
  let gainNode = null;
  const signalSection = $('.signal-section');
  const receiver = $('.receiver');
  const listenToggle = $('#listen-toggle');
  const setChannel = (channel) => {
    const data = signalInfo[channel] || signalInfo.window;
    receiver.dataset.mode = channel;
    $('#channel-title').textContent = data.title;
    $('.receiver-number').textContent = channel === 'window' ? '01' : channel === 'elevator' ? '02' : '03';
    $('.signal-hz').textContent = `${data.hz} Hz`;
    $('#signal-status').textContent = receiver.classList.contains('is-playing') ? `receiving / ${data.note}` : 'receiver standing by';
    $$('.channel').forEach((button) => { const selected = button.dataset.channel === channel; button.classList.toggle('is-selected', selected); button.setAttribute('aria-pressed', selected ? 'true' : 'false'); });
    if (receiver.classList.contains('is-playing') && oscillator) oscillator.frequency.value = 95 + Number(data.hz) * 2;
  };
  $$('.channel').forEach((button) => button.addEventListener('click', () => setChannel(button.dataset.channel)));
  const stopTone = () => {
    if (oscillator) { oscillator.stop(); oscillator.disconnect(); oscillator = null; }
    if (gainNode) { gainNode.disconnect(); gainNode = null; }
  };
  const startTone = () => {
    try {
      audioContext = audioContext || new (window.AudioContext || window.webkitAudioContext)();
      oscillator = audioContext.createOscillator(); gainNode = audioContext.createGain();
      oscillator.type = 'sine'; oscillator.frequency.value = 95 + Number(signalInfo[receiver.dataset.mode].hz) * 2;
      gainNode.gain.value = Number($('#volume-control').value) / 1000;
      oscillator.connect(gainNode).connect(audioContext.destination); oscillator.start();
    } catch (error) { /* Browsers that disallow audio still receive the visual signal. */ }
  };
  const toggleListen = () => {
    const playing = receiver.classList.toggle('is-playing');
    signalSection.classList.toggle('is-playing', playing);
    listenToggle.setAttribute('aria-pressed', playing ? 'true' : 'false');
    $('.listen-symbol').textContent = playing ? 'Ⅱ' : '▶';
    $('#listen-label').textContent = playing ? 'hold signal' : 'listen';
    $('#signal-status').textContent = playing ? `receiving / ${signalInfo[receiver.dataset.mode].note}` : 'receiver standing by';
    if (playing) startTone(); else stopTone();
  };
  listenToggle?.addEventListener('click', toggleListen);
  $('#volume-control')?.addEventListener('input', (event) => {
    $('#volume-output').textContent = `${event.target.value}%`;
    if (gainNode) gainNode.gain.value = Number(event.target.value) / 1000;
  });
  $('#distance-control')?.addEventListener('input', (event) => {
    $('#distance-output').textContent = `${event.target.value}%`;
    receiver.style.setProperty('--signal-distance', `${event.target.value}%`);
    $$('.wave-display span').forEach((bar, index) => { bar.style.setProperty('--wave-height', `${Math.max(.1, Number(event.target.value) / 100 * ((index % 4) + 1) / 3)}`); });
  });

  const artifactData = {
    key: { klass: 'access / unassigned', title: 'A key that fits no door.', copy: 'Warm when found. The teeth are cut for a lock that was removed before the building was finished.', condition: 'CONDITION / STILL WARM', object: '⌑' },
    ticket: { klass: 'transport / one way', title: 'A ticket with no destination.', copy: 'The paper is soft from being carried. The date is tomorrow, whichever day you choose to read it.', condition: 'CONDITION / UNPUNCHED', object: '▤' },
    glass: { klass: 'material / blue hour', title: 'A piece of the window.', copy: 'Blue glass from a room above the canal. It makes every hand holding it look briefly borrowed.', condition: 'CONDITION / HAIRLINE CRACK', object: '◯' },
    flower: { klass: 'botanical / imitation', title: 'A paper flower folded twice.', copy: 'The petals were made from a hotel receipt. The name beneath the crease is no longer legible.', condition: 'CONDITION / DRY', object: '✳' },
    coin: { klass: 'currency / blank side', title: 'A coin that refuses a face.', copy: 'One side is polished. The other has never been stamped. It buys exactly one minute of attention.', condition: 'CONDITION / UNDATED', object: '◎' },
    match: { klass: 'combustion / finished', title: 'A spent match from the lobby.', copy: 'Smells faintly of rain and expensive wood. It was struck for a room that had no lamps.', condition: 'CONDITION / NO ASH', object: '╱' },
    ribbon: { klass: 'textile / borrowed blue', title: 'A ribbon tied to nothing.', copy: 'The knot is too careful to be accidental. It loosens when placed near a window.', condition: 'CONDITION / COLOUR FAST', object: '⌁' },
    photo: { klass: 'image / overexposed', title: 'A photograph of the light.', copy: 'The city has disappeared from the frame, but the reflection remains. A thumbprint crosses the moon.', condition: 'CONDITION / UNDEVELOPED', object: '▧' }
  };
  const artifactLabel = $('.artifact-label');
  $$('.artifact').forEach((button) => button.addEventListener('click', () => {
    const key = button.dataset.artifact; const data = artifactData[key]; if (!data) return;
    $$('.artifact').forEach((other) => { const selected = other === button; other.classList.toggle('is-selected', selected); other.setAttribute('aria-pressed', selected ? 'true' : 'false'); });
    artifactLabel.dataset.artifact = key;
    $('#artifact-id').textContent = `PROPERTY SLIP / ${String(Object.keys(artifactData).indexOf(key) + 1).padStart(2, '0')}`;
    $('#artifact-class').textContent = data.klass; $('#artifact-title').textContent = data.title; $('#artifact-copy').textContent = data.copy; $('#artifact-condition').textContent = data.condition; $('#artifact-object').textContent = data.object;
  }));

  // Escape offers a quiet exit from an active signal.
  document.addEventListener('keydown', (event) => { if (event.key === 'Escape' && receiver?.classList.contains('is-playing')) toggleListen(); });
})();
