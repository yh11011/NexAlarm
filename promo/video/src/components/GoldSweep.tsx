import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { EASE } from '../motion/easing';
import { progress, useSceneTime } from '../motion/time';
import { TOKENS } from '../theme/tokens';

/**
 * Clean hairline metallic gold sweep transition (time-driven, FPS independent).
 */
export const GoldSweep: React.FC<{
  durationSec?: number;
  variant?: 'dark' | 'gallery';
}> = ({ durationSec = 0.42, variant = 'dark' }) => {
  const { timeSec } = useSceneTime();
  if (timeSec < -0.08 || timeSec > durationSec) return null;

  const p = progress(timeSec, -0.05, durationSec, EASE.appleOut);
  const xPct = interpolate(p, [0, 1], [-18, 118]);
  const alpha = interpolate(p, [0, 0.2, 0.75, 1], [0, 0.85, 0.65, 0]);
  const isGallery = variant === 'gallery';

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden' }}>
      <div
        style={{
          position: 'absolute',
          top: '-15%',
          bottom: '-15%',
          left: `${xPct}%`,
          width: 3,
          transform: 'rotate(14deg)',
          background: isGallery
            ? `linear-gradient(180deg, transparent 0%, ${TOKENS.gallery.bronzeAccent} 50%, transparent 100%)`
            : `linear-gradient(180deg, transparent 0%, ${TOKENS.dark.goldLight} 35%, ${TOKENS.dark.goldMid} 65%, transparent 100%)`,
          boxShadow: isGallery
            ? '0 0 18px rgba(122, 83, 22, 0.35)'
            : '0 0 26px rgba(247, 231, 180, 0.65), 0 0 60px rgba(212, 175, 55, 0.35)',
          opacity: alpha,
        }}
      />
    </AbsoluteFill>
  );
};

/**
 * Subtle diagonal metallic sheen sweeping across a badge, card border, or logo.
 * Driven purely in seconds so 30fps and 60fps glide at the exact same speed.
 */
export const MetallicShimmer: React.FC<{
  periodSec?: number;
  offsetSec?: number;
  /** Legacy fallback in 30fps frames if passed */
  periodFrames?: number;
  offsetFrames?: number;
  intensity?: number;
}> = ({ periodSec, offsetSec, periodFrames, offsetFrames, intensity = 0.42 }) => {
  const { mountedSec } = useSceneTime();
  const effectivePeriod = periodSec ?? (periodFrames ? periodFrames / 30 : 2.6);
  const effectiveOffset = offsetSec ?? (offsetFrames ? offsetFrames / 30 : 0);

  const cycle = (((mountedSec + effectiveOffset) % effectivePeriod) + effectivePeriod) % effectivePeriod / effectivePeriod;
  const pos = interpolate(cycle, [0, 0.45, 1], [-45, 145, 145]);
  const opacity = interpolate(cycle, [0, 0.12, 0.35, 0.45], [0, intensity, intensity, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div
      style={{
        position: 'absolute',
        inset: 0,
        overflow: 'hidden',
        borderRadius: 'inherit',
        pointerEvents: 'none',
      }}
    >
      <div
        style={{
          position: 'absolute',
          top: '-40%',
          bottom: '-40%',
          left: `${pos}%`,
          width: '32%',
          transform: 'rotate(24deg)',
          background:
            'linear-gradient(90deg, rgba(247,231,180,0) 0%, rgba(247,231,180,0.85) 50%, rgba(247,231,180,0) 100%)',
          opacity,
        }}
      />
    </div>
  );
};
