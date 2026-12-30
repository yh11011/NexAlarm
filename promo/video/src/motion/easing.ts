import { Easing, interpolate } from 'remotion';
import type { SpringConfig } from 'remotion';

/**
 * Curated Apple-commercial-grade motion curves.
 * Prefer these named tokens over raw Easing.cubic/linear calls.
 */
export const EASE = {
  /** Fast decisive launch, velvety exponential settle (headlines, cards, phone settle) */
  appleOut: Easing.bezier(0.16, 1, 0.3, 1),
  /** Graceful accelerating departure (scene exits, outgoing overlays) */
  appleIn: Easing.bezier(0.7, 0, 0.84, 0),
  /** Symmetric cinematic camera dolly & cross-beat transitions */
  appleInOut: Easing.bezier(0.65, 0, 0.35, 1),
  /** Extra-smooth S-curve for subtle long-running camera push/pull */
  cinematic: Easing.bezier(0.37, 0, 0.22, 1),
  /** Soft organic drift */
  silk: Easing.bezier(0.45, 0.05, 0.55, 0.95),
  /** Crisp micro-interaction snap */
  tactile: Easing.bezier(0.22, 1, 0.36, 1),
} as const;

/**
 * Weighted luxury spring configs (damped cleanly to prevent cheap wobble).
 */
export const SPRING = {
  heroPhone: { damping: 24, stiffness: 108, mass: 1.0 } satisfies Partial<SpringConfig>,
  uiCard: { damping: 19, stiffness: 155, mass: 0.85 } satisfies Partial<SpringConfig>,
  microTap: { damping: 15, stiffness: 270, mass: 0.58 } satisfies Partial<SpringConfig>,
  gentleSettle: { damping: 26, stiffness: 92, mass: 1.08 } satisfies Partial<SpringConfig>,
} as const;

export interface CameraPose {
  zoom: number;
  panX: number;
  panY: number;
  tiltX: number;
  tiltY: number;
  roll: number;
}

export interface CameraKeyframe {
  /** Time in scene-relative musical seconds */
  atSec: number;
  zoom?: number;
  /** Horizontal camera translation in px (positive shifts world right, i.e. looks left) */
  panX?: number;
  /** Vertical camera translation in px (positive shifts world down, i.e. looks up) */
  panY?: number;
  /** 3D pitch in degrees (clamped gently for legibility) */
  tiltX?: number;
  /** 3D yaw in degrees (clamped gently for legibility) */
  tiltY?: number;
  /** Subtle camera roll in degrees */
  roll?: number;
  /** Easing curve into this keyframe from the previous keyframe */
  easing?: (t: number) => number;
}

export const DEFAULT_CAMERA_POSE: CameraPose = {
  zoom: 1,
  panX: 0,
  panY: 0,
  tiltX: 0,
  tiltY: 0,
  roll: 0,
};

const fillPose = (kf: CameraKeyframe, prev: CameraPose): CameraPose => ({
  zoom: kf.zoom ?? prev.zoom,
  panX: kf.panX ?? prev.panX,
  panY: kf.panY ?? prev.panY,
  tiltX: kf.tiltX ?? prev.tiltX,
  tiltY: kf.tiltY ?? prev.tiltY,
  roll: kf.roll ?? prev.roll,
});

/**
 * Evaluates a smooth, continuous camera pose across declarative keyframes.
 * Between every pair of keyframes, uses EASE.appleInOut by default so velocity
 * starts and finishes softly with zero mechanical corners.
 */
export const evaluateCameraKeyframes = (
  keyframes: readonly CameraKeyframe[],
  timeSec: number,
): CameraPose => {
  if (!keyframes || keyframes.length === 0) {
    return DEFAULT_CAMERA_POSE;
  }

  // Resolve inherited defaults forward so keyframes only specify changed channels
  const resolved: Array<{ atSec: number; pose: CameraPose; easing: (t: number) => number }> = [];
  let running = DEFAULT_CAMERA_POSE;
  for (const kf of keyframes) {
    const next = fillPose(kf, running);
    resolved.push({
      atSec: kf.atSec,
      pose: next,
      easing: kf.easing ?? EASE.appleInOut,
    });
    running = next;
  }

  if (timeSec <= resolved[0].atSec) {
    return resolved[0].pose;
  }
  const last = resolved[resolved.length - 1];
  if (timeSec >= last.atSec) {
    return last.pose;
  }

  for (let i = 0; i < resolved.length - 1; i++) {
    const a = resolved[i];
    const b = resolved[i + 1];
    if (timeSec >= a.atSec && timeSec <= b.atSec) {
      const span = Math.max(1e-4, b.atSec - a.atSec);
      const rawT = (timeSec - a.atSec) / span;
      const t = b.easing(Math.max(0, Math.min(1, rawT)));
      return {
        zoom: interpolate(t, [0, 1], [a.pose.zoom, b.pose.zoom]),
        panX: interpolate(t, [0, 1], [a.pose.panX, b.pose.panX]),
        panY: interpolate(t, [0, 1], [a.pose.panY, b.pose.panY]),
        tiltX: interpolate(t, [0, 1], [a.pose.tiltX, b.pose.tiltX]),
        tiltY: interpolate(t, [0, 1], [a.pose.tiltY, b.pose.tiltY]),
        roll: interpolate(t, [0, 1], [a.pose.roll, b.pose.roll]),
      };
    }
  }

  return last.pose;
};
