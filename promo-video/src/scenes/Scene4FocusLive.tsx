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

interface Scene4FocusLiveProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

/**
 * 專注／會議模式 + 計時器與 Android 16 即時動態（360f = 6s）
 * 放大雙機滿版呈現 + 流暢 3D 前後景交換推鏡
 */
export const Scene4FocusLive: React.FC<Scene4FocusLiveProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const enter = spring({ frame, fps, config: { damping: 16, stiffness: 100 } });
  const swap = spring({
    frame: frame - 172,
    fps,
    config: { damping: 15, stiffness: 100 },
  });

  const phoneWidth = isPortrait ? 520 : 410;
  const shift = isPortrait ? 150 : 155;

  const leftX = interpolate(swap, [0, 1], [-shift * 0.35, -shift * 1.05]);
  const leftScale = interpolate(swap, [0, 1], [1.04, 0.86]);
  const leftOpacity = interpolate(swap, [0, 1], [1, 0.45]);
  const leftRotY = interpolate(swap, [0, 1], [8, 22]);

  const rightX = interpolate(swap, [0, 1], [shift * 1.05, shift * 0.3]);
  const rightScale = interpolate(swap, [0, 1], [0.86, 1.06]);
  const rightOpacity = interpolate(swap, [0, 1], [0.45, 1]);
  const rightRotY = interpolate(swap, [0, 1], [-22, -6]);

  const showingLive = frame >= 176;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: isPortrait ? 'column' : 'row',
        alignItems: 'center',
        justifyContent: isPortrait ? 'flex-start' : 'center',
        padding: isPortrait ? '74px 44px 28px' : '32px 68px',
        gap: isPortrait ? 24 : 56,
      }}
    >
      {/* Copy column */}
      <div
        style={{
          flex: isPortrait ? '0 0 auto' : '1 1 44%',
          display: 'flex',
          flexDirection: 'column',
          alignItems: isPortrait ? 'center' : 'flex-start',
          gap: 20,
        }}
      >
        <KineticCaption
          eyebrow={locale.focusLive.eyebrow}
          headline={locale.focusLive.headline}
          subline={locale.focusLive.subline}
          fontFamily={locale.fontFamily}
          isPortrait={isPortrait}
          accentColor={BRAND.goldLight}
        />

        <div
          style={{
            display: 'flex',
            gap: 12,
            flexWrap: 'wrap',
            justifyContent: isPortrait ? 'center' : 'flex-start',
          }}
        >
          <div
            style={{
              padding: '11px 20px',
              borderRadius: 14,
              fontSize: isPortrait ? 21 : 19,
              fontWeight: 700,
              backgroundColor: !showingLive ? BRAND.goldSoft : BRAND.card,
              border: `1px solid ${!showingLive ? BRAND.gold : BRAND.border}`,
              color: !showingLive ? BRAND.goldLight : BRAND.muted,
            }}
          >
            {locale.focusLive.pillMeeting}
          </div>
          <div
            style={{
              padding: '11px 20px',
              borderRadius: 14,
              fontSize: isPortrait ? 21 : 19,
              fontWeight: 700,
              backgroundColor: showingLive ? BRAND.goldSoft : BRAND.card,
              border: `1px solid ${showingLive ? BRAND.gold : BRAND.border}`,
              color: showingLive ? BRAND.goldLight : BRAND.muted,
            }}
          >
            {locale.focusLive.pillLive}
          </div>
        </div>
      </div>

      {/* Dual enlarged overlapping 3D phones */}
      <div
        style={{
          position: 'relative',
          flex: isPortrait ? '1 1 auto' : '0 0 680px',
          width: isPortrait ? '100%' : 680,
          height: isPortrait ? 1140 : 900,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          opacity: enter,
          transform: `translateY(${interpolate(enter, [0, 1], [85, 0])}px)`,
        }}
      >
        <div
          style={{
            position: 'absolute',
            transform: `translateX(${leftX}px) scale(${leftScale})`,
            opacity: leftOpacity,
            zIndex: showingLive ? 1 : 3,
          }}
        >
          <PhoneFrame3D
            src={getScreenshotSrc(locale.code, '05_meeting_mode.png')}
            width={phoneWidth}
            rotateY={leftRotY}
            rotateX={3}
            zoom={interpolate(frame, [0, 175], [1.0, 1.07], {
              extrapolateLeft: 'clamp',
              extrapolateRight: 'clamp',
            })}
            glowColor={BRAND.gold}
          />
        </div>

        <div
          style={{
            position: 'absolute',
            transform: `translateX(${rightX}px) scale(${rightScale})`,
            opacity: rightOpacity,
            zIndex: showingLive ? 3 : 1,
          }}
        >
          <PhoneFrame3D
            src={getScreenshotSrc(locale.code, '06_timer_live_update.png')}
            width={phoneWidth}
            rotateY={rightRotY}
            rotateX={3}
            zoom={interpolate(frame, [175, 360], [1.0, 1.09], {
              extrapolateLeft: 'clamp',
              extrapolateRight: 'clamp',
            })}
            glowColor={BRAND.goldLight}
          />
        </div>
      </div>
    </AbsoluteFill>
  );
};
