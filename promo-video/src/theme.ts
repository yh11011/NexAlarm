/**
 * Apple Product Film × NexAlarm「光影建築紀實 (Architectural Monograph)」視覺系統
 * 純黑劇院空間 + 清水模炭灰層次 + 溫潤黃銅金高光 + 象牙白漸層大字
 */
export const BRAND = {
  bgPure: '#000000',
  bgDeep: '#090a0c',
  bgMid: '#141619',
  bgGlow: '#1f2329',
  card: 'rgba(29, 32, 36, 0.72)',
  cardSolid: '#1d2024',
  border: 'rgba(244, 241, 234, 0.12)',
  borderBright: 'rgba(229, 184, 105, 0.42)',
  // 黃銅金主色（呼應光影建築紀實主題）
  gold: '#e5b869',
  goldLight: '#f3d292',
  goldSoft: 'rgba(229, 184, 105, 0.14)',
  // 克制輔助色
  blue: '#e5b869',       // 統一收斂為溫潤黃銅金
  blueSoft: 'rgba(229, 184, 105, 0.14)',
  silver: '#b8c0cc',
  cyan: '#93c5fd',
  ok: '#6ee7b7',
  okSoft: 'rgba(110, 231, 183, 0.12)',
  danger: '#fb7185',
  text: '#f5f5f7',       // Apple 標準象牙白
  muted: '#a1a1a6',      // Apple 標準次要灰
  dim: '#6e6e73',
} as const;

export const TIMING = {
  fps: 60,
  scenes: {
    hook: { from: 0, duration: 240 },          // 0-4s
    folders: { from: 240, duration: 480 },     // 4-12s (Hero)
    reliability: { from: 720, duration: 360 }, // 12-18s
    focusLive: { from: 1080, duration: 360 },  // 18-24s
    aiMcp: { from: 1440, duration: 300 },      // 24-29s
    themes: { from: 1740, duration: 300 },     // 29-34s
    outro: { from: 2040, duration: 240 },      // 34-38s
  },
  totalFrames: 2280, // 38 seconds @ 60fps
} as const;
