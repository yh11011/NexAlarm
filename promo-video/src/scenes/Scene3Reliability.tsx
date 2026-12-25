import React from 'react';
import {
  AbsoluteFill,
  interpolate,
  spring,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { KineticCaption } from '../components/KineticCaption';
import { PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import type { PromoLocale } from '../locales/types';
import { BRAND } from '../theme';

interface Scene3ReliabilityProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

export const Scene3Reliability: React.FC<Scene3ReliabilityProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const phoneEnter = spring({ frame, fps, config: { damping: 15, stiffness: 95 } });

  // 3D 反向翻轉旋正 + 鏡頭緩慢推近聚焦「5/5 已準備好響鈴」
  const rotateY =
    interpolate(phoneEnter, [0, 1], [isPortrait ? 22 : 34, isPortrait ? 4 : 10]) +
    interpolate(frame, [60, 360], [0, -6], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const rotateX = interpolate(phoneEnter, [0, 1], [10, 2]);
  const zoom = interpolate(frame, [0, 360], [1.0, 1.12], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const panY = interpolate(frame, [80, 360], [0, -42], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const phoneWidth = isPortrait ? 620 : 470;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: isPortrait ? 'column' : 'row-reverse',
        alignItems: 'center',
        justifyContent: isPortrait ? 'flex-start' : 'center',
        padding: isPortrait ? '74px 44px 28px' : '32px 76px',
        gap: isPortrait ? 24 : 72,
      }}
    >
      {/* Copy + 3 Verified Badges */}
      <div
        style={{
          flex: isPortrait ? '0 0 auto' : '1 1 48%',
          display: 'flex',
          flexDirection: 'column',
          alignItems: isPortrait ? 'center' : 'flex-start',
          gap: isPortrait ? 18 : 24,
        }}
      >
        <KineticCaption
          eyebrow={locale.reliability.eyebrow}
          headline={locale.reliability.headline}
          subline={locale.reliability.subline}
          fontFamily={locale.fontFamily}
          isPortrait={isPortrait}
          accentColor={BRAND.ok}
        />

        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            gap: isPortrait ? 10 : 14,
            width: isPortrait ? '96%' : '94%',
            maxWidth: 620,
          }}
        >
          {locale.reliability.checks.map((item, idx) => {
            const delay = 40 + idx * 32;
            const s = spring({
              frame: frame - delay,
              fps,
              config: { damping: 16, stiffness: 140 },
            });

            return (
              <div
                key={item}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  gap: 14,
                  padding: isPortrait ? '13px 20px' : '15px 22px',
                  borderRadius: 16,
                  backgroundColor: BRAND.card,
                  border: `1px solid ${BRAND.ok}44`,
                  boxShadow: `0 14px 32px rgba(0,0,0,0.42)`,
                  opacity: s,
                  transform: `translateX(${interpolate(s, [0, 1], [-28, 0])}px)`,
                }}
              >
                <div
                  style={{
                    width: 32,
                    height: 32,
                    borderRadius: '50%',
                    backgroundColor: BRAND.okSoft,
                    border: `2px solid ${BRAND.ok}`,
                    color: BRAND.ok,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
                    fontSize: 18,
                    fontWeight: 900,
                    flexShrink: 0,
                  }}
                >
                  ✓
                </div>
                <span
                  style={{
                    color: BRAND.text,
                    fontSize: isPortrait ? 23 : 22,
                    fontWeight: 700,
                  }}
                >
                  {item}
                </span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Enlarged Phone showcasing Reliability Health Card */}
      <div
        style={{
          flex: isPortrait ? '1 1 auto' : '0 0 auto',
          display: 'flex',
          alignItems: isPortrait ? 'flex-start' : 'center',
          justifyContent: 'center',
          opacity: phoneEnter,
          transform: `translateY(${interpolate(phoneEnter, [0, 1], [90, 0])}px)`,
        }}
      >
        <PhoneFrame3D
          src={getScreenshotSrc(locale.code, '04_reliability_card.png')}
          width={phoneWidth}
          rotateY={rotateY}
          rotateX={rotateX}
          zoom={zoom}
          panY={panY}
          zoomOrigin="50% 62%"
          glowColor={BRAND.ok}
        />
      </div>
    </AbsoluteFill>
  );
};
