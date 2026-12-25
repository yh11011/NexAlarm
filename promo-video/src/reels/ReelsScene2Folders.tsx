import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { AnimatedCursor } from '../components/AnimatedCursor';
import { APPLE_EASE, PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import { BRAND } from '../theme';
import { ReelsHeader } from './ReelsHeader';

/**
 * 00:03 – 00:08（300 frames）｜賣點 1：排程群組資料夾（1.55x 局部特寫）
 * 0-70f：統一窄邊框手機 3D 旋正進場
 * 70-210f：鏡頭平滑放大至 1.55x 聚焦「健身課表／工作日」資料夾卡片，手指一鍵切換整組開關
 * 210-300f：平滑切換至群組明細（03_folder_detail.png）
 */
export const ReelsScene2Folders: React.FC = () => {
  const frame = useCurrentFrame();

  const enterP = interpolate(frame, [0, 24], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 電影鏡頭推近至 1.42x 聚焦群組卡片與開關（整支手機同步推近，螢幕文字 100% 不裁切）
  const zoomInP = interpolate(frame, [42, 92], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const zoomBackP = interpolate(frame, [205, 240], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const cameraScale = 1 + zoomInP * 0.42 - zoomBackP * 0.24;

  // 開關切換瞬間（frame 118）
  const toggleMix = interpolate(frame, [116, 128], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 切入群組內明細（frame 214）
  const detailMix = interpolate(frame, [212, 228], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const primarySrc =
    frame < 212
      ? getScreenshotSrc('zh-TW', '01_folders_overview.png')
      : getScreenshotSrc('zh-TW', '02_folders_toggled.png');

  const secondarySrc =
    frame < 212
      ? getScreenshotSrc('zh-TW', '02_folders_toggled.png')
      : getScreenshotSrc('zh-TW', '03_folder_detail.png');

  const secondaryOpacity = frame < 212 ? toggleMix : detailMix;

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
        headline="整組鬧鐘，一鍵開關"
        subline="上班、健身、休假，分類管理不混亂"
      />

      <div
        style={{
          opacity: enterP,
          transformOrigin: '54% 22%',
          transform: `translateY(${interpolate(enterP, [0, 1], [110, 0])}px) scale(${cameraScale})`,
        }}
      >
        <PhoneFrame3D
          src={primarySrc}
          secondarySrc={secondarySrc}
          secondaryOpacity={secondaryOpacity}
          width={680}
          rotateY={interpolate(enterP, [0, 1], [-18, 0])}
          rotateX={interpolate(enterP, [0, 1], [8, 0])}
          zoom={1}
          glowColor={BRAND.gold}
        >
          <AnimatedCursor
            targetX={74}
            targetY={22}
            tapFrame={118}
            enterFrame={86}
          />
        </PhoneFrame3D>
      </div>
    </AbsoluteFill>
  );
};
