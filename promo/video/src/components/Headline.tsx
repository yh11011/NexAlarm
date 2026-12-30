import React from 'react';
import { interpolate } from 'remotion';
import { EASE } from '../motion/easing';
import { progress, useSceneTime } from '../motion/time';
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
  /** Delay in seconds from scene musical beat start */
  delaySec?: number;
  /** Optional smooth exit start time in seconds */
  exitStartSec?: number;
  maxWidth?: number;
}

/**
 * Masked kinetic typography header driven in seconds (60fps-ready).
 * Uses Apple-grade exponential settle with subtle tracking tighten & hairline bar unfold.
 */
export const Headline: React.FC<HeadlineProps> = ({
  title,
  sub,
  proBadge,
  align = 'center',
  variant = 'dark',
  titleSize = 62,
  subSize = 28,
  delaySec = 0.04,
  exitStartSec,
  maxWidth,
}) => {
  const { timeSec } = useSceneTime();

  const barP = progress(timeSec, delaySec - 0.04, delaySec + 0.42, EASE.appleOut);
  const titleP = progress(timeSec, delaySec, delaySec + 0.48, EASE.appleOut);
  const subP = progress(timeSec, delaySec + 0.12, delaySec + 0.56, EASE.appleOut);

  const exitP =
    exitStartSec !== undefined
      ? progress(timeSec, exitStartSec, exitStartSec + 0.34, EASE.appleIn)
      : 0;

  const isGallery = variant === 'gallery';
  const barWidth = interpolate(barP, [0, 1], [0, 62]) * (1 - exitP * 0.6);
  const titleY = interpolate(titleP, [0, 1], [34, 0]) - exitP * 18;
  const subY = interpolate(subP, [0, 1], [22, 0]) - exitP * 12;
  const exitAlpha = 1 - exitP;

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: align === 'center' ? 'center' : 'flex-start',
        textAlign: align,
        maxWidth: maxWidth ?? '100%',
        opacity: exitAlpha,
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
            opacity: titleP,
            transform: `translate3d(0, ${interpolate(titleP, [0, 1], [16, 0]).toFixed(2)}px, 0)`,
            overflow: 'hidden',
          }}
        >
          {proBadge}
          <MetallicShimmer periodSec={2.2} intensity={0.52} />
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
          opacity: barP,
        }}
      />

      {/* Masked kinetic title reveal */}
      <div style={{ overflow: 'hidden', paddingBottom: 6 }}>
        <div
          style={{
            fontFamily: TOKENS.fonts.serif,
            fontSize: titleSize,
            fontWeight: 700,
            lineHeight: 1.24,
            letterSpacing: `${interpolate(titleP, [0, 1], [0.055, 0.02]).toFixed(3)}em`,
            color: isGallery ? TOKENS.gallery.textPrimary : TOKENS.dark.textPrimary,
            opacity: titleP,
            transform: `translate3d(0, ${titleY.toFixed(2)}px, 0)`,
            textShadow: isGallery ? 'none' : '0 4px 24px rgba(0, 0, 0, 0.55)',
            wordBreak: 'keep-all',
          }}
        >
          {title}
        </div>
      </div>

      {sub && (
        <div style={{ overflow: 'hidden', marginTop: 10, paddingBottom: 4 }}>
          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: subSize,
              fontWeight: 500,
              lineHeight: 1.45,
              letterSpacing: '0.03em',
              color: isGallery ? TOKENS.gallery.bronzeAccent : TOKENS.dark.goldLight,
              opacity: subP * 0.94,
              transform: `translate3d(0, ${subY.toFixed(2)}px, 0)`,
            }}
          >
            {sub}
          </div>
        </div>
      )}
    </div>
  );
};
