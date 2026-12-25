/**
 * Metallic gold & ink-wash theme tokens for NexAlarm promo videos.
 *
 * Dark surfaces ("玄墨灑金・夜嵐"):
 *   Three-stop metallic gold gradient:
 *   Champagne highlight #F7E7B4 -> Pure Gold #D4AF37 -> Antique Bronze #8C621F
 *
 * Light surfaces ("飛白寫意・留白"):
 *   Burnished bronze-gold #7A5316 (contrast ratio ~5.9:1 on #EFF0ED, >= 4.5:1 WCAG AA)
 */
export const TOKENS = {
  dark: {
    canvasBg: '#090B0F',
    inkBg: '#0E1117',
    cardBg: 'rgba(20, 24, 32, 0.88)',
    cardBgMuted: 'rgba(18, 21, 28, 0.62)',
    cardBorder: 'rgba(212, 175, 55, 0.36)',
    cardBorderMuted: 'rgba(255, 255, 255, 0.12)',
    textPrimary: '#F7F4EC',
    textSecondary: '#B8B2A4',
    textMuted: '#7E7A70',
    goldLight: '#F7E7B4',
    goldMid: '#D4AF37',
    goldDark: '#8C621F',
    goldGradient: 'linear-gradient(135deg, #F7E7B4 0%, #D4AF37 48%, #8C621F 100%)',
    goldHorizontal: 'linear-gradient(90deg, #8C621F 0%, #F7E7B4 50%, #D4AF37 100%)',
    goldTextGradient: 'linear-gradient(180deg, #F7E7B4 0%, #D4AF37 65%, #A67C28 100%)',
    emerald: '#4FD18B',
    emeraldBg: 'rgba(79, 209, 139, 0.14)',
    emeraldBorder: 'rgba(79, 209, 139, 0.38)',
  },
  gallery: {
    canvasBg: '#EFF0ED',
    cardBg: 'rgba(255, 255, 255, 0.94)',
    cardBorder: 'rgba(24, 26, 27, 0.14)',
    goldBorder: 'rgba(122, 83, 22, 0.35)',
    textPrimary: '#16181A',
    textSecondary: '#4E5257',
    textMuted: '#6D7177',
    bronzeAccent: '#7A5316',
    bronzeDark: '#5E3E0E',
    bronzeLight: '#9E6E1E',
    bronzeGradient: 'linear-gradient(135deg, #9E6E1E 0%, #7A5316 55%, #5E3E0E 100%)',
    sealRed: '#A62B24',
  },
  song: {
    canvasBg: '#F4EDE0',
    cardBg: 'rgba(252, 248, 240, 0.90)',
    cardBorder: 'rgba(140, 35, 24, 0.24)',
    textPrimary: '#241B15',
    textSecondary: '#5F5145',
    cinnabar: '#8C2318',
    cinnabarSoft: 'rgba(140, 35, 24, 0.12)',
  },
  fonts: {
    serif: "'NexNotoSerifTC', serif",
    sans: "'NexNotoSansTC', sans-serif",
    digits: "'NexLora', Georgia, serif",
  },
} as const;
