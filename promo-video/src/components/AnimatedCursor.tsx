import React from 'react';
import { interpolate, spring, useCurrentFrame, useVideoConfig } from 'remotion';
import { BRAND } from '../theme';

interface AnimatedCursorProps {
  /** Target position in percentage of container (0-100) */
  targetX: number;
  targetY: number;
  /** Frame at which the tap happens */
  tapFrame: number;
  /** Frame when cursor starts moving in */
  enterFrame?: number;
}

export const AnimatedCursor: React.FC<AnimatedCursorProps> = ({
  targetX,
  targetY,
  tapFrame,
  enterFrame = Math.max(0, tapFrame - 35),
}) => {
  const frame = useCurrentFrame();
  const { fps } = useVideoConfig();

  if (frame < enterFrame || frame > tapFrame + 55) {
    return null;
  }

  const moveProgress = spring({
    frame: frame - enterFrame,
    fps,
    config: { damping: 18, stiffness: 120 },
  });

  const x = interpolate(moveProgress, [0, 1], [targetX + 18, targetX]);
  const y = interpolate(moveProgress, [0, 1], [targetY + 14, targetY]);

  const fadeIn = interpolate(frame, [enterFrame, enterFrame + 12], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const fadeOut = interpolate(frame, [tapFrame + 32, tapFrame + 52], [1, 0], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const opacity = Math.min(fadeIn, fadeOut);

  const pressDown = interpolate(
    frame,
    [tapFrame - 4, tapFrame, tapFrame + 10],
    [1, 0.82, 1],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );

  const rippleProgress = interpolate(frame, [tapFrame, tapFrame + 30], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div
      style={{
        position: 'absolute',
        left: `${x}%`,
        top: `${y}%`,
        transform: 'translate(-50%, -50%)',
        opacity,
        zIndex: 20,
        pointerEvents: 'none',
      }}
    >
      {/* Tap ripple ring */}
      {frame >= tapFrame && (
        <div
          style={{
            position: 'absolute',
            left: '50%',
            top: '50%',
            width: 84,
            height: 84,
            borderRadius: '50%',
            border: `3px solid ${BRAND.blue}`,
            backgroundColor: `${BRAND.blue}22`,
            transform: `translate(-50%, -50%) scale(${0.35 + rippleProgress * 1.15})`,
            opacity: 1 - rippleProgress,
          }}
        />
      )}

      {/* Touch orb */}
      <div
        style={{
          width: 34,
          height: 34,
          borderRadius: '50%',
          backgroundColor: 'rgba(244, 247, 251, 0.92)',
          border: `3px solid ${BRAND.blue}`,
          boxShadow: `0 6px 22px rgba(0,0,0,0.45), 0 0 18px ${BRAND.blue}88`,
          transform: `scale(${pressDown})`,
        }}
      />
    </div>
  );
};
