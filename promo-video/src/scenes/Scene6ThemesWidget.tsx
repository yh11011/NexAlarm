import React from 'react';
import {
  AbsoluteFill,
  Img,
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

interface Scene6ThemesWidgetProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

export const Scene6ThemesWidget: React.FC<Scene6ThemesWidgetProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const s1 = spring({ frame: frame - 2, fps, config: { damping: 15, stiffness: 105 } });
  const s2 = spring({ frame: frame - 14, fps, config: { damping: 15, stiffness: 100 } });
  const s3 = spring({ frame: frame - 24, fps, config: { damping: 15, stiffness: 100 } });
  const widgetSpring = spring({
    frame: frame - 115,
    fps,
    config: { damping: 15, stiffness: 120 },
  });

  // 整體緩慢推近，呈現電影感三機扇形展開
  const stageScale = interpolate(frame, [0, 300], [0.97, 1.06], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const phoneWidth = isPortrait ? 390 : 350;
  const fanSpread = isPortrait ? 310 : 395;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'space-between',
        padding: isPortrait ? '74px 40px 52px' : '38px 72px 40px',
      }}
    >
      <KineticCaption
        eyebrow={locale.themesWidget.eyebrow}
        headline={locale.themesWidget.headline}
        subline={locale.themesWidget.subline}
        fontFamily={locale.fontFamily}
        isPortrait={isPortrait}
        align="center"
        accentColor={BRAND.gold}
      />

      {/* Enlarged 3-phone fanned theme pack showcase */}
      <div
        style={{
          position: 'relative',
          flex: 1,
          width: '100%',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          transform: `scale(${stageScale})`,
        }}
      >
        {/* Left theme phone */}
        <div
          style={{
            position: 'absolute',
            transform: `translateX(${interpolate(s2, [0, 1], [0, -fanSpread])}px) translateY(34px) rotate(-9deg) scale(0.88)`,
            opacity: s2,
            zIndex: 1,
          }}
        >
          <PhoneFrame3D
            src={getScreenshotSrc(locale.code, '09_theme_alt1.png')}
            width={phoneWidth}
            rotateY={14}
            glowColor="#e8a598"
          />
        </div>

        {/* Right theme phone */}
        <div
          style={{
            position: 'absolute',
            transform: `translateX(${interpolate(s3, [0, 1], [0, fanSpread])}px) translateY(34px) rotate(9deg) scale(0.88)`,
            opacity: s3,
            zIndex: 1,
          }}
        >
          <PhoneFrame3D
            src={getScreenshotSrc(locale.code, '10_theme_alt2.png')}
            width={phoneWidth}
            rotateY={-14}
            glowColor="#93c5fd"
          />
        </div>

        {/* Center hero Architectural Monograph phone */}
        <div
          style={{
            position: 'relative',
            transform: `translateY(${interpolate(s1, [0, 1], [85, 0])}px)`,
            opacity: s1,
            zIndex: 3,
          }}
        >
          <PhoneFrame3D
            src={getScreenshotSrc(locale.code, '08_theme_dark.png')}
            width={phoneWidth + 38}
            rotateX={interpolate(s1, [0, 1], [12, 0])}
            glowColor={BRAND.gold}
          />
        </div>

        {/* Floating desktop clock widget card */}
        <div
          style={{
            position: 'absolute',
            bottom: isPortrait ? 18 : 6,
            right: isPortrait ? 18 : 48,
            zIndex: 6,
            display: 'flex',
            flexDirection: 'column',
            gap: 8,
            padding: 12,
            borderRadius: 22,
            backgroundColor: BRAND.card,
            border: `1px solid ${BRAND.borderBright}`,
            boxShadow: '0 24px 60px rgba(0,0,0,0.82)',
            opacity: widgetSpring,
            transform: `translateY(${interpolate(widgetSpring, [0, 1], [40, 0])}px) scale(${interpolate(widgetSpring, [0, 1], [0.9, 1])})`,
          }}
        >
          <div
            style={{
              fontSize: 16,
              fontWeight: 700,
              color: BRAND.goldLight,
              paddingLeft: 6,
            }}
          >
            {locale.themesWidget.widgetChip}
          </div>
          <div
            style={{
              width: isPortrait ? 290 : 310,
              height: isPortrait ? 160 : 170,
              borderRadius: 14,
              overflow: 'hidden',
              border: `1px solid ${BRAND.border}`,
            }}
          >
            <Img
              src={getScreenshotSrc(locale.code, '11_home_widget.png')}
              style={{
                width: '100%',
                height: '100%',
                objectFit: 'cover',
                objectPosition: 'center 46%',
              }}
            />
          </div>
        </div>
      </div>
    </AbsoluteFill>
  );
};
