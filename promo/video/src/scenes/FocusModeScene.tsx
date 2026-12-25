import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep } from '../components/GoldSweep';
import { Headline } from '../components/Headline';
import { PhoneFrame } from '../components/PhoneFrame';
import { AppBottomNav, GoldToggle } from '../components/AppComponents';

export const FocusModeScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;

  // Focus Mode toggle switches ON smoothly at frames 18..34
  const focusToggle = interpolate(frame, [18, 34], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.inOut(Easing.cubic),
  });

  // Silent visual notification banner slides in at frames 64..82
  const bannerSlide = interpolate(frame, [64, 80], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const phone = (
    <PhoneFrame
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme="night"
      statusTime="10:30"
    >
      {/* Floating silent visual alert banner (proving no sound, no vibrate, visual alert still shows) */}
      <div
        style={{
          position: 'absolute',
          top: Math.round(6 * scale),
          left: Math.round(16 * scale),
          right: Math.round(16 * scale),
          zIndex: 10,
          transform: `translateY(${interpolate(bannerSlide, [0, 1], [-120, 0])}px)`,
          opacity: bannerSlide,
          borderRadius: Math.round(16 * scale),
          padding: `${Math.round(11 * scale)}px ${Math.round(15 * scale)}px`,
          backgroundColor: 'rgba(18, 22, 31, 0.97)',
          border: `1.5px solid ${TOKENS.dark.goldMid}`,
          boxShadow: '0 14px 34px rgba(0,0,0,0.75)',
          display: 'flex',
          alignItems: 'center',
          gap: Math.round(12 * scale),
        }}
      >
        {/* Muted bell icon */}
        <div
          style={{
            width: Math.round(36 * scale),
            height: Math.round(36 * scale),
            borderRadius: '50%',
            backgroundColor: 'rgba(212, 175, 55, 0.16)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            flexShrink: 0,
          }}
        >
          <svg width={Math.round(19 * scale)} height={Math.round(19 * scale)} viewBox="0 0 24 24" fill="none">
            <path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9" stroke={TOKENS.dark.goldLight} strokeWidth="2" strokeLinecap="round" />
            <path d="M3 3L21 21" stroke={TOKENS.dark.goldMid} strokeWidth="2.2" strokeLinecap="round" />
          </svg>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(2 * scale) }}>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(17 * scale),
              fontWeight: 700,
              color: TOKENS.dark.textPrimary,
            }}
          >
            {copy.focusMode.visualBannerTitle}
          </span>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(14 * scale),
              color: TOKENS.dark.goldLight,
            }}
          >
            {copy.focusMode.visualBannerSub}
          </span>
        </div>
      </div>

      {/* Settings title (adds gentle spacing so banner sits cleanly above the Focus Mode card) */}
      <div
        style={{
          padding: `${Math.round(22 * scale)}px ${Math.round(24 * scale)}px ${Math.round(24 * scale)}px`,
          fontFamily: TOKENS.fonts.sans,
          fontSize: Math.round(30 * scale),
          fontWeight: 700,
          color: TOKENS.dark.textPrimary,
          opacity: interpolate(bannerSlide, [0, 0.5], [1, 0.15], { extrapolateRight: 'clamp' }),
        }}
      >
        {copy.focusMode.pageTitle}
      </div>

      {/* Reconstructed Focus Mode card matching 08_settings.png */}
      <div
        style={{
          padding: `0 ${Math.round(20 * scale)}px`,
          display: 'flex',
          flexDirection: 'column',
          gap: Math.round(18 * scale),
        }}
      >
        <div
          style={{
            borderRadius: Math.round(20 * scale),
            padding: `${Math.round(22 * scale)}px`,
            backgroundColor: TOKENS.dark.cardBg,
            border: `1.5px solid ${focusToggle > 0.5 ? TOKENS.dark.cardBorder : TOKENS.dark.cardBorderMuted}`,
            display: 'flex',
            flexDirection: 'column',
            gap: Math.round(18 * scale),
          }}
        >
          {/* Main description + switch */}
          <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: Math.round(14 * scale) }}>
            <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(8 * scale), flex: 1 }}>
              <div
                style={{
                  fontFamily: TOKENS.fonts.sans,
                  fontSize: Math.round(22 * scale),
                  fontWeight: 700,
                  color: TOKENS.dark.textPrimary,
                }}
              >
                {copy.focusMode.cardTitle}
              </div>
              <div
                style={{
                  fontFamily: TOKENS.fonts.sans,
                  fontSize: Math.round(16 * scale),
                  lineHeight: 1.48,
                  color: TOKENS.dark.textSecondary,
                }}
              >
                {copy.focusMode.cardDesc}
              </div>
            </div>
            <GoldToggle progress={focusToggle} theme="night" scale={scale} />
          </div>

          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(16 * scale),
              fontWeight: 600,
              color: TOKENS.dark.goldLight,
              opacity: focusToggle,
            }}
          >
            {copy.focusMode.activeNotice}
          </div>

          <div style={{ height: 1, backgroundColor: 'rgba(255,255,255,0.08)' }} />

          {/* Auto schedule row */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(12 * scale) }}>
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(17 * scale),
                fontWeight: 600,
                color: TOKENS.dark.textSecondary,
              }}
            >
              {copy.focusMode.scheduleHeading}
            </span>

            <div
              style={{
                borderRadius: Math.round(14 * scale),
                padding: `${Math.round(16 * scale)}px ${Math.round(18 * scale)}px`,
                backgroundColor: 'rgba(12, 15, 22, 0.72)',
                border: `1px solid ${TOKENS.dark.cardBorder}`,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
              }}
            >
              <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(4 * scale) }}>
                <span
                  style={{
                    fontFamily: TOKENS.fonts.digits,
                    fontSize: Math.round(28 * scale),
                    fontWeight: 600,
                    color: TOKENS.dark.textPrimary,
                    fontVariantNumeric: 'lining-nums tabular-nums',
                  }}
                >
                  {copy.focusMode.scheduleTime}
                </span>
                <span
                  style={{
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: Math.round(16 * scale),
                    color: TOKENS.dark.textSecondary,
                  }}
                >
                  {copy.focusMode.scheduleMeta}
                </span>
              </div>
              <GoldToggle progress={1} theme="night" scale={scale * 0.9} />
            </div>
          </div>
        </div>

        {/* Visual timeline proving alarms inside 08:00-16:00 become silent */}
        <div
          style={{
            borderRadius: Math.round(18 * scale),
            padding: `${Math.round(18 * scale)}px ${Math.round(20 * scale)}px`,
            backgroundColor: TOKENS.dark.cardBg,
            border: `1px solid ${TOKENS.dark.cardBorder}`,
            display: 'flex',
            flexDirection: 'column',
            gap: Math.round(14 * scale),
          }}
        >
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <span
              style={{
                fontFamily: TOKENS.fonts.digits,
                fontSize: Math.round(17 * scale),
                color: TOKENS.dark.textSecondary,
              }}
            >
              07:00
            </span>
            <span
              style={{
                padding: `${Math.round(4 * scale)}px ${Math.round(12 * scale)}px`,
                borderRadius: 999,
                backgroundColor: 'rgba(212, 175, 55, 0.16)',
                color: TOKENS.dark.goldLight,
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(15 * scale),
                fontWeight: 700,
              }}
            >
              {copy.focusMode.silentPill}
            </span>
            <span
              style={{
                fontFamily: TOKENS.fonts.digits,
                fontSize: Math.round(17 * scale),
                color: TOKENS.dark.textSecondary,
              }}
            >
              18:00
            </span>
          </div>

          <div
            style={{
              position: 'relative',
              height: Math.round(14 * scale),
              borderRadius: 99,
              backgroundColor: 'rgba(255,255,255,0.08)',
              overflow: 'hidden',
            }}
          >
            {/* Shaded 08:00 - 16:00 focus bar */}
            <div
              style={{
                position: 'absolute',
                left: '14%',
                width: `${70 * focusToggle}%`,
                top: 0,
                bottom: 0,
                borderRadius: 99,
                background: TOKENS.dark.goldHorizontal,
              }}
            />
          </div>
        </div>
      </div>

      <AppBottomNav activeTab="alarms" labels={copy.nav} theme="night" scale={scale} />
    </PhoneFrame>
  );

  return (
    <AbsoluteFill>
      <Backdrop variant="dark" />

      {layout.isLandscape ? (
        <AbsoluteFill
          style={{
            padding: `${layout.padY}px ${layout.padX}px`,
            display: 'flex',
            flexDirection: 'row',
            alignItems: 'center',
            justifyContent: 'center',
            gap: 96,
          }}
        >
          {phone}
          <div style={{ flex: 1, maxWidth: 820 }}>
            <Headline
              title={copy.focusMode.headline}
              sub={copy.focusMode.sub}
              align="left"
              variant="dark"
              titleSize={layout.headlineSize}
              subSize={layout.subSize}
            />
          </div>
        </AbsoluteFill>
      ) : (
        <AbsoluteFill
          style={{
            padding: `${layout.padY}px ${layout.padX}px 88px`,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <Headline
            title={copy.focusMode.headline}
            sub={copy.focusMode.sub}
            align="center"
            variant="dark"
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
          />
          {phone}
        </AbsoluteFill>
      )}

      <GoldSweep variant="dark" />
    </AbsoluteFill>
  );
};
