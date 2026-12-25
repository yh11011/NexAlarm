import React from 'react';
import {
  AbsoluteFill,
  interpolate,
  spring,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { AnimatedCursor } from '../components/AnimatedCursor';
import { KineticCaption } from '../components/KineticCaption';
import { PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import type { PromoLocale } from '../locales/types';
import { BRAND } from '../theme';

interface Scene2FoldersHeroProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

/**
 * Hero 場次（480 frames = 8 秒）— Apple Pro 鏡頭語言版：
 * - 0-50f：3D 大角度翻轉旋正進場（-34deg -> -8deg）
 * - 150-230f：動態手指點擊黃銅總開關 ＋ 鏡頭推近特寫（zoom 1.0 -> 1.15）
 * - 316-480f：切入群組明細並緩慢橫移旋正
 */
export const Scene2FoldersHero: React.FC<Scene2FoldersHeroProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enter = spring({ frame, fps, config: { damping: 16, stiffness: 95 } });

  const toggledMix = interpolate(frame, [162, 178], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const detailMix = interpolate(frame, [316, 336], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const isToggled = frame >= 165 && frame < 322;

  const primarySrc =
    frame < 316
      ? getScreenshotSrc(locale.code, '01_folders_overview.png')
      : getScreenshotSrc(locale.code, '02_folders_toggled.png');

  const secondarySrc =
    frame < 316
      ? getScreenshotSrc(locale.code, '02_folders_toggled.png')
      : getScreenshotSrc(locale.code, '03_folder_detail.png');

  const secondaryOpacity = frame < 316 ? toggledMix : detailMix;

  // Apple 3D 翻轉進場 + 全程動態微調角度
  const enterRotY = interpolate(enter, [0, 1], [isPortrait ? -24 : -34, isPortrait ? -4 : -9]);
  const driftRotY = interpolate(frame, [60, 220, 360, 480], [0, 7, 2, 6], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const phoneRotateY = enterRotY + driftRotY;
  const phoneRotateX = interpolate(enter, [0, 1], [12, isPortrait ? 2 : 3]);

  // 點擊瞬間特寫推鏡（Camera Zoom）
  const zoom = interpolate(
    frame,
    [0, 130, 185, 295, 345, 480],
    [1.0, 1.02, 1.09, 1.07, 1.01, 1.06],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );

  // 放大手機比例、減少外圍留白
  const phoneWidth = isPortrait ? 640 : 475;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: isPortrait ? 'column' : 'row',
        alignItems: 'center',
        justifyContent: isPortrait ? 'flex-start' : 'center',
        padding: isPortrait ? '74px 44px 28px' : '32px 76px',
        gap: isPortrait ? 28 : 72,
      }}
    >
      {/* Left / Top copy column */}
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
          eyebrow={locale.folders.eyebrow}
          headline={locale.folders.headline}
          subline={locale.folders.subline}
          fontFamily={locale.fontFamily}
          isPortrait={isPortrait}
        />

        {/* Group chips row */}
        <div
          style={{
            display: 'flex',
            flexWrap: 'wrap',
            justifyContent: isPortrait ? 'center' : 'flex-start',
            gap: 10,
          }}
        >
          {locale.folders.groupChips.map((chip, idx) => {
            const chipSpring = spring({
              frame: frame - 22 - idx * 6,
              fps,
              config: { damping: 18, stiffness: 150 },
            });
            const isActiveChip = idx === 0;
            const chipColor =
              isActiveChip && isToggled ? BRAND.muted : BRAND.gold;

            return (
              <div
                key={chip}
                style={{
                  display: 'inline-flex',
                  alignItems: 'center',
                  gap: 9,
                  padding: isPortrait ? '9px 18px' : '10px 20px',
                  borderRadius: 14,
                  backgroundColor: isActiveChip
                    ? `${chipColor}22`
                    : BRAND.card,
                  border: `1px solid ${isActiveChip ? chipColor : BRAND.border}`,
                  color: isActiveChip ? BRAND.text : BRAND.muted,
                  fontSize: isPortrait ? 21 : 19,
                  fontWeight: 700,
                  opacity: chipSpring,
                  transform: `translateY(${interpolate(chipSpring, [0, 1], [14, 0])}px)`,
                }}
              >
                <span
                  style={{
                    width: 9,
                    height: 9,
                    borderRadius: '50%',
                    backgroundColor:
                      isActiveChip && isToggled ? BRAND.dim : BRAND.ok,
                  }}
                />
                {chip}
              </div>
            );
          })}
        </div>

        {/* Live state pill */}
        <div
          style={{
            display: 'inline-flex',
            alignItems: 'center',
            gap: 10,
            padding: '10px 20px',
            borderRadius: 14,
            backgroundColor: isToggled ? BRAND.goldSoft : BRAND.okSoft,
            border: `1px solid ${isToggled ? BRAND.gold : BRAND.ok}66`,
            color: isToggled ? BRAND.goldLight : BRAND.ok,
            fontSize: isPortrait ? 22 : 20,
            fontWeight: 700,
            opacity: interpolate(frame, [38, 54], [0, 1], {
              extrapolateLeft: 'clamp',
              extrapolateRight: 'clamp',
            }),
          }}
        >
          <span>●</span>
          <span>
            {isToggled ? locale.folders.stateAfter : locale.folders.stateBefore}
          </span>
        </div>
      </div>

      {/* Right / Bottom enlarged 3D Phone */}
      <div
        style={{
          flex: isPortrait ? '1 1 auto' : '0 0 auto',
          display: 'flex',
          alignItems: isPortrait ? 'flex-start' : 'center',
          justifyContent: 'center',
          marginTop: isPortrait ? 6 : 0,
          opacity: enter,
          transform: `translateY(${interpolate(enter, [0, 1], [95, 0])}px)`,
        }}
      >
        <PhoneFrame3D
          src={primarySrc}
          secondarySrc={secondarySrc}
          secondaryOpacity={secondaryOpacity}
          width={phoneWidth}
          rotateY={phoneRotateY}
          rotateX={phoneRotateX}
          zoom={zoom}
          zoomOrigin="50% 24%"
          glowColor={isToggled ? BRAND.goldLight : BRAND.gold}
        >
          <AnimatedCursor
            targetX={74}
            targetY={22}
            tapFrame={165}
            enterFrame={125}
          />
        </PhoneFrame3D>
      </div>
    </AbsoluteFill>
  );
};
