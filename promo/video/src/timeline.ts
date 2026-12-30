export const FPS = 60;
export const BPM = 120;
export const BEATS_PER_BAR = 4;
export const SECONDS_PER_BEAT = 60 / BPM; // 0.5s
export const FRAMES_PER_BEAT = FPS * SECONDS_PER_BEAT; // 30 frames @ 60fps
export const FRAMES_PER_BAR = FRAMES_PER_BEAT * BEATS_PER_BAR; // 120 frames (2.0s)

/**
 * Optional offset (ms) to shift visual cuts once real Lyria 3.5 audio is added.
 */
export const BEAT_OFFSET_MS = 0;

/**
 * Default half-window overlap (in seconds) around each beat cut.
 * A 0.22s pre-roll + 0.22s post-roll gives a 0.44s (~26 frames @ 60fps)
 * overlapped transition whose visual midpoint lands dead-center on the 120 BPM beat.
 */
export const DEFAULT_OVERLAP_HALF_SEC = 0.22;

export type SceneId =
  | 'hook'
  | 'groupsIntro'
  | 'groupsAutoSwitch'
  | 'aiSection'
  | 'focusMode'
  | 'inkThemes'
  | 'endCard';

export interface SceneSlot {
  id: SceneId;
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
export const MAIN_TOTAL_FRAMES = MAIN_TOTAL_SECONDS * FPS; // 1920 @ 60fps

export const secToFrame = (sec: number): number => {
  const offsetSec = BEAT_OFFSET_MS / 1000;
  return Math.max(0, Math.round((sec + offsetSec) * FPS));
};

export const durToFrames = (sec: number): number => Math.round(sec * FPS);

export interface SceneTiming {
  /** Sequence mount start frame (includes pre-roll overlap) */
  from: number;
  /** Sequence mounted duration in frames (includes pre-roll + post-roll overlap) */
  durationInFrames: number;
  /** Musical beat start in seconds */
  startSec: number;
  /** Musical beat duration in seconds */
  durationSec: number;
  /** Seconds mounted BEFORE musical startSec (0 for first scene) */
  enterOverlapSec: number;
  /** Seconds mounted AFTER musical startSec + durationSec (0 for last scene) */
  exitOverlapSec: number;
  slot: SceneSlot;
}

export const getSceneTiming = (
  id: SceneId,
  options?: { enterOverlapSec?: number; exitOverlapSec?: number },
): SceneTiming => {
  const index = MAIN_SCENES.findIndex((s) => s.id === id);
  if (index === -1) {
    throw new Error(`Unknown scene id: ${id}`);
  }
  const slot = MAIN_SCENES[index];
  const isFirst = index === 0;
  const isLast = index === MAIN_SCENES.length - 1;

  const enterOverlapSec = isFirst ? 0 : (options?.enterOverlapSec ?? DEFAULT_OVERLAP_HALF_SEC);
  const exitOverlapSec = isLast ? 0 : (options?.exitOverlapSec ?? DEFAULT_OVERLAP_HALF_SEC);

  const rawStartFrame = secToFrame(slot.startSec - enterOverlapSec);
  const rawEndFrame = Math.min(
    MAIN_TOTAL_FRAMES,
    secToFrame(slot.startSec + slot.durationSec + exitOverlapSec),
  );

  return {
    from: rawStartFrame,
    durationInFrames: Math.max(1, rawEndFrame - rawStartFrame),
    startSec: slot.startSec,
    durationSec: slot.durationSec,
    enterOverlapSec,
    exitOverlapSec,
    slot,
  };
};
