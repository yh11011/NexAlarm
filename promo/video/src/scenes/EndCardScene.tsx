import React from 'react';
import { AbsoluteFill, Easing, Img, interpolate, spring, staticFile, useCurrentFrame, useVideoConfig } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep, MetallicShimmer } from '../components/GoldSweep';

export const EndCardScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const layout = useSceneLayout();

  const logoIn = spring({ frame, fps, config: { damping: 14, stiffness: 100 } });
  const textIn = interpolate(frame, [14, 32], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });
  const sloganIn = interpolate(frame, [26, 44], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const iconSize = layout.isLandscape ? 210 : 230;

  const logoBadge = (
    <div
      style={{
        position: 'relative',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        transform: `scale(${interpolate(logoIn, [0, 1], [0.84, 1])})`,
        opacity: logoIn,
      }}
    >
      {/* Warm golden radial aura (pure gradient, zero expensive CSS blur) */}
      <div
        style={{
          position: 'absolute',
          width: iconSize * 2.1,
          height: iconSize * 2.1,
          borderRadius: '50%',
          background:
            'radial-gradient(circle, rgba(212,175,55,0.34) 0%, rgba(140,98,31,0.12) 45%, rgba(9,11,15,0) 72%)',
          pointerEvents: 'none',
        }}
      />

      {/* Metallic gold bordered App Icon */}
      <div
        style={{
          position: 'relative',
          width: iconSize,
          height: iconSize,
          borderRadius: Math.round(iconSize * 0.24),
          padding: 4,
          background: TOKENS.dark.goldGradient,
          boxShadow: '0 24px 64px rgba(0,0,0,0.72), 0 0 38px rgba(212,175,55,0.28)',
          overflow: 'hidden',
        }}
      >
        <Img
          src={staticFile('assets/logo-full.png')}
          style={{
            width: '100%',
            height: '100%',
            borderRadius: Math.round(iconSize * 0.22),
            display: 'block',
          }}
        />
        <MetallicShimmer periodFrames={68} offsetFrames={18} intensity={0.55} />
      </div>
    </div>
  );

  const brandBlock = (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: layout.isLandscape ? 'flex-start' : 'center',
        textAlign: layout.isLandscape ? 'left' : 'center',
        gap: 20,
      }}
    >
      <div
        style={{
          fontFamily: TOKENS.fonts.digits,
          fontSize: layout.isLandscape ? 104 : 92,
          fontWeight: 600,
          letterSpacing: '0.04em',
          lineHeight: 1.05,
          background: TOKENS.dark.goldTextGradient,
          WebkitBackgroundClip: 'text',
          WebkitTextFillColor: 'transparent',
          opacity: textIn,
          transform: `translateY(${interpolate(textIn, [0, 1], [18, 0])}px)`,
        }}
      >
        {copy.brand}
      </div>

      {/* Gold hairline divider */}
      <div
        style={{
          width: interpolate(textIn, [0, 1], [0, layout.isLandscape ? 120 : 96]),
          height: 2.5,
          borderRadius: 2,
          background: TOKENS.dark.goldHorizontal,
        }}
      />

      <div
        style={{
          fontFamily: TOKENS.fonts.serif,
          fontSize: layout.isLandscape ? 46 : 44,
          fontWeight: 600,
          letterSpacing: '0.06em',
          color: TOKENS.dark.textPrimary,
          opacity: sloganIn,
          transform: `translateY(${interpolate(sloganIn, [0, 1], [14, 0])}px)`,
        }}
      >
        {copy.slogan}
      </div>

      {copy.endCard.showPlanLine && (
        <div
          style={{
            marginTop: 8,
            padding: '10px 22px',
            borderRadius: 999,
            backgroundColor: 'rgba(212, 175, 55, 0.12)',
            border: `1px solid ${TOKENS.dark.cardBorder}`,
            fontFamily: TOKENS.fonts.sans,
            fontSize: 22,
            fontWeight: 500,
            color: TOKENS.dark.goldLight,
            opacity: sloganIn,
          }}
        >
          {copy.planLine}
        </div>
      )}
    </div>
  );

  return (
    <AbsoluteFill>
      <Backdrop variant="dark" vignetteStrength={0.86} />

      <AbsoluteFill
        style={{
          display: 'flex',
          flexDirection: layout.isLandscape ? 'row' : 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: layout.isLandscape ? 88 : 54,
          padding: `${layout.padY}px ${layout.padX}px`,
        }}
      >
        {logoBadge}
        {brandBlock}
      </AbsoluteFill>

      <GoldSweep variant="dark" />
    </AbsoluteFill>
  );
};
