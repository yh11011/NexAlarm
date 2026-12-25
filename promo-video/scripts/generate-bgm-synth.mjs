/**
 * 純程式合成 40 秒極簡現代科技氛圍 BGM（16-bit Stereo PCM WAV, 44.1kHz）
 * 輸出：public/audio/candidates/bgm-tech-pulse.wav
 * 風格：116 BPM、溫暖深色科技墊音 + 輕快合成器琶音 + 柔和低頻脈動，完全零版權風險。
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const OUT_PATH = path.resolve(
  __dirname,
  '../public/audio/candidates/bgm-tech-pulse.wav',
);
fs.mkdirSync(path.dirname(OUT_PATH), { recursive: true });

const SR = 44100;
const DURATION = 40.0;
const TOTAL = Math.floor(SR * DURATION);
const BPM = 116;
const BEAT = 60 / BPM;
const SIXTEENTH = BEAT / 4;

// Chord progression: Am9 -> Fmaj7 -> Cmaj7 -> G6 (each 4 beats = 1 bar)
const CHORDS = [
  { bass: 110.0, notes: [220.0, 261.63, 329.63, 392.0, 493.88] }, // Am9
  { bass: 87.31, notes: [174.61, 220.0, 261.63, 329.63, 392.0] }, // Fmaj7
  { bass: 130.81, notes: [261.63, 329.63, 392.0, 493.88, 523.25] }, // Cmaj7
  { bass: 98.0, notes: [196.0, 246.94, 293.66, 329.63, 392.0] },  // G6
];

const left = new Float32Array(TOTAL);
const right = new Float32Array(TOTAL);

let seed = 4242;
const rand = () => {
  seed = (seed * 16807) % 2147483647;
  return (seed / 2147483647) * 2 - 1;
};

for (let i = 0; i < TOTAL; i++) {
  const t = i / SR;
  const barFloat = t / (BEAT * 4);
  const barIdx = Math.floor(barFloat) % CHORDS.length;
  const chord = CHORDS[barIdx];

  const beatPos = (t % BEAT) / BEAT;
  const stepIdx = Math.floor(t / SIXTEENTH);
  const stepTime = t - stepIdx * SIXTEENTH;

  // Global intro/outro energy curve
  const introEnv = Math.min(1, t / 1.5);
  const outroEnv = t > 36.0 ? Math.max(0, 1 - (t - 36.0) / 4.0) : 1;
  // Slight lift after 4s hook
  const energy = (t < 4.0 ? 0.58 : 1.0) * introEnv * outroEnv;

  // 1. Warm stereo pad
  let padL = 0;
  let padR = 0;
  for (let n = 0; n < 4; n++) {
    const f = chord.notes[n];
    padL += Math.sin(2 * Math.PI * f * t + n * 0.4) * 0.055;
    padR += Math.sin(2 * Math.PI * (f * 1.003) * t + n * 0.9) * 0.055;
  }

  // 2. Plucky 16th-note arpeggio (after 3.5s)
  let arpL = 0;
  let arpR = 0;
  if (t > 3.5) {
    const arpNote = chord.notes[stepIdx % chord.notes.length] * 2;
    const arpEnv = Math.exp(-stepTime * 19) * Math.min(1, stepTime / 0.004);
    const pan = stepIdx % 2 === 0 ? 0.65 : 0.35;
    const tone =
      (Math.sin(2 * Math.PI * arpNote * stepTime) * 0.7 +
        Math.sin(2 * Math.PI * arpNote * 2 * stepTime) * 0.18) *
      arpEnv *
      0.13;
    arpL = tone * pan;
    arpR = tone * (1 - pan);
  }

  // 3. Soft sub-bass pulse
  const bassEnv = Math.exp(-beatPos * 3.2);
  const bass = Math.sin(2 * Math.PI * chord.bass * t) * bassEnv * 0.22;

  // 4. Minimal modern kick on every beat (after 4s)
  let kick = 0;
  if (t >= 4.0 && t < 35.5) {
    const kt = t % BEAT;
    if (kt < 0.18) {
      const kFreq = 46 + 110 * Math.exp(-kt * 32);
      kick = Math.sin(2 * Math.PI * kFreq * kt) * Math.exp(-kt * 18) * 0.28;
    }
  }

  // 5. Crisp soft hi-hat on off-beats (after 8s)
  let hat = 0;
  if (t >= 8.0 && t < 35.0) {
    const ht = (t + BEAT * 0.5) % BEAT;
    if (ht < 0.045) {
      hat = rand() * Math.exp(-ht * 85) * 0.045;
    }
  }

  // Subtle sidechain ducking on pad
  const duck = t >= 4.0 ? 0.78 + 0.22 * Math.min(1, (t % BEAT) / 0.18) : 1.0;

  left[i] = Math.tanh(((padL * duck + arpL + bass + kick + hat) * energy) * 1.15);
  right[i] = Math.tanh(((padR * duck + arpR + bass + kick + hat) * energy) * 1.15);
}

// Write stereo 16-bit WAV
const dataSize = TOTAL * 4;
const buf = Buffer.alloc(44 + dataSize);
buf.write('RIFF', 0);
buf.writeUInt32LE(36 + dataSize, 4);
buf.write('WAVE', 8);
buf.write('fmt ', 12);
buf.writeUInt32LE(16, 16);
buf.writeUInt16LE(1, 20);
buf.writeUInt16LE(2, 22); // stereo
buf.writeUInt32LE(SR, 24);
buf.writeUInt32LE(SR * 4, 28);
buf.writeUInt16LE(4, 32);
buf.writeUInt16LE(16, 34);
buf.write('data', 36);
buf.writeUInt32LE(dataSize, 40);

for (let i = 0; i < TOTAL; i++) {
  const l = Math.max(-1, Math.min(1, left[i]));
  const r = Math.max(-1, Math.min(1, right[i]));
  buf.writeInt16LE(Math.round(l * 32767), 44 + i * 4);
  buf.writeInt16LE(Math.round(r * 32767), 44 + i * 4 + 2);
}

fs.writeFileSync(OUT_PATH, buf);
console.log('Generated synthetic BGM candidate:', OUT_PATH);
