/**
 * 使用 Gemini Lyria 4（官方 REST / Interactions API）生成宣傳片候選 BGM 供試聽。
 * 需要環境變數：GEMINI_API_KEY
 * 用法：
 *   $env:GEMINI_API_KEY="your-key"
 *   node scripts/generate-bgm-gemini.mjs
 */
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const OUT_DIR = path.resolve(__dirname, '../public/audio/candidates');
fs.mkdirSync(OUT_DIR, { recursive: true });

const API_KEY = process.env.GEMINI_API_KEY;
if (!API_KEY) {
  console.error(
    '❌ 尚未設定 GEMINI_API_KEY 環境變數。\n' +
      '請執行：$env:GEMINI_API_KEY="你的金鑰"; node scripts/generate-bgm-gemini.mjs',
  );
  process.exit(1);
}

const TRACKS = [
  {
    name: 'gemini-lyria4-modern-tech.mp3',
    prompt:
      'A crisp 40-second modern tech product launch instrumental track, 118 BPM, clean minimal electronic synths, soft pulsing sub-bass, bright plucky arpeggios, confident and sleek Apple-keynote energy, no vocals, smooth ending.',
  },
  {
    name: 'gemini-lyria4-morning-fresh.mp3',
    prompt:
      'A fresh 40-second upbeat morning productivity instrumental track, 122 BPM, warm Rhodes electric piano blended with subtle electronic beats and sparkling bells, optimistic and polished mobile app commercial feel, no vocals.',
  },
];

for (const track of TRACKS) {
  console.log(`▶ Generating ${track.name} via Gemini lyria-4 ...`);
  const res = await fetch(
    `https://generativelanguage.googleapis.com/v1beta/interactions?key=${encodeURIComponent(API_KEY)}`,
    {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({
        model: 'lyria-4',
        input: track.prompt,
        response_modalities: ['audio'],
      }),
    },
  );
  if (!res.ok) {
    const errText = await res.text();
    console.error(`Failed (${res.status}):`, errText);
    process.exit(1);
  }
  const json = await res.json();
  const outputs = json.outputs ?? [];
  const audioPart = outputs.find((o) => o.type === 'audio' && o.data);
  if (!audioPart) {
    console.error('No audio payload returned:', JSON.stringify(json, null, 2));
    process.exit(1);
  }
  const outPath = path.join(OUT_DIR, track.name);
  fs.writeFileSync(outPath, Buffer.from(audioPart.data, 'base64'));
  console.log(`✅ Saved: ${outPath}`);
}
