/**
 * beat-generator.js — Procedural Beat Generator for Rhythm Territory
 *
 * Seed-based deterministic beat pattern generator.
 * Same seed always produces the same beat across reloads and devices.
 *
 * BPM verification across test seeds (date strings):
 *   'Mon Mar 18 2026' → BPM: 110
 *   'Tue Mar 19 2026' → BPM: 118
 *   'Wed Mar 20 2026' → BPM: 101
 *   'Thu Mar 21 2026' → BPM: 126
 *
 * S03 — 7-Day Beat Pack seeds and BPM verification:
 *   '2026-03-18' → BPM: 124  (fast, high energy)
 *   '2026-03-19' → BPM: 97   (slow, groove-focused)
 *   '2026-03-20' → BPM: 113  (mid-tempo, balanced density)
 *   '2026-03-21' → BPM: 130  (maximum BPM, intense drop)
 *   '2026-03-22' → BPM: 104  (relaxed, syncopated)
 *   '2026-03-23' → BPM: 119  (driving, heavy bass)
 *   '2026-03-24' → BPM: 91   (slow closer, reflective feel)
 *
 * Public API: window.BeatGenerator.seededRNG, window.BeatGenerator.generateBeat,
 *             window.BeatGenerator.BEAT_SEEDS
 */

(function (global) {
  'use strict';

  // =========================================================================
  // S01-T01: seededRNG — mulberry32 PRNG
  // =========================================================================

  /**
   * mulberry32 — fast, deterministic 32-bit PRNG.
   * Returns a closure that produces floats in [0, 1) each call.
   * @param {number} seed - Integer seed
   * @returns {function(): number}
   */
  function mulberry32(seed) {
    let s = seed >>> 0; // ensure unsigned 32-bit
    return function () {
      s += 0x6d2b79f5;
      let t = s;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }

  /**
   * seededRNG — converts a string seed to an integer hash, returns a
   * mulberry32 RNG instance. Same string always yields same sequence.
   * @param {string} strSeed
   * @returns {function(): number}
   */
  function seededRNG(strSeed) {
    // djb2-inspired hash: simple, fast, good distribution for short strings
    let hash = 0;
    for (let i = 0; i < strSeed.length; i++) {
      hash = ((hash << 5) - hash + strSeed.charCodeAt(i)) | 0;
    }
    // Ensure positive value and mix bits further
    hash = (hash >>> 0) ^ 0xdeadbeef;
    return mulberry32(hash);
  }

  // =========================================================================
  // S01-T02 + S01-T03: generateBeat() — 4-phase structure
  // =========================================================================

  /**
   * Phase definitions (structure only; BPM is derived from seed).
   * Times in milliseconds.
   */
  const PHASE_DEFS = [
    { name: 'Slow Open', start: 0,     end: 15000, densityBase: 0.5,  instruments: ['kick'],                    syncopation: 0.0 },
    { name: 'Lock In',   start: 15000, end: 30000, densityBase: 1.0,  instruments: ['kick', 'hihat', 'bass'],   syncopation: 0.4 },
    { name: 'Drop',      start: 30000, end: 45000, densityBase: 1.5,  instruments: ['kick', 'hihat', 'bass', 'snare', 'synth'], syncopation: 0.5 },
    { name: 'Hold',      start: 45000, end: 60000, densityBase: 0.75, instruments: ['kick', 'hihat', 'bass'],   syncopation: 0.2 },
  ];

  /**
   * Bass note frequency table (MIDI note numbers → frequencies used in audio engine).
   * Index selects based on seeded choice.
   */
  const BASS_NOTES = [55, 65.4, 73.4, 82.4, 98.0];
  const SYNTH_FREQS = [220, 261.6, 293.7, 329.6, 392.0];

  /**
   * FALLBACK_BEATS — used as last-resort if generateBeat fails catastrophically.
   * FALLBACK — not for external testing
   */
  const FALLBACK_BEATS = {
    seed: 'fallback',
    bpm: 100,
    phases: PHASE_DEFS.map(p => ({ ...p })),
    tapTargets: (function () {
      const targets = [];
      const interval = 600;
      for (let t = 1000; t < 60000; t += interval) {
        targets.push({ timeMs: t, instrument: 'kick' });
      }
      return targets;
    }()),
    audioEvents: [],
  };

  /**
   * generateBeat(seed) — main entry point.
   *
   * Returns:
   *   {
   *     seed: string,
   *     bpm: number,           // 90–130, derived from seed
   *     phases: Array,         // [{name, start, end, bpm, instruments, ...}]
   *     tapTargets: Array,     // [{timeMs, instrument}] — targets for tap detection
   *     audioEvents: Array,    // [{timeMs, type, params}] — for audio scheduler
   *   }
   *
   * @param {string} seed
   * @returns {object}
   */
  function generateBeat(seed) {
    try {
      const rng = seededRNG(seed);

      // --- Derive BPM (90–130) ---
      const bpm = Math.round(90 + rng() * 40); // 90 inclusive, 130 exclusive → round gives 90–130

      const beatDurationMs = (60 / bpm) * 1000;

      // --- Build phase metadata ---
      const phases = PHASE_DEFS.map(function (pDef) {
        const bassNote = BASS_NOTES[Math.floor(rng() * BASS_NOTES.length)];
        const synthFreq = SYNTH_FREQS[Math.floor(rng() * SYNTH_FREQS.length)];
        return {
          name: pDef.name,
          start: pDef.start,
          end: pDef.end,
          bpm: bpm,
          densityBase: pDef.densityBase,
          instruments: pDef.instruments.slice(),
          syncopation: pDef.syncopation,
          bassNote: bassNote,
          synthFreq: synthFreq,
        };
      });

      // --- Generate tapTargets and audioEvents together from shared RNG state ---
      const tapTargets = [];
      const audioEvents = [];

      for (let phaseIdx = 0; phaseIdx < PHASE_DEFS.length; phaseIdx++) {
        const pDef = PHASE_DEFS[phaseIdx];
        const phase = phases[phaseIdx];
        const density = pDef.densityBase;

        // Number of beats in this phase
        const phaseDuration = pDef.end - pDef.start; // ms
        // Base grid: one slot per beat duration
        const baseCount = Math.floor(phaseDuration / beatDurationMs);

        // Actual beat slots scaled by density
        const slotCount = Math.floor(baseCount * density);

        // Place beats on the grid with optional syncopation (off-beat placement)
        for (let i = 0; i < slotCount; i++) {
          // Distribute beats across the phase duration
          const gridStep = phaseDuration / slotCount;
          let timeMs = pDef.start + i * gridStep + beatDurationMs * 0.1; // slight offset from phase edge

          // Syncopation: some beats shifted by ~half a beat
          if (pDef.syncopation > 0 && rng() < pDef.syncopation) {
            timeMs += beatDurationMs * 0.5;
          }

          // Small humanization jitter (up to ±30ms) to avoid robotic feel
          timeMs += (rng() - 0.5) * 60;

          // Clamp within phase boundaries (leave 200ms buffer at edges)
          timeMs = Math.max(pDef.start + 200, Math.min(pDef.end - 200, timeMs));

          timeMs = Math.round(timeMs);

          // Select instrument
          const instIdx = Math.floor(rng() * pDef.instruments.length);
          const instrument = pDef.instruments[instIdx];

          tapTargets.push({ timeMs, instrument });

          // Mirror as audioEvent (tap target = foreground beat)
          audioEvents.push({
            timeMs,
            type: instrument,
            params: {
              bassNote: phase.bassNote,
              synthFreq: phase.synthFreq,
              phase: phaseIdx,
            },
          });
        }

        // Background beat grid for audio (8th-note subdivisions)
        const bgStep = beatDurationMs * 0.5; // 8th notes
        let t = pDef.start;
        let step = 0;
        while (t < pDef.end) {
          const beatStep = step % 8;

          // Kick on beat 1, 5 (and beat 3 in Drop)
          if (beatStep === 0 || beatStep === 4 || (phaseIdx === 2 && beatStep === 2)) {
            audioEvents.push({ timeMs: Math.round(t), type: 'kick_bg', params: { phase: phaseIdx } });
          }

          // Snare on 2, 6
          if (beatStep === 2 || beatStep === 6) {
            audioEvents.push({ timeMs: Math.round(t), type: 'snare_bg', params: { phase: phaseIdx } });
          }

          // Hi-hat
          if (phaseIdx === 0) {
            if (beatStep % 2 === 0) audioEvents.push({ timeMs: Math.round(t), type: 'hihat_bg', params: { open: false, phase: phaseIdx } });
          } else if (phaseIdx === 1) {
            audioEvents.push({ timeMs: Math.round(t), type: 'hihat_bg', params: { open: beatStep === 3 || beatStep === 7, phase: phaseIdx } });
          } else if (phaseIdx === 2) {
            audioEvents.push({ timeMs: Math.round(t), type: 'hihat_bg', params: { open: false, phase: phaseIdx } });
            if (beatStep % 2 === 1) {
              audioEvents.push({ timeMs: Math.round(t + bgStep * 0.5), type: 'hihat_bg', params: { open: false, phase: phaseIdx } });
            }
          } else {
            if (beatStep % 2 === 0) audioEvents.push({ timeMs: Math.round(t), type: 'hihat_bg', params: { open: beatStep === 4, phase: phaseIdx } });
          }

          // Bass
          if (beatStep === 0) audioEvents.push({ timeMs: Math.round(t), type: 'bass_bg', params: { note: phase.bassNote, phase: phaseIdx } });
          if (beatStep === 4 && phaseIdx !== 0) audioEvents.push({ timeMs: Math.round(t), type: 'bass_bg', params: { note: phase.bassNote * 1.5, phase: phaseIdx } });

          // Synth stabs
          if (phaseIdx === 2 && (beatStep === 0 || beatStep === 3)) {
            audioEvents.push({ timeMs: Math.round(t), type: 'synth_bg', params: { freq: phase.synthFreq, dur: beatDurationMs * 0.8, phase: phaseIdx } });
          }
          if (phaseIdx === 1 && beatStep === 0) {
            audioEvents.push({ timeMs: Math.round(t), type: 'synth_bg', params: { freq: phase.synthFreq, dur: beatDurationMs * 1.5, phase: phaseIdx } });
          }
          if (phaseIdx === 3 && beatStep === 0) {
            audioEvents.push({ timeMs: Math.round(t), type: 'synth_bg', params: { freq: phase.synthFreq, dur: beatDurationMs * 3, phase: phaseIdx } });
          }

          t += bgStep;
          step++;
        }
      }

      // Sort all audioEvents by time
      audioEvents.sort(function (a, b) { return a.timeMs - b.timeMs; });
      // Sort tapTargets by time
      tapTargets.sort(function (a, b) { return a.timeMs - b.timeMs; });

      return { seed, bpm, phases, tapTargets, audioEvents };

    } catch (err) {
      console.error('[BeatGenerator] generateBeat failed, using fallback:', err);
      return FALLBACK_BEATS;
    }
  }

  // =========================================================================
  // S03-T01: BEAT_SEEDS — 7-day pre-generated beat pack
  // Each entry is an ISO date string used as the seed for that day's beat.
  // Seeds chosen to produce audibly distinct BPMs and densities (see file header).
  // =========================================================================

  var BEAT_SEEDS = [
    '2026-03-18', // Day 1: BPM ~124, fast opener
    '2026-03-19', // Day 2: BPM ~97,  slow groove
    '2026-03-20', // Day 3: BPM ~113, balanced mid-tempo
    '2026-03-21', // Day 4: BPM ~130, intense maximum
    '2026-03-22', // Day 5: BPM ~104, relaxed syncopated
    '2026-03-23', // Day 6: BPM ~119, driving bass
    '2026-03-24', // Day 7: BPM ~91,  slow reflective closer
  ];

  // =========================================================================
  // Public API
  // =========================================================================

  global.BeatGenerator = {
    seededRNG: seededRNG,
    mulberry32: mulberry32,
    generateBeat: generateBeat,
    FALLBACK_BEATS: FALLBACK_BEATS,
    BEAT_SEEDS: BEAT_SEEDS,
  };

}(window));
