import React from 'react';
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep } from '../components/GoldSweep';
import { Headline } from '../components/Headline';
import { PhoneFrame } from '../components/PhoneFrame';
import { AppBottomNav, SetCard } from '../components/AppComponents';

export const GroupsIntroScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;

  // Phone entrance
  const phoneIn = spring({ frame, fps, config: { damping: 16, stiffness: 120 } });

  // One-tap toggle animation on "平日作息" at frame 42 (1.4s in)
  const toggleOn = interpolate(frame, [42, 54], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.inOut(Easing.cubic),
  });

  // Tap ripple ring right on the toggle at frame 38..56
  const rippleProgress = interpolate(frame, [38, 56], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const rippleOpacity = interpolate(rippleProgress, [0, 0.25, 1], [0, 0.9, 0]);

  // Sub-alarms strip expands cleanly when the set turns on (frames 54..72)
  const expand = interpolate(frame, [54, 72], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const phone = (
    <div
      style={{
        transform: `translateY(${interpolate(phoneIn, [0, 1], [48, 0])}px) scale(${interpolate(phoneIn, [0, 1], [0.95, 1])})`,
        opacity: phoneIn,
      }}
    >
      <PhoneFrame
        width={layout.phoneWidth}
        height={layout.phoneHeight}
        theme="night"
        statusTime={copy.statusTime}
      >
        {/* App top bar */}
        <div
          style={{
            padding: `${Math.round(20 * scale)}px ${Math.round(24 * scale)}px ${Math.round(14 * scale)}px`,
            display: 'flex',
            alignItems: 'center',
            gap: Math.round(16 * scale),
          }}
        >
          {/* Hamburger icon */}
          <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(5 * scale) }}>
            {[0, 1, 2].map((i) => (
              <div
                key={i}
                style={{
                  width: Math.round(22 * scale),
                  height: Math.round(2.5 * scale),
                  borderRadius: 2,
                  backgroundColor: TOKENS.dark.textPrimary,
                }}
              />
            ))}
          </div>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(30 * scale),
              fontWeight: 700,
              color: TOKENS.dark.textPrimary,
            }}
          >
            {copy.groupsIntro.pageTitle}
          </span>
        </div>

        {/* Section sublabel */}
        <div
          style={{
            padding: `${Math.round(4 * scale)}px ${Math.round(24 * scale)}px ${Math.round(12 * scale)}px`,
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(17 * scale),
            color: TOKENS.dark.textSecondary,
          }}
        >
          {copy.groupsIntro.pageTitle}
        </div>

        {/* Set Cards */}
        <div
          style={{
            padding: `0 ${Math.round(20 * scale)}px`,
            display: 'flex',
            flexDirection: 'column',
            gap: Math.round(16 * scale),
          }}
        >
          {/* Primary highlighted set card with tap ripple */}
          <div style={{ position: 'relative' }}>
            <SetCard
              name={copy.groupsIntro.weekdaySetName}
              meta={copy.groupsIntro.weekdaySetMeta}
              icon="briefcase"
              toggleProgress={toggleOn}
              highlight={toggleOn > 0.4}
              scale={scale}
            />

            {/* Golden tap ripple positioned over toggle */}
            {rippleOpacity > 0.01 && (
              <div
                style={{
                  position: 'absolute',
                  right: Math.round(36 * scale),
                  top: '50%',
                  width: Math.round(74 * scale),
                  height: Math.round(74 * scale),
                  marginTop: -Math.round(37 * scale),
                  borderRadius: '50%',
                  border: `3px solid ${TOKENS.dark.goldLight}`,
                  transform: `scale(${interpolate(rippleProgress, [0, 1], [0.45, 1.55])})`,
                  opacity: rippleOpacity,
                  pointerEvents: 'none',
                }}
              />
            )}
          </div>

          {/* Synchronized alarm chips lighting up together */}
          <div
            style={{
              overflow: 'hidden',
              maxHeight: Math.round(110 * scale * expand),
              opacity: expand,
              transform: `translateY(${interpolate(expand, [0, 1], [-8, 0])}px)`,
              display: 'grid',
              gridTemplateColumns: 'repeat(3, 1fr)',
              gap: Math.round(10 * scale),
            }}
          >
            {['06:30', '07:00', '07:40'].map((t, idx) => (
              <div
                key={t}
                style={{
                  padding: `${Math.round(12 * scale)}px ${Math.round(10 * scale)}px`,
                  borderRadius: Math.round(12 * scale),
                  backgroundColor: 'rgba(212, 175, 55, 0.14)',
                  border: `1px solid ${TOKENS.dark.cardBorder}`,
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  gap: Math.round(4 * scale),
                  opacity: interpolate(frame, [56 + idx * 4, 66 + idx * 4], [0, 1], {
                    extrapolateLeft: 'clamp',
                    extrapolateRight: 'clamp',
                  }),
                }}
              >
                <span
                  style={{
                    fontFamily: TOKENS.fonts.digits,
                    fontSize: Math.round(26 * scale),
                    fontWeight: 600,
                    color: TOKENS.dark.goldLight,
                    fontVariantNumeric: 'lining-nums tabular-nums',
                  }}
                >
                  {t}
                </span>
                <span
                  style={{
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: Math.round(13 * scale),
                    fontWeight: 600,
                    color: TOKENS.dark.emerald,
                  }}
                >
                  ON
                </span>
              </div>
            ))}
          </div>

          <SetCard
            name={copy.groupsIntro.sleepSetName}
            meta={copy.groupsIntro.sleepSetMeta}
            icon="moon"
            toggleProgress={1}
            scale={scale}
          />

          <SetCard
            name={copy.groupsIntro.weekendSetName}
            meta={copy.groupsIntro.weekendSetMeta}
            icon="calendar"
            toggleProgress={0}
            scale={scale}
          />
        </div>

        <AppBottomNav activeTab="sets" labels={copy.nav} theme="night" scale={scale} />
      </PhoneFrame>
    </div>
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
              title={copy.groupsIntro.headline}
              sub={copy.groupsIntro.sub}
              align="left"
              variant="dark"
              titleSize={layout.headlineSize}
              subSize={layout.subSize}
            />
            <div
              style={{
                marginTop: 36,
                display: 'inline-flex',
                alignItems: 'center',
                gap: 12,
                padding: '12px 24px',
                borderRadius: 999,
                background: 'rgba(212, 175, 55, 0.14)',
                border: `1px solid ${TOKENS.dark.cardBorder}`,
                fontFamily: TOKENS.fonts.sans,
                fontSize: 22,
                fontWeight: 600,
                color: TOKENS.dark.goldLight,
                opacity: interpolate(frame, [46, 60], [0, 1], {
                  extrapolateLeft: 'clamp',
                  extrapolateRight: 'clamp',
                }),
              }}
            >
              <span>✓</span>
              <span>{copy.groupsIntro.tapHint}</span>
            </div>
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
            title={copy.groupsIntro.headline}
            sub={copy.groupsIntro.sub}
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
