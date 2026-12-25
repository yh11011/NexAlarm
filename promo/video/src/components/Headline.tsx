import React from 'react';
import { Easing, interpolate, useCurrentFrame } from 'remotion';
import { TOKENS } from '../theme/tokens';
import { MetallicShimmer } from './GoldSweep';

export interface HeadlineProps {
  title: string;
  sub?: string;
  proBadge?: string;
  align?: 'center' | 'left';
  variant?: 'dark' | 'gallery';
  titleSize?: number;
  subSize?: number;
  delayFrames?: number;
  maxWidth?: number;
}

export const Headline: React.FC<HeadlineProps> = ({
  title,
  sub,
  proBadge,
  align = 'center',
  variant = 'dark',
  titleSize = 62,
  subSize = 28,
  delayFrames = 0,
  maxWidth,
}) => {
  const frame = useCurrentFrame();
  const local = Math.max(0, frame - delayFrames);
  const progress = interpolate(local, [0, 12], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });
  const subProgress = interpolate(local, [5, 16], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const isGallery = variant === 'gallery';
  const yShift = interpolate(progress, [0, 1], [18, 0]);
  const barWidth = interpolate(progress, [0, 1], [0, 56]);

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: align === 'center' ? 'center' : 'flex-start',
        textAlign: align,
        maxWidth: maxWidth ?? '100%',
      }}
    >
      {proBadge && (
        <div
          style={{
            position: 'relative',
            marginBottom: 16,
            padding: '7px 18px',
            borderRadius: 999,
            background: isGallery ? TOKENS.gallery.bronzeGradient : TOKENS.dark.goldGradient,
            color: isGallery ? '#FFFFFF' : '#12100B',
            fontFamily: TOKENS.fonts.sans,
            fontSize: 20,
            fontWeight: 800,
            letterSpacing: '0.08em',
            opacity: progress,
            transform: `translateY(${yShift}px)`,
            overflow: 'hidden',
          }}
        >
          {proBadge}
          <MetallicShimmer periodFrames={60} intensity={0.55} />
        </div>
      )}

      {/* Gold hairline accent bar */}
      <div
        style={{
          width: barWidth,
          height: 3,
          borderRadius: 2,
          marginBottom: 18,
          background: isGallery ? TOKENS.gallery.bronzeGradient : TOKENS.dark.goldHorizontal,
        }}
      />

      <div
        style={{
          fontFamily: TOKENS.fonts.serif,
          fontSize: titleSize,
          fontWeight: 700,
          lineHeight: 1.24,
          letterSpacing: '0.02em',
          color: isGallery ? TOKENS.gallery.textPrimary : TOKENS.dark.textPrimary,
          opacity: progress,
          transform: `translateY(${yShift}px)`,
          textShadow: isGallery ? 'none' : '0 4px 24px rgba(0, 0, 0, 0.55)',
          wordBreak: 'keep-all',
        }}
      >
        {title}
      </div>

      {sub && (
        <div
          style={{
            marginTop: 14,
            fontFamily: TOKENS.fonts.sans,
            fontSize: subSize,
            fontWeight: 500,
            lineHeight: 1.45,
            letterSpacing: '0.03em',
            color: isGallery ? TOKENS.gallery.bronzeAccent : TOKENS.dark.goldLight,
            opacity: subProgress * 0.92,
            transform: `translateY(${interpolate(subProgress, [0, 1], [10, 0])}px)`,
          }}
        >
          {sub}
        </div>
      )}
    </div>
  );
};
