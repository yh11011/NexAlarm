import React from 'react';
import { interpolate, spring, useCurrentFrame, useVideoConfig } from 'remotion';
import { BRAND } from '../theme';

interface KineticCaptionProps {
  eyebrow: string;
  headline: string;
  subline: string;
  fontFamily: string;
  isPortrait: boolean;
  align?: 'left' | 'center';
  accentColor?: string;
}

/**
 * Apple 發表會極簡標題排版：
 * 拿掉多餘膠囊外框，改以高雅細眉標 + 超大份量金屬漸層大標題 + 克制呼吸感副標。
 */
export const KineticCaption: React.FC<KineticCaptionProps> = ({
  eyebrow,
  headline,
  subline,
  fontFamily,
  isPortrait,
  align = isPortrait ? 'center' : 'left',
  accentColor = BRAND.gold,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const eyebrowSpring = spring({ frame, fps, config: { damping: 24, stiffness: 120 } });
  const titleSpring = spring({ frame: frame - 7, fps, config: { damping: 22, stiffness: 110 } });
  const subSpring = spring({ frame: frame - 16, fps, config: { damping: 24, stiffness: 105 } });

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: align === 'center' ? 'center' : 'flex-start',
        textAlign: align,
        fontFamily,
        gap: isPortrait ? 14 : 18,
      }}
    >
      <div
        style={{
          color: accentColor,
          fontSize: isPortrait ? 21 : 19,
          fontWeight: 600,
          letterSpacing: '0.16em',
          textTransform: 'uppercase',
          opacity: eyebrowSpring,
          transform: `translateY(${interpolate(eyebrowSpring, [0, 1], [14, 0])}px)`,
        }}
      >
        {eyebrow}
      </div>

      <h1
        style={{
          margin: 0,
          fontSize: isPortrait ? 72 : 76,
          fontWeight: 800,
          lineHeight: 1.08,
          letterSpacing: '-0.03em',
          background:
            'linear-gradient(180deg, #ffffff 0%, #f4f1ea 62%, #b8b3a8 100%)',
          WebkitBackgroundClip: 'text',
          WebkitTextFillColor: 'transparent',
          opacity: titleSpring,
          transform: `translateY(${interpolate(titleSpring, [0, 1], [26, 0])}px)`,
        }}
      >
        {headline}
      </h1>

      <p
        style={{
          margin: 0,
          color: BRAND.muted,
          fontSize: isPortrait ? 28 : 26,
          fontWeight: 400,
          lineHeight: 1.55,
          maxWidth: isPortrait ? 860 : 600,
          opacity: subSpring,
          transform: `translateY(${interpolate(subSpring, [0, 1], [18, 0])}px)`,
        }}
      >
        {subline}
      </p>
    </div>
  );
};
