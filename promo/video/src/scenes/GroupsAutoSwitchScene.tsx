import React from 'react';
import { interpolate } from 'remotion';
import { AppBottomNav, SetCard } from '../components/AppComponents';
import { MetallicShimmer } from '../components/GoldSweep';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { useSceneLayout } from '../layout';
import {
  EASE,
  MidnightBeamFx,
  SPRING,
  TapBurstFx,
  progress,
  springSec,
  useSceneTime,
} from '../motion';
import type { CameraKeyframe } from '../motion';
import { SplitStateTemplate } from '../templates';
import { TOKENS } from '../theme/tokens';

export const GroupsAutoSwitchScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const { timeSec, durationSec, fps } = useSceneTime();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;
  const board = MAIN_STORYBOARD.groupsAutoSwitch;

  // Snappy midnight strike at 1.45s (zero sluggish 2-second wait!)
  const switchSec = 1.45;
  const switchProgress = progress(timeSec, switchSec, switchSec + 0.34, EASE.tactile);
  const isSaturday = switchProgress > 0.45;

  // Fast accelerating pre-midnight countdown ticks: 23:57 -> 23:58 -> 23:59 -> 00:00
  const clockLabel =
    timeSec < 0.55
      ? copy.lang === 'en'
        ? 'Fri 23:57'
        : '週五 23:57'
      : timeSec < 0.98
        ? copy.lang === 'en'
          ? 'Fri 23:58'
          : '週五 23:58'
        : timeSec < switchSec
          ? copy.groupsAutoSwitch.fridayLabel
          : copy.groupsAutoSwitch.saturdayLabel;

  const statusClock =
    timeSec < 0.55 ? '23:57' : timeSec < 0.98 ? '23:58' : timeSec < switchSec ? '23:59' : '00:00';

  const weekdayToggle = 1 - switchProgress;
  const weekendToggle = switchProgress;

  // Golden energy scan beam sweeping top-to-bottom across the phone right at 00:00!
  const beamP = progress(timeSec, switchSec - 0.04, switchSec + 0.62, EASE.appleOut);
  const midnightBurstP = progress(timeSec, switchSec, switchSec + 0.68, EASE.appleOut);
  const toggleBurstP = progress(timeSec, switchSec + 0.14, switchSec + 0.72, EASE.appleOut);

  // Physical 3D scale pop on Weekend card & subtle recession on Weekday card
  const weekendPopSpring = springSec(timeSec, switchSec + 0.06, fps, SPRING.microTap);
  const weekendScale = isSaturday
    ? interpolate(weekendPopSpring, [0, 0.55, 1], [0.96, 1.055, 1])
    : 0.97;
  const weekdayScale = isSaturday ? 0.965 : 1;

  // Punchy camera: dives fast into 1.88x macro -> impact zoom-bounce at 00:00 -> bold swoop-back to reveal full card!
  const cameraKeyframes: readonly CameraKeyframe[] = layout.isLandscape
    ? [
        { atSec: 0, zoom: 1.04, panX: 40, panY: 0, tiltY: -4 },
        { atSec: switchSec - 0.18, zoom: 1.86, panX: 675, panY: 165, tiltY: 4.5, tiltX: 3.0, easing: EASE.appleInOut },
        { atSec: switchSec + 0.12, zoom: 1.98, panX: 695, panY: 155, tiltY: 6.5, tiltX: 3.8, easing: EASE.tactile },
        { atSec: switchSec + 0.85, zoom: 1.72, panX: 610, panY: 85, tiltY: 2.5, tiltX: 1.5, easing: EASE.appleOut },
        { atSec: durationSec - 0.48, zoom: 1.02, panX: 0, panY: 0, tiltY: -2.5, tiltX: 0, easing: EASE.appleInOut },
      ]
    : [
        { atSec: 0, zoom: 1.04, panX: 0, panY: 10, tiltY: -4 },
        { atSec: switchSec - 0.18, zoom: 1.84, panX: 0, panY: -105, tiltY: 4.2, tiltX: 3.0, easing: EASE.appleInOut },
        { atSec: switchSec + 0.12, zoom: 1.96, panX: 0, panY: -115, tiltY: 6.0, tiltX: 3.8, easing: EASE.tactile },
        { atSec: switchSec + 0.85, zoom: 1.68, panX: 0, panY: -155, tiltY: 2.0, tiltX: 1.5, easing: EASE.appleOut },
        { atSec: durationSec - 0.48, zoom: 1.02, panX: 0, panY: 0, tiltY: -2.5, tiltX: 0, easing: EASE.appleInOut },
      ];

  const midnightGlow = interpolate(
    timeSec,
    [switchSec - 0.12, switchSec + 0.15, switchSec + 0.95],
    [0, 1, 0.35],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );

  return (
    <SplitStateTemplate
      headline={copy.groupsAutoSwitch.headline}
      sub={copy.groupsAutoSwitch.sub}
      phoneTheme="night"
      statusTime={statusClock}
      switchSec={switchSec}
      enter={board.enter}
      exit={board.exit}
      cameraKeyframes={cameraKeyframes}
    >
      <div style={{ position: 'relative', flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
        {/* Golden energy scan-beam sweeping across screen on exact midnight strike */}
        <MidnightBeamFx progress={beamP} />

        {/* Top title bar */}
        <div
          style={{
            padding: `${Math.round(20 * scale)}px ${Math.round(24 * scale)}px ${Math.round(14 * scale)}px`,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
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

        {/* High-energy accelerating midnight countdown -> 00:00 strike pill */}
        <div style={{ padding: `0 ${Math.round(20 * scale)}px ${Math.round(18 * scale)}px`, position: 'relative' }}>
          <div
            style={{
              position: 'relative',
              borderRadius: Math.round(16 * scale),
              padding: `${Math.round(14 * scale)}px ${Math.round(18 * scale)}px`,
              background: isSaturday
                ? 'linear-gradient(135deg, rgba(44,36,18,0.96) 0%, rgba(18,22,31,0.96) 100%)'
                : 'rgba(18, 22, 31, 0.92)',
              border: `1.5px solid rgba(212, 175, 55, ${0.4 + midnightGlow * 0.6})`,
              boxShadow: `0 0 ${Math.round(36 * midnightGlow)}px rgba(247, 231, 180, 0.48)`,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              overflow: 'hidden',
              transform: `scale(${(1 + midnightGlow * 0.035).toFixed(4)})`,
            }}
          >
            <MetallicShimmer periodSec={1.8} intensity={0.44} />

            <div
              style={{
                padding: `${Math.round(6 * scale)}px ${Math.round(14 * scale)}px`,
                borderRadius: 999,
                backgroundColor: !isSaturday ? 'rgba(212, 175, 55, 0.22)' : 'transparent',
                color: !isSaturday ? TOKENS.dark.goldLight : TOKENS.dark.textMuted,
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(18 * scale),
                fontWeight: 700,
                fontVariantNumeric: 'tabular-nums',
              }}
            >
              {isSaturday ? copy.groupsAutoSwitch.fridayLabel : clockLabel}
            </div>

            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(24 * scale),
                color: TOKENS.dark.goldLight,
                fontWeight: 700,
                transform: `scale(${(1 + midnightGlow * 0.25).toFixed(3)})`,
              }}
            >
              →
            </span>

            <div
              style={{
                padding: `${Math.round(6 * scale)}px ${Math.round(14 * scale)}px`,
                borderRadius: 999,
                background: isSaturday ? TOKENS.dark.goldGradient : 'transparent',
                color: isSaturday ? '#12100B' : TOKENS.dark.textMuted,
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(18 * scale),
                fontWeight: 800,
                fontVariantNumeric: 'tabular-nums',
                boxShadow: isSaturday ? '0 0 20px rgba(247, 231, 180, 0.65)' : 'none',
              }}
            >
              {copy.groupsAutoSwitch.saturdayLabel}
            </div>
          </div>

          {/* Golden shockwave burst right on 00:00 pill */}
          {midnightBurstP > 0.01 && midnightBurstP < 0.99 && (
            <div
              style={{
                position: 'absolute',
                right: Math.round(74 * scale),
                top: '44%',
                transform: 'translate(50%, -50%)',
                zIndex: 20,
                pointerEvents: 'none',
              }}
            >
              <TapBurstFx progress={midnightBurstP} size={Math.round(140 * scale)} sparkCount={10} />
            </div>
          )}
        </div>

        {/* Dynamic counter-swapping Set Cards with physical pop & spark FX */}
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
              transform: `scale(${weekdayScale.toFixed(4)})`,
              opacity: isSaturday ? 0.66 : 1,
            }}
          >
            <SetCard
              name={copy.groupsIntro.weekdaySetName}
              meta={`${copy.groupsAutoSwitch.autoBadgeWeekday} · ${isSaturday ? copy.groupsAutoSwitch.statusOff : copy.groupsAutoSwitch.statusOn}`}
              icon="briefcase"
              toggleProgress={weekdayToggle}
              highlight={!isSaturday}
              scale={scale}
            />
          </div>

          <div
            style={{
              position: 'relative',
              transform: `scale(${weekendScale.toFixed(4)})`,
            }}
          >
            <SetCard
              name={copy.groupsIntro.weekendSetName}
              meta={`${copy.groupsAutoSwitch.autoBadgeWeekend} · ${isSaturday ? copy.groupsAutoSwitch.statusOn : copy.groupsAutoSwitch.statusOff}`}
              icon="calendar"
              toggleProgress={weekendToggle}
              highlight={isSaturday}
              scale={scale}
            />

            {toggleBurstP > 0.01 && toggleBurstP < 0.99 && (
              <div
                style={{
                  position: 'absolute',
                  right: Math.round(52 * scale),
                  top: '50%',
                  transform: 'translate(50%, -50%)',
                  zIndex: 20,
                  pointerEvents: 'none',
                }}
              >
                <TapBurstFx progress={toggleBurstP} size={Math.round(125 * scale)} sparkCount={8} />
              </div>
            )}
          </div>

          {/* 7-day circle card with wave-ignition halos on Sat & Sun */}
          <div
            style={{
              marginTop: Math.round(6 * scale),
              borderRadius: Math.round(16 * scale),
              padding: `${Math.round(18 * scale)}px`,
              backgroundColor: TOKENS.dark.cardBg,
              border: `1px solid ${TOKENS.dark.cardBorder}`,
              display: 'flex',
              flexDirection: 'column',
              gap: Math.round(14 * scale),
            }}
          >
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(17 * scale),
                fontWeight: 600,
                color: TOKENS.dark.textSecondary,
              }}
            >
              <span>{copy.groupsAutoSwitch.autoDaysLabel}</span>
              <span style={{ color: TOKENS.dark.goldLight }}>
                {isSaturday ? copy.groupsIntro.weekendSetName : copy.groupsIntro.weekdaySetName}
              </span>
            </div>

            <div style={{ display: 'flex', justifyContent: 'space-between', gap: Math.round(6 * scale) }}>
              {copy.groupsAutoSwitch.weekdayNames.map((dayName, idx) => {
                const isWeekday = idx < 5;
                const active = isSaturday ? !isWeekday : isWeekday;
                const igniteSpring =
                  isSaturday && !isWeekday
                    ? springSec(timeSec, switchSec + 0.16 + (idx - 5) * 0.12, fps, SPRING.microTap)
                    : 1;
                const dayScale =
                  isSaturday && !isWeekday
                    ? interpolate(igniteSpring, [0, 0.55, 1], [0.78, 1.26, 1])
                    : 1;
                return (
                  <div
                    key={idx}
                    style={{
                      width: Math.round(54 * scale),
                      height: Math.round(54 * scale),
                      borderRadius: '50%',
                      background: active ? TOKENS.dark.goldGradient : 'rgba(255, 255, 255, 0.06)',
                      border: active ? 'none' : '1px solid rgba(255, 255, 255, 0.14)',
                      boxShadow:
                        active && isSaturday
                          ? '0 0 22px rgba(247, 231, 180, 0.72)'
                          : 'none',
                      color: active ? '#12100B' : TOKENS.dark.textMuted,
                      fontFamily: TOKENS.fonts.sans,
                      fontSize: Math.round(19 * scale),
                      fontWeight: 800,
                      display: 'flex',
                      alignItems: 'center',
                      justifyContent: 'center',
                      transform: `scale(${dayScale.toFixed(3)})`,
                    }}
                  >
                    {dayName}
                  </div>
                );
              })}
            </div>
          </div>
        </div>

        <AppBottomNav activeTab="sets" labels={copy.nav} theme="night" scale={scale} />
      </div>
    </SplitStateTemplate>
  );
};
