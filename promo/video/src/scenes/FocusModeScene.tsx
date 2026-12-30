import React from 'react';
import { interpolate } from 'remotion';
import { GoldToggle } from '../components/AppComponents';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { useSceneLayout } from '../layout';
import { EASE, progress, useSceneTime } from '../motion';
import type { CameraKeyframe } from '../motion';
import { HeroPhoneTemplate } from '../templates';
import { TOKENS } from '../theme/tokens';

export const FocusModeScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const { timeSec, durationSec } = useSceneTime();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;
  const board = MAIN_STORYBOARD.focusMode;

  // Focus Mode toggle switches ON smoothly at 0.58s..1.16s
  const focusToggle = progress(timeSec, 0.58, 1.16, EASE.appleInOut);

  // Silent visual notification banner slides into a clean dedicated top zone at 2.10s..2.65s (global 22.1s)
  const bannerSlide = progress(timeSec, 2.1, 2.68, EASE.appleOut);

  // Dramatic Macro Close-Up on Focus Mode toggle (1.72x) -> Pan Up to Silent Banner -> Wide Calm Settle (1.02x)
  const cameraKeyframes: readonly CameraKeyframe[] = layout.isLandscape
    ? [
        { atSec: 0, zoom: 1.04, panX: 40, panY: 0, tiltY: 4.5, tiltX: 2.5 },
        { atSec: 0.95, zoom: 1.72, panX: 630, panY: 95, tiltY: -3.5, tiltX: 2.0, easing: EASE.appleInOut },
        { atSec: 2.0, zoom: 1.66, panX: 605, panY: 165, tiltY: -4.2, tiltX: 2.4, easing: EASE.cinematic },
        { atSec: 2.9, zoom: 1.32, panX: 290, panY: 110, tiltY: -1.8, tiltX: 1.2, easing: EASE.appleInOut },
        { atSec: durationSec - 0.35, zoom: 1.01, panX: 0, panY: 0, tiltY: -2.0, tiltX: 0, easing: EASE.appleInOut },
      ]
    : [
        { atSec: 0, zoom: 1.04, panX: 0, panY: 10, tiltY: 4.2, tiltX: 2.5 },
        { atSec: 0.95, zoom: 1.7, panX: -20, panY: -85, tiltY: -3.2, tiltX: 2.0, easing: EASE.appleInOut },
        { atSec: 2.0, zoom: 1.64, panX: 0, panY: 48, tiltY: -3.8, tiltX: 2.2, easing: EASE.cinematic },
        { atSec: 2.95, zoom: 1.36, panX: 0, panY: 36, tiltY: -1.5, tiltX: 1.0, easing: EASE.appleInOut },
        { atSec: durationSec - 0.35, zoom: 1.01, panX: 0, panY: 0, tiltY: -2.0, tiltX: 0, easing: EASE.appleInOut },
      ];

  return (
    <HeroPhoneTemplate
      headline={copy.focusMode.headline}
      sub={copy.focusMode.sub}
      phoneTheme="night"
      backdropVariant="dark"
      statusTime="10:30"
      enter={board.enter}
      exit={board.exit}
      cameraKeyframes={cameraKeyframes}
    >
      {/* Settings top header with back chevron (Settings is a subpage, not the Alarm bottom tab) */}
      <div
        style={{
          padding: `${Math.round(18 * scale)}px ${Math.round(24 * scale)}px ${Math.round(12 * scale)}px`,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(12 * scale) }}>
          <svg width={Math.round(22 * scale)} height={Math.round(22 * scale)} viewBox="0 0 24 24" fill="none">
            <path
              d="M15 18L9 12L15 6"
              stroke={TOKENS.dark.textSecondary}
              strokeWidth="2.2"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(28 * scale),
              fontWeight: 700,
              color: TOKENS.dark.textPrimary,
            }}
          >
            {copy.focusMode.pageTitle}
          </span>
        </div>

        <span
          style={{
            padding: `${Math.round(5 * scale)}px ${Math.round(12 * scale)}px`,
            borderRadius: 999,
            backgroundColor: focusToggle > 0.5 ? 'rgba(212, 175, 55, 0.16)' : 'rgba(255,255,255,0.06)',
            border: `1px solid ${focusToggle > 0.5 ? TOKENS.dark.cardBorder : TOKENS.dark.cardBorderMuted}`,
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(14 * scale),
            fontWeight: 600,
            color: focusToggle > 0.5 ? TOKENS.dark.goldLight : TOKENS.dark.textMuted,
          }}
        >
          {copy.focusMode.silentPill}
        </span>
      </div>

      {/* Main stacked body */}
      <div
        style={{
          padding: `0 ${Math.round(20 * scale)}px`,
          display: 'flex',
          flexDirection: 'column',
          gap: Math.round(16 * scale),
        }}
      >
        {/* Dedicated expanding notification slot so banner slides in cleanly without ghosting over header */}
        <div
          style={{
            overflow: 'hidden',
            maxHeight: Math.round(96 * scale * bannerSlide),
            opacity: bannerSlide,
            transform: `translate3d(0, ${interpolate(bannerSlide, [0, 1], [-22, 0]).toFixed(2)}px, 0)`,
          }}
        >
          <div
            style={{
              borderRadius: Math.round(16 * scale),
              padding: `${Math.round(13 * scale)}px ${Math.round(16 * scale)}px`,
              backgroundColor: 'rgba(18, 22, 31, 0.96)',
              border: `1.5px solid ${TOKENS.dark.goldMid}`,
              boxShadow: '0 10px 26px rgba(0,0,0,0.55)',
              display: 'flex',
              alignItems: 'center',
              gap: Math.round(12 * scale),
            }}
          >
            <div
              style={{
                width: Math.round(38 * scale),
                height: Math.round(38 * scale),
                borderRadius: '50%',
                backgroundColor: 'rgba(212, 175, 55, 0.16)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0,
              }}
            >
              <svg width={Math.round(19 * scale)} height={Math.round(19 * scale)} viewBox="0 0 24 24" fill="none">
                <path
                  d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"
                  stroke={TOKENS.dark.goldLight}
                  strokeWidth="2"
                  strokeLinecap="round"
                />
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
        </div>

        {/* Focus Mode settings card */}
        <div
          style={{
            borderRadius: Math.round(20 * scale),
            padding: `${Math.round(22 * scale)}px`,
            backgroundColor: TOKENS.dark.cardBg,
            border: `1.5px solid ${focusToggle > 0.5 ? TOKENS.dark.cardBorder : TOKENS.dark.cardBorderMuted}`,
            display: 'flex',
            flexDirection: 'column',
            gap: Math.round(16 * scale),
          }}
        >
          <div style={{ display: 'flex', alignItems: 'flex-start', justifyContent: 'space-between', gap: Math.round(10 * scale) }}>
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
                  fontSize: Math.round(14.2 * scale),
                  lineHeight: 1.5,
                  color: TOKENS.dark.textSecondary,
                }}
              >
                {copy.focusMode.cardDesc}
              </div>
            </div>
            <GoldToggle progress={focusToggle} theme="night" scale={scale * 0.94} />
          </div>

          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(15.5 * scale),
              fontWeight: 600,
              color: TOKENS.dark.goldLight,
              opacity: focusToggle,
            }}
          >
            {copy.focusMode.activeNotice}
          </div>

          <div style={{ height: 1, backgroundColor: 'rgba(255,255,255,0.08)' }} />

          <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(11 * scale) }}>
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(16 * scale),
                fontWeight: 600,
                color: TOKENS.dark.textSecondary,
              }}
            >
              {copy.focusMode.scheduleHeading}
            </span>

            <div
              style={{
                borderRadius: Math.round(14 * scale),
                padding: `${Math.round(15 * scale)}px ${Math.round(18 * scale)}px`,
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

        {/* Visual timeline bar */}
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
            <div
              style={{
                position: 'absolute',
                left: '14%',
                width: `${(70 * focusToggle).toFixed(2)}%`,
                top: 0,
                bottom: 0,
                borderRadius: 99,
                background: TOKENS.dark.goldHorizontal,
              }}
            />
          </div>
        </div>
      </div>
    </HeroPhoneTemplate>
  );
};
