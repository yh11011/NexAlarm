import React from 'react';
import { AppBottomNav } from '../components/AppComponents';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { MultiShowcaseTemplate, type ShowcaseItem } from '../templates';
import { TOKENS } from '../theme/tokens';

type ThemeSpec = PromoCopy['inkThemes']['themes'][number];

const renderInkHomeScreen = (spec: ThemeSpec, copy: PromoCopy, width: number) => {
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
  const textMain = isDark
    ? TOKENS.dark.textPrimary
    : isSong
      ? TOKENS.song.textPrimary
      : TOKENS.gallery.textPrimary;
  const textSub = isDark
    ? TOKENS.dark.textSecondary
    : isSong
      ? TOKENS.song.textSecondary
      : TOKENS.gallery.textSecondary;
  const accent = isSong
    ? TOKENS.song.cinnabar
    : isGallery
      ? TOKENS.gallery.bronzeAccent
      : TOKENS.dark.goldMid;

  return (
    <>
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
    </>
  );
};

export const InkThemesScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const board = MAIN_STORYBOARD.inkThemes;

  const items: ShowcaseItem[] = copy.inkThemes.themes.map((spec) => ({
    id: spec.id,
    name: spec.name,
    theme: spec.id,
    statusTime: copy.statusTime,
    renderScreen: (width) => renderInkHomeScreen(spec, copy, width),
  }));

  return (
    <MultiShowcaseTemplate
      headline={copy.inkThemes.headline}
      sub={copy.inkThemes.sub}
      items={items}
      enter={board.enter}
      exit={board.exit}
    />
  );
};
