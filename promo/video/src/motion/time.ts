import React, { createContext, useContext } from 'react';
import { interpolate, spring, useCurrentFrame, useVideoConfig } from 'remotion';
import type { SpringConfig } from 'remotion';

export interface SceneTimingContextValue {
  /** Scene musical beat start in global seconds */
  startSec: number;
  /** Scene musical beat duration in seconds */
  durationSec: number;
  /** Pre-roll overlap in seconds mounted BEFORE musical startSec */
  enterOverlapSec: number;
  /** Post-roll overlap in seconds mounted AFTER musical startSec + durationSec */
  exitOverlapSec: number;
}

const SceneTimingContext = createContext<SceneTimingContextValue>({
  startSec: 0,
  durationSec: 5,
  enterOverlapSec: 0,
  exitOverlapSec: 0,
});

export const SceneTimingProvider: React.FC<{
  value: SceneTimingContextValue;
  children: React.ReactNode;
}> = ({ value, children }) =>
  React.createElement(SceneTimingContext.Provider, { value }, children);

export interface SceneTimeState extends SceneTimingContextValue {
  /**
   * Time in seconds relative to this scene's musical beat start (`0`).
   * Negative values (`-enterOverlapSec .. 0`) occur during pre-roll enter transition;
   * values `0 .. durationSec` are the main beat window;
   * values `> durationSec` occur during post-roll exit transition.
   */
  timeSec: number;
  /** Raw elapsed seconds since this `<Sequence>` mounted (`>= 0`) */
  mountedSec: number;
  /** Raw local frame inside `<Sequence>` */
  localFrame: number;
  fps: number;
}

export const useSceneTime = (): SceneTimeState => {
  const ctx = useContext(SceneTimingContext);
  const localFrame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const mountedSec = localFrame / fps;
  const timeSec = mountedSec - ctx.enterOverlapSec;

  return {
    ...ctx,
    timeSec,
    mountedSec,
    localFrame,
    fps,
  };
};

/**
 * Clamped 0..1 progress over a time range in seconds, with optional easing.
 */
export const progress = (
  timeSec: number,
  startSec: number,
  endSec: number,
  easing?: (t: number) => number,
): number => {
  if (endSec <= startSec) return timeSec >= endSec ? 1 : 0;
  return interpolate(timeSec, [startSec, endSec], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing,
  });
};

/**
 * Remotion spring evaluated purely in seconds so 30fps and 60fps behave identically.
 */
export const springSec = (
  timeSec: number,
  delaySec: number,
  fps: number,
  config: Partial<SpringConfig>,
): number => {
  const frame = Math.max(0, (timeSec - delaySec) * fps);
  if (timeSec < delaySec) return 0;
  return spring({
    frame,
    fps,
    config,
  });
};

/**
 * Smooth sinusoidal oscillation in [-1, 1] for subtle living motion.
 */
export const oscillate = (timeSec: number, periodSec: number, phaseRad = 0): number => {
  if (periodSec <= 0) return 0;
  return Math.sin((timeSec / periodSec) * Math.PI * 2 + phaseRad);
};

/**
 * Linear stagger start time for cascading cards/items.
 */
export const staggerSec = (index: number, stepSec: number, baseSec = 0): number =>
  baseSec + index * stepSec;
