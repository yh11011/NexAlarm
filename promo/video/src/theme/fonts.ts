import { loadFont } from '@remotion/fonts';
import { staticFile } from 'remotion';

let fontsPromise: Promise<void[]> | null = null;

/**
 * Loads local TTF/variable font files from public/fonts/ via @remotion/fonts.
 * Using single local files prevents 100+ CJK unicode-range subset fetches and
 * eliminates flash-of-unloaded-font during headless Chromium rendering.
 */
export const ensurePromoFontsLoaded = (): Promise<void[]> => {
  if (!fontsPromise) {
    fontsPromise = Promise.all([
      loadFont({
        family: 'NexNotoSansTC',
        url: staticFile('fonts/NotoSansTC-VF.ttf'),
        weight: '400 800',
      }),
      loadFont({
        family: 'NexNotoSerifTC',
        url: staticFile('fonts/NotoSerifTC-VF.ttf'),
        weight: '500 900',
      }),
      loadFont({
        family: 'NexLora',
        url: staticFile('fonts/Lora-Regular.ttf'),
        weight: '400',
      }),
      loadFont({
        family: 'NexLora',
        url: staticFile('fonts/Lora-SemiBold.ttf'),
        weight: '600',
      }),
    ]);
  }
  return fontsPromise;
};
