import React from 'react';
import { AbsoluteFill, Img, staticFile } from 'remotion';
import { useCameraState } from '../motion/CameraRig';
import { useSceneTime } from '../motion/time';
import { TOKENS } from '../theme/tokens';

interface GoldFleck {
  x: number;
  y: number;
  size: number;
  baseAlpha: number;
  phase: number;
  speedRadPerSec: number;
  rotate: number;
  depth: number; // 0.35 (far) .. 1.0 (near) for multi-plane drift
}

// Deterministic sprinkled gold-leaf specks (pre-computed, zero runtime allocations)
const GOLD_FLECKS: GoldFleck[] = Array.from({ length: 44 }, (_, i) => {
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
    baseAlpha: 0.13 + (i % 5) * 0.05,
    phase: i * 0.85,
    speedRadPerSec: 1.2 + (i % 4) * 0.45,
    rotate: (i * 37) % 180,
    depth: i % 3 === 0 ? 0.95 : i % 3 === 1 ? 0.6 : 0.35,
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
  const { mountedSec } = useSceneTime();
  const camera = useCameraState();
  const isGallery = variant === 'gallery';

  // Slightly oversized + off-center framing for ink_night_bg.webp removes the vertical folding-screen hinge seam
  const imgScale = (isGallery ? 1.08 : 1.26) * camera.bgZoom;
  const imgShiftX = (isGallery ? 0 : -85) + camera.bgPanX;
  const imgShiftY = camera.bgPanY;

  return (
    <AbsoluteFill
      style={{
        backgroundColor: isGallery ? TOKENS.gallery.canvasBg : TOKENS.dark.canvasBg,
        overflow: 'hidden',
      }}
    >
      {/* Parallax water-ink panoramic painting */}
      <Img
        src={staticFile(isGallery ? 'assets/ink_gallery_bg.webp' : 'assets/ink_night_bg.webp')}
        style={{
          position: 'absolute',
          inset: '-6%',
          width: '112%',
          height: '112%',
          objectFit: 'cover',
          objectPosition: isGallery ? '50% 50%' : '26% 48%',
          opacity: isGallery ? 0.34 : 0.4,
          transform: `translate3d(${imgShiftX.toFixed(2)}px, ${imgShiftY.toFixed(2)}px, 0) scale(${imgScale.toFixed(4)})`,
          transformOrigin: '50% 50%',
          willChange: 'transform',
        }}
      />

      {/* Atmospheric wash & soft vignette */}
      <AbsoluteFill
        style={{
          background: isGallery
            ? 'radial-gradient(ellipse at 50% 42%, rgba(239,240,237,0.34) 0%, rgba(239,240,237,0.82) 72%, rgba(224,225,220,0.95) 100%)'
            : `radial-gradient(ellipse at 50% 44%, rgba(12,15,22,0.40) 0%, rgba(9,11,15,${vignetteStrength}) 72%, rgba(5,6,9,0.96) 100%)`,
        }}
      />

      {/* Multi-depth sprinkled gold-leaf particles drifting gently in seconds */}
      <AbsoluteFill style={{ pointerEvents: 'none' }}>
        {GOLD_FLECKS.map((f, idx) => {
          const twinkle = 0.58 + 0.42 * Math.sin(mountedSec * f.speedRadPerSec + f.phase);
          const alpha = f.baseAlpha * twinkle * (isGallery ? 0.5 : 1);
          const driftY = Math.sin(mountedSec * 0.55 + f.phase) * 9 * f.depth;
          const parallaxX = camera.bgPanX * f.depth * 1.15;
          const parallaxY = camera.bgPanY * f.depth * 1.15 + driftY;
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
                transform: `translate3d(${parallaxX.toFixed(1)}px, ${parallaxY.toFixed(1)}px, 0) rotate(${f.rotate}deg)`,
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
