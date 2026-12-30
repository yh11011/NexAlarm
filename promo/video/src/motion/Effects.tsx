import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { TOKENS } from '../theme/tokens';

/**
 * Tactile expanding double shockwave ring + 8 radial metallic-gold micro-sparks.
 * Triggered on toggle flips, Send presses, or midnight beats.
 */
export const TapBurstFx: React.FC<{
  /** Normalized effect progress 0..1 */
  progress: number;
  size?: number;
  color?: string;
  sparkCount?: number;
}> = ({ progress: p, size = 140, color = TOKENS.dark.goldLight, sparkCount = 8 }) => {
  if (p <= 0.001 || p >= 0.999) return null;

  const ring1Scale = interpolate(p, [0, 1], [0.25, 1.85]);
  const ring1Opacity = interpolate(p, [0, 0.2, 0.72, 1], [0, 0.95, 0.45, 0]);
  const ring2Scale = interpolate(p, [0.1, 1], [0.2, 2.35], { extrapolateLeft: 'clamp' });
  const ring2Opacity = interpolate(p, [0.1, 0.35, 1], [0, 0.55, 0], { extrapolateLeft: 'clamp' });

  return (
    <div
      style={{
        position: 'relative',
        width: size,
        height: size,
        pointerEvents: 'none',
      }}
    >
      {/* Core flash */}
      <div
        style={{
          position: 'absolute',
          inset: size * 0.28,
          borderRadius: '50%',
          background: `radial-gradient(circle, ${color} 0%, rgba(212,175,55,0) 72%)`,
          opacity: interpolate(p, [0, 0.16, 0.55], [0, 0.9, 0], { extrapolateRight: 'clamp' }),
          transform: `scale(${interpolate(p, [0, 0.55], [0.4, 1.9], { extrapolateRight: 'clamp' }).toFixed(3)})`,
        }}
      />

      {/* Primary shockwave ring */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          borderRadius: '50%',
          border: `3px solid ${color}`,
          boxShadow: `0 0 24px ${color}`,
          transform: `scale(${ring1Scale.toFixed(3)})`,
          opacity: ring1Opacity,
        }}
      />

      {/* Secondary echo ring */}
      <div
        style={{
          position: 'absolute',
          inset: 0,
          borderRadius: '50%',
          border: `1.5px solid ${TOKENS.dark.goldMid}`,
          transform: `scale(${ring2Scale.toFixed(3)})`,
          opacity: ring2Opacity,
        }}
      />

      {/* Radial golden micro-sparks */}
      {Array.from({ length: sparkCount }, (_, idx) => {
        const angle = (idx / sparkCount) * Math.PI * 2 + 0.28;
        const dist = interpolate(p, [0, 0.85], [size * 0.18, size * 0.98], { extrapolateRight: 'clamp' });
        const len = interpolate(p, [0, 0.35, 0.85], [6, 20, 4], { extrapolateRight: 'clamp' });
        const sparkAlpha = interpolate(p, [0, 0.15, 0.7, 0.95], [0, 1, 0.65, 0], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        });
        const x = Math.cos(angle) * dist;
        const y = Math.sin(angle) * dist;
        const deg = (angle * 180) / Math.PI;
        return (
          <div
            key={idx}
            style={{
              position: 'absolute',
              left: '50%',
              top: '50%',
              width: len,
              height: 3,
              borderRadius: 99,
              background: color,
              boxShadow: `0 0 10px ${color}`,
              transform: `translate(-50%, -50%) translate3d(${x.toFixed(1)}px, ${y.toFixed(1)}px, 0) rotate(${deg.toFixed(1)}deg)`,
              opacity: sparkAlpha,
            }}
          />
        );
      })}
    </div>
  );
};

/**
 * Multi-ring concentric water-ink & bronze-gold ripple expanding across a phone screen
 * when the paper airplane pierces the display.
 */
export const WaterRippleFx: React.FC<{
  /** Normalized progress 0..1 */
  progress: number;
  /** Origin X percentage inside container (default 50%) */
  originX?: number;
  /** Origin Y percentage inside container (default 44%) */
  originY?: number;
  theme?: 'gallery' | 'night';
}> = ({ progress: p, originX = 50, originY = 44, theme = 'gallery' }) => {
  if (p <= 0.001 || p >= 0.999) return null;

  const isGallery = theme === 'gallery';
  const primary = isGallery ? TOKENS.gallery.bronzeAccent : TOKENS.dark.goldLight;
  const secondary = isGallery ? 'rgba(24, 26, 27, 0.42)' : 'rgba(212, 175, 55, 0.55)';

  const rings = [
    { delay: 0, maxScale: 3.1, stroke: 5, color: primary, glow: true },
    { delay: 0.12, maxScale: 2.75, stroke: 3.2, color: secondary, glow: false },
    { delay: 0.24, maxScale: 2.35, stroke: 2.2, color: primary, glow: false },
    { delay: 0.36, maxScale: 1.9, stroke: 1.5, color: secondary, glow: false },
  ];

  // Central liquid-splash flash at exact plane pierce moment
  const impactFlash = interpolate(p, [0, 0.14, 0.42], [0, 0.85, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden', zIndex: 20 }}>
      {/* Soft radial ripple distortion wash */}
      <div
        style={{
          position: 'absolute',
          left: `${originX}%`,
          top: `${originY}%`,
          width: 340,
          height: 340,
          marginLeft: -170,
          marginTop: -170,
          borderRadius: '50%',
          background: isGallery
            ? 'radial-gradient(circle, rgba(212,175,55,0.45) 0%, rgba(122,83,22,0.18) 42%, rgba(239,240,237,0) 74%)'
            : 'radial-gradient(circle, rgba(247,231,180,0.5) 0%, rgba(212,175,55,0.18) 42%, rgba(9,11,15,0) 74%)',
          transform: `scale(${interpolate(p, [0, 0.55], [0.2, 2.4], { extrapolateRight: 'clamp' }).toFixed(3)})`,
          opacity: impactFlash,
        }}
      />

      {/* Concentric water ripples */}
      {rings.map((ring, idx) => {
        const localP = interpolate(p, [ring.delay, Math.min(1, ring.delay + 0.68)], [0, 1], {
          extrapolateLeft: 'clamp',
          extrapolateRight: 'clamp',
        });
        if (localP <= 0.001 || localP >= 0.999) return null;
        const scale = interpolate(localP, [0, 1], [0.06, ring.maxScale]);
        const alpha = interpolate(localP, [0, 0.16, 0.65, 1], [0, 0.92, 0.48, 0]);
        return (
          <div
            key={idx}
            style={{
              position: 'absolute',
              left: `${originX}%`,
              top: `${originY}%`,
              width: 320,
              height: 320,
              marginLeft: -160,
              marginTop: -160,
              borderRadius: '50%',
              border: `${ring.stroke}px solid ${ring.color}`,
              boxShadow: ring.glow
                ? isGallery
                  ? '0 0 28px rgba(122, 83, 22, 0.35), inset 0 0 18px rgba(212, 175, 55, 0.25)'
                  : '0 0 34px rgba(247, 231, 180, 0.65)'
                : 'none',
              transform: `scale(${scale.toFixed(3)})`,
              opacity: alpha,
            }}
          />
        );
      })}
    </AbsoluteFill>
  );
};

/**
 * Directional high-speed kinetic light streaks rendered at the peak velocity of whip transitions.
 */
export const SpeedStreaksFx: React.FC<{
  /** Peak intensity 0..1 */
  intensity: number;
  direction?: 'horizontal' | 'vertical' | 'radial';
  variant?: 'dark' | 'gallery';
}> = ({ intensity, direction = 'horizontal', variant = 'dark' }) => {
  if (intensity <= 0.02) return null;
  const color = variant === 'gallery' ? 'rgba(122, 83, 22, 0.55)' : 'rgba(247, 231, 180, 0.65)';
  const streaks = [14, 27, 42, 58, 71, 86];

  if (direction === 'radial') {
    return (
      <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden', opacity: intensity }}>
        {Array.from({ length: 12 }, (_, idx) => {
          const deg = idx * 30 + 12;
          return (
            <div
              key={idx}
              style={{
                position: 'absolute',
                left: '50%',
                top: '50%',
                width: '72%',
                height: 2.5,
                transformOrigin: '0% 50%',
                transform: `rotate(${deg}deg) translateX(120px)`,
                background: `linear-gradient(90deg, transparent 0%, ${color} 45%, transparent 100%)`,
                opacity: 0.45 + (idx % 3) * 0.18,
              }}
            />
          );
        })}
      </AbsoluteFill>
    );
  }

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden', opacity: intensity }}>
      {streaks.map((pct, idx) =>
        direction === 'horizontal' ? (
          <div
            key={idx}
            style={{
              position: 'absolute',
              top: `${pct}%`,
              left: '-10%',
              width: '120%',
              height: idx % 2 === 0 ? 3 : 1.5,
              background: `linear-gradient(90deg, transparent 0%, ${color} 48%, transparent 100%)`,
              opacity: 0.35 + (idx % 3) * 0.2,
            }}
          />
        ) : (
          <div
            key={idx}
            style={{
              position: 'absolute',
              left: `${pct}%`,
              top: '-10%',
              height: '120%',
              width: idx % 2 === 0 ? 3 : 1.5,
              background: `linear-gradient(180deg, transparent 0%, ${color} 48%, transparent 100%)`,
              opacity: 0.35 + (idx % 3) * 0.2,
            }}
          />
        ),
      )}
    </AbsoluteFill>
  );
};

/**
 * Vertical golden energy scan-beam + shockwave for Scene 3's 00:00 automatic switch.
 */
export const MidnightBeamFx: React.FC<{ progress: number }> = ({ progress: p }) => {
  if (p <= 0.001 || p >= 0.999) return null;
  const yPct = interpolate(p, [0, 1], [-12, 112]);
  const alpha = interpolate(p, [0, 0.18, 0.72, 1], [0, 0.95, 0.72, 0]);

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', overflow: 'hidden', zIndex: 15 }}>
      <div
        style={{
          position: 'absolute',
          left: 0,
          right: 0,
          top: `${yPct}%`,
          height: 86,
          marginTop: -43,
          background:
            'linear-gradient(180deg, rgba(212,175,55,0) 0%, rgba(247,231,180,0.45) 48%, rgba(212,175,55,0.85) 50%, rgba(247,231,180,0.35) 54%, rgba(212,175,55,0) 100%)',
          opacity: alpha,
        }}
      />
      <div
        style={{
          position: 'absolute',
          left: 0,
          right: 0,
          top: `${yPct}%`,
          height: 3,
          background: 'linear-gradient(90deg, transparent 0%, #F7E7B4 35%, #FFFFFF 50%, #F7E7B4 65%, transparent 100%)',
          boxShadow: '0 0 28px rgba(247, 231, 180, 0.95), 0 0 60px rgba(212, 175, 55, 0.65)',
          opacity: alpha,
        }}
      />
    </AbsoluteFill>
  );
};

export interface CubicBezierPoint {
  x: number;
  y: number;
}

const evalBezier = (
  p0: CubicBezierPoint,
  p1: CubicBezierPoint,
  p2: CubicBezierPoint,
  p3: CubicBezierPoint,
  t: number,
): CubicBezierPoint => {
  const u = 1 - t;
  return {
    x: u * u * u * p0.x + 3 * u * u * t * p1.x + 3 * u * t * t * p2.x + t * t * t * p3.x,
    y: u * u * u * p0.y + 3 * u * u * t * p1.y + 3 * u * t * t * p2.y + t * t * t * p3.y,
  };
};

/**
 * 3D-shaded metallic-gold origami Paper Airplane flying along a sweeping cubic Bezier arc
 * with a live trailing golden ribbon wake & stardust particles, diving straight into the phone!
 */
export const PaperAirplaneFx: React.FC<{
  /** Normalized flight progress 0..1 (0 = freshly folded from PromptBox, 1 = pierced into phone) */
  flightProgress: number;
  width: number;
  height: number;
  p0: CubicBezierPoint;
  p1: CubicBezierPoint;
  p2: CubicBezierPoint;
  p3: CubicBezierPoint;
  /** Appear pop scale (0..1) right as box finishes imploding */
  appearScale?: number;
}> = ({ flightProgress: t, width, height, p0, p1, p2, p3, appearScale = 1 }) => {
  if (appearScale <= 0.01 || t >= 0.999) return null;

  const clampedT = Math.max(0, Math.min(1, t));
  const pos = evalBezier(p0, p1, p2, p3, clampedT);
  const ahead = evalBezier(p0, p1, p2, p3, Math.min(1, clampedT + 0.02));
  const behind = evalBezier(p0, p1, p2, p3, Math.max(0, clampedT - 0.02));
  const angleRad = Math.atan2(ahead.y - behind.y, ahead.x - behind.x);
  const angleDeg = (angleRad * 180) / Math.PI;

  // Dynamic foreshortening: plane scales UP mid-arc (banking near camera) then dives sharply into phone screen!
  const arcScale =
    appearScale *
    interpolate(clampedT, [0, 0.35, 0.78, 0.94, 1], [0.85, 1.38, 1.15, 0.72, 0.16], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    });
  const planeOpacity = interpolate(clampedT, [0, 0.88, 1], [1, 1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  // Compute live curved ribbon trail points behind the plane
  const trailSpan = 0.34;
  const trailSamples = 18;
  const trailPts: CubicBezierPoint[] = [];
  for (let i = 0; i <= trailSamples; i++) {
    const sampleT = Math.max(0, clampedT - (1 - i / trailSamples) * trailSpan);
    trailPts.push(evalBezier(p0, p1, p2, p3, sampleT));
  }
  const pathD = trailPts
    .map((pt, i) => `${i === 0 ? 'M' : 'L'} ${pt.x.toFixed(1)} ${pt.y.toFixed(1)}`)
    .join(' ');

  // Trailing golden stardust embers
  const particles = [0.06, 0.11, 0.17, 0.23, 0.3].map((lag, idx) => {
    const pt = evalBezier(p0, p1, p2, p3, Math.max(0, clampedT - lag));
    const jitterX = Math.sin(idx * 9.3 + clampedT * 22) * (10 + idx * 4);
    const jitterY = Math.cos(idx * 7.1 + clampedT * 19) * (10 + idx * 4);
    const alpha = Math.max(0, (1 - lag / 0.34) * (clampedT > lag ? 0.9 : 0) * planeOpacity);
    return {
      x: pt.x + jitterX,
      y: pt.y + jitterY,
      r: Math.max(2.5, 6.5 - idx * 0.9),
      alpha,
    };
  });

  return (
    <AbsoluteFill style={{ pointerEvents: 'none', zIndex: 40, overflow: 'hidden' }}>
      {/* Live glowing golden flight ribbon wake */}
      <svg width={width} height={height} style={{ position: 'absolute', inset: 0 }}>
        <defs>
          <linearGradient id="nexPlaneTrail" x1="0%" y1="0%" x2="100%" y2="0%">
            <stop offset="0%" stopColor="#D4AF37" stopOpacity="0" />
            <stop offset="55%" stopColor="#F7E7B4" stopOpacity="0.65" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.95" />
          </linearGradient>
          <linearGradient id="nexWingTop" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#FFF7D9" />
            <stop offset="50%" stopColor="#E6C255" />
            <stop offset="100%" stopColor="#9A6E20" />
          </linearGradient>
          <linearGradient id="nexWingFold" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#B88929" />
            <stop offset="100%" stopColor="#5C3E0E" />
          </linearGradient>
          <linearGradient id="nexWingBottom" x1="0%" y1="0%" x2="100%" y2="100%">
            <stop offset="0%" stopColor="#F7E7B4" />
            <stop offset="100%" stopColor="#C89B2E" />
          </linearGradient>
        </defs>

        {clampedT > 0.01 && (
          <>
            <path
              d={pathD}
              fill="none"
              stroke="rgba(212, 175, 55, 0.32)"
              strokeWidth={18}
              strokeLinecap="round"
              opacity={planeOpacity * 0.75}
            />
            <path
              d={pathD}
              fill="none"
              stroke="url(#nexPlaneTrail)"
              strokeWidth={5.5}
              strokeLinecap="round"
              opacity={planeOpacity}
            />
          </>
        )}

        {particles.map((pt, i) => (
          <circle
            key={i}
            cx={pt.x}
            cy={pt.y}
            r={pt.r}
            fill={i % 2 === 0 ? '#FFF6D4' : '#D4AF37'}
            opacity={pt.alpha}
          />
        ))}
      </svg>

      {/* Origami 3D Metallic-Gold Paper Airplane */}
      <div
        style={{
          position: 'absolute',
          left: pos.x,
          top: pos.y,
          width: 148,
          height: 148,
          marginLeft: -74,
          marginTop: -74,
          transform: `rotate(${angleDeg.toFixed(2)}deg) scale(${arcScale.toFixed(4)})`,
          opacity: planeOpacity,
          filter: 'drop-shadow(0 18px 28px rgba(0, 0, 0, 0.45)) drop-shadow(0 0 24px rgba(247, 231, 180, 0.65))',
        }}
      >
        {/* Nose cone points RIGHT (+X) at 0deg so atan2 rotation aligns flight heading naturally */}
        <svg width="148" height="148" viewBox="0 0 148 148" fill="none">
          {/* Upper main wing */}
          <polygon points="138,74 14,22 44,74" fill="url(#nexWingTop)" stroke="#FFF6D4" strokeWidth="1.4" />
          {/* Inner recessed dark fold crease */}
          <polygon points="138,74 44,74 34,98" fill="url(#nexWingFold)" />
          {/* Lower wing */}
          <polygon points="138,74 44,74 16,124" fill="url(#nexWingBottom)" stroke="#F7E7B4" strokeWidth="1.2" />
          {/* Highlight spine */}
          <line x1="138" y1="74" x2="44" y2="74" stroke="#FFFFFF" strokeWidth="2" strokeOpacity="0.85" />
        </svg>
      </div>
    </AbsoluteFill>
  );
};
