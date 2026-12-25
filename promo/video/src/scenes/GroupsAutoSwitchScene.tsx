import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep, MetallicShimmer } from '../components/GoldSweep';
import { Headline } from '../components/Headline';
import { PhoneFrame } from '../components/PhoneFrame';
import { AppBottomNav, SetCard } from '../components/AppComponents';

export const GroupsAutoSwitchScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;

  // Midnight switch happens cleanly at frame 60..76 (exact 2.0s / 9.0s global beat!)
  const switchProgress = interpolate(frame, [60, 76], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.inOut(Easing.cubic),
  });

  const isSaturday = switchProgress > 0.5;
  const weekdayToggle = 1 - switchProgress;
  const weekendToggle = switchProgress;

  // Brief gold pulse on the midnight header right at switch
  const midnightGlow = interpolate(frame, [56, 68, 86], [0, 1, 0.25], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  const phone = (
    <PhoneFrame
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme="night"
      statusTime={isSaturday ? '00:00' : '23:59'}
    >
      {/* Top title bar */}
      <div
        style={{
          padding: `${Math.round(18 * scale)}px ${Math.round(24 * scale)}px ${Math.round(12 * scale)}px`,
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

      {/* Explicit Friday -> Saturday midnight transition pill */}
      <div style={{ padding: `0 ${Math.round(20 * scale)}px ${Math.round(18 * scale)}px` }}>
        <div
          style={{
            position: 'relative',
            borderRadius: Math.round(16 * scale),
            padding: `${Math.round(14 * scale)}px ${Math.round(18 * scale)}px`,
            background: 'rgba(18, 22, 31, 0.92)',
            border: `1.5px solid rgba(212, 175, 55, ${0.35 + midnightGlow * 0.55})`,
            boxShadow: `0 0 ${Math.round(24 * midnightGlow)}px rgba(212, 175, 55, 0.35)`,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            overflow: 'hidden',
          }}
        >
          <MetallicShimmer periodFrames={65} intensity={0.35} />
          <div
            style={{
              padding: `${Math.round(6 * scale)}px ${Math.round(14 * scale)}px`,
              borderRadius: 999,
              backgroundColor: !isSaturday ? 'rgba(212, 175, 55, 0.2)' : 'transparent',
              color: !isSaturday ? TOKENS.dark.goldLight : TOKENS.dark.textMuted,
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(18 * scale),
              fontWeight: 700,
              fontVariantNumeric: 'tabular-nums',
            }}
          >
            {copy.groupsAutoSwitch.fridayLabel}
          </div>

          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(22 * scale),
              color: TOKENS.dark.goldMid,
              fontWeight: 700,
            }}
          >
            →
          </span>

          <div
            style={{
              padding: `${Math.round(6 * scale)}px ${Math.round(14 * scale)}px`,
              borderRadius: 999,
              backgroundColor: isSaturday ? 'rgba(212, 175, 55, 0.24)' : 'transparent',
              color: isSaturday ? TOKENS.dark.goldLight : TOKENS.dark.textMuted,
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(18 * scale),
              fontWeight: 700,
              fontVariantNumeric: 'tabular-nums',
            }}
          >
            {copy.groupsAutoSwitch.saturdayLabel}
          </div>
        </div>
      </div>

      {/* Synchronized counter-toggling sets */}
      <div
        style={{
          padding: `0 ${Math.round(20 * scale)}px`,
          display: 'flex',
          flexDirection: 'column',
          gap: Math.round(16 * scale),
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

        <SetCard
          name={copy.groupsIntro.weekendSetName}
          meta={`${copy.groupsAutoSwitch.autoBadgeWeekend} · ${isSaturday ? copy.groupsAutoSwitch.statusOn : copy.groupsAutoSwitch.statusOff}`}
          icon="calendar"
          toggleProgress={weekendToggle}
          highlight={isSaturday}
          scale={scale}
        />

        {/* Real FolderAutoSchedule weekday indicator card */}
        <div
          style={{
            marginTop: Math.round(6 * scale),
            borderRadius: Math.round(16 * scale),
            padding: `${Math.round(18 * scale)}px ${Math.round(18 * scale)}px`,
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
              return (
                <div
                  key={idx}
                  style={{
                    width: Math.round(54 * scale),
                    height: Math.round(54 * scale),
                    borderRadius: '50%',
                    background: active ? TOKENS.dark.goldGradient : 'rgba(255, 255, 255, 0.06)',
                    border: active ? 'none' : '1px solid rgba(255, 255, 255, 0.14)',
                    color: active ? '#12100B' : TOKENS.dark.textMuted,
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: Math.round(19 * scale),
                    fontWeight: 700,
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'center',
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
              title={copy.groupsAutoSwitch.headline}
              sub={copy.groupsAutoSwitch.sub}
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
            title={copy.groupsAutoSwitch.headline}
            sub={copy.groupsAutoSwitch.sub}
            align="center"
            variant="dark"
            titleSize={layout.headlineSize - 4}
            subSize={layout.subSize}
          />
          {phone}
        </AbsoluteFill>
      )}

      <GoldSweep variant="dark" />
    </AbsoluteFill>
  );
};
