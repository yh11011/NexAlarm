import React from 'react';
import {
  AbsoluteFill,
  Audio,
  Sequence,
  interpolate,
  staticFile,
  useCurrentFrame,
  useVideoConfig,
} from 'remotion';
import { loadFont as loadNotoSansTC } from '@remotion/google-fonts/NotoSansTC';
import { loadFont as loadPlusJakartaSans } from '@remotion/google-fonts/PlusJakartaSans';
import { loadFont as loadJetBrainsMono } from '@remotion/google-fonts/JetBrainsMono';
import { z } from 'zod';
import { AmbientBackground } from './components/AmbientBackground';
import { getLocale } from './locales';
import { Scene1Hook } from './scenes/Scene1Hook';
import { Scene2FoldersHero } from './scenes/Scene2FoldersHero';
import { Scene3Reliability } from './scenes/Scene3Reliability';
import { Scene4FocusLive } from './scenes/Scene4FocusLive';
import { Scene5AiMcp } from './scenes/Scene5AiMcp';
import { Scene6ThemesWidget } from './scenes/Scene6ThemesWidget';
import { Scene7Outro } from './scenes/Scene7Outro';
import { BRAND, TIMING } from './theme';

loadNotoSansTC('normal', { weights: ['400', '500', '700', '900'] });
loadPlusJakartaSans('normal', { weights: ['500', '700', '800'], subsets: ['latin'] });
loadJetBrainsMono('normal', { weights: ['600', '700'], subsets: ['latin'] });

export const promoSchema = z.object({
  locale: z.enum(['zh-TW', 'en']).default('zh-TW'),
  withSfx: z.boolean().default(true),
  withBgm: z.boolean().default(false),
  bgmFile: z.string().default('audio/candidates/bgm-tech-pulse.wav'),
  bgmVolume: z.number().min(0).max(1).default(0.32),
});

export type PromoProps = z.infer<typeof promoSchema>;

/**
 * Apple 發表片風格轉場：
 * 進場帶微幅推近（0.94 -> 1.0）＋ 俐落 10 幀入黑閃切；
 * 離場帶微幅推遠（1.0 -> 1.045）製造電影感 Match-Cut 鏡頭銜接。
 */
const SceneFadeWrapper: React.FC<{
  duration: number;
  children: React.ReactNode;
}> = ({ duration, children }) => {
  const frame = useCurrentFrame();
  const fadeIn = interpolate(frame, [0, 10], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const fadeOut = interpolate(frame, [duration - 10, duration], [1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const scaleIn = interpolate(frame, [0, 16], [0.955, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const scaleOut = interpolate(frame, [duration - 12, duration], [1, 1.038], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill
      style={{
        opacity: Math.min(fadeIn, fadeOut),
        transform: `scale(${scaleIn * scaleOut})`,
      }}
    >
      {children}
    </AbsoluteFill>
  );
};

export const NexAlarmPromo: React.FC<PromoProps> = ({
  locale: localeCode,
  withSfx,
  withBgm,
  bgmFile,
  bgmVolume,
}) => {
  const { width, height, durationInFrames } = useVideoConfig();
  const frame = useCurrentFrame();
  const isPortrait = height > width;
  const locale = getLocale(localeCode);
  const s = TIMING.scenes;

  // Dynamic ambient accent per chapter (subtle architectural lighting shifts)
  const accentColor =
    frame < s.reliability.from
      ? BRAND.gold
      : frame < s.focusLive.from
        ? BRAND.ok
        : frame < s.aiMcp.from
          ? BRAND.silver
          : frame < s.themes.from
            ? BRAND.goldLight
            : BRAND.gold;

  // Progress bar across top
  const progressPct = (frame / durationInFrames) * 100;

  return (
    <AbsoluteFill style={{ backgroundColor: BRAND.bgDeep }}>
      <AmbientBackground accentColor={accentColor} />

      {/* 1. Hook */}
      <Sequence from={s.hook.from} durationInFrames={s.hook.duration}>
        <SceneFadeWrapper duration={s.hook.duration}>
          <Scene1Hook locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 2. Hero: Schedule Group Folders */}
      <Sequence from={s.folders.from} durationInFrames={s.folders.duration}>
        <SceneFadeWrapper duration={s.folders.duration}>
          <Scene2FoldersHero locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 3. Reliability */}
      <Sequence from={s.reliability.from} durationInFrames={s.reliability.duration}>
        <SceneFadeWrapper duration={s.reliability.duration}>
          <Scene3Reliability locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 4. Focus Mode & Android 16 Live Updates */}
      <Sequence from={s.focusLive.from} durationInFrames={s.focusLive.duration}>
        <SceneFadeWrapper duration={s.focusLive.duration}>
          <Scene4FocusLive locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 5. AI + MCP Quick Setup */}
      <Sequence from={s.aiMcp.from} durationInFrames={s.aiMcp.duration}>
        <SceneFadeWrapper duration={s.aiMcp.duration}>
          <Scene5AiMcp locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 6. Themes & Home Widget */}
      <Sequence from={s.themes.from} durationInFrames={s.themes.duration}>
        <SceneFadeWrapper duration={s.themes.duration}>
          <Scene6ThemesWidget locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* 7. Outro CTA */}
      <Sequence from={s.outro.from} durationInFrames={s.outro.duration}>
        <SceneFadeWrapper duration={s.outro.duration}>
          <Scene7Outro locale={locale} isPortrait={isPortrait} />
        </SceneFadeWrapper>
      </Sequence>

      {/* Ultra-thin Apple-style progress hairline */}
      <div
        style={{
          position: 'absolute',
          top: 0,
          left: 0,
          height: 3,
          width: `${progressPct}%`,
          background: `linear-gradient(90deg, ${BRAND.gold}, ${BRAND.goldLight})`,
          opacity: 0.85,
          zIndex: 50,
        }}
      />

      {/* Programmatic UI SFX */}
      {withSfx && (
        <>
          {/* Hook sweep whoosh */}
          <Sequence from={116} durationInFrames={36}>
            <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.45} />
          </Sequence>
          {/* Folder master switch toggle click */}
          <Sequence from={s.folders.from + 164} durationInFrames={24}>
            <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.65} />
          </Sequence>
          {/* Folder detail transition whoosh */}
          <Sequence from={s.folders.from + 316} durationInFrames={36}>
            <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.35} />
          </Sequence>
          {/* Reliability checks chimes */}
          <Sequence from={s.reliability.from + 48} durationInFrames={40}>
            <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.32} />
          </Sequence>
          <Sequence from={s.reliability.from + 84} durationInFrames={40}>
            <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.32} />
          </Sequence>
          <Sequence from={s.reliability.from + 120} durationInFrames={40}>
            <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.36} />
          </Sequence>
          {/* Focus -> Live Updates swap */}
          <Sequence from={s.focusLive.from + 175} durationInFrames={36}>
            <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.38} />
          </Sequence>
          {/* MCP 200 OK chime */}
          <Sequence from={s.aiMcp.from + 125} durationInFrames={40}>
            <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.5} />
          </Sequence>
          <Sequence from={s.aiMcp.from + 165} durationInFrames={42}>
            <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.4} />
          </Sequence>
          {/* Themes fan open */}
          <Sequence from={s.themes.from + 6} durationInFrames={36}>
            <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.35} />
          </Sequence>
          {/* Outro brand harmonic chord */}
          <Sequence from={s.outro.from + 4} durationInFrames={120}>
            <Audio src={staticFile('audio/sfx/outro-ping.wav')} volume={0.55} />
          </Sequence>
        </>
      )}

      {/* Optional BGM track with smooth fade-in and fade-out */}
      {withBgm && bgmFile && (
        <Audio
          src={staticFile(bgmFile)}
          volume={(f) =>
            interpolate(
              f,
              [0, 30, durationInFrames - 75, durationInFrames],
              [0, bgmVolume, bgmVolume, 0],
              { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
            )
          }
        />
      )}
    </AbsoluteFill>
  );
};
