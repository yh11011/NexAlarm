import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { NexAlarmLogo } from '../components/NexAlarmLogo';
import { APPLE_EASE } from '../components/PhoneFrame3D';
import { BRAND } from '../theme';
import { ReelsHeader } from './ReelsHeader';

const CLUTTER_ALARMS = [
  { time: '06:30', label: '早起健身', offAt: 22 },
  { time: '07:00', label: '上班鬧鐘', offAt: 38 },
  { time: '07:15', label: '最後警告', offAt: 52 },
  { time: '07:30', label: '出門搭車', offAt: 66 },
  { time: '08:50', label: '每日晨會', offAt: 80 },
  { time: '12:30', label: '午休起床', offAt: 92 },
];

/**
 * 00:00 – 00:03（180 frames）｜痛點 Hook
 * 0-112f：快速一個一個手動關閉 6 個零碎鬧鐘的煩躁感
 * 112-180f：俐落黑金光束轉場進入去背黑金版 NexAlarm Logo
 */
export const ReelsScene1Hook: React.FC = () => {
  const frame = useCurrentFrame();

  const collapseP = interpolate(frame, [104, 122], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const logoP = interpolate(frame, [118, 146], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
      }}
    >
      {/* 煩躁逐一關閉 6 個鬧鐘 */}
      {collapseP < 0.99 && (
        <div
          style={{
            position: 'absolute',
            inset: 0,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: 44,
            padding: '120px 56px',
            opacity: 1 - collapseP,
            transform: `scale(${interpolate(collapseP, [0, 1], [1, 0.88])})`,
          }}
        >
          <ReelsHeader headline="還在一個一個關鬧鐘？" />

          <div
            style={{
              width: '100%',
              display: 'flex',
              flexDirection: 'column',
              gap: 18,
            }}
          >
            {CLUTTER_ALARMS.map((item, idx) => {
              const enterP = interpolate(frame, [idx * 3, idx * 3 + 14], [0, 1], {
                easing: APPLE_EASE,
                extrapolateLeft: 'clamp',
                extrapolateRight: 'clamp',
              });
              const toggleP = interpolate(
                frame,
                [item.offAt, item.offAt + 8],
                [1, 0],
                { easing: APPLE_EASE, extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
              );
              const isJustTapped = frame >= item.offAt && frame < item.offAt + 10;

              return (
                <div
                  key={item.time}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '26px 32px',
                    borderRadius: 24,
                    backgroundColor: isJustTapped
                      ? 'rgba(229, 184, 105, 0.14)'
                      : 'rgba(24, 27, 32, 0.9)',
                    border: `1.5px solid ${
                      isJustTapped ? BRAND.gold : 'rgba(255,255,255,0.1)'
                    }`,
                    opacity: enterP * (0.48 + 0.52 * toggleP),
                    transform: `translateY(${interpolate(enterP, [0, 1], [28, 0])}px) scale(${isJustTapped ? 0.985 : 1})`,
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: 20 }}>
                    <span
                      style={{
                        fontFamily: '"JetBrains Mono", monospace',
                        fontSize: 48,
                        fontWeight: 700,
                        color: toggleP > 0.5 ? '#ffffff' : '#8a8d94',
                      }}
                    >
                      {item.time}
                    </span>
                    <span
                      style={{
                        fontSize: 28,
                        fontWeight: 500,
                        color: toggleP > 0.5 ? '#c4c0b7' : '#6e7178',
                      }}
                    >
                      {item.label}
                    </span>
                  </div>

                  {/* 開關手動切換動畫 */}
                  <div
                    style={{
                      width: 84,
                      height: 46,
                      borderRadius: 999,
                      backgroundColor:
                        toggleP > 0.5 ? BRAND.gold : 'rgba(255,255,255,0.14)',
                      padding: 5,
                      display: 'flex',
                      alignItems: 'center',
                    }}
                  >
                    <div
                      style={{
                        width: 36,
                        height: 36,
                        borderRadius: '50%',
                        backgroundColor: '#ffffff',
                        transform: `translateX(${toggleP * 38}px)`,
                        boxShadow: '0 2px 8px rgba(0,0,0,0.4)',
                      }}
                    />
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      )}

      {/* 俐落切入去背黑金版 NexAlarm Logo */}
      {frame >= 114 && (
        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            gap: 28,
            opacity: logoP,
            transform: `scale(${interpolate(logoP, [0, 1], [0.82, 1])})`,
          }}
        >
          <NexAlarmLogo size={172} showWordmark />
        </div>
      )}
    </AbsoluteFill>
  );
};
