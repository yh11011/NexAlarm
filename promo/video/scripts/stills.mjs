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

const keyframes = [
  { name: '01_hook', frame: 36 },
  { name: '02_sets_intro', frame: 130 },
  { name: '03a_auto_fri', frame: 245 },
  { name: '03b_auto_sat', frame: 300 },
  { name: '04a_ai_typing_start', frame: 435 },
  { name: '04b_ai_typing_mid', frame: 465 },
  { name: '04c_ai_typing_end', frame: 508 },
  { name: '04d_ai_gallery_result', frame: 582 },
  { name: '05_focus_mode', frame: 700 },
  { name: '06_ink_themes', frame: 795 },
  { name: '07_end_card', frame: 915 },
];

try {
  for (const compId of ['Main-9x16', 'Main-16x9']) {
    const composition = await selectComposition({
      serveUrl: bundleDir,
      id: compId,
      puppeteerInstance: browser,
    });

    for (const kf of keyframes) {
      const output = path.join(outDir, `${compId}_${kf.name}.png`);
      await renderStill({
        composition,
        serveUrl: bundleDir,
        output,
        frame: kf.frame,
        imageFormat: 'png',
        puppeteerInstance: browser,
      });
      console.log(`Rendered ${path.basename(output)} (frame ${kf.frame})`);
    }
  }
} finally {
  await browser.close({ silent: false });
}

console.log(`All stills saved in ${outDir}`);
