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

interface Scene5AiMcpProps {
  locale: PromoLocale;
  isPortrait: boolean;
}

export const Scene5AiMcp: React.FC<Scene5AiMcpProps> = ({
  locale,
  isPortrait,
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  const phoneEnter = spring({ frame, fps, config: { damping: 15, stiffness: 95 } });

  const promptText = locale.aiMcp.userPrompt;
  const typedLen = Math.floor(
    interpolate(frame, [20, 110], [0, promptText.length], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    }),
  );
  const visiblePrompt = promptText.slice(0, typedLen);

  const toolCallSpring = spring({
    frame: frame - 115,
    fps,
    config: { damping: 17, stiffness: 150 },
  });

  const replySpring = spring({
    frame: frame - 155,
    fps,
    config: { damping: 17, stiffness: 140 },
  });

  // 3D 翻轉進場 + MCP 執行完成瞬間鏡頭推進確認同步結果
  const rotateY =
    interpolate(phoneEnter, [0, 1], [isPortrait ? -24 : -34, isPortrait ? -4 : -9]) +
    interpolate(frame, [155, 290], [0, 6], { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' });
  const zoom = interpolate(frame, [0, 150, 210, 300], [1.0, 1.02, 1.11, 1.14], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const phoneWidth = isPortrait ? 550 : 465;

  return (
    <AbsoluteFill
      style={{
        fontFamily: locale.fontFamily,
        display: 'flex',
        flexDirection: isPortrait ? 'column' : 'row',
        alignItems: 'center',
        justifyContent: isPortrait ? 'flex-start' : 'center',
        padding: isPortrait ? '70px 44px 28px' : '32px 76px',
        gap: isPortrait ? 22 : 68,
      }}
    >
      {/* Left / Top: Copy + Interactive AI -> MCP flow */}
      <div
        style={{
          flex: isPortrait ? '0 0 auto' : '1 1 50%',
          display: 'flex',
          flexDirection: 'column',
          alignItems: isPortrait ? 'center' : 'flex-start',
          gap: isPortrait ? 16 : 20,
          width: isPortrait ? '100%' : 'auto',
        }}
      >
        <KineticCaption
          eyebrow={locale.aiMcp.eyebrow}
          headline={locale.aiMcp.headline}
          subline={locale.aiMcp.subline}
          fontFamily={locale.fontFamily}
          isPortrait={isPortrait}
          accentColor={BRAND.goldLight}
        />

        <div
          style={{
            display: 'flex',
            flexDirection: 'column',
            gap: 11,
            width: '100%',
            maxWidth: isPortrait ? 940 : 660,
          }}
        >
          <div
            style={{
              padding: '15px 22px',
              borderRadius: 18,
              backgroundColor: BRAND.card,
              border: `1px solid ${BRAND.borderBright}`,
              color: BRAND.text,
              fontSize: isPortrait ? 23 : 22,
              fontWeight: 600,
              lineHeight: 1.45,
              minHeight: 72,
              boxShadow: '0 12px 32px rgba(0,0,0,0.42)',
            }}
          >
            {visiblePrompt}
            {frame >= 20 && frame < 118 && (
              <span style={{ color: BRAND.goldLight, marginLeft: 3 }}>▍</span>
            )}
          </div>

          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              padding: '11px 20px',
              borderRadius: 14,
              backgroundColor: BRAND.goldSoft,
              border: `1px solid ${BRAND.borderBright}`,
              fontFamily: locale.monoFontFamily,
              fontSize: isPortrait ? 18 : 18,
              color: BRAND.goldLight,
              opacity: toolCallSpring,
              transform: `translateY(${interpolate(toolCallSpring, [0, 1], [16, 0])}px)`,
            }}
          >
            <span>⚡ {locale.aiMcp.mcpTag}</span>
            <span style={{ color: BRAND.ok, fontWeight: 700 }}>200 OK</span>
          </div>

          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 14,
              padding: '13px 20px',
              borderRadius: 16,
              backgroundColor: BRAND.okSoft,
              border: `1px solid ${BRAND.ok}55`,
              color: BRAND.text,
              fontSize: isPortrait ? 21 : 20,
              fontWeight: 600,
              opacity: replySpring,
              transform: `translateY(${interpolate(replySpring, [0, 1], [16, 0])}px)`,
            }}
          >
            <span style={{ color: BRAND.ok, fontSize: 22, fontWeight: 900 }}>✓</span>
            <span>{locale.aiMcp.aiReply}</span>
          </div>
        </div>
      </div>

      {/* Right / Bottom: Enlarged 3D Phone showing synced alarms */}
      <div
        style={{
          flex: isPortrait ? '1 1 auto' : '0 0 auto',
          display: 'flex',
          alignItems: isPortrait ? 'flex-start' : 'center',
          justifyContent: 'center',
          opacity: phoneEnter,
          transform: `translateY(${interpolate(phoneEnter, [0, 1], [85, 0])}px)`,
        }}
      >
        <PhoneFrame3D
          src={getScreenshotSrc(locale.code, '08_theme_dark.png')}
          width={phoneWidth}
          rotateY={rotateY}
          rotateX={interpolate(phoneEnter, [0, 1], [10, 2])}
          zoom={zoom}
          zoomOrigin="50% 42%"
          glowColor={BRAND.gold}
        />
      </div>
    </AbsoluteFill>
  );
};
