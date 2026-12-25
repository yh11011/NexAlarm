import React from 'react';
import { AbsoluteFill, Easing, interpolate, spring, useCurrentFrame, useVideoConfig } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep } from '../components/GoldSweep';
import { Headline } from '../components/Headline';
import { PromptBox } from '../components/PromptBox';
import { PhoneFrame } from '../components/PhoneFrame';
import { AlarmRowCard, AppBottomNav, SetCard } from '../components/AppComponents';

/**
 * 8-second AI section (global 12.0s - 20.0s, local frames 0..240):
 * - 0..60   (12.0-14.0s): Brand-neutral AI Assistant prompt box rises; @NexAlarm chip pops in
 * - 60..150 (14.0-17.0s): Smooth 3.0s typewriter typing (30 zh-TW chars ~ 10 chars/s)
 * - 150..165(17.0-17.5s): Send button presses with metallic gold flash
 * - 165..240(17.5-20.0s): Switches cleanly to "飛白寫意・留白" light gallery UI; cards fly in
 */
export const AiSectionScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;

  const RESULT_START = 165;
  const isResultPhase = frame >= RESULT_START;
  const resultFrame = Math.max(0, frame - RESULT_START);

  // Subtle fade out of prompt composer right before switch
  const promptOpacity = interpolate(frame, [158, 165], [1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  if (!isResultPhase) {
    const boxWidth = layout.isLandscape ? 1140 : 920;

    return (
      <AbsoluteFill style={{ opacity: promptOpacity }}>
        <Backdrop variant="dark" />

        <AbsoluteFill
          style={{
            padding: `${layout.padY}px ${layout.padX}px`,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: layout.isLandscape ? 54 : 74,
          }}
        >
          <Headline
            title={copy.aiSection.headline}
            sub={copy.aiSection.sub}
            align="center"
            variant="dark"
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
          />

          <PromptBox
            assistantLabel={copy.aiSection.assistantLabel}
            connectedBadge={copy.aiSection.connectedBadge}
            mcpTag={copy.aiSection.mcpTag}
            promptText={copy.aiSection.promptText}
            localFrame={frame}
            typingStartFrame={60}
            typingEndFrame={150}
            sendFrame={150}
            width={boxWidth}
          />
        </AbsoluteFill>

        <GoldSweep variant="dark" />
      </AbsoluteFill>
    );
  }

  // Sub-phase B: "飛白寫意・留白" Light Gallery UI with staggered cards flying in
  const cardSpring = (delay: number) =>
    spring({
      frame: Math.max(0, resultFrame - delay),
      fps,
      config: { damping: 14, stiffness: 150 },
    });

  const c1 = cardSpring(4);
  const c2 = cardSpring(11);
  const c3 = cardSpring(18);
  const c4 = cardSpring(26);
  const toastIn = interpolate(resultFrame, [32, 46], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  const galleryPhone = (
    <PhoneFrame
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme="gallery"
      statusTime={copy.statusTime}
    >
      {/* Top bar */}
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
            color: TOKENS.gallery.textPrimary,
          }}
        >
          {copy.aiSection.resultHeader}
        </span>

        <span
          style={{
            padding: `${Math.round(6 * scale)}px ${Math.round(14 * scale)}px`,
            borderRadius: 999,
            backgroundColor: 'rgba(122, 83, 22, 0.12)',
            border: `1px solid ${TOKENS.gallery.goldBorder}`,
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(16 * scale),
            fontWeight: 700,
            color: TOKENS.gallery.bronzeAccent,
          }}
        >
          {copy.aiSection.resultCount}
        </span>
      </div>

      {/* Cards flying in */}
      <div
        style={{
          padding: `0 ${Math.round(20 * scale)}px`,
          display: 'flex',
          flexDirection: 'column',
          gap: Math.round(13 * scale),
        }}
      >
        <div
          style={{
            opacity: c1,
            transform: `translateY(${interpolate(c1, [0, 1], [44, 0])}px)`,
          }}
        >
          <SetCard
            name={copy.aiSection.weekdayTitle}
            meta={copy.groupsAutoSwitch.autoBadgeWeekday}
            icon="briefcase"
            toggleProgress={1}
            theme="gallery"
            highlight
            scale={scale * 0.94}
          />
        </div>

        <div
          style={{
            opacity: c2,
            transform: `translateY(${interpolate(c2, [0, 1], [44, 0])}px)`,
          }}
        >
          <AlarmRowCard
            time={copy.aiSection.weekdayAlarms[0].time}
            period={copy.aiSection.weekdayAlarms[0].period}
            label={copy.aiSection.weekdayAlarms[0].label}
            activeDays={[1, 2, 3, 4, 5]}
            theme="gallery"
            scale={scale * 0.9}
          />
        </div>

        <div
          style={{
            opacity: c3,
            transform: `translateY(${interpolate(c3, [0, 1], [44, 0])}px)`,
          }}
        >
          <AlarmRowCard
            time={copy.aiSection.weekdayAlarms[1].time}
            period={copy.aiSection.weekdayAlarms[1].period}
            label={copy.aiSection.weekdayAlarms[1].label}
            activeDays={[1, 2, 3, 4, 5]}
            theme="gallery"
            scale={scale * 0.9}
          />
        </div>

        <div
          style={{
            opacity: c4,
            transform: `translateY(${interpolate(c4, [0, 1], [44, 0])}px)`,
          }}
        >
          <AlarmRowCard
            time={copy.aiSection.weekendAlarms[0].time}
            period={copy.aiSection.weekendAlarms[0].period}
            label={`${copy.aiSection.weekendTitle} · ${copy.aiSection.weekendAlarms[0].label}`}
            activeDays={[6, 7]}
            theme="gallery"
            scale={scale * 0.9}
          />
        </div>
      </div>

      {/* Synced confirmation pill */}
      <div
        style={{
          marginTop: Math.round(14 * scale),
          padding: `0 ${Math.round(20 * scale)}px`,
          opacity: toastIn,
          transform: `translateY(${interpolate(toastIn, [0, 1], [14, 0])}px)`,
        }}
      >
        <div
          style={{
            padding: `${Math.round(11 * scale)}px ${Math.round(16 * scale)}px`,
            borderRadius: Math.round(12 * scale),
            backgroundColor: '#181A1B',
            color: '#F7F4EC',
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(17 * scale),
            fontWeight: 600,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            gap: Math.round(8 * scale),
          }}
        >
          <span style={{ color: TOKENS.dark.emerald }}>✓</span>
          <span>{copy.aiSection.syncedToast}</span>
        </div>
      </div>

      <AppBottomNav activeTab="sets" labels={copy.nav} theme="gallery" scale={scale} />
    </PhoneFrame>
  );

  return (
    <AbsoluteFill>
      <Backdrop variant="gallery" />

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
          {galleryPhone}
          <div style={{ flex: 1, maxWidth: 820 }}>
            <Headline
              title={copy.aiSection.headline}
              sub={copy.aiSection.resultCount}
              align="left"
              variant="gallery"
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
            title={copy.aiSection.headline}
            sub={copy.aiSection.resultCount}
            align="center"
            variant="gallery"
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
          />
          {galleryPhone}
        </AbsoluteFill>
      )}

      {/* Gold hairline sweep right at the dark -> gallery cut */}
      {resultFrame <= 12 && (
        <AbsoluteFill style={{ pointerEvents: 'none' }}>
          <div
            style={{
              position: 'absolute',
              top: '-15%',
              bottom: '-15%',
              left: `${interpolate(resultFrame, [0, 12], [-18, 118])}%`,
              width: 4,
              transform: 'rotate(14deg)',
              background: `linear-gradient(180deg, transparent 0%, ${TOKENS.gallery.bronzeAccent} 50%, transparent 100%)`,
              opacity: interpolate(resultFrame, [0, 3, 12], [0, 0.9, 0]),
            }}
          />
        </AbsoluteFill>
      )}
    </AbsoluteFill>
  );
};
