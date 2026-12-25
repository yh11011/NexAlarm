import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const videoRoot = path.resolve(__dirname, '..');
const repoRoot = path.resolve(videoRoot, '..', '..');

const assetCopies = [
  // Water-ink panoramic backdrops (2400x1344)
  ['app/src/main/res/drawable-nodpi/theme_pack_ink_night_bg.webp', 'public/assets/ink_night_bg.webp'],
  ['app/src/main/res/drawable-nodpi/theme_pack_ink_song_bg.webp', 'public/assets/ink_song_bg.webp'],
  ['app/src/main/res/drawable-nodpi/theme_pack_ink_gallery_bg.webp', 'public/assets/ink_gallery_bg.webp'],
  // App brand assets
  ['website/logo-full.png', 'public/assets/logo-full.png'],
  ['app/src/main/res/mipmap-xxxhdpi/ic_launcher.png', 'public/assets/ic_launcher.png'],
  // Theme showcase screenshots (status bar will be masked & redrawn in Remotion)
  ['screenshots/promo/themes/pack_ink_song/00_home.png', 'public/assets/theme_song_home.png'],
  ['screenshots/promo/themes/pack_ink_night/00_home.png', 'public/assets/theme_night_home.png'],
  ['screenshots/promo/themes/pack_ink_gallery/00_home.png', 'public/assets/theme_gallery_home.png'],
  // Lora serif digits font from App
  ['app/src/main/res/font/lora_regular.ttf', 'public/fonts/Lora-Regular.ttf'],
  ['app/src/main/res/font/lora_semibold.ttf', 'public/fonts/Lora-SemiBold.ttf'],
];

for (const [srcRel, dstRel] of assetCopies) {
  const src = path.join(repoRoot, srcRel);
  const dst = path.join(videoRoot, dstRel);
  if (!fs.existsSync(src)) {
    console.error(`Missing source asset: ${srcRel}`);
    process.exit(1);
  }
  fs.mkdirSync(path.dirname(dst), { recursive: true });
  fs.copyFileSync(src, dst);
}

console.log(`Synced ${assetCopies.length} assets to promo/video/public/`);
