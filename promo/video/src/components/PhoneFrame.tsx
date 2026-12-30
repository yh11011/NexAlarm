import React from 'react';
import { Img, staticFile } from 'remotion';
import { TOKENS } from '../theme/tokens';
import { MetallicShimmer } from './GoldSweep';

export interface PhoneFrameProps {
  width: number;
  height: number;
  theme?: 'night' | 'gallery' | 'song';
  statusTime?: string;
  showShimmer?: boolean;
  hideStatusBar?: boolean;
  children: React.ReactNode;
}

/**
 * Android phone bezel with authentic Android status bar (07:00, Wi-Fi, Signal, Battery)
 * and real NexAlarm water-ink wallpaper inside. Never uses iPhone 9:41.
 */
export const PhoneFrame: React.FC<PhoneFrameProps> = ({
  width,
  height,
  theme = 'night',
  statusTime = '07:00',
  showShimmer = true,
  hideStatusBar = false,
  children,
}) => {
  const isLight = theme === 'gallery' || theme === 'song';
  const statusColor = isLight ? '#222426' : '#F2EFE8';
  const bgFile =
    theme === 'gallery'
      ? 'assets/ink_gallery_bg.webp'
      : theme === 'song'
        ? 'assets/ink_song_bg.webp'
        : 'assets/ink_night_bg.webp';
  const baseBg =
    theme === 'gallery'
      ? TOKENS.gallery.canvasBg
      : theme === 'song'
        ? TOKENS.song.canvasBg
        : TOKENS.dark.inkBg;

  const outerRadius = Math.round(width * 0.088);
  const bezel = Math.max(8, Math.round(width * 0.02));
  const innerRadius = outerRadius - bezel + 2;
  const scale = width / 590;

  return (
    <div
      style={{
        position: 'relative',
        width,
        height,
        borderRadius: outerRadius,
        padding: bezel,
        background:
          theme === 'gallery'
            ? 'linear-gradient(145deg, #3A3D42 0%, #1B1D21 50%, #2C2F35 100%)'
            : 'linear-gradient(145deg, #564523 0%, #1F222A 32%, #13151B 68%, #6B5325 100%)',
        boxShadow:
          theme === 'gallery'
            ? '0 28px 70px rgba(15, 18, 22, 0.22), 0 0 0 1px rgba(122, 83, 22, 0.25)'
            : '0 32px 80px rgba(0, 0, 0, 0.72), 0 0 0 1px rgba(212, 175, 55, 0.35)',
        boxSizing: 'border-box',
        flexShrink: 0,
      }}
    >
      {showShimmer && <MetallicShimmer periodSec={3.0} intensity={0.28} />}

      {/* Inner Android screen */}
      <div
        style={{
          position: 'relative',
          width: '100%',
          height: '100%',
          borderRadius: innerRadius,
          overflow: 'hidden',
          backgroundColor: baseBg,
          display: 'flex',
          flexDirection: 'column',
        }}
      >
        {/* Static water-ink app wallpaper */}
        <Img
          src={staticFile(bgFile)}
          style={{
            position: 'absolute',
            inset: 0,
            width: '100%',
            height: '100%',
            objectFit: 'cover',
            opacity: theme === 'night' ? 0.65 : theme === 'song' ? 0.78 : 0.72,
          }}
        />

        {/* Subtle legibility wash matching the real Compose theme */}
        <div
          style={{
            position: 'absolute',
            inset: 0,
            background:
              theme === 'night'
                ? 'linear-gradient(180deg, rgba(12,15,22,0.72) 0%, rgba(12,15,22,0.42) 48%, rgba(10,12,18,0.78) 100%)'
                : theme === 'song'
                  ? 'linear-gradient(180deg, rgba(244,237,224,0.68) 0%, rgba(244,237,224,0.36) 55%, rgba(244,237,224,0.72) 100%)'
                  : 'linear-gradient(180deg, rgba(239,240,237,0.72) 0%, rgba(239,240,237,0.28) 55%, rgba(239,240,237,0.65) 100%)',
          }}
        />

        {/* Authentic Android Status Bar (07:00 + punch-hole camera + Material Wi-Fi/Signal/Battery) */}
        {!hideStatusBar && (
        <div
          style={{
            position: 'relative',
            zIndex: 5,
            height: Math.round(48 * scale),
            padding: `0 ${Math.round(28 * scale)}px`,
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            color: statusColor,
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(19 * scale),
            fontWeight: 600,
            fontVariantNumeric: 'tabular-nums',
          }}
        >
          <span>{statusTime}</span>

          {/* Android center punch-hole camera */}
          <div
            style={{
              width: Math.round(16 * scale),
              height: Math.round(16 * scale),
              borderRadius: '50%',
              backgroundColor: '#0A0B0E',
              boxShadow: 'inset 0 0 2px rgba(255,255,255,0.25)',
            }}
          />

          {/* Android Material right icons: Wi-Fi, Signal triangle, Battery */}
          <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(8 * scale) }}>
            <svg width={Math.round(18 * scale)} height={Math.round(14 * scale)} viewBox="0 0 20 16" fill="none">
              <path d="M10 14.5L1.5 5.2C6.2 1.2 13.8 1.2 18.5 5.2L10 14.5Z" fill={statusColor} />
            </svg>
            <svg width={Math.round(15 * scale)} height={Math.round(14 * scale)} viewBox="0 0 16 16" fill="none">
              <path d="M1 15L15 1V15H1Z" fill={statusColor} />
            </svg>
            <svg width={Math.round(13 * scale)} height={Math.round(16 * scale)} viewBox="0 0 12 18" fill="none">
              <rect x="4" y="0.5" width="4" height="2" rx="0.5" fill={statusColor} />
              <rect x="1.5" y="2.5" width="9" height="15" rx="1.5" fill={statusColor} />
            </svg>
          </div>
        </div>
        )}

        {/* Screen content */}
        <div
          style={{
            position: 'relative',
            zIndex: 4,
            flex: 1,
            display: 'flex',
            flexDirection: 'column',
            overflow: 'hidden',
          }}
        >
          {children}
        </div>

        {/* Android gesture pill */}
        <div
          style={{
            position: 'relative',
            zIndex: 5,
            height: Math.round(24 * scale),
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
          }}
        >
          <div
            style={{
              width: Math.round(132 * scale),
              height: Math.round(5 * scale),
              borderRadius: 99,
              backgroundColor: isLight ? 'rgba(24,26,27,0.32)' : 'rgba(247,244,236,0.35)',
            }}
          />
        </div>
      </div>
    </div>
  );
};
