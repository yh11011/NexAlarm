import React from 'react';
import { interpolate } from 'remotion';
import { AlarmRowCard, AppBottomNav, CardOrnaments, GoldToggle, SetCard } from '../components/AppComponents';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { useSceneLayout } from '../layout';
import { EASE, SPRING, TapBurstFx, progress, springSec, staggerSec, useSceneTime } from '../motion';
import type { CameraKeyframe } from '../motion';
import { HeroPhoneTemplate } from '../templates';
import { TOKENS } from '../theme/tokens';

/**
 * Octagonal metallic gold star FAB faithful to NexAlarm pack_ink_night (04_groups.png / 05_group_detail.png).
 */
const InkNightFab: React.FC<{ scale: number }> = ({ scale }) => {
  const size = Math.round(64 * scale);
  return (
    <div
      style={{
        position: 'absolute',
        right: Math.round(22 * scale),
        bottom: Math.round(92 * scale),
        width: size,
        height: size,
        clipPath: 'polygon(22% 0%, 78% 0%, 100% 22%, 100% 78%, 78% 100%, 22% 100%, 0% 78%, 0% 22%)',
        background: TOKENS.dark.goldGradient,
        boxShadow: '0 10px 26px rgba(0,0,0,0.65)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        zIndex: 6,
      }}
    >
      <svg width={Math.round(24 * scale)} height={Math.round(24 * scale)} viewBox="0 0 24 24" fill="none">
        <path
          d="M12 2L14.4 9.6L22 12L14.4 14.4L12 22L9.6 14.4L2 12L9.6 9.6L12 2Z"
          fill="#15120C"
        />
      </svg>
    </div>
  );
};

export const GroupsIntroScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const { timeSec, durationSec, fps } = useSceneTime();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;
  const board = MAIN_STORYBOARD.groupsIntro;

  // 1. One-tap master toggle flips ON right in extreme macro close-up at 1.38s (global 00:03.38s)
  const toggleOn = progress(timeSec, 1.38, 1.82, EASE.appleInOut);

  // Tactile tap ripple right on the toggle switch (1.24s..1.90s)
  const rippleP = progress(timeSec, 1.24, 1.9, EASE.appleOut);
  const rippleOpacity = interpolate(rippleP, [0, 0.24, 1], [0, 0.95, 0]);

  // 2. Authentic Android push navigation from 04_groups -> 05_group_detail at 2.15s..2.70s
  const navPush = progress(timeSec, 2.15, 2.72, EASE.appleInOut);
  const cardTapGlow = interpolate(timeSec, [2.0, 2.16, 2.38], [0, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // Dramatic Apple-grade Wide -> Extreme Macro Toggle (1.96x) -> Pull-back Android Detail -> Mid-Close Glide -> Wide Settle
  const cameraKeyframes: readonly CameraKeyframe[] = layout.isLandscape
    ? [
        { atSec: 0, zoom: 0.98, panX: 0, panY: 0, tiltY: -5, tiltX: 4 },
        { atSec: 0.65, zoom: 1.02, panX: 0, panY: 0, tiltY: -2, tiltX: 1, easing: EASE.appleOut },
        { atSec: 1.28, zoom: 1.95, panX: 640, panY: 270, tiltY: 5.5, tiltX: 3.0, easing: EASE.appleInOut },
        { atSec: 1.88, zoom: 1.98, panX: 655, panY: 275, tiltY: 6.2, tiltX: 2.5, easing: EASE.cinematic },
        { atSec: 2.65, zoom: 1.06, panX: 18, panY: 12, tiltY: -2.0, tiltX: 0.5, easing: EASE.appleInOut },
        { atSec: 3.75, zoom: 1.22, panX: 115, panY: -20, tiltY: 2.8, tiltX: 1.5, easing: EASE.cinematic },
        { atSec: durationSec - 0.35, zoom: 1.0, panX: 0, panY: 0, tiltY: -1.5, tiltX: 0, easing: EASE.appleInOut },
      ]
    : [
        { atSec: 0, zoom: 0.98, panX: 0, panY: 14, tiltY: -5, tiltX: 4 },
        { atSec: 0.65, zoom: 1.02, panX: 0, panY: 0, tiltY: -2, tiltX: 1, easing: EASE.appleOut },
        { atSec: 1.28, zoom: 1.92, panX: -148, panY: 115, tiltY: 5.0, tiltX: 3.0, easing: EASE.appleInOut },
        { atSec: 1.88, zoom: 1.96, panX: -158, panY: 118, tiltY: 5.8, tiltX: 2.5, easing: EASE.cinematic },
        { atSec: 2.65, zoom: 1.06, panX: 0, panY: 0, tiltY: -2.0, tiltX: 0.5, easing: EASE.appleInOut },
        { atSec: 3.75, zoom: 1.24, panX: 0, panY: -52, tiltY: 2.6, tiltX: 1.5, easing: EASE.cinematic },
        { atSec: durationSec - 0.35, zoom: 1.0, panX: 0, panY: 0, tiltY: -1.5, tiltX: 0, easing: EASE.appleInOut },
      ];

  const tapHintAlpha = progress(timeSec, 1.5, 2.0, EASE.appleOut);

  const detailAlarms =
    copy.lang === 'en'
      ? [
          { time: '07:40', period: 'AM', label: 'Commute · Weekdays' },
          { time: '09:00', period: 'AM', label: 'Stand-up · Weekdays' },
          { time: '12:00', period: 'PM', label: 'Lunch Break · Weekdays' },
        ]
      : [
          { time: '07:40', period: '清晨', label: '出門通勤 平日' },
          { time: '09:00', period: '上午', label: '專案晨會 平日' },
          { time: '12:00', period: '午後', label: '午休吃飯 平日' },
        ];

  return (
    <HeroPhoneTemplate
      headline={copy.groupsIntro.headline}
      sub={copy.groupsIntro.sub}
      phoneTheme="night"
      backdropVariant="dark"
      statusTime={copy.statusTime}
      enter={board.enter}
      exit={board.exit}
      cameraKeyframes={cameraKeyframes}
      landscapeExtra={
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
            opacity: tapHintAlpha,
            transform: `translate3d(0, ${interpolate(tapHintAlpha, [0, 1], [14, 0]).toFixed(2)}px, 0)`,
          }}
        >
          <span>✓</span>
          <span>{copy.groupsIntro.tapHint}</span>
        </div>
      }
    >
      {/* Screen viewport hosting authentic 04_groups -> 05_group_detail push navigation */}
      <div style={{ position: 'relative', flex: 1, overflow: 'hidden', display: 'flex', flexDirection: 'column' }}>
        {/* SCREEN A: Authentic 04_groups Overview (zero fake chips below cards) */}
        <div
          style={{
            position: 'absolute',
            inset: 0,
            display: 'flex',
            flexDirection: 'column',
            transform: `translate3d(${(-navPush * 28).toFixed(2)}%, 0, 0)`,
            opacity: interpolate(navPush, [0, 0.85, 1], [1, 0.35, 0]),
          }}
        >
          <div
            style={{
              padding: `${Math.round(22 * scale)}px ${Math.round(24 * scale)}px ${Math.round(20 * scale)}px`,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(16 * scale) }}>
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
          </div>

          <div
            style={{
              padding: `0 ${Math.round(20 * scale)}px`,
              display: 'flex',
              flexDirection: 'column',
              gap: Math.round(16 * scale),
            }}
          >
            <div
              style={{
                position: 'relative',
                transform: `scale(${(1 - cardTapGlow * 0.025).toFixed(4)})`,
              }}
            >
              <SetCard
                name={copy.groupsIntro.weekdaySetName}
                meta={copy.groupsIntro.weekdaySetMeta}
                icon="briefcase"
                toggleProgress={toggleOn}
                highlight={toggleOn > 0.4 || cardTapGlow > 0.2}
                scale={scale}
              />

              {rippleOpacity > 0.01 && (
                <div
                  style={{
                    position: 'absolute',
                    right: Math.round(54 * scale),
                    top: '50%',
                    transform: 'translate(50%, -50%)',
                    zIndex: 20,
                    pointerEvents: 'none',
                  }}
                >
                  <TapBurstFx progress={rippleP} size={Math.round(136 * scale)} sparkCount={10} />
                </div>
              )}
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

          <InkNightFab scale={scale} />
          <AppBottomNav activeTab="sets" labels={copy.nav} theme="night" scale={scale} />
        </div>

        {/* SCREEN B: Authentic 05_group_detail (slides in from right just like real NexAlarm) */}
        {navPush > 0.005 && (
          <div
            style={{
              position: 'absolute',
              inset: 0,
              display: 'flex',
              flexDirection: 'column',
              backgroundColor: 'rgba(11, 14, 20, 0.72)',
              transform: `translate3d(${((1 - navPush) * 100).toFixed(2)}%, 0, 0)`,
              boxShadow: '-18px 0 42px rgba(0, 0, 0, 0.65)',
            }}
          >
            {/* Detail Top Bar: ← 平日作息 + 3 個鬧鐘 + Master Toggle ON */}
            <div
              style={{
                padding: `${Math.round(18 * scale)}px ${Math.round(22 * scale)}px ${Math.round(14 * scale)}px`,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(14 * scale) }}>
                <svg width={Math.round(24 * scale)} height={Math.round(24 * scale)} viewBox="0 0 24 24" fill="none">
                  <path
                    d="M19 12H5M5 12L11 6M5 12L11 18"
                    stroke={TOKENS.dark.textPrimary}
                    strokeWidth="2.2"
                    strokeLinecap="round"
                    strokeLinejoin="round"
                  />
                </svg>
                <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(2 * scale) }}>
                  <span
                    style={{
                      fontFamily: TOKENS.fonts.sans,
                      fontSize: Math.round(26 * scale),
                      fontWeight: 700,
                      color: TOKENS.dark.textPrimary,
                    }}
                  >
                    {copy.groupsIntro.weekdaySetName}
                  </span>
                  <span
                    style={{
                      fontFamily: TOKENS.fonts.sans,
                      fontSize: Math.round(14 * scale),
                      color: TOKENS.dark.textSecondary,
                    }}
                  >
                    {copy.lang === 'en' ? '3 alarms' : '3 個鬧鐘'}
                  </span>
                </div>
              </div>

              <GoldToggle progress={1} theme="night" scale={scale * 0.92} />
            </div>

            {/* Detail Cards matching 05_group_detail.png */}
            <div
              style={{
                padding: `0 ${Math.round(20 * scale)}px`,
                display: 'flex',
                flexDirection: 'column',
                gap: Math.round(14 * scale),
              }}
            >
              {/* Auto-schedule date row */}
              <div
                style={{
                  position: 'relative',
                  borderRadius: Math.round(16 * scale),
                  padding: `${Math.round(16 * scale)}px ${Math.round(20 * scale)}px`,
                  backgroundColor: TOKENS.dark.cardBg,
                  border: `1.5px solid ${TOKENS.dark.cardBorder}`,
                  display: 'flex',
                  alignItems: 'center',
                  gap: Math.round(14 * scale),
                }}
              >
                <CardOrnaments theme="night" active scale={scale} />
                <svg width={Math.round(22 * scale)} height={Math.round(22 * scale)} viewBox="0 0 24 24" fill="none">
                  <rect x="3.5" y="5" width="17" height="15" rx="2.5" stroke={TOKENS.dark.goldMid} strokeWidth="2" />
                  <path d="M3.5 10H20.5M8 3V6.5M16 3V6.5" stroke={TOKENS.dark.goldMid} strokeWidth="2" strokeLinecap="round" />
                </svg>
                <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(2 * scale) }}>
                  <span
                    style={{
                      fontFamily: TOKENS.fonts.sans,
                      fontSize: Math.round(18 * scale),
                      fontWeight: 600,
                      color: TOKENS.dark.textPrimary,
                    }}
                  >
                    {copy.groupsAutoSwitch.autoDaysLabel}
                  </span>
                  <span
                    style={{
                      fontFamily: TOKENS.fonts.sans,
                      fontSize: Math.round(15 * scale),
                      color: TOKENS.dark.goldLight,
                    }}
                  >
                    {copy.lang === 'en' ? 'Weekdays' : '平日'}
                  </span>
                </div>
              </div>

              {/* 3 Authentic Member Alarms: 07:40 / 09:00 / 12:00 */}
              {detailAlarms.map((alarm, idx) => {
                const cardIn = springSec(timeSec, staggerSec(idx, 0.12, 2.38), fps, SPRING.uiCard);
                return (
                  <div
                    key={alarm.time}
                    style={{
                      opacity: cardIn,
                      transform: `translate3d(0, ${interpolate(cardIn, [0, 1], [24, 0]).toFixed(2)}px, 0)`,
                    }}
                  >
                    <AlarmRowCard
                      time={alarm.time}
                      period={alarm.period}
                      label={alarm.label}
                      activeDays={[1, 2, 3, 4, 5]}
                      theme="night"
                      scale={scale * 0.94}
                    />
                  </div>
                );
              })}
            </div>

            <InkNightFab scale={scale} />
          </div>
        )}
      </div>
    </HeroPhoneTemplate>
  );
};
