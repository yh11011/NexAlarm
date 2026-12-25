import React from 'react';
import { interpolate, useCurrentFrame } from 'remotion';
import { APPLE_EASE } from '../components/PhoneFrame3D';
import { BRAND } from '../theme';

interface ReelsHeaderProps {
  headline: string;
  subline?: string;
}

/**
 * 22 秒短影音極簡標題：
 * 嚴格只留 1 句主標（8–10 字）＋ 1 句短副標（15 字內），
 * 無英文眉標、無多餘膠囊標籤，使用俐落 cubic-bezier(0.22, 1, 0.36, 1) 滑出。
 */
export const ReelsHeader: React.FC<ReelsHeaderProps> = ({
  headline,
  subline,
}) => {
  const frame = useCurrentFrame();

  const titleP = interpolate(frame, [0, 18], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const subP = interpolate(frame, [6, 24], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        textAlign: 'center',
        gap: 14,
        padding: '0 44px',
        fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
      }}
    >
      <h1
        style={{
          margin: 0,
          fontSize: 74,
          fontWeight: 900,
          lineHeight: 1.12,
          letterSpacing: '-0.025em',
          background:
            'linear-gradient(180deg, #ffffff 0%, #f5f2eb 68%, #cfc5b4 100%)',
          WebkitBackgroundClip: 'text',
          WebkitTextFillColor: 'transparent',
          opacity: titleP,
          transform: `translateY(${interpolate(titleP, [0, 1], [30, 0])}px)`,
        }}
      >
        {headline}
      </h1>

      {subline && (
        <p
          style={{
            margin: 0,
            color: BRAND.muted,
            fontSize: 31,
            fontWeight: 500,
            lineHeight: 1.4,
            letterSpacing: '0.01em',
            opacity: subP,
            transform: `translateY(${interpolate(subP, [0, 1], [20, 0])}px)`,
          }}
        >
          {subline}
        </p>
      )}
    </div>
  );
};
