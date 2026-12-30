import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { ensureBrowser, openBrowser, renderStill, selectComposition } from '@remotion/renderer';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const root = path.resolve(__dirname, '..');
const outDir = path.join(root, 'out', 'stills');
const bundleDir = path.join(root, 'out', 'bundle');
fs.mkdirSync(outDir, { recursive: true });

console.log('Bundling Remotion project (non-interactive)...');
execFileSync('npx', ['remotion', 'bundle', 'src/index.ts', `--out-dir=${bundleDir}`], {
  cwd: root,
  stdio: ['ignore', 'inherit', 'inherit'],
  env: { ...process.env, CI: 'true' },
});

console.log('Ensuring headless browser...');
await ensureBrowser();
const browser = await openBrowser('chrome');

// Time-based keyframes covering every v3 FX highlight: paper airplane, water ripple, midnight beam, 3D flip
const keyframes = [
  { name: '01_hook_scroll', sec: 1.0 },
  { name: '02a_macro_toggle_burst', sec: 3.45 },
  { name: '02b_real_detail', sec: 5.5 },
  { name: '03_midnight_beam_fx', sec: 8.62 },
  { name: '04a_ai_send_tap', sec: 15.92 },
  { name: '04b_ai_plane_flight', sec: 17.05 },
  { name: '04c_ai_plane_ripple', sec: 17.72 },
  { name: '04d_ai_gallery_bloom', sec: 19.2 },
  { name: '05a_focus_macro', sec: 21.1 },
  { name: '06_ink_themes', sec: 26.5 },
  { name: '07_end_card_burst', sec: 28.45 },
];

try {
  for (const compId of ['Main-9x16', 'Main-16x9']) {
    const composition = await selectComposition({
      serveUrl: bundleDir,
      id: compId,
      puppeteerInstance: browser,
    });

    for (const kf of keyframes) {
      const frame = Math.min(composition.durationInFrames - 1, Math.round(kf.sec * composition.fps));
      const output = path.join(outDir, `${compId}_${kf.name}.png`);
      await renderStill({
        composition,
        serveUrl: bundleDir,
        output,
        frame,
        imageFormat: 'png',
        puppeteerInstance: browser,
      });
      console.log(`Rendered ${path.basename(output)} (t=${kf.sec}s, frame ${frame})`);
    }
  }
} finally {
  await browser.close({ silent: false });
}

console.log(`All stills saved in ${outDir}`);
