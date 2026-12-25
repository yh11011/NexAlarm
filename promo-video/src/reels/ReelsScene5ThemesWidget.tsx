import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { APPLE_EASE, PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import { BRAND } from '../theme';
import { ReelsHeader } from './ReelsHeader';

/**
 * 00:16 – 00:19（180 frames）｜賣點 4：多套風格主題快切 ＋ 高對比桌面時鐘小工具
 * - 全程保持同一款窄邊框 Android 手機外框
 * - 0-110f：在同支手機內俐落快切 3 套質感主題（光影建築紀實 → 橘貓肉球日記 → 破曉雲海）
 * - 110-180f：浮現高對比、高亮度、清晰邊框的「桌面時鐘小工具」卡片
 */
export const ReelsScene5ThemesWidget: React.FC = () => {
  const frame = useCurrentFrame();

  const enterP = interpolate(frame, [0, 18], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 快切三套主題：0-38f 光影建築紀實, 38-78f 橘貓肉球日記, 78-180f 破曉雲海 -> 光影建築紀實
  const mix1 = interpolate(frame, [34, 44], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const mix2 = interpolate(frame, [74, 84], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const mix3 = interpolate(frame, [112, 122], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  let primarySrc = getScreenshotSrc('zh-TW', '08_theme_dark.png');
  let secondarySrc: string | undefined = getScreenshotSrc('zh-TW', '09_theme_alt1.png');
  let secondaryOpacity = mix1;

  if (frame >= 74 && frame < 112) {
    primarySrc = getScreenshotSrc('zh-TW', '09_theme_alt1.png');
    secondarySrc = getScreenshotSrc('zh-TW', '10_theme_alt2.png');
    secondaryOpacity = mix2;
  } else if (frame >= 112) {
    primarySrc = getScreenshotSrc('zh-TW', '10_theme_alt2.png');
    secondarySrc = getScreenshotSrc('zh-TW', '08_theme_dark.png');
    secondaryOpacity = mix3;
  }

  // 高對比桌面時鐘小工具進場（frames 102 -> 128）
  const widgetP = interpolate(frame, [102, 128], [0, 1], {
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
        justifyContent: 'flex-start',
        paddingTop: 120,
        gap: 48,
        fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
      }}
    >
      <ReelsHeader
        headline="你的鬧鐘，換上你的風格"
        subline="多款質感主題 × 桌面時鐘小工具"
      />

      <div
        style={{
          position: 'relative',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          opacity: enterP,
          transform: `translateY(${interpolate(enterP, [0, 1], [90, 0])}px)`,
        }}
      >
        <PhoneFrame3D
          src={primarySrc}
          secondarySrc={secondarySrc}
          secondaryOpacity={secondaryOpacity}
          width={680}
          zoom={interpolate(frame, [0, 180], [1.0, 1.07], {
            easing: APPLE_EASE,
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
          })}
          glowColor={BRAND.gold}
        />

        {/* 高對比、清晰發光邊框的桌面時鐘小工具特寫卡片 */}
        {widgetP > 0.01 && (
          <div
            style={{
              position: 'absolute',
              bottom: 300,
              left: '50%',
              width: 780,
              transform: `translateX(-50%) translateY(${interpolate(widgetP, [0, 1], [65, 0])}px) scale(${interpolate(widgetP, [0, 1], [0.9, 1])})`,
              opacity: widgetP,
              padding: '32px 38px',
              borderRadius: 34,
              background:
                'linear-gradient(145deg, rgba(30, 34, 42, 0.96) 0%, rgba(16, 18, 23, 0.98) 100%)',
              border: `2px solid ${BRAND.goldLight}`,
              boxShadow: [
                '0 32px 80px rgba(0, 0, 0, 0.92)',
                `0 0 55px ${BRAND.gold}44`,
                'inset 0 1px 2px rgba(255, 255, 255, 0.35)',
              ].join(', '),
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              zIndex: 20,
            }}
          >
            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
              <span
                style={{
                  color: BRAND.goldLight,
                  fontSize: 22,
                  fontWeight: 700,
                  letterSpacing: '0.06em',
                }}
              >
                桌面時鐘小工具 · 下一個鬧鐘
              </span>
              <span
                style={{
                  fontFamily: '"JetBrains Mono", monospace',
                  color: '#ffffff',
                  fontSize: 82,
                  fontWeight: 800,
                  lineHeight: 1.05,
                  textShadow: '0 4px 24px rgba(255, 255, 255, 0.25)',
                }}
              >
                07:00
              </span>
              <span
                style={{
                  color: '#e5e2dc',
                  fontSize: 26,
                  fontWeight: 600,
                }}
              >
                早起出門 · 1 小時 47 分鐘後
              </span>
            </div>

            <div
              style={{
                padding: '14px 22px',
                borderRadius: 20,
                backgroundColor: BRAND.goldSoft,
                border: `1.5px solid ${BRAND.gold}`,
                color: BRAND.goldLight,
                fontSize: 24,
                fontWeight: 800,
                textAlign: 'center',
                lineHeight: 1.3,
              }}
            >
              <div>工作日</div>
              <div style={{ fontSize: 19, color: '#ffffff', opacity: 0.9 }}>
                3 個已啟用
              </div>
            </div>
          </div>
        )}
      </div>
    </AbsoluteFill>
  );
};
