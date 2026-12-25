import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { ensureBrowser, renderMedia, selectComposition } from '@remotion/renderer';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const outDir = path.join(root, 'out');
const bundleDir = path.join(outDir, 'bundle');
fs.mkdirSync(outDir, { recursive: true });

const langArg = process.argv.find((a) => a.startsWith('--lang='));
const lang = langArg ? langArg.split('=')[1] : 'zh-TW';
const suffix = lang === 'en' ? '-en' : '';

console.log(`Bundling Remotion project (lang=${lang})...`);
execFileSync('npx', ['remotion', 'bundle', 'src/index.ts', `--out-dir=${bundleDir}`], {
  cwd: root,
  stdio: ['ignore', 'inherit', 'inherit'],
  env: { ...process.env, CI: 'true' },
});

await ensureBrowser();

const targets = [
  { id: 'Main-9x16', file: `main-9x16${suffix}.mp4` },
  { id: 'Main-16x9', file: `main-16x9${suffix}.mp4` },
];

for (const target of targets) {
  const inputProps = { lang };
  const composition = await selectComposition({
    serveUrl: bundleDir,
    id: target.id,
    inputProps,
  });

  const outputLocation = path.join(outDir, target.file);
  console.log(`\nRendering ${target.id} -> ${target.file} (${composition.width}x${composition.height}, ${composition.fps}fps, ${composition.durationInFrames} frames)...`);

  let lastLoggedPct = -10;
  await renderMedia({
    composition,
    serveUrl: bundleDir,
    codec: 'h264',
    pixelFormat: 'yuv420p',
    muted: true,
    imageFormat: 'jpeg',
    jpegQuality: 92,
    inputProps,
    outputLocation,
    onProgress: ({ progress }) => {
      const pct = Math.floor(progress * 100);
      if (pct >= lastLoggedPct + 20 || pct === 100) {
        lastLoggedPct = pct;
        console.log(`  [${target.id}] ${pct}%`);
      }
    },
  });
  console.log(`Finished ${outputLocation}`);
}
