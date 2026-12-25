import { staticFile } from 'remotion';
import { zhTW } from './zh-TW';
import { en } from './en';
import type { PromoLocale, SupportedLocale } from './types';

export const LOCALES: Record<SupportedLocale, PromoLocale> = {
  'zh-TW': zhTW,
  en,
};

export function getLocale(code: SupportedLocale): PromoLocale {
  return LOCALES[code] ?? zhTW;
}

export type ScreenshotKey =
  | '01_folders_overview.png'
  | '02_folders_toggled.png'
  | '03_folder_detail.png'
  | '04_reliability_card.png'
  | '05_meeting_mode.png'
  | '06_timer_live_update.png'
  | '07_ai_mcp_settings.png'
  | '08_theme_dark.png'
  | '09_theme_alt1.png'
  | '10_theme_alt2.png'
  | '11_home_widget.png';

/**
 * 依據語系解析截圖路徑；若後續新增 en / ja / ko 專屬截圖資料夾，
 * 只要將檔案放入 public/screenshots/<locale>/ 並將該語系加入 LOCALE_HAS_OWN_SCREENSHOTS 即可。
 */
const LOCALE_HAS_OWN_SCREENSHOTS = new Set<SupportedLocale>(['zh-TW']);

export function getScreenshotSrc(
  locale: SupportedLocale,
  key: ScreenshotKey,
): string {
  const folder = LOCALE_HAS_OWN_SCREENSHOTS.has(locale) ? locale : 'zh-TW';
  return staticFile(`screenshots/${folder}/${key}`);
}
