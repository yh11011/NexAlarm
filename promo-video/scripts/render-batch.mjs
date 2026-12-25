/**
 * 批次輸出腳本：支援一鍵產出多語系 × 雙畫幅 × 有/無 BGM 版本
 * 用法：
 *   node scripts/render-batch.mjs --locales zh-TW,en --formats landscape,portrait --bgm clean
 *   node scripts/render-batch.mjs --locales zh-TW --formats landscape --bgm bgm --bgm-file audio/candidates/bgm-tech-pulse.wav
 */
import { spawnSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const ROOT = path.resolve(__dirname, '..');
const OUT_DIR = path.join(ROOT, 'out');
fs.mkdirSync(OUT_DIR, { recursive: true });

function parseArg(name, fallback) {
  const idx = process.argv.indexOf(`--${name}`);
  if (idx !== -1 && process.argv[idx + 1]) return process.argv[idx + 1];
  return fallback;
}

const locales = parseArg('locales', 'zh-TW').split(',').map((s) => s.trim()).filter(Boolean);
const formats = parseArg('formats', 'landscape,portrait').split(',').map((s) => s.trim()).filter(Boolean);
const bgmMode = parseArg('bgm', 'clean'); // clean | bgm | both
const bgmFile = parseArg('bgm-file', 'audio/candidates/bgm-tech-pulse.wav');

const bgmVariants =
  bgmMode === 'both' ? [false, true] : bgmMode === 'bgm' ? [true] : [false];

const FORMAT_MAP = {
  landscape: { comp: 'NexAlarmPromo-Landscape', tag: '16x9' },
  portrait: { comp: 'NexAlarmPromo-Portrait', tag: '9x16' },
};

for (const locale of locales) {
  for (const fmt of formats) {
    const spec = FORMAT_MAP[fmt];
    if (!spec) {
      console.error(`Unknown format: ${fmt}`);
      process.exit(1);
    }
    for (const withBgm of bgmVariants) {
      const suffix = withBgm ? 'bgm' : 'clean';
      const outPath = path.join(
        OUT_DIR,
        `nexalarm-promo_${locale}_${spec.tag}_${suffix}.mp4`,
      );
      const propsFile = path.join(OUT_DIR, `.props_${locale}_${spec.tag}_${suffix}.json`);
      fs.writeFileSync(
        propsFile,
        JSON.stringify({
          locale,
          withSfx: true,
          withBgm,
          bgmFile,
          bgmVolume: 0.32,
        }),
      );

      console.log(`\n▶ Rendering ${path.basename(outPath)} ...`);
      const res = spawnSync(
        process.platform === 'win32' ? 'npx.cmd' : 'npx',
        [
          'remotion',
          'render',
          'src/index.ts',
          spec.comp,
          outPath,
          '--codec=h264',
          `--props=${propsFile}`,
        ],
        { cwd: ROOT, stdio: 'inherit', shell: true },
      );
      fs.rmSync(propsFile, { force: true });

      if (res.status !== 0) {
        console.error(`Failed rendering ${outPath}`);
        process.exit(res.status ?? 1);
      }
    }
  }
}

console.log('\n✅ All promo videos rendered successfully to:', OUT_DIR);
