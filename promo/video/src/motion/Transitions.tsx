import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { TOKENS } from '../theme/tokens';
import { EASE } from './easing';
import { SpeedStreaksFx } from './Effects';
import { progress, useSceneTime } from './time';

export type TransitionKind =
  | 'none'
  | 'fadeIn'
  | 'cameraPushThrough'
  | 'phoneMatchCut'
  | 'depthPullToComposer'
  | 'inkCurtainMorph'
  | 'galleryFanReveal'
  | 'heroResolve';

export interface SceneTransitionProps {
  enter?: TransitionKind;
  exit?: TransitionKind;
  /** Duration of enter animation past the musical beat start (seconds) */
  enterSettleSec?: number;
  /** Duration of exit lead-in before the musical beat end (seconds) */
  exitLeadSec?: number;
  variant?: 'dark' | 'gallery';
  children: React.ReactNode;
}

interface TransformState {
  opacity: number;
  scale: number;
  translateX: number;
  translateY: number;
  rotateY: number;
  rotateX: number;
  rotateZ: number;
  skewX: number;
}

const IDENTITY: TransformState = {
  opacity: 1,
  scale: 1,
  translateX: 0,
  translateY: 0,
  rotateY: 0,
  rotateX: 0,
  rotateZ: 0,
  skewX: 0,
};

const computeEnter = (kind: TransitionKind, p: number): TransformState => {
  switch (kind) {
    case 'none':
      return IDENTITY;
    case 'fadeIn':
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.7, 1], [0, 0.92, 1]),
        scale: interpolate(p, [0, 1], [1.14, 1]),
      };
    case 'cameraPushThrough':
      // Explosive zoom-slam arrival out of the Hook camera dive!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.35, 1], [0, 0.9, 1]),
        scale: interpolate(p, [0, 0.78, 1], [0.62, 1.03, 1]),
        translateY: interpolate(p, [0, 1], [130, 0]),
        rotateX: interpolate(p, [0, 1], [22, 0]),
      };
    case 'phoneMatchCut':
      // Bold sculptural 3D mid-air phone whip-spin catching from -54deg -> 0deg!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0.22, 0.52], [0, 1], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        }),
        scale: interpolate(p, [0, 0.75, 1], [0.88, 1.02, 1]),
        rotateY: interpolate(p, [0, 1], [54, 0]),
        rotateZ: interpolate(p, [0, 1], [2.5, 0]),
      };
    case 'depthPullToComposer':
      // High-energy horizontal whip-pan sliding in from RIGHT with velocity skew!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.32, 1], [0, 0.92, 1]),
        scale: interpolate(p, [0, 1], [0.88, 1]),
        translateX: interpolate(p, [0, 1], [680, 0]),
        rotateY: interpolate(p, [0, 1], [-22, 0]),
        skewX: interpolate(p, [0, 0.55, 1], [-8, -2, 0]),
      };
    case 'inkCurtainMorph':
      // Dramatic vertical whip-swoop down from above (Bright Gallery drops out, Dark Focus drops in!)
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0.05, 0.45, 1], [0, 0.92, 1]),
        scale: interpolate(p, [0, 0.75, 1], [1.24, 0.99, 1]),
        translateY: interpolate(p, [0, 1], [-460, 0]),
        rotateX: interpolate(p, [0, 1], [18, 0]),
      };
    case 'galleryFanReveal':
      // Starburst bloom from center depth!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0.05, 0.45, 1], [0, 0.92, 1]),
        scale: interpolate(p, [0, 0.75, 1], [0.74, 1.03, 1]),
        translateY: interpolate(p, [0, 1], [72, 0]),
      };
    case 'heroResolve':
      // Heroic punch-in lockup from depth!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0.08, 0.52, 1], [0, 0.94, 1]),
        scale: interpolate(p, [0, 0.75, 1], [0.68, 1.04, 1]),
      };
  }
};

const computeExit = (kind: TransitionKind, p: number): TransformState => {
  switch (kind) {
    case 'none':
      return IDENTITY;
    case 'fadeIn':
      return { ...IDENTITY, opacity: interpolate(p, [0, 1], [1, 0]) };
    case 'cameraPushThrough':
      // Rockets straight INTO and PAST the camera lens!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.58, 1], [1, 0.55, 0]),
        scale: interpolate(p, [0, 1], [1, 2.25]),
        translateY: interpolate(p, [0, 1], [0, -110]),
        rotateZ: interpolate(p, [0, 1], [0, 4.5]),
      };
    case 'phoneMatchCut':
      // Accelerating 3D mid-air whip-spin out to -54deg!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0.46, 0.76], [1, 0], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        }),
        scale: interpolate(p, [0, 1], [1, 0.88]),
        rotateY: interpolate(p, [0, 1], [0, -54]),
        rotateZ: interpolate(p, [0, 1], [0, -2.5]),
      };
    case 'depthPullToComposer':
      // High-energy whip-pan out to the LEFT!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.62, 1], [1, 0.45, 0]),
        scale: interpolate(p, [0, 1], [1, 0.88]),
        translateX: interpolate(p, [0, 1], [0, -680]),
        rotateY: interpolate(p, [0, 1], [0, 22]),
        skewX: interpolate(p, [0, 0.45, 1], [0, 4, 8]),
      };
    case 'inkCurtainMorph':
      // Drops sharply downward & back into depth!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.65, 1], [1, 0.38, 0]),
        scale: interpolate(p, [0, 1], [1, 0.76]),
        translateY: interpolate(p, [0, 1], [0, 460]),
        rotateX: interpolate(p, [0, 1], [0, -18]),
      };
    case 'galleryFanReveal':
      // Pulls back fast into center starburst!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.62, 1], [1, 0.4, 0]),
        scale: interpolate(p, [0, 1], [1, 0.62]),
      };
    case 'heroResolve':
      // Recedes rapidly into ink mist as End Card punches forward!
      return {
        ...IDENTITY,
        opacity: interpolate(p, [0, 0.68, 1], [1, 0.35, 0]),
        scale: interpolate(p, [0, 1], [1, 0.68]),
        translateY: interpolate(p, [0, 1], [0, 72]),
      };
  }
};

/**
 * High-energy speed-ramped beat-centered transition shell.
 * Couples bold 3D whip-spins, zoom-dives, horizontal whip-pans & speed-streak flashes
 * across a shared persistent ink backdrop so transitions feel seamless & punchy.
 */
export const SceneTransitionLayer: React.FC<SceneTransitionProps> = ({
  enter = 'none',
  exit = 'none',
  enterSettleSec = 0.46,
  exitLeadSec = 0.34,
  variant = 'dark',
  children,
}) => {
  const { timeSec, durationSec, enterOverlapSec, exitOverlapSec } = useSceneTime();

  const enterP =
    enter === 'none'
      ? 1
      : progress(timeSec, -enterOverlapSec, enterSettleSec, EASE.appleOut);
  const exitP =
    exit === 'none'
      ? 0
      : progress(timeSec, durationSec - exitLeadSec, durationSec + exitOverlapSec, EASE.appleInOut);

  const eIn = computeEnter(enter, enterP);
  const eOut = computeExit(exit, exitP);

  const opacity = eIn.opacity * eOut.opacity;
  const scale = eIn.scale * eOut.scale;
  const tx = eIn.translateX + eOut.translateX;
  const ty = eIn.translateY + eOut.translateY;
  const rx = eIn.rotateX + eOut.rotateX;
  const ry = eIn.rotateY + eOut.rotateY;
  const rz = eIn.rotateZ + eOut.rotateZ;
  const skx = eIn.skewX + eOut.skewX;

  // Dynamic speed streaks flash right at peak whip velocity near beat handoff
  const enterSpeedPeak =
    enter !== 'none' && enter !== 'fadeIn'
      ? interpolate(enterP, [0, 0.28, 0.72, 1], [0, 0.85, 0.25, 0], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        })
      : 0;
  const streakDir =
    enter === 'depthPullToComposer' || enter === 'phoneMatchCut'
      ? 'horizontal'
      : enter === 'inkCurtainMorph'
        ? 'vertical'
        : 'radial';

  // Coupled metallic gold edge flash across beat cut
  const showSheen = enter !== 'none' && enter !== 'fadeIn';
  const sheenP = showSheen
    ? progress(timeSec, -enterOverlapSec * 0.6, enterSettleSec * 0.95, EASE.appleOut)
    : 1;
  const sheenAlpha =
    showSheen && sheenP > 0 && sheenP < 1
      ? interpolate(sheenP, [0, 0.24, 0.7, 1], [0, 0.78, 0.45, 0])
      : 0;

  return (
    <AbsoluteFill
      style={{
        perspective: 1800,
        opacity,
        pointerEvents: 'none',
      }}
    >
      <AbsoluteFill
        style={{
          transform: `translate3d(${tx.toFixed(2)}px, ${ty.toFixed(2)}px, 0) scale(${scale.toFixed(4)}) rotateX(${rx.toFixed(3)}deg) rotateY(${ry.toFixed(3)}deg) rotateZ(${rz.toFixed(3)}deg) skewX(${skx.toFixed(2)}deg)`,
          transformOrigin: '50% 50%',
          willChange: 'transform, opacity',
        }}
      >
        {children}
      </AbsoluteFill>

      {enterSpeedPeak > 0.04 && (
        <SpeedStreaksFx intensity={enterSpeedPeak * 0.65} direction={streakDir} variant={variant} />
      )}

      {sheenAlpha > 0.01 && (
        <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden' }}>
          <div
            style={{
              position: 'absolute',
              top: '-18%',
              bottom: '-18%',
              left: `${interpolate(sheenP, [0, 1], [-18, 118])}%`,
              width: 4,
              transform: 'rotate(13deg)',
              background:
                variant === 'gallery'
                  ? `linear-gradient(180deg, transparent 0%, ${TOKENS.gallery.bronzeAccent} 50%, transparent 100%)`
                  : `linear-gradient(180deg, transparent 0%, ${TOKENS.dark.goldLight} 35%, ${TOKENS.dark.goldMid} 65%, transparent 100%)`,
              boxShadow:
                variant === 'gallery'
                  ? '0 0 22px rgba(122, 83, 22, 0.35)'
                  : '0 0 32px rgba(247, 231, 180, 0.72), 0 0 72px rgba(212, 175, 55, 0.35)',
              opacity: sheenAlpha,
            }}
          />
        </AbsoluteFill>
      )}
    </AbsoluteFill>
  );
};

/**
 * Dramatic luminous champagne-gold veil + directional curtain wipe
 * used for dark-to-light tonal shifts.
 */
export const LuminousWipeOverlay: React.FC<{
  wipeProgress: number;
}> = ({ wipeProgress }) => {
  if (wipeProgress <= 0.001 || wipeProgress >= 0.999) return null;

  const lineX = interpolate(wipeProgress, [0, 1], [-14, 114]);
  const glowAlpha = interpolate(wipeProgress, [0, 0.3, 0.72, 1], [0, 0.92, 0.6, 0]);
  const washAlpha = interpolate(wipeProgress, [0, 0.42, 0.75, 1], [0, 0.38, 0.16, 0]);

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden' }}>
      <AbsoluteFill
        style={{
          background:
            'radial-gradient(ellipse at 50% 50%, rgba(247,231,180,0.85) 0%, rgba(239,240,237,0.45) 55%, rgba(239,240,237,0) 100%)',
          opacity: washAlpha,
        }}
      />
      <div
        style={{
          position: 'absolute',
          top: '-20%',
          bottom: '-20%',
          left: `${lineX}%`,
          width: 6,
          transform: 'rotate(12deg)',
          background:
            'linear-gradient(180deg, transparent 0%, #F7E7B4 32%, #D4AF37 64%, transparent 100%)',
          boxShadow:
            '0 0 36px rgba(247, 231, 180, 0.85), 0 0 90px rgba(212, 175, 55, 0.48)',
          opacity: glowAlpha,
        }}
      />
    </AbsoluteFill>
  );
};
