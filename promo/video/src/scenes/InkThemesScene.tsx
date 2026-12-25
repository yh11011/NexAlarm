import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldSweep } from '../components/GoldSweep';
import { Headline } from '../components/Headline';
import { PhoneFrame } from '../components/PhoneFrame';
import { AppBottomNav } from '../components/AppComponents';

type ThemeSpec = PromoCopy['inkThemes']['themes'][number];

/**
 * Clean static-backdrop Home preview for each of the three ink-wash themes.
 * Uses real panoramic ink paintings inside PhoneFrame, Android 07:00 status bar,
 * and unified "組合" naming (zero "行程群組", zero "4/5 需要處理").
 */
const InkThemePhone: React.FC<{
  spec: ThemeSpec;
  copy: PromoCopy;
  width: number;
  height: number;
  highlighted?: boolean;
}> = ({ spec, copy, width, height, highlighted = false }) => {
  const scale = width / 590;
  const isSong = spec.id === 'song';
  const isGallery = spec.id === 'gallery';
  const isDark = spec.id === 'night';

  const cardBg = isSong
    ? TOKENS.song.cardBg
    : isGallery
      ? TOKENS.gallery.cardBg
      : TOKENS.dark.cardBg;
  const cardBorder = isSong
    ? TOKENS.song.cardBorder
    : isGallery
      ? TOKENS.gallery.cardBorder
      : TOKENS.dark.cardBorder;
  const textMain = isDark ? TOKENS.dark.textPrimary : isSong ? TOKENS.song.textPrimary : TOKENS.gallery.textPrimary;
  const textSub = isDark ? TOKENS.dark.textSecondary : isSong ? TOKENS.song.textSecondary : TOKENS.gallery.textSecondary;
  const accent = isSong ? TOKENS.song.cinnabar : isGallery ? TOKENS.gallery.bronzeAccent : TOKENS.dark.goldMid;

  return (
    <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 18 }}>
      <div
        style={{
          transform: highlighted ? 'scale(1.03)' : 'scale(1)',
        }}
      >
        <PhoneFrame
          width={width}
          height={height}
          theme={spec.id}
          statusTime={copy.statusTime}
          showShimmer={highlighted}
        >
          {/* App top bar */}
          <div
            style={{
              padding: `${Math.round(18 * scale)}px ${Math.round(24 * scale)}px ${Math.round(14 * scale)}px`,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
            }}
          >
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(28 * scale),
                fontWeight: 700,
                color: textMain,
              }}
            >
              {copy.brand}
            </span>
            <span
              style={{
                padding: `${Math.round(4 * scale)}px ${Math.round(12 * scale)}px`,
                borderRadius: 999,
                border: `1px solid ${accent}`,
                color: accent,
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(14 * scale),
                fontWeight: 700,
              }}
            >
              {spec.tag}
            </span>
          </div>

          {/* Hero Next Alarm card */}
          <div
            style={{
              margin: `${Math.round(10 * scale)}px ${Math.round(20 * scale)}px`,
              borderRadius: Math.round(22 * scale),
              padding: `${Math.round(26 * scale)}px ${Math.round(24 * scale)}px`,
              backgroundColor: cardBg,
              border: `1.5px solid ${cardBorder}`,
              display: 'flex',
              flexDirection: 'column',
              gap: Math.round(12 * scale),
            }}
          >
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(17 * scale),
                color: textSub,
              }}
            >
              {spec.nextLabel}
            </span>
            <span
              style={{
                fontFamily: TOKENS.fonts.digits,
                fontSize: Math.round(76 * scale),
                fontWeight: 600,
                lineHeight: 1.02,
                color: textMain,
                fontVariantNumeric: 'lining-nums tabular-nums',
              }}
            >
              07:30
            </span>
            <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
              <span
                style={{
                  fontFamily: TOKENS.fonts.sans,
                  fontSize: Math.round(20 * scale),
                  fontWeight: 600,
                  color: textMain,
                }}
              >
                {spec.alarmTitle}
              </span>
              <span
                style={{
                  fontFamily: TOKENS.fonts.sans,
                  fontSize: Math.round(18 * scale),
                  fontWeight: 700,
                  color: accent,
                }}
              >
                {spec.remaining}
              </span>
            </div>
          </div>

          {/* Clean 2-column stats */}
          <div
            style={{
              margin: `${Math.round(8 * scale)}px ${Math.round(20 * scale)}px`,
              display: 'grid',
              gridTemplateColumns: '1fr 1fr',
              gap: Math.round(14 * scale),
            }}
          >
            {[
              { num: '8', label: spec.activeAlarmsLabel },
              { num: '2', label: spec.activeSetsLabel },
            ].map((stat) => (
              <div
                key={stat.label}
                style={{
                  borderRadius: Math.round(18 * scale),
                  padding: `${Math.round(20 * scale)}px ${Math.round(18 * scale)}px`,
                  backgroundColor: cardBg,
                  border: `1px solid ${cardBorder}`,
                  display: 'flex',
                  flexDirection: 'column',
                  gap: Math.round(6 * scale),
                }}
              >
                <span
                  style={{
                    fontFamily: TOKENS.fonts.digits,
                    fontSize: Math.round(40 * scale),
                    fontWeight: 600,
                    color: textMain,
                  }}
                >
                  {stat.num}
                </span>
                <span
                  style={{
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: Math.round(16 * scale),
                    color: textSub,
                  }}
                >
                  {stat.label}
                </span>
              </div>
            ))}
          </div>

          <AppBottomNav activeTab="alarms" labels={copy.nav} theme={spec.id} scale={scale} />
        </PhoneFrame>
      </div>

      {/* Theme title pill under phone */}
      <div
        style={{
          marginTop: 8,
          fontFamily: TOKENS.fonts.serif,
          fontSize: width < 380 ? 24 : 30,
          fontWeight: 600,
          color: highlighted ? TOKENS.dark.goldLight : TOKENS.dark.textSecondary,
          letterSpacing: '0.05em',
        }}
      >
        {spec.name}
      </div>
    </div>
  );
};

/**
 * 3-second understated water-ink UI showcase (global 25.0s - 28.0s, frames 0..90).
 * Static background (zero panning) so the artwork breathes cleanly.
 */
export const InkThemesScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const layout = useSceneLayout();
  const themes = copy.inkThemes.themes;

  if (layout.isLandscape) {
    // Widescreen 16:9: All 3 phones side-by-side cleanly
    return (
      <AbsoluteFill>
        <Backdrop variant="dark" />
        <AbsoluteFill
          style={{
            padding: `62px ${layout.padX}px 52px`,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <Headline
            title={copy.inkThemes.headline}
            sub={copy.inkThemes.sub}
            align="center"
            variant="dark"
            titleSize={58}
            subSize={25}
          />

          <div
            style={{
              display: 'flex',
              flexDirection: 'row',
              alignItems: 'flex-end',
              justifyContent: 'center',
              gap: 64,
            }}
          >
            {themes.map((spec, idx) => {
              const enter = interpolate(frame, [idx * 10, idx * 10 + 18], [0, 1], {
                extrapolateLeft: 'clamp',
                extrapolateRight: 'clamp',
                easing: Easing.out(Easing.cubic),
              });
              return (
                <div
                  key={spec.id}
                  style={{
                    opacity: enter,
                    transform: `translateY(${interpolate(enter, [0, 1], [28, 0])}px)`,
                  }}
                >
                  <InkThemePhone
                    spec={spec}
                    copy={copy}
                    width={310}
                    height={640}
                    highlighted={idx === 1}
                  />
                </div>
              );
            })}
          </div>
        </AbsoluteFill>
        <GoldSweep variant="dark" />
      </AbsoluteFill>
    );
  }

  // Portrait 9:16: 1 second per theme with smooth crossfade (0..30 Song, 30..60 Night, 60..90 Gallery)
  const activeIdx = frame < 30 ? 0 : frame < 60 ? 1 : 2;

  return (
    <AbsoluteFill>
      <Backdrop variant="dark" />

      <AbsoluteFill
        style={{
          padding: `${layout.padY}px ${layout.padX}px 84px`,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          justifyContent: 'space-between',
        }}
      >
        <Headline
          title={copy.inkThemes.headline}
          sub={copy.inkThemes.sub}
          align="center"
          variant="dark"
          titleSize={layout.headlineSize - 2}
          subSize={layout.subSize}
        />

        {/* Crossfading stack of the 3 ink themes */}
        <div
          style={{
            position: 'relative',
            width: layout.phoneWidth,
            height: layout.phoneHeight + 36,
            marginTop: 12,
          }}
        >
          {themes.map((spec, idx) => {
            const opacity =
              idx === 0
                ? interpolate(frame, [0, 6, 26, 32], [0, 1, 1, 0], {
                    extrapolateLeft: 'clamp',
                    extrapolateRight: 'clamp',
                  })
                : idx === 1
                  ? interpolate(frame, [26, 32, 56, 62], [0, 1, 1, 0], {
                      extrapolateLeft: 'clamp',
                      extrapolateRight: 'clamp',
                    })
                  : interpolate(frame, [56, 62, 90], [0, 1, 1], {
                      extrapolateLeft: 'clamp',
                      extrapolateRight: 'clamp',
                    });

            return (
              <div
                key={spec.id}
                style={{
                  position: 'absolute',
                  inset: 0,
                  display: 'flex',
                  justifyContent: 'center',
                  opacity,
                }}
              >
                <InkThemePhone
                  spec={spec}
                  copy={copy}
                  width={layout.phoneWidth - 24}
                  height={layout.phoneHeight - 40}
                  highlighted={activeIdx === idx}
                />
              </div>
            );
          })}
        </div>

        {/* 3-dot theme indicator */}
        <div style={{ display: 'flex', gap: 14 }}>
          {themes.map((t, idx) => (
            <div
              key={t.id}
              style={{
                width: activeIdx === idx ? 36 : 10,
                height: 10,
                borderRadius: 99,
                background: activeIdx === idx ? TOKENS.dark.goldGradient : 'rgba(255,255,255,0.24)',
              }}
            />
          ))}
        </div>
      </AbsoluteFill>

      <GoldSweep variant="dark" />
    </AbsoluteFill>
  );
};
