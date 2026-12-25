import React from 'react';
import { AbsoluteFill, interpolate, useCurrentFrame } from 'remotion';
import { APPLE_EASE, PhoneFrame3D } from '../components/PhoneFrame3D';
import { getScreenshotSrc } from '../locales';
import { BRAND } from '../theme';
import { ReelsHeader } from './ReelsHeader';

const USER_PROMPT = '明天早上 7 點叫我，順便關掉健身鬧鐘';

/**
 * 00:12 – 00:16（240 frames）｜賣點 3：AI 一句話設鬧鐘（1.45x 局部特寫）
 * - 完全去除任何 JSON / Tool Call / 200 OK 工程字眼
 * - 聚焦極簡 AI 對話輸入 → 送出瞬間下方真實鬧鐘列表立刻自動新增並切換健身群組開關
 */
export const ReelsScene4AiVoice: React.FC = () => {
  const frame = useCurrentFrame();

  const enterP = interpolate(frame, [0, 20], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 對話輸入打字（frames 16 -> 84）
  const typedCount = Math.floor(
    interpolate(frame, [14, 84], [0, USER_PROMPT.length], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    }),
  );

  // 送出與即時生成鬧鐘瞬間（frame 98）
  const appliedP = interpolate(frame, [96, 126], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // 電影鏡頭推近至 1.38x 聚焦對話與自動更新的鬧鐘列表（文字 100% 不裁切）
  const zoomP = interpolate(frame, [88, 138], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const cameraScale = 1 + zoomP * 0.38;

  const toggleOffP = interpolate(frame, [118, 134], [1, 0], {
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
        gap: 44,
        fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
      }}
    >
      <ReelsHeader
        headline="一句話，幫你改好鬧鐘"
        subline="用說的就能新增、調整整組排程"
      />

      <div
        style={{
          opacity: enterP,
          transformOrigin: '50% 24%',
          transform: `translateY(${interpolate(enterP, [0, 1], [100, 0])}px) scale(${cameraScale})`,
        }}
      >
        <PhoneFrame3D
          src={getScreenshotSrc('zh-TW', '08_theme_dark.png')}
          width={680}
          rotateY={interpolate(enterP, [0, 1], [-16, 0])}
          zoom={1}
          glowColor={BRAND.goldLight}
        >
          {/* 疊加在手機畫面上的高質感 AI 對話與即時更新預覽層 */}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              background:
                'linear-gradient(180deg, rgba(10,11,14,0.86) 0%, rgba(10,11,14,0.72) 55%, rgba(10,11,14,0.35) 100%)',
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'flex-start',
              padding: '120px 34px 40px',
              gap: 22,
              zIndex: 8,
            }}
          >
            {/* 自然語言輸入氣泡 */}
            <div
              style={{
                alignSelf: 'flex-end',
                maxWidth: '90%',
                padding: '22px 26px',
                borderRadius: '24px 24px 6px 24px',
                background: `linear-gradient(135deg, ${BRAND.goldLight} 0%, ${BRAND.gold} 100%)`,
                color: '#14120c',
                fontSize: 28,
                fontWeight: 700,
                lineHeight: 1.4,
                boxShadow: `0 16px 36px rgba(0,0,0,0.45)`,
              }}
            >
              {USER_PROMPT.slice(0, typedCount)}
              {frame >= 14 && frame < 92 && <span style={{ opacity: 0.7 }}>▍</span>}
            </div>

            {/* 自動生成與切換結果卡片（純生活化 UI，零技術術語） */}
            {appliedP > 0.01 && (
              <div
                style={{
                  display: 'flex',
                  flexDirection: 'column',
                  gap: 16,
                  opacity: appliedP,
                  transform: `translateY(${interpolate(appliedP, [0, 1], [36, 0])}px)`,
                }}
              >
                {/* 新增的 07:00 鬧鐘卡片 */}
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '24px 26px',
                    borderRadius: 22,
                    backgroundColor: 'rgba(26, 29, 35, 0.96)',
                    border: `1.5px solid ${BRAND.gold}`,
                    boxShadow: `0 16px 40px rgba(0,0,0,0.6), 0 0 28px ${BRAND.gold}28`,
                  }}
                >
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                    <span
                      style={{
                        color: BRAND.goldLight,
                        fontSize: 20,
                        fontWeight: 700,
                      }}
                    >
                      ✓ 已自動新增
                    </span>
                    <div style={{ display: 'flex', alignItems: 'baseline', gap: 14 }}>
                      <span
                        style={{
                          fontFamily: '"JetBrains Mono", monospace',
                          color: '#ffffff',
                          fontSize: 44,
                          fontWeight: 800,
                        }}
                      >
                        07:00
                      </span>
                      <span style={{ color: '#e4e0d8', fontSize: 24, fontWeight: 600 }}>
                        明天早起
                      </span>
                    </div>
                  </div>
                  <div
                    style={{
                      width: 72,
                      height: 40,
                      borderRadius: 999,
                      backgroundColor: BRAND.gold,
                      padding: 4,
                      display: 'flex',
                      justifyContent: 'flex-end',
                      alignItems: 'center',
                    }}
                  >
                    <div
                      style={{
                        width: 32,
                        height: 32,
                        borderRadius: '50%',
                        backgroundColor: '#14120c',
                      }}
                    />
                  </div>
                </div>

                {/* 自動關閉的健身鬧鐘卡片 */}
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '22px 26px',
                    borderRadius: 22,
                    backgroundColor: 'rgba(22, 25, 30, 0.92)',
                    border: '1px solid rgba(255,255,255,0.12)',
                    opacity: 0.65 + 0.35 * toggleOffP,
                  }}
                >
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                    <span style={{ color: BRAND.muted, fontSize: 20, fontWeight: 600 }}>
                      健身課表（2 個鬧鐘）
                    </span>
                    <span style={{ color: '#a1a1a6', fontSize: 24, fontWeight: 700 }}>
                      {toggleOffP < 0.5 ? '已一鍵關閉' : '啟用中'}
                    </span>
                  </div>
                  <div
                    style={{
                      width: 72,
                      height: 40,
                      borderRadius: 999,
                      backgroundColor:
                        toggleOffP > 0.5 ? BRAND.gold : 'rgba(255,255,255,0.16)',
                      padding: 4,
                      display: 'flex',
                      alignItems: 'center',
                    }}
                  >
                    <div
                      style={{
                        width: 32,
                        height: 32,
                        borderRadius: '50%',
                        backgroundColor: '#ffffff',
                        transform: `translateX(${toggleOffP * 32}px)`,
                      }}
                    />
                  </div>
                </div>
              </div>
            )}
          </div>
        </PhoneFrame3D>
      </div>
    </AbsoluteFill>
  );
};
