// Moteur audio de LecNote (Web Audio) : piano synthétisé, clics de métronome, programmation précise.
// Les instants sont exprimés sur l'horloge de l'AudioContext (secondes).
window.LecAudio = (() => {
  let ctx = null, master = null, volume = 0.8;
  const pianoCache = new Map();
  const scheduled = new Set();
  let clickHi = null, clickLo = null, wood = null;

  function ensure() {
    if (!ctx) {
      ctx = new (window.AudioContext || window.webkitAudioContext)({ latencyHint: 'interactive' });
      master = ctx.createGain();
      master.gain.value = volume;
      const comp = ctx.createDynamicsCompressor();
      comp.threshold.value = -6; comp.ratio.value = 4;
      master.connect(comp).connect(ctx.destination);
    }
    if (ctx.state === 'suspended') ctx.resume();
    return ctx;
  }
  // Les navigateurs n'autorisent le son qu'après un geste de l'utilisateur.
  ['pointerdown', 'keydown', 'touchstart'].forEach(t => document.addEventListener(t, () => ensure(), { capture: true }));

  function buffer(data) {
    const b = ctx.createBuffer(1, data.length, ctx.sampleRate);
    b.copyToChannel(data, 0);
    return b;
  }

  function synthPiano(midi) {
    const sr = ctx.sampleRate;
    const f0 = 440 * Math.pow(2, (midi - 69) / 12);
    const dur = Math.min(2.6, Math.max(0.9, 2.2 - (midi - 40) * 0.015));
    const n = Math.floor(dur * sr);
    const out = new Float32Array(n);
    const B = 0.0003, baseDecay = Math.max(0.6, 1.2 + (midi - 48) * 0.05);
    for (let h = 1; h <= 10; h++) {
      const fh = h * f0 * Math.sqrt(1 + B * h * h);
      if (fh >= sr * 0.45) break;
      const amp = (1 / Math.pow(h, 1.4)) * (h === 1 ? 1 : 0.8);
      const decay = baseDecay * (1 + 0.35 * (h - 1));
      const w = 2 * Math.PI * fh / sr;
      const k = Math.exp(-decay / sr);
      let e = amp;
      for (let i = 0; i < n; i++) { out[i] += e * Math.sin(w * i); e *= k; }
    }
    const attack = Math.floor(0.004 * sr), release = Math.floor(0.05 * sr);
    let max = 0;
    for (let i = 0; i < n; i++) {
      let env = 1;
      if (i < attack) env = i / attack;
      if (i > n - release) env = (n - i) / release;
      out[i] *= env;
      max = Math.max(max, Math.abs(out[i]));
    }
    if (max > 0) for (let i = 0; i < n; i++) out[i] /= max;
    return buffer(out);
  }

  function synthClick(freq, length) {
    const sr = ctx.sampleRate, n = Math.floor(length * sr), out = new Float32Array(n);
    for (let i = 0; i < n; i++) {
      const t = i / sr;
      out[i] = Math.sin(2 * Math.PI * freq * t) * Math.exp(-t * 120) + 0.3 * Math.sin(2 * Math.PI * freq * 2.01 * t) * Math.exp(-t * 200);
    }
    return buffer(out);
  }

  function piano(midi) {
    let b = pianoCache.get(midi);
    if (!b) { b = synthPiano(midi); pianoCache.set(midi, b); }
    return b;
  }

  function play(buf, time, gain) {
    const src = ctx.createBufferSource();
    src.buffer = buf;
    const g = ctx.createGain();
    g.gain.value = gain;
    src.connect(g).connect(master);
    const at = Math.max(time, ctx.currentTime);
    src.start(at);
    if (at > ctx.currentTime + 0.01) {
      src._at = at;
      scheduled.add(src);
      src.onended = () => scheduled.delete(src);
    }
  }

  return {
    sampleRate: () => ensure().sampleRate,
    now: () => ensure().currentTime,
    setVolume: (v) => { volume = v; if (master) master.gain.value = v; },
    playPiano: (midi, time, gain) => { ensure(); play(piano(midi), time, gain); },
    playClick: (accent, time, gain) => {
      ensure();
      if (!clickHi) { clickHi = synthClick(1760, 0.03); clickLo = synthClick(1175, 0.03); }
      play(accent ? clickHi : clickLo, time, gain);
    },
    playTap: (time, gain) => { ensure(); if (!wood) wood = synthClick(880, 0.06); play(wood, time, gain); },
    // Annule les sons programmés qui n'ont pas encore commencé.
    cancel: () => {
      if (!ctx) return;
      const now = ctx.currentTime;
      for (const s of scheduled) { if (s._at > now) { try { s.stop(); } catch (e) {} } }
      scheduled.clear();
    },
    // Instant (horloge performance.now, en ms) où le son programmé à [t] sort du haut-parleur.
    toPerfMs: (t) => {
      ensure();
      if (ctx.getOutputTimestamp) {
        const ts = ctx.getOutputTimestamp();
        if (ts && ts.performanceTime > 0) return ts.performanceTime + (t - ts.contextTime) * 1000;
      }
      return performance.now() + (t - ctx.currentTime + (ctx.outputLatency || ctx.baseLatency || 0)) * 1000;
    },
    // Pré-calcule les sons du piano en tâche de fond.
    preload: (lo, hi) => {
      let m = lo;
      const step = () => {
        if (!ctx) { setTimeout(step, 500); return; }
        if (m > hi) return;
        piano(m++);
        setTimeout(step, 15);
      };
      setTimeout(step, 300);
    },
  };
})();
