import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import { TOKENS } from '../theme/tokens';

/**
 * Clean hairline metallic gold sweep transition (replaces heavy InkWipe).
 * Plays at the start of a scene (frames 0..12) to create a crisp rhythmic beat cut.
 */
export const GoldSweep: React.FC<{
  duration?: number;
  variant?: 'dark' | 'gallery';
}> = ({ duration = 12, variant = 'dark' }) => {
  const frame = useCurrentFrame();
  if (frame > duration) return null;

  const progress = interpolate(frame, [0, duration], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const xPct = interpolate(progress, [0, 1], [-18, 118]);
  const alpha = interpolate(progress, [0, 0.2, 0.75, 1], [0, 0.9, 0.75, 0]);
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
 */
export const MetallicShimmer: React.FC<{
  periodFrames?: number;
  offsetFrames?: number;
  intensity?: number;
}> = ({ periodFrames = 75, offsetFrames = 0, intensity = 0.45 }) => {
  const frame = useCurrentFrame();
  const cycle = ((frame + offsetFrames) % periodFrames) / periodFrames;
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
