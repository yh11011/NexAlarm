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

interface Scene1HookProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

export const Scene1Hook: React.FC<Scene1HookProps> = ({ locale, isPortrait }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  // Phase 1: 0-125 frames (cluttered alarm rows)
  // Phase 2: 125-240 frames (sweep transition -> clean pivot + NexAlarm logo)
  const collapseProgress = interpolate(frame, [118, 148], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const pivotSpring = spring({
    frame: frame - 142,
    fps,
    config: { damping: 16, stiffness: 120 },
  });

  const sweepX = interpolate(frame, [112, 165], [-30, 130], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const questionOpacity = interpolate(frame, [10, 28, 115, 134], [0, 1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        padding: isPortrait ? '120px 64px' : '64px 120px',
      }}
    >
      {/* Cluttered traditional alarm list */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'center',
          gap: isPortrait ? 18 : 14,
          opacity: 1 - collapseProgress,
          transform: `scale(${1 - collapseProgress * 0.14})`,
        }}
      >
        <div
          style={{
            marginBottom: isPortrait ? 32 : 20,
            textAlign: 'center',
            opacity: questionOpacity,
            padding: '0 40px',
          }}
        >
          <div
            style={{
              color: BRAND.text,
              fontSize: isPortrait ? 54 : 58,
              fontWeight: 800,
              letterSpacing: '-0.02em',
              lineHeight: 1.2,
              textShadow: '0 8px 30px rgba(0,0,0,0.6)',
            }}
          >
            {locale.hook.painQuestion}
          </div>
        </div>

        <div
          style={{
            display: 'grid',
            gridTemplateColumns: isPortrait ? '1fr' : '1fr 1fr',
            gap: isPortrait ? 16 : 18,
            width: isPortrait ? '86%' : '76%',
            maxWidth: 1120,
          }}
        >
          {locale.hook.alarmLabels.slice(0, isPortrait ? 6 : 8).map((label, idx) => {
            const enter = spring({
              frame: frame - idx * 5,
              fps,
              config: { damping: 16, stiffness: 180 },
            });
            // Subtle jitter showing overwhelm
            const jitter =
              frame > 55
                ? Math.sin(frame * 0.45 + idx * 1.7) * (isPortrait ? 3.5 : 2.5)
                : 0;
            const parts = label.split(' ');
            const time = parts[0];
            const name = parts.slice(1).join(' ');

            return (
              <div
                key={label}
                style={{
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  padding: isPortrait ? '22px 28px' : '18px 26px',
                  borderRadius: 20,
                  backgroundColor: 'rgba(16, 29, 49, 0.85)',
                  border: `1px solid ${BRAND.border}`,
                  boxShadow: '0 10px 30px rgba(0,0,0,0.35)',
                  opacity: enter,
                  transform: `translateY(${interpolate(enter, [0, 1], [32, 0])}px) translateX(${jitter}px)`,
                }}
              >
                <div style={{ display: 'flex', alignItems: 'baseline', gap: 16 }}>
                  <span
                    style={{
                      fontFamily: locale.monoFontFamily,
                      fontSize: isPortrait ? 38 : 34,
                      fontWeight: 700,
                      color: BRAND.text,
                    }}
                  >
                    {time}
                  </span>
                  <span
                    style={{
                      fontSize: isPortrait ? 24 : 22,
                      color: BRAND.muted,
                      fontWeight: 500,
                    }}
                  >
                    {name}
                  </span>
                </div>
                {/* Simulated toggle switch stuck ON */}
                <div
                  style={{
                    width: 62,
                    height: 34,
                    borderRadius: 999,
                    backgroundColor: idx % 3 === 0 ? BRAND.danger : BRAND.blue,
                    padding: 4,
                    display: 'flex',
                    justifyContent: 'flex-end',
                    alignItems: 'center',
                    opacity: 0.9,
                  }}
                >
                  <div
                    style={{
                      width: 26,
                      height: 26,
                      borderRadius: '50%',
                      backgroundColor: '#ffffff',
                    }}
                  />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Brand light beam sweep */}
      {frame >= 110 && frame <= 170 && (
        <div
          style={{
            position: 'absolute',
            top: '-20%',
            bottom: '-20%',
            left: `${sweepX}%`,
            width: 220,
            transform: 'skewX(-18deg)',
            background: `linear-gradient(90deg, transparent, ${BRAND.blue}66, ${BRAND.text}aa, ${BRAND.blue}66, transparent)`,
            filter: 'blur(24px)',
            pointerEvents: 'none',
          }}
        />
      )}

      {/* Clean NexAlarm reveal */}
      {frame >= 136 && (
        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: isPortrait ? 32 : 28,
            opacity: pivotSpring,
            transform: `scale(${interpolate(pivotSpring, [0, 1], [0.88, 1])}) translateY(${interpolate(pivotSpring, [0, 1], [24, 0])}px)`,
          }}
        >
          <Img
            src={staticFile('brand/logo-full.png')}
            style={{
              width: isPortrait ? 520 : 580,
              height: 'auto',
              filter: `drop-shadow(0 0 42px ${BRAND.blue}66)`,
            }}
          />
          <div
            style={{
              color: BRAND.muted,
              fontSize: isPortrait ? 36 : 38,
              fontWeight: 600,
              textAlign: 'center',
              letterSpacing: '0.02em',
            }}
          >
            {locale.hook.solutionPivot}
          </div>
        </div>
      )}
    </AbsoluteFill>
  );
};
