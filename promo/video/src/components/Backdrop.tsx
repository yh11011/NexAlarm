import React from 'react';
import { AbsoluteFill, Img, staticFile, useCurrentFrame } from 'remotion';
import { TOKENS } from '../theme/tokens';

interface GoldFleck {
  x: number;
  y: number;
  size: number;
  baseAlpha: number;
  phase: number;
  speed: number;
  rotate: number;
}

// Deterministic sprinkled gold-leaf specks (pre-computed, zero runtime allocations)
const GOLD_FLECKS: GoldFleck[] = Array.from({ length: 42 }, (_, i) => {
  const s1 = Math.sin(i * 12.9898 + 4.1414) * 43758.5453;
  const r1 = s1 - Math.floor(s1);
  const s2 = Math.sin(i * 78.233 + 1.919) * 24634.6345;
  const r2 = s2 - Math.floor(s2);
  const s3 = Math.sin(i * 39.425 + 7.77) * 19384.1234;
  const r3 = s3 - Math.floor(s3);
  return {
    x: r1 * 96 + 2,
    y: r2 * 96 + 2,
    size: 2.2 + r3 * 4.2,
    baseAlpha: 0.14 + (i % 5) * 0.055,
    phase: i * 0.85,
    speed: 0.045 + (i % 4) * 0.015,
    rotate: (i * 37) % 180,
  };
});

export interface BackdropProps {
  variant?: 'dark' | 'gallery';
  showFrame?: boolean;
  vignetteStrength?: number;
}

export const Backdrop: React.FC<BackdropProps> = ({
  variant = 'dark',
  showFrame = true,
  vignetteStrength = 0.78,
}) => {
  const frame = useCurrentFrame();
  const isGallery = variant === 'gallery';

  return (
    <AbsoluteFill
      style={{
        backgroundColor: isGallery ? TOKENS.gallery.canvasBg : TOKENS.dark.canvasBg,
        overflow: 'hidden',
      }}
    >
      {/* Static water-ink panoramic painting (no panning to avoid clashing with foreground) */}
      <Img
        src={staticFile(isGallery ? 'assets/ink_gallery_bg.webp' : 'assets/ink_night_bg.webp')}
        style={{
          position: 'absolute',
          inset: 0,
          width: '100%',
          height: '100%',
          objectFit: 'cover',
          opacity: isGallery ? 0.32 : 0.42,
        }}
      />

      {/* Atmospheric wash & soft vignette */}
      <AbsoluteFill
        style={{
          background: isGallery
            ? `radial-gradient(ellipse at 50% 42%, rgba(239,240,237,0.35) 0%, rgba(239,240,237,0.82) 72%, rgba(224,225,220,0.94) 100%)`
            : `radial-gradient(ellipse at 50% 44%, rgba(12,15,22,0.42) 0%, rgba(9,11,15,${vignetteStrength}) 72%, rgba(5,6,9,0.95) 100%)`,
        }}
      />

      {/* Sprinkled gold-leaf particles (low opacity, no CSS blur filters) */}
      <AbsoluteFill style={{ pointerEvents: 'none' }}>
        {GOLD_FLECKS.map((f, idx) => {
          const twinkle = 0.6 + 0.4 * Math.sin(frame * f.speed + f.phase);
          const alpha = f.baseAlpha * twinkle * (isGallery ? 0.55 : 1);
          return (
            <div
              key={idx}
              style={{
                position: 'absolute',
                left: `${f.x}%`,
                top: `${f.y}%`,
                width: f.size,
                height: f.size * 0.78,
                borderRadius: idx % 3 === 0 ? '50%' : 1,
                transform: `rotate(${f.rotate}deg)`,
                background: isGallery
                  ? TOKENS.gallery.bronzeAccent
                  : idx % 2 === 0
                    ? TOKENS.dark.goldLight
                    : TOKENS.dark.goldMid,
                opacity: alpha,
              }}
            />
          );
        })}
      </AbsoluteFill>

      {/* Hairline metallic gold outer frame */}
      {showFrame && (
        <div
          style={{
            position: 'absolute',
            inset: 28,
            borderRadius: 16,
            border: isGallery
              ? '1px solid rgba(122, 83, 22, 0.22)'
              : '1px solid rgba(212, 175, 55, 0.24)',
            pointerEvents: 'none',
          }}
        >
          {/* Four corner gold ticks */}
          {[
            { top: -1, left: -1, borderTop: '2px solid', borderLeft: '2px solid', borderTopLeftRadius: 16 },
            { top: -1, right: -1, borderTop: '2px solid', borderRight: '2px solid', borderTopRightRadius: 16 },
            { bottom: -1, left: -1, borderBottom: '2px solid', borderLeft: '2px solid', borderBottomLeftRadius: 16 },
            { bottom: -1, right: -1, borderBottom: '2px solid', borderRight: '2px solid', borderBottomRightRadius: 16 },
          ].map((pos, idx) => (
            <div
              key={idx}
              style={{
                position: 'absolute',
                width: 24,
                height: 24,
                ...pos,
                borderColor: isGallery ? 'rgba(122, 83, 22, 0.65)' : TOKENS.dark.goldMid,
              }}
            />
          ))}
        </div>
      )}
    </AbsoluteFill>
  );
};
