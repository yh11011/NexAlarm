import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');

// 1. Parse and verify timeline.ts beat alignment (60 FPS, 120 BPM => 0.5s beat = 30 frames)
const timelineSrc = fs.readFileSync(path.join(root, 'src/timeline.ts'), 'utf8');
const fpsMatch = timelineSrc.match(/export const FPS = (\d+);/);
const bpmMatch = timelineSrc.match(/export const BPM = (\d+);/);
const totalMatch = timelineSrc.match(/export const MAIN_TOTAL_SECONDS = (\d+);/);
const fps = Number(fpsMatch?.[1] ?? 0);
const bpm = Number(bpmMatch?.[1] ?? 0);
const totalSec = Number(totalMatch?.[1] ?? 0);

if (fps !== 60 || bpm !== 120) {
  console.error(`Expected FPS=60 and BPM=120, got FPS=${fps}, BPM=${bpm}`);
  process.exit(1);
}

const slotRegex = /id:\s*'([^']+)'[\s\S]*?startSec:\s*([\d.]+)[\s\S]*?durationSec:\s*([\d.]+)/g;
const slots = [];
let m;
while ((m = slotRegex.exec(timelineSrc)) !== null) {
  slots.push({ id: m[1], startSec: Number(m[2]), durationSec: Number(m[3]) });
}

let cursor = 0;
for (const s of slots) {
  if (Math.abs(s.startSec - cursor) > 1e-6) {
    console.error(`Scene "${s.id}" startSec=${s.startSec} does not match expected cursor=${cursor}`);
    process.exit(1);
  }
  if (Math.round(s.startSec * 2) !== s.startSec * 2 || Math.round(s.durationSec * 2) !== s.durationSec * 2) {
    console.error(`Scene "${s.id}" is not aligned to 0.5s beat grid`);
    process.exit(1);
  }
  cursor += s.durationSec;
}
if (cursor !== totalSec) {
  console.error(`Scene sum ${cursor}s != MAIN_TOTAL_SECONDS ${totalSec}s`);
  process.exit(1);
}
console.log(`Timeline OK: ${slots.length} scenes, ${totalSec}s total (${totalSec * fps} frames @ ${fps}fps, ${bpm} BPM)`);

// 2. Verify storyboard.ts covers every scene ID in timeline.ts
const storyboardPath = path.join(root, 'src/director/storyboard.ts');
if (fs.existsSync(storyboardPath)) {
  const storyboardSrc = fs.readFileSync(storyboardPath, 'utf8');
  for (const s of slots) {
    if (!storyboardSrc.includes(`${s.id}:`)) {
      console.error(`storyboard.ts is missing entry for scene "${s.id}"`);
      process.exit(1);
    }
  }
  console.log(`Storyboard OK: all ${slots.length} scene definitions registered in src/director/storyboard.ts`);
}

// 3. Verify AI prompt length (<= 35 chars for zh-TW)
const zhCopy = fs.readFileSync(path.join(root, 'src/copy/zh-TW.ts'), 'utf8');
const promptMatch = zhCopy.match(/promptText:\s*'([^']+)'/);
const promptText = promptMatch?.[1] ?? '';
const charLen = Array.from(promptText).length;
if (charLen < 15 || charLen > 35) {
  console.error(`zh-TW AI prompt length ${charLen} out of target range 15..35: "${promptText}"`);
  process.exit(1);
}
console.log(`AI prompt OK: ${charLen} chars ("${promptText}") -> ~${(charLen / 3).toFixed(1)} chars/s over 3.0s`);

// 4. Verify WCAG 2.1 contrast ratios for key text/accent pairs
function relLum(hex) {
  const clean = hex.replace('#', '');
  const [r, g, b] = [0, 2, 4]
    .map((o) => parseInt(clean.slice(o, o + 2), 16) / 255)
    .map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4));
  return 0.2126 * r + 0.7152 * g + 0.0722 * b;
}
function contrast(fg, bg) {
  const l1 = relLum(fg);
  const l2 = relLum(bg);
  return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
}

const checks = [
  ['Dark headline (#F7F4EC on #090B0F)', '#F7F4EC', '#090B0F', 7.0],
  ['Dark gold sub (#F7E7B4 on #090B0F)', '#F7E7B4', '#090B0F', 7.0],
  ['Dark gold mid (#D4AF37 on #141820)', '#D4AF37', '#141820', 7.0],
  ['Gallery headline (#16181A on #EFF0ED)', '#16181A', '#EFF0ED', 7.0],
  ['Gallery bronze accent (#7A5316 on #EFF0ED)', '#7A5316', '#EFF0ED', 4.5],
  ['Gallery bronze on white card (#7A5316 on #FFFFFF)', '#7A5316', '#FFFFFF', 4.5],
  ['Song cinnabar accent (#8C2318 on #FCF8F0)', '#8C2318', '#FCF8F0', 4.5],
];

for (const [label, fg, bg, minRatio] of checks) {
  const ratio = contrast(fg, bg);
  console.log(`Contrast OK: ${label} = ${ratio.toFixed(2)}:1 (min ${minRatio}:1)`);
  if (ratio < minRatio) {
    console.error(`Contrast FAIL: ${label} got ${ratio.toFixed(2)}:1 < ${minRatio}:1`);
    process.exit(1);
  }
}
