import { COPY_ZH_TW, type PromoCopy } from './zh-TW';
import { COPY_EN } from './en';

export type PromoLang = 'zh-TW' | 'en';

export const getCopy = (lang: PromoLang): PromoCopy => {
  return lang === 'en' ? COPY_EN : COPY_ZH_TW;
};
