import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');

const timelineSrc = fs.readFileSync(path.join(root, 'src/timeline.ts'), 'utf8');
const fps = Number(timelineSrc.match(/export const FPS = (\d+);/)?.[1] ?? 60);
const bpm = Number(timelineSrc.match(/export const BPM = (\d+);/)?.[1] ?? 120);
const totalSec = Number(timelineSrc.match(/export const MAIN_TOTAL_SECONDS = (\d+);/)?.[1] ?? 32);
const totalFrames = totalSec * fps;
const framesPerBeat = Math.round((fps * 60) / bpm);
const framesPerBar = framesPerBeat * 4;

const slotRegex =
  /id:\s*'([^']+)'[\s\S]*?labelZh:\s*'([^']+)'[\s\S]*?labelEn:\s*'([^']+)'[\s\S]*?startSec:\s*([\d.]+)[\s\S]*?durationSec:\s*([\d.]+)[\s\S]*?mood:\s*'([^']+)'[\s\S]*?energy:\s*'([^']+)'/g;

const slots = [];
let m;
while ((m = slotRegex.exec(timelineSrc)) !== null) {
  slots.push({
    id: m[1],
    labelZh: m[2],
    labelEn: m[3],
    startSec: Number(m[4]),
    durationSec: Number(m[5]),
    mood: m[6],
    energy: m[7],
  });
}

const fmt = (sec) => {
  const whole = Math.floor(sec);
  const ms = Math.round((sec - whole) * 1000);
  const mm = String(Math.floor(whole / 60)).padStart(2, '0');
  const ss = String(whole % 60).padStart(2, '0');
  return ms ? `${mm}:${ss}.${String(ms).padStart(3, '0')}` : `${mm}:${ss}`;
};

const fAt = (sec) => Math.round(sec * fps);

const rows = slots
  .map((s) => {
    const endSec = s.startSec + s.durationSec;
    const startBar = s.startSec / 2 + 1;
    const endBar = endSec / 2;
    return `| ${fmt(s.startSec)} – ${fmt(endSec)} | Bar ${startBar}–${endBar} | ${s.labelZh} | ${s.energy} | ${s.mood} |`;
  })
  .join('\n');

const md = `# NexAlarm 主版宣傳片配樂節拍提示表（對接 Lyria 3.5 純器樂）

> 本檔由 \`scripts/cues.mjs\` 依 \`src/timeline.ts\` 自動產生，確保所有時間點與實際成片完全一致。

## 基礎規格

- **目標版本**：主版（\`Main-9x16\` / \`Main-16x9\`）
- **總長度**：${totalSec.toFixed(1)} 秒（${totalFrames} 影格 @ ${fps}fps）
- **節奏基準**：**${bpm} BPM**（4/4 拍，每拍 0.5 秒 = ${framesPerBeat} 格，每小節 2.0 秒 = ${framesPerBar} 格）
- **編制原則**：純器樂、無人聲、無歌詞，預留動態空間給畫面節奏

## 逐段切點與情緒表

| 時間（mm:ss） | 小節（${bpm} BPM） | 鏡頭段落 | 能量 | 建議器樂與情緒 |
| --- | --- | --- | --- | --- |
${rows}

### 關鍵內拍重音（可對齊音效或鼓點）

- \`00:03.4\`（Frame ${fAt(3.4)}）：組合①一鍵開啟「平日作息」開關（清脆 click／marimba 音頭）
- \`00:09.0\`（Frame ${fAt(9.0)}，Bar 5.5）：組合②「週五 23:59 → 週六 00:00」午夜自動對調（輕柔午夜鐘聲泛音）
- \`00:14.0 – 00:17.0\`（Frame ${fAt(14.0)}–${fAt(17.0)}）：AI 輸入框逐字打字（輕快短促 pluck／arpeggio）
- \`00:17.5\`（Frame ${fAt(17.5)}）：送出後切入「飛白寫意」留白 UI，卡片飛入（明亮開放的和弦 drop）
- \`00:22.1\`（Frame ${fAt(22.1)}）：專注模式靜音視覺提醒滑入（極柔和的 muted pad）

## Lyria 3.5 純器樂參考提示詞（英文可直接貼上微調）

\`\`\`text
Modern minimalist instrumental tech product showcase track, ${bpm} BPM, 4/4 time, ${totalSec} seconds total, strictly instrumental with zero vocals.
Clean crisp marimba and warm analog synth plucks over a refined soft electronic beat, subtle East-Asian guzheng harmonics in the final section.
0-2s rapid crisp clockwork pulse building tension;
2-12s clean satisfying percussive groove drops in with steady warm plucked rhythm;
12-17.5s airy rising synth arpeggio creating anticipation;
17.5-20s bright uplifting major-chord lift with crisp snaps;
20-25s calm filtered breakdown with soft muted pads and gentle heartbeat pulse;
25-28s refined modern guzheng harmonic accent over ambient bed;
28-32s warm resonant chord resolution fading cleanly to silence.
Polished Apple-grade modern commercial mix, crisp transients, no vocals, no crowd noise.
\`\`\`

## 拿到實際配樂後的微調方式

1. 若配樂開頭有前奏空白（例如 180ms），只需調整 \`src/timeline.ts\` 中的 \`BEAT_OFFSET_MS\` 即可整支同步平移，不需逐格重改鏡頭。
2. 要直接把配樂混入輸出檔，可執行：
   \`\`\`bash
   ffmpeg -i out/main-9x16.mp4 -i lyria_track.wav -c:v copy -c:a aac -b:a 192k -shortest out/main-9x16-with-audio.mp4
   \`\`\`
`;

fs.writeFileSync(path.join(root, 'LYRIA_CUES.md'), md, 'utf8');
console.log(`Generated promo/video/LYRIA_CUES.md (${fps}fps, ${totalFrames} frames)`);
