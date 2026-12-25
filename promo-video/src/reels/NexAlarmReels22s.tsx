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
import { AmbientBackground } from '../components/AmbientBackground';
import { APPLE_EASE } from '../components/PhoneFrame3D';
import { BRAND } from '../theme';
import { ReelsScene1Hook } from './ReelsScene1Hook';
import { ReelsScene2Folders } from './ReelsScene2Folders';
import { ReelsScene3ReliableCapsule } from './ReelsScene3ReliableCapsule';
import { ReelsScene4AiVoice } from './ReelsScene4AiVoice';
import { ReelsScene5ThemesWidget } from './ReelsScene5ThemesWidget';
import { ReelsScene6Outro } from './ReelsScene6Outro';

loadNotoSansTC('normal', { weights: ['400', '500', '700', '900'] });
loadPlusJakartaSans('normal', { weights: ['600', '700', '800'], subsets: ['latin'] });
loadJetBrainsMono('normal', { weights: ['700'], subsets: ['latin'] });

/**
 * 22 秒（1,320 frames @ 60fps）IG Reels / Threads 專屬 9:16 短影音
 * - 完全無 BGM（NO BGM），保留乾淨音軌供社群平台套用熱門音樂
 * - 僅保留極簡、清脆且音量適中的 UI 操作與轉場音效
 * - 嚴格遵守 6 幕對拍節奏：3s / 5s / 4s / 4s / 3s / 3s
 */
export const REELS_TIMING = {
  fps: 60,
  totalFrames: 1320, // 22.0 seconds
  s1Hook: { from: 0, duration: 180 },       // 00:00 - 00:03
  s2Folders: { from: 180, duration: 300 },  // 00:03 - 00:08
  s3Reliable: { from: 480, duration: 240 }, // 00:08 - 00:12
  s4Ai: { from: 720, duration: 240 },       // 00:12 - 00:16
  s5Themes: { from: 960, duration: 180 },   // 00:16 - 00:19
  s6Outro: { from: 1140, duration: 180 },   // 00:19 - 00:22
} as const;

const ReelsCutWrapper: React.FC<{
  duration: number;
  children: React.ReactNode;
}> = ({ duration, children }) => {
  const frame = useCurrentFrame();
  const fadeIn = interpolate(frame, [0, 8], [0, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const fadeOut = interpolate(frame, [duration - 8, duration], [1, 0], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const scaleIn = interpolate(frame, [0, 14], [0.965, 1], {
    easing: APPLE_EASE,
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill
      style={{
        opacity: Math.min(fadeIn, fadeOut),
        transform: `scale(${scaleIn})`,
      }}
    >
      {children}
    </AbsoluteFill>
  );
};

export const NexAlarmReels22s: React.FC = () => {
  const frame = useCurrentFrame();
  const { durationInFrames } = useVideoConfig();
  const t = REELS_TIMING;

  const accentColor =
    frame >= t.s3Reliable.from && frame < t.s4Ai.from ? BRAND.ok : BRAND.gold;

  return (
    <AbsoluteFill style={{ backgroundColor: BRAND.bgPure }}>
      <AmbientBackground accentColor={accentColor} />

      {/* 00:00 - 00:03 痛點 Hook */}
      <Sequence from={t.s1Hook.from} durationInFrames={t.s1Hook.duration}>
        <ReelsCutWrapper duration={t.s1Hook.duration}>
          <ReelsScene1Hook />
        </ReelsCutWrapper>
      </Sequence>

      {/* 00:03 - 00:08 賣點 1：排程群組資料夾（局部放大特寫） */}
      <Sequence from={t.s2Folders.from} durationInFrames={t.s2Folders.duration}>
        <ReelsCutWrapper duration={t.s2Folders.duration}>
          <ReelsScene2Folders />
        </ReelsCutWrapper>
      </Sequence>

      {/* 00:08 - 00:12 賣點 2：穩定準時＋即時動態膠囊 */}
      <Sequence from={t.s3Reliable.from} durationInFrames={t.s3Reliable.duration}>
        <ReelsCutWrapper duration={t.s3Reliable.duration}>
          <ReelsScene3ReliableCapsule />
        </ReelsCutWrapper>
      </Sequence>

      {/* 00:12 - 00:16 賣點 3：AI 一句話設鬧鐘（局部放大特寫） */}
      <Sequence from={t.s4Ai.from} durationInFrames={t.s4Ai.duration}>
        <ReelsCutWrapper duration={t.s4Ai.duration}>
          <ReelsScene4AiVoice />
        </ReelsCutWrapper>
      </Sequence>

      {/* 00:16 - 00:19 賣點 4：多套風格主題 × 高對比桌面小工具 */}
      <Sequence from={t.s5Themes.from} durationInFrames={t.s5Themes.duration}>
        <ReelsCutWrapper duration={t.s5Themes.duration}>
          <ReelsScene5ThemesWidget />
        </ReelsCutWrapper>
      </Sequence>

      {/* 00:19 - 00:22 結尾 CTA */}
      <Sequence from={t.s6Outro.from} durationInFrames={t.s6Outro.duration}>
        <ReelsCutWrapper duration={t.s6Outro.duration}>
          <ReelsScene6Outro />
        </ReelsCutWrapper>
      </Sequence>

      {/* 極細頂部進度光條 */}
      <div
        style={{
          position: 'absolute',
          top: 0,
          left: 0,
          height: 3,
          width: `${(frame / durationInFrames) * 100}%`,
          background: `linear-gradient(90deg, ${BRAND.gold}, ${BRAND.goldLight})`,
          opacity: 0.85,
          zIndex: 50,
        }}
      />

      {/* 極簡、清脆 UI 操作音效（完全 NO BGM） */}
      {/* 痛點逐一關閉開關連環點擊聲 */}
      <Sequence from={22} durationInFrames={16}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.38} />
      </Sequence>
      <Sequence from={38} durationInFrames={16}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.38} />
      </Sequence>
      <Sequence from={52} durationInFrames={16}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.38} />
      </Sequence>
      <Sequence from={66} durationInFrames={16}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.38} />
      </Sequence>
      <Sequence from={80} durationInFrames={16}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.38} />
      </Sequence>
      <Sequence from={108} durationInFrames={28}>
        <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.36} />
      </Sequence>

      {/* 賣點 1：一鍵切換整組開關清脆點擊 */}
      <Sequence from={t.s2Folders.from + 117} durationInFrames={18}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.58} />
      </Sequence>
      <Sequence from={t.s2Folders.from + 212} durationInFrames={28}>
        <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.3} />
      </Sequence>

      {/* 賣點 2：靈動島即時動態展開微提示音 */}
      <Sequence from={t.s3Reliable.from + 28} durationInFrames={36}>
        <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.36} />
      </Sequence>

      {/* 賣點 3：AI 訊息送出與自動排程完成提示音 */}
      <Sequence from={t.s4Ai.from + 94} durationInFrames={18}>
        <Audio src={staticFile('audio/sfx/toggle.wav')} volume={0.48} />
      </Sequence>
      <Sequence from={t.s4Ai.from + 118} durationInFrames={36}>
        <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.4} />
      </Sequence>

      {/* 賣點 4：主題快切與小工具浮現 */}
      <Sequence from={t.s5Themes.from + 36} durationInFrames={24}>
        <Audio src={staticFile('audio/sfx/whoosh.wav')} volume={0.28} />
      </Sequence>
      <Sequence from={t.s5Themes.from + 102} durationInFrames={28}>
        <Audio src={staticFile('audio/sfx/chime.wav')} volume={0.32} />
      </Sequence>

      {/* 結尾品牌收尾微和弦 */}
      <Sequence from={t.s6Outro.from + 4} durationInFrames={100}>
        <Audio src={staticFile('audio/sfx/outro-ping.wav')} volume={0.42} />
      </Sequence>
    </AbsoluteFill>
  );
};
