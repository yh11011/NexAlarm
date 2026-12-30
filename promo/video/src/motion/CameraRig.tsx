import React, { createContext, useContext } from 'react';
import { AbsoluteFill } from 'remotion';
import { DEFAULT_CAMERA_POSE, evaluateCameraKeyframes } from './easing';
import type { CameraKeyframe, CameraPose } from './easing';
import { oscillate, useSceneTime } from './time';

export interface AmbientDriftConfig {
  /** Subtle continuous zoom ramp across the scene duration */
  zoomDelta?: number;
  /** Gentle horizontal breathing amplitude in px */
  panAmpX?: number;
  /** Gentle vertical breathing amplitude in px */
  panAmpY?: number;
  /** Period in seconds for the breathing drift */
  periodSec?: number;
}

export interface CameraState extends CameraPose {
  /** Background-dampened pan X for parallax */
  bgPanX: number;
  /** Background-dampened pan Y for parallax */
  bgPanY: number;
  /** Background-dampened zoom for parallax */
  bgZoom: number;
  /** Instantaneous horizontal pan velocity (px/sec) for momentum tilt */
  velPanX: number;
  /** Instantaneous vertical pan velocity (px/sec) */
  velPanY: number;
  /** Instantaneous zoom velocity (1/sec) */
  velZoom: number;
}

const CameraContext = createContext<CameraState>({
  ...DEFAULT_CAMERA_POSE,
  bgPanX: 0,
  bgPanY: 0,
  bgZoom: 1,
  velPanX: 0,
  velPanY: 0,
  velZoom: 0,
});

export const useCameraState = (): CameraState => useContext(CameraContext);

export interface CameraRigProps {
  keyframes?: readonly CameraKeyframe[];
  drift?: AmbientDriftConfig;
  /** Transform origin for zoom/pan (default '50% 50%') */
  transformOrigin?: string;
  /** Auto-lean 3D tilt slightly into camera pan velocity (Apple x Linear momentum feel) */
  momentumTiltStrength?: number;
  /** Backdrop rendered behind world stage receiving dampened parallax context */
  backdrop?: React.ReactNode;
  /**
   * Independent HUD / Headline layer rendered OUTSIDE the World Camera zoom.
   * This lets the world stage plunge into 2.0x-2.4x macro close-ups and rapid tracking
   * without ever clipping titles or captions!
   */
  hud?: React.ReactNode;
  /** Optional static top-level overlay (e.g. wipe/scrim) */
  overlay?: React.ReactNode;
  children: React.ReactNode;
}

const clamp = (v: number, min: number, max: number) => Math.max(min, Math.min(max, v));

/**
 * Dual-layer cinematic virtual camera rig:
 * - World Layer (`children`): supports dramatic Wide (0.9x) <-> Extreme Macro (2.35x)
 *   zooms, horizontal/vertical tracking pans, and velocity-coupled 3D momentum tilt.
 * - Backdrop Layer (`backdrop`): receives dampened multi-plane parallax via CameraContext.
 * - HUD Layer (`hud`): stays safely framed outside world zoom while reading CameraContext
 *   if it wants subtle parallax or macro ducking.
 */
export const CameraRig: React.FC<CameraRigProps> = ({
  keyframes = [],
  drift = { zoomDelta: 0.02, panAmpX: 4, panAmpY: 3, periodSec: 7.5 },
  transformOrigin = '50% 50%',
  momentumTiltStrength = 0.0045,
  backdrop,
  hud,
  overlay,
  children,
}) => {
  const { timeSec, durationSec } = useSceneTime();
  const basePose = evaluateCameraKeyframes(keyframes, timeSec);

  // Finite-difference velocity estimate for organic momentum tilt during whip-pans & zooms
  const dt = 0.02;
  const prevPose = evaluateCameraKeyframes(keyframes, timeSec - dt);
  const velPanX = (basePose.panX - prevPose.panX) / dt;
  const velPanY = (basePose.panY - prevPose.panY) / dt;
  const velZoom = (basePose.zoom - prevPose.zoom) / dt;

  const clampedRatio = clamp(timeSec / Math.max(0.5, durationSec), 0, 1);
  const zoomDelta = (drift.zoomDelta ?? 0) * clampedRatio;
  const period = drift.periodSec ?? 7.5;
  const driftX = (drift.panAmpX ?? 0) * oscillate(timeSec, period, 0.3);
  const driftY = (drift.panAmpY ?? 0) * oscillate(timeSec, period * 1.18, 1.4);

  const zoom = basePose.zoom + zoomDelta;
  const panX = basePose.panX + driftX;
  const panY = basePose.panY + driftY;

  // Momentum tilt leans gently into fast horizontal/vertical camera moves
  const momentumYaw = clamp(-velPanX * momentumTiltStrength, -6.5, 6.5);
  const momentumPitch = clamp(velPanY * momentumTiltStrength * 0.65, -4.5, 4.5);

  const tiltX = basePose.tiltX + momentumPitch;
  const tiltY = basePose.tiltY + momentumYaw;

  const state: CameraState = {
    zoom,
    panX,
    panY,
    tiltX,
    tiltY,
    roll: basePose.roll,
    bgPanX: clamp(panX * 0.22, -160, 160),
    bgPanY: clamp(panY * 0.22, -160, 160),
    bgZoom: 1 + (zoom - 1) * 0.32,
    velPanX,
    velPanY,
    velZoom,
  };

  return (
    <CameraContext.Provider value={state}>
      <AbsoluteFill style={{ overflow: 'hidden' }}>
        {backdrop}

        {/* World Stage: dramatic macro zoom, tracking pan, and subtle camera roll */}
        <AbsoluteFill
          style={{
            transform: `translate3d(${panX.toFixed(2)}px, ${panY.toFixed(2)}px, 0) scale(${zoom.toFixed(4)}) rotate(${basePose.roll.toFixed(3)}deg)`,
            transformOrigin,
            willChange: 'transform',
          }}
        >
          {children}
        </AbsoluteFill>

        {/* Independent HUD Layer: titles/captions stay crisp & unclipped even at 2.3x macro zoom */}
        {hud}

        {overlay}
      </AbsoluteFill>
    </CameraContext.Provider>
  );
};
