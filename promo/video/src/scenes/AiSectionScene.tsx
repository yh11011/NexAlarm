import React from 'react';
import { interpolate } from 'remotion';
import { AlarmRowCard, AppBottomNav, SetCard } from '../components/AppComponents';
import { PromptBox } from '../components/PromptBox';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { EASE, SPRING, progress, springSec, useSceneTime } from '../motion';
import { PromptToResultTemplate } from '../templates';
import { TOKENS } from '../theme/tokens';

/**
 * 8-second AI section (global 12.0s - 20.0s):
 * - 0.00s .. 1.25s: Composer whips in; @NexAlarm MCP chip pops; whip-zoom to 2.2x MACRO
 * - 1.25s .. 3.25s: Snappy 2.0s single-line typing with real-time horizontal camera tracking RIGHT
 * - 3.25s .. 3.88s: Whip-pull-back to full prompt -> visible Send tap & golden sparks at 3.88s
 * - 4.10s .. 4.58s: PromptBox implodes & folds into 3D Metallic-Gold Paper Airplane
 * - 4.40s .. 5.45s: Paper Airplane flies golden ribbon arc as Light Gallery expands radially
 * - 5.45s .. 8.00s: Paper Airplane pierces phone -> 3D recoil + 4 water-ink ripples spawn all alarms!
 */
export const AiSectionScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const { fps } = useSceneTime();
  const board = MAIN_STORYBOARD.aiSection;

  const typingStartSec = 1.25;
  const typingEndSec = 3.25;
  const sendSec = 3.88;
  const foldStartSec = 4.12;
  const galleryRevealSec = 4.82;
  const impactSec = 5.45;

  return (
    <PromptToResultTemplate
      promptHeadline={copy.aiSection.headline}
      promptSub={copy.aiSection.sub}
      resultHeadline={copy.aiSection.headline}
      resultSub={copy.aiSection.resultCount}
      statusTime={copy.statusTime}
      typingStartSec={typingStartSec}
      typingEndSec={typingEndSec}
      sendSec={sendSec}
      foldStartSec={foldStartSec}
      galleryRevealSec={galleryRevealSec}
      impactSec={impactSec}
      enter={board.enter}
      exit={board.exit}
      renderPrompt={(timeSec, boxWidth) => (
        <PromptBox
          assistantLabel={copy.aiSection.assistantLabel}
          connectedBadge={copy.aiSection.connectedBadge}
          mcpTag={copy.aiSection.mcpTag}
          promptText={copy.aiSection.promptText}
          timeSec={timeSec}
          typingStartSec={typingStartSec}
          typingEndSec={typingEndSec}
          sendSec={sendSec}
          foldStartSec={foldStartSec}
          width={boxWidth}
          toolCaption={copy.lang === 'en' ? 'Direct Sync' : '即時同步排程'}
          singleLineTracking
        />
      )}
      renderResultScreen={(afterImpactSec, scale) => {
        // Before plane impact, phone shows clean empty awaiting canvas; right as water ripples expand,
        // alarms bloom elastically out of the ripple wave!
        const c1 = springSec(afterImpactSec, 0.08, fps, SPRING.microTap);
        const c2 = springSec(afterImpactSec, 0.22, fps, SPRING.microTap);
        const c3 = springSec(afterImpactSec, 0.36, fps, SPRING.microTap);
        const c4 = springSec(afterImpactSec, 0.5, fps, SPRING.microTap);
        const toastIn = progress(afterImpactSec, 0.68, 1.05, EASE.appleOut);
        const badgeIn = progress(afterImpactSec, 0.04, 0.38, EASE.appleOut);

        return (
          <>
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
                  opacity: badgeIn,
                  transform: `scale(${interpolate(badgeIn, [0, 1], [0.75, 1]).toFixed(3)})`,
                }}
              >
                {copy.aiSection.resultCount}
              </span>
            </div>

            <div
              style={{
                padding: `0 ${Math.round(20 * scale)}px`,
                display: 'flex',
                flexDirection: 'column',
                gap: Math.round(12 * scale),
              }}
            >
              <div
                style={{
                  opacity: c1,
                  transform: `translate3d(0, ${interpolate(c1, [0, 1], [28, 0]).toFixed(2)}px, 0) scale(${interpolate(c1, [0, 1], [0.78, 1]).toFixed(4)})`,
                }}
              >
                <SetCard
                  name={copy.aiSection.weekdayTitle}
                  meta={copy.groupsAutoSwitch.autoBadgeWeekday}
                  icon="briefcase"
                  toggleProgress={1}
                  theme="gallery"
                  highlight
                  scale={scale * 0.92}
                />
              </div>

              <div
                style={{
                  opacity: c2,
                  transform: `translate3d(0, ${interpolate(c2, [0, 1], [28, 0]).toFixed(2)}px, 0) scale(${interpolate(c2, [0, 1], [0.78, 1]).toFixed(4)})`,
                }}
              >
                <AlarmRowCard
                  time={copy.aiSection.weekdayAlarms[0].time}
                  period={copy.aiSection.weekdayAlarms[0].period}
                  label={copy.aiSection.weekdayAlarms[0].label}
                  activeDays={[1, 2, 3, 4, 5]}
                  theme="gallery"
                  scale={scale * 0.88}
                />
              </div>

              <div
                style={{
                  opacity: c3,
                  transform: `translate3d(0, ${interpolate(c3, [0, 1], [28, 0]).toFixed(2)}px, 0) scale(${interpolate(c3, [0, 1], [0.78, 1]).toFixed(4)})`,
                }}
              >
                <AlarmRowCard
                  time={copy.aiSection.weekdayAlarms[1].time}
                  period={copy.aiSection.weekdayAlarms[1].period}
                  label={copy.aiSection.weekdayAlarms[1].label}
                  activeDays={[1, 2, 3, 4, 5]}
                  theme="gallery"
                  scale={scale * 0.88}
                />
              </div>

              <div
                style={{
                  opacity: c4,
                  transform: `translate3d(0, ${interpolate(c4, [0, 1], [28, 0]).toFixed(2)}px, 0) scale(${interpolate(c4, [0, 1], [0.78, 1]).toFixed(4)})`,
                  display: 'flex',
                  flexDirection: 'column',
                  gap: Math.round(7 * scale),
                }}
              >
                <div
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: `0 ${Math.round(6 * scale)}px`,
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: Math.round(15 * scale),
                    fontWeight: 700,
                    color: TOKENS.gallery.bronzeAccent,
                  }}
                >
                  <span>{copy.aiSection.weekendTitle}</span>
                  <span>{copy.groupsAutoSwitch.autoBadgeWeekend}</span>
                </div>
                <AlarmRowCard
                  time={copy.aiSection.weekendAlarms[0].time}
                  period={copy.aiSection.weekendAlarms[0].period}
                  label={copy.aiSection.weekendAlarms[0].label}
                  activeDays={[6, 7]}
                  theme="gallery"
                  scale={scale * 0.88}
                />
              </div>
            </div>

            <div
              style={{
                marginTop: Math.round(12 * scale),
                padding: `0 ${Math.round(20 * scale)}px`,
                opacity: toastIn,
                transform: `translate3d(0, ${interpolate(toastIn, [0, 1], [18, 0]).toFixed(2)}px, 0)`,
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
          </>
        );
      }}
    />
  );
};
