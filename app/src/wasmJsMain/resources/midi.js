// Entrées de LecNote : clavier MIDI (Web MIDI) et barre d'espace (frappe rythmique).
window.LecMidi = (() => {
  let access = null;
  let status = navigator.requestMIDIAccess ? 'idle' : 'unsupported';
  const noteListeners = [];
  const deviceListeners = [];
  let names = [];

  function onMessage(e) {
    const d = e.data;
    let i = 0;
    while (i < d.length) {
      const st = d[i], type = st & 0xF0;
      if (type === 0x90 && i + 2 < d.length) {
        if (d[i + 2] > 0) for (const l of noteListeners) l(d[i + 1], e.timeStamp);
        i += 3;
      } else if (st >= 0xF8) i += 1;            // messages temps réel (horloge…)
      else if (type === 0xC0 || type === 0xD0) i += 2;
      else if (st >= 0x80) i += 3;
      else i += 1;
    }
  }

  function attach() {
    names = [];
    for (const input of access.inputs.values()) {
      input.onmidimessage = onMessage;
      if (input.state !== 'disconnected') names.push(input.name || 'Clavier MIDI');
    }
    for (const l of deviceListeners) l(names.join('\n'));
  }

  return {
    status: () => status,
    devices: () => names.join('\n'),
    start: () => {
      if (!navigator.requestMIDIAccess || status === 'ok' || status === 'pending') return;
      status = 'pending';
      navigator.requestMIDIAccess({ sysex: false }).then(a => {
        access = a;
        status = 'ok';
        a.onstatechange = attach;
        attach();
      }).catch(() => {
        status = 'denied';
        for (const l of deviceListeners) l('');
      });
    },
    onNote: (cb) => { noteListeners.push(cb); },
    onDevices: (cb) => { deviceListeners.push(cb); },
  };
})();

window.LecKeys = (() => {
  const listeners = [];
  document.addEventListener('keydown', (e) => {
    if (e.code === 'Space' && !e.repeat) {
      for (const l of listeners) l(e.timeStamp);
      e.preventDefault();
    }
  });
  return { onSpace: (cb) => { listeners.push(cb); } };
})();
