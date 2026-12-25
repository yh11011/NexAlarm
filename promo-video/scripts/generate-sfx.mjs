/**
 * 純程式數學波形 UI 音效合成器（16-bit PCM WAV，44.1kHz，零外部依賴）
 * 產出：
 * - public/audio/sfx/toggle.wav     清脆雙音節開關撥動聲
 * - public/audio/sfx/whoosh.wav     柔和濾波氣流轉場音
 * - public/audio/sfx/chime.wav      驗證通過清脆雙音叮聲
 * - public/audio/sfx/outro-ping.wav 品牌收尾溫暖和弦餘韻
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const OUT_DIR = path.resolve(__dirname, '../public/audio/sfx');
fs.mkdirSync(OUT_DIR, { recursive: true });

const SAMPLE_RATE = 44100;

function writeWav(filePath, samples) {
  const numSamples = samples.length;
  const dataSize = numSamples * 2;
  const buffer = Buffer.alloc(44 + dataSize);

  buffer.write('RIFF', 0);
  buffer.writeUInt32LE(36 + dataSize, 4);
  buffer.write('WAVE', 8);
  buffer.write('fmt ', 12);
  buffer.writeUInt32LE(16, 16); // PCM chunk size
  buffer.writeUInt16LE(1, 20);  // PCM format
  buffer.writeUInt16LE(1, 22);  // mono
  buffer.writeUInt32LE(SAMPLE_RATE, 24);
  buffer.writeUInt32LE(SAMPLE_RATE * 2, 28);
  buffer.writeUInt16LE(2, 32);
  buffer.writeUInt16LE(16, 34);
  buffer.write('data', 36);
  buffer.writeUInt32LE(dataSize, 40);

  for (let i = 0; i < numSamples; i++) {
    const clamped = Math.max(-1, Math.min(1, samples[i]));
    buffer.writeInt16LE(Math.round(clamped * 32767), 44 + i * 2);
  }

  fs.writeFileSync(filePath, buffer);
}

function generateToggle() {
  const duration = 0.22;
  const n = Math.floor(SAMPLE_RATE * duration);
  const out = new Float32Array(n);
  for (let i = 0; i < n; i++) {
    const t = i / SAMPLE_RATE;
    const freq = 520 + 680 * Math.min(1, t / 0.08);
    const env = Math.exp(-t * 28) * Math.min(1, t / 0.004);
    const click = Math.sin(2 * Math.PI * freq * t) * 0.55 + Math.sin(2 * Math.PI * freq * 2 * t) * 0.18;
    out[i] = click * env * 0.85;
  }
  return out;
}

function generateWhoosh() {
  const duration = 0.42;
  const n = Math.floor(SAMPLE_RATE * duration);
  const out = new Float32Array(n);
  let lp = 0;
  let seed = 1337;
  const rand = () => {
    seed = (seed * 16807) % 2147483647;
    return (seed / 2147483647) * 2 - 1;
  };
  for (let i = 0; i < n; i++) {
    const t = i / SAMPLE_RATE;
    const p = t / duration;
    const env = Math.sin(Math.PI * p) ** 1.6;
    const cutoff = 0.03 + 0.16 * Math.sin(Math.PI * p);
    const noise = rand();
    lp += cutoff * (noise - lp);
    const sub = Math.sin(2 * Math.PI * (140 + 180 * p) * t) * 0.12;
    out[i] = (lp * 0.75 + sub) * env * 0.55;
  }
  return out;
}

function generateChime() {
  const duration = 0.55;
  const n = Math.floor(SAMPLE_RATE * duration);
  const out = new Float32Array(n);
  const notes = [
    { start: 0.0, freq: 880.0 },   // A5
    { start: 0.09, freq: 1318.5 }, // E6
  ];
  for (let i = 0; i < n; i++) {
    const t = i / SAMPLE_RATE;
    let v = 0;
    for (const note of notes) {
      if (t >= note.start) {
        const dt = t - note.start;
        const env = Math.exp(-dt * 9.5) * Math.min(1, dt / 0.005);
        v += (Math.sin(2 * Math.PI * note.freq * dt) * 0.65 +
              Math.sin(2 * Math.PI * note.freq * 2 * dt) * 0.15) * env;
      }
    }
    out[i] = v * 0.45;
  }
  return out;
}

function generateOutroPing() {
  const duration = 1.6;
  const n = Math.floor(SAMPLE_RATE * duration);
  const out = new Float32Array(n);
  // Cmaj9 溫暖透明和弦
  const freqs = [261.63, 329.63, 392.0, 493.88, 587.33];
  for (let i = 0; i < n; i++) {
    const t = i / SAMPLE_RATE;
    let v = 0;
    for (let j = 0; j < freqs.length; j++) {
      const delay = j * 0.045;
      if (t >= delay) {
        const dt = t - delay;
        const env = Math.exp(-dt * 2.4) * Math.min(1, dt / 0.02);
        v += Math.sin(2 * Math.PI * freqs[j] * dt) * env * (1 / freqs.length);
      }
    }
    out[i] = v * 0.65;
  }
  return out;
}

writeWav(path.join(OUT_DIR, 'toggle.wav'), generateToggle());
writeWav(path.join(OUT_DIR, 'whoosh.wav'), generateWhoosh());
writeWav(path.join(OUT_DIR, 'chime.wav'), generateChime());
writeWav(path.join(OUT_DIR, 'outro-ping.wav'), generateOutroPing());

console.log('Generated programmatic UI SFX WAV files in:', OUT_DIR);
