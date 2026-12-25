import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { NexAlarmLogo } from '../components/NexAlarmLogo';
import { APPLE_EASE } from '../components/PhoneFrame3D';
import { BRAND } from '../theme';

/**
 * 00:19 – 00:22（180 frames）｜結尾 CTA
 * - 深色極簡背景、去背黑金版 Logo + 明顯品牌名 NexAlarm
 * - 副標：「免費開源・專為 Android 打造」
 * - CTA：「立即免費下載｜alarm.nex11.me」
 */
export const ReelsScene6Outro: React.FC = () => {
  const frame = useCurrentFrame();

  const logoP = interpolate(frame, [0, 24], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const subP = interpolate(frame, [14, 38], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const ctaP = interpolate(frame, [26, 52], [0, 1], {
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
        padding: '120px 64px',
        gap: 36,
        textAlign: 'center',
        fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
      }}
    >
      {/* 柔和黑金微光 */}
      <div
        style={{
          position: 'absolute',
          width: 680,
          height: 680,
          borderRadius: '50%',
          background: `radial-gradient(circle, ${BRAND.gold}28 0%, transparent 66%)`,
          filter: 'blur(36px)',
          pointerEvents: 'none',
        }}
      />

      {/* 去背黑金版 Logo + 明顯品牌名 NexAlarm */}
      <div
        style={{
          opacity: logoP,
          transform: `scale(${interpolate(logoP, [0, 1], [0.86, 1])}) translateY(${interpolate(logoP, [0, 1], [24, 0])}px)`,
        }}
      >
        <NexAlarmLogo size={184} showWordmark />
      </div>

      {/* 副標 */}
      <div
        style={{
          color: '#d4d0c8',
          fontSize: 34,
          fontWeight: 600,
          letterSpacing: '0.04em',
          opacity: subP,
          transform: `translateY(${interpolate(subP, [0, 1], [18, 0])}px)`,
        }}
      >
        免費開源・專為 Android 打造
      </div>

      {/* CTA 膠囊與下載網址 */}
      <div
        style={{
          marginTop: 18,
          padding: '24px 48px',
          borderRadius: 999,
          background: `linear-gradient(135deg, ${BRAND.goldLight} 0%, ${BRAND.gold} 100%)`,
          color: '#14120c',
          fontSize: 34,
          fontWeight: 900,
          letterSpacing: '0.02em',
          boxShadow: `0 20px 54px ${BRAND.gold}48`,
          opacity: ctaP,
          transform: `translateY(${interpolate(ctaP, [0, 1], [24, 0])}px)`,
        }}
      >
        立即免費下載｜alarm.nex11.me
      </div>
    </AbsoluteFill>
  );
};
