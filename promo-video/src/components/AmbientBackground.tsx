import React from 'react';
import { AbsoluteFill, useCurrentFrame } from 'remotion';
import { BRAND } from '../theme';

interface AmbientBackgroundProps {
  accentColor?: string;
}

/**
 * Apple Product Film × 光影建築紀實 雙層劇院光影舞台：
 * - 純黑深邃基底 + 雙層建築窗格斜射光柱（隨時間緩慢呼吸與位移）
 * - 柔和溫潤黃銅地平線反光 + 極細微建築光帶，與手機內清水模光影無縫呼應
 */
export const AmbientBackground: React.FC<AmbientBackgroundProps> = ({
  accentColor = BRAND.gold,
}) => {
  const frame = useCurrentFrame();
  const beamShift1 = Math.sin(frame * 0.011) * 65;
  const beamShift2 = Math.cos(frame * 0.008) * 50;
  const pulse = 0.85 + Math.sin(frame * 0.018) * 0.15;

  return (
    <AbsoluteFill
      style={{
        backgroundColor: BRAND.bgPure,
        overflow: 'hidden',
      }}
    >
      {/* 劇院級深邃頂部聚光 */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          background:
            'radial-gradient(ellipse 85% 60% at 50% -8%, #262930 0%, #0d0f12 46%, #000000 100%)',
        }}
      />

      {/* 第一道主建築斜射光柱（與光影建築紀實對角線角度一致） */}
      <div
        style={{
          position: 'absolute',
          top: '-35%',
          left: `calc(46% + ${beamShift1}px)`,
          width: '34%',
          height: '175%',
          transform: 'rotate(24deg)',
          background: `linear-gradient(90deg, transparent 0%, ${accentColor}1c 38%, rgba(255,248,232,0.085) 52%, ${accentColor}14 68%, transparent 100%)`,
          filter: 'blur(34px)',
          opacity: pulse,
        }}
      />

      {/* 第二道平行細建築窗格光影 */}
      <div
        style={{
          position: 'absolute',
          top: '-30%',
          left: `calc(18% + ${beamShift2}px)`,
          width: '14%',
          height: '165%',
          transform: 'rotate(24deg)',
          background: `linear-gradient(90deg, transparent 0%, rgba(255,255,255,0.05) 48%, ${accentColor}16 62%, transparent 100%)`,
          filter: 'blur(26px)',
          opacity: 0.78,
        }}
      />

      {/* 底部溫潤黃銅金屬反光暈 */}
      <div
        style={{
          position: 'absolute',
          left: '8%',
          right: '8%',
          bottom: '-22%',
          height: '44%',
          borderRadius: '50%',
          background: `radial-gradient(ellipse at center, ${accentColor}26 0%, ${accentColor}0c 45%, transparent 74%)`,
          filter: 'blur(52px)',
        }}
      />

      {/* 極微弱暗角（Cinema Vignette）讓視線鎖定中央主角 */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          background:
            'radial-gradient(ellipse 92% 88% at 50% 50%, transparent 56%, rgba(0, 0, 0, 0.62) 100%)',
          pointerEvents: 'none',
        }}
      />
    </AbsoluteFill>
  );
};
