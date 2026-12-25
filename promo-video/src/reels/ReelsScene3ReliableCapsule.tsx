import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { APPLE_EASE, PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import { BRAND } from '../theme';
import { ReelsHeader } from './ReelsHeader';

/**
 * 00:08 – 00:12（240 frames）｜賣點 2：穩定準時＋頂部即時動態膠囊
 * - 使用同一支窄邊框手機模型
 * - 鏡頭平滑放大至 1.44x 聚焦手機頂部區域
 * - 頂部前鏡頭挖孔平滑展開為軟體「即時動態膠囊」，顯示下一個鬧鐘倒數與準時狀態
 */
export const ReelsScene3ReliableCapsule: React.FC = () => {
  const frame = useCurrentFrame();

  const enterP = interpolate(frame, [0, 22], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 靈動島／即時動態膠囊平滑展開 (28-64f) -> 停留展示 -> 收合 (196-226f)
  const expandP = interpolate(frame, [26, 62], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const collapseP = interpolate(frame, [198, 228], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const capsuleProgress = Math.max(0, expandP - collapseP);

  // 聚焦頂部靈動島膠囊的 1.4x 電影鏡頭推近（螢幕內文字 100% 完整不裁切）
  const zoomP = interpolate(frame, [22, 74], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const cameraScale = 1 + zoomP * 0.36;

  // 真實秒數倒數動畫（01:46:20 -> 01:46:17）
  const elapsedSec = Math.floor(frame / 60);
  const sec = String(20 - elapsedSec).padStart(2, '0');

  return (
    <AbsoluteFill
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'flex-start',
        paddingTop: 120,
        gap: 48,
      }}
    >
      <ReelsHeader
        headline="不漏響，才是好鬧鐘"
        subline="重開機、省電模式照樣準時響"
      />

      <div
        style={{
          opacity: enterP,
          transformOrigin: '50% 6%',
          transform: `translateY(${interpolate(enterP, [0, 1], [100, 0])}px) scale(${cameraScale})`,
        }}
      >
        <PhoneFrame3D
          src={getScreenshotSrc('zh-TW', '04_reliability_card.png')}
          width={680}
          rotateY={interpolate(enterP, [0, 1], [16, 0])}
          zoom={1}
          glowColor={BRAND.ok}
          liveCapsule={{
            expandProgress: capsuleProgress,
            leftLabel: '07:00 早起出門',
            subLabel: '準時防護已就緒',
            rightTime: `01:46:${sec}`,
          }}
        />
      </div>
    </AbsoluteFill>
  );
};
