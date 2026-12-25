import React from 'react';
import {
  AbsoluteFill,
  Img,
  interpolate,
  spring,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import type { PromoLocale } from '../locales/types';
import { BRAND } from '../theme';

interface Scene7OutroProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

export const Scene7Outro: React.FC<Scene7OutroProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const logoSpring = spring({ frame, fps, config: { damping: 16, stiffness: 110 } });
  const textSpring = spring({ frame: frame - 14, fps, config: { damping: 18, stiffness: 120 } });
  const ctaSpring = spring({ frame: frame - 28, fps, config: { damping: 16, stiffness: 125 } });

  const pulse = 1 + Math.sin(frame * 0.08) * 0.025;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: isPortrait ? '120px 64px' : '64px 120px',
        gap: isPortrait ? 34 : 28,
        textAlign: 'center',
      }}
    >
      {/* Ambient halo behind brand logo */}
      <div
        style={{
          position: 'absolute',
          width: isPortrait ? 680 : 780,
          height: isPortrait ? 680 : 780,
          borderRadius: '50%',
          background: `radial-gradient(circle, ${BRAND.blue}2a 0%, transparent 68%)`,
          transform: `scale(${pulse})`,
          filter: 'blur(30px)',
          pointerEvents: 'none',
        }}
      />

      <div
        style={{
          opacity: logoSpring,
          transform: `scale(${interpolate(logoSpring, [0, 1], [0.85, 1])}) translateY(${interpolate(logoSpring, [0, 1], [28, 0])}px)`,
        }}
      >
        <Img
          src={staticFile('brand/logo-full.png')}
          style={{
            width: isPortrait ? 580 : 620,
            height: 'auto',
            filter: `drop-shadow(0 0 40px ${BRAND.blue}55)`,
          }}
        />
      </div>

      <div
        style={{
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          gap: 14,
          opacity: textSpring,
          transform: `translateY(${interpolate(textSpring, [0, 1], [20, 0])}px)`,
        }}
      >
        <div
          style={{
            color: BRAND.text,
            fontSize: isPortrait ? 44 : 46,
            fontWeight: 800,
            letterSpacing: '-0.01em',
          }}
        >
          {locale.outro.tagline}
        </div>
        <div
          style={{
            color: BRAND.muted,
            fontSize: isPortrait ? 24 : 22,
            fontWeight: 500,
            letterSpacing: '0.06em',
          }}
        >
          {locale.outro.meta}
        </div>
      </div>

      {/* CTA Pill + URL */}
      <div
        style={{
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          gap: 18,
          marginTop: 12,
          opacity: ctaSpring,
          transform: `translateY(${interpolate(ctaSpring, [0, 1], [24, 0])}px)`,
        }}
      >
        <div
          style={{
            padding: isPortrait ? '20px 54px' : '18px 48px',
            borderRadius: 999,
            background: `linear-gradient(135deg, ${BRAND.goldLight} 0%, ${BRAND.gold} 100%)`,
            color: '#14120c',
            fontSize: isPortrait ? 32 : 28,
            fontWeight: 800,
            boxShadow: `0 16px 44px ${BRAND.gold}44`,
          }}
        >
          {locale.outro.ctaButton}
        </div>

        <div
          style={{
            fontFamily: locale.monoFontFamily,
            color: BRAND.goldLight,
            fontSize: isPortrait ? 30 : 28,
            fontWeight: 600,
            letterSpacing: '0.05em',
            padding: '10px 24px',
            borderRadius: 12,
            backgroundColor: 'rgba(29, 32, 36, 0.78)',
            border: `1px solid ${BRAND.borderBright}`,
          }}
        >
          {locale.outro.url}
        </div>
      </div>
    </AbsoluteFill>
  );
};
