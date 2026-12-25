export const FPS = 30;
export const BPM = 120;
export const BEATS_PER_BAR = 4;
export const SECONDS_PER_BEAT = 60 / BPM; // 0.5s
export const FRAMES_PER_BEAT = FPS * SECONDS_PER_BEAT; // 15 frames
export const FRAMES_PER_BAR = FRAMES_PER_BEAT * BEATS_PER_BAR; // 60 frames (2.0s)

/**
 * Optional offset (ms) to shift visual cuts once real Lyria 3.5 audio is added.
 */
export const BEAT_OFFSET_MS = 0;

export interface SceneSlot {
  id: string;
  labelZh: string;
  labelEn: string;
  startSec: number;
  durationSec: number;
  mood: string;
  energy: 'low' | 'medium' | 'rising' | 'peak' | 'resolve';
}

export const MAIN_SCENES: readonly SceneSlot[] = [
  {
    id: 'hook',
    labelZh: '開場痛點',
    labelEn: 'Pain Hook',
    startSec: 0,
    durationSec: 2,
    mood: 'Crisp staccato pulse, rapid clockwork clicks building tension, immediate cut',
    energy: 'rising',
  },
  {
    id: 'groupsIntro',
    labelZh: '組合① 一鍵整組開關',
    labelEn: 'Sets: One-Tap Group Toggle',
    startSec: 2,
    durationSec: 5,
    mood: 'Clean modern percussive groove drops in, warm plucked mallet melody, crisp satisfaction',
    energy: 'medium',
  },
  {
    id: 'groupsAutoSwitch',
    labelZh: '組合② 平日週末自動切換',
    labelEn: 'Sets: Weekday/Weekend Auto-Switch',
    startSec: 7,
    durationSec: 5,
    mood: 'Steady rhythmic flow, subtle midnight chime accent at the Friday-to-Saturday switch',
    energy: 'medium',
  },
  {
    id: 'aiSection',
    labelZh: 'AI 一句話建組合',
    labelEn: 'AI Natural-Language Setup',
    startSec: 12,
    durationSec: 8,
    mood: 'Light airy synth arpeggio for typing, short swell at send, bright uplifting drop as light UI opens',
    energy: 'peak',
  },
  {
    id: 'focusMode',
    labelZh: '專注模式靜音提醒',
    labelEn: 'Focus Mode Silent Alerts',
    startSec: 20,
    durationSec: 5,
    mood: 'Filtered calm breakdown, muted pads and soft steady heartbeat pulse, serene focus',
    energy: 'low',
  },
  {
    id: 'inkThemes',
    labelZh: '墨韻三境水墨介面',
    labelEn: 'Three Ink-Wash Themes',
    startSec: 25,
    durationSec: 3,
    mood: 'Subtle East-Asian guzheng harmonic flourish over modern ambient texture, understated elegance',
    energy: 'medium',
  },
  {
    id: 'endCard',
    labelZh: '片尾品牌收尾',
    labelEn: 'Brand Outro',
    startSec: 28,
    durationSec: 4,
    mood: 'Warm resonant chord resolution, gentle shimmering tail fading smoothly to silence',
    energy: 'resolve',
  },
] as const;

export const MAIN_TOTAL_SECONDS = 32;
export const MAIN_TOTAL_FRAMES = MAIN_TOTAL_SECONDS * FPS; // 960

export const secToFrame = (sec: number): number => {
  const offsetSec = BEAT_OFFSET_MS / 1000;
  return Math.max(0, Math.round((sec + offsetSec) * FPS));
};

export const durToFrames = (sec: number): number => Math.round(sec * FPS);

export const getSceneTiming = (id: string) => {
  const slot = MAIN_SCENES.find((s) => s.id === id);
  if (!slot) {
    throw new Error(`Unknown scene id: ${id}`);
  }
  return {
    from: secToFrame(slot.startSec),
    durationInFrames: durToFrames(slot.durationSec),
    slot,
  };
};
