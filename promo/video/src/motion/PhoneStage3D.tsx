import React from 'react';
import { Img, OffthreadVideo, staticFile } from 'remotion';
import { PhoneFrame } from '../components/PhoneFrame';
import { useCameraState } from './CameraRig';
import { oscillate, useSceneTime } from './time';

export interface MediaScreenSource {
  type: 'image' | 'video';
  /** Relative path inside `public/` (passed to staticFile) or absolute URL */
  src: string;
  objectFit?: 'cover' | 'contain';
  startFromSec?: number;
}

export interface PhoneStage3DProps {
  width: number;
  height: number;
  theme?: 'night' | 'gallery' | 'song';
  statusTime?: string;
  showShimmer?: boolean;
  /** Additional 3D pitch in degrees (added on top of CameraRig tiltX) */
  rotateX?: number;
  /** Additional 3D yaw in degrees (added on top of CameraRig tiltY) */
  rotateY?: number;
  /** Additional 2D z-rotation in degrees */
  rotateZ?: number;
  /** Additional vertical offset in px */
  translateY?: number;
  /** Additional horizontal offset in px */
  translateX?: number;
  /** Additional scale multiplier */
  scale?: number;
  /** Subtle ambient floating height in px (set 0 to disable) */
  ambientFloatPx?: number;
  /** Optional real screenshot or screen recording drop-in slot (replaces React children) */
  media?: MediaScreenSource;
  /** Whether to hide the synthetic Android status bar when showing a full-frame real screenshot */
  hideStatusBarForMedia?: boolean;
  children?: React.ReactNode;
}

const clampAngle = (deg: number, maxDeg = 14): number => Math.max(-maxDeg, Math.min(maxDeg, deg));

/**
 * 3D hardware presentation stage wrapping PhoneFrame.
 * - Applies true CSS 3D perspective with angle bounds (`±14°`) so UI stays razor-sharp.
 * - Dynamically shifts specular glass highlight and ground shadow as `rotateY` changes.
 * - Supports both interactive React UI children AND drop-in real screenshots / screen recordings.
 */
export const PhoneStage3D: React.FC<PhoneStage3DProps> = ({
  width,
  height,
  theme = 'night',
  statusTime = '07:00',
  showShimmer = true,
  rotateX = 0,
  rotateY = 0,
  rotateZ = 0,
  translateX = 0,
  translateY = 0,
  scale = 1,
  ambientFloatPx = 3.5,
  media,
  hideStatusBarForMedia = true,
  children,
}) => {
  const { timeSec, fps } = useSceneTime();
  const camera = useCameraState();

  const rx = clampAngle(rotateX + camera.tiltX);
  const ry = clampAngle(rotateY + camera.tiltY);
  const floatY = ambientFloatPx > 0 ? oscillate(timeSec, 4.6, 0.5) * ambientFloatPx : 0;

  // Angle-reactive diagonal glass reflection sweeps realistically across the bezel & glass
  const reflectionPos = 50 - ry * 3.8 + rx * 1.4;
  const reflectionOpacity = theme === 'gallery' ? 0.14 : 0.19;
  const shadowShiftX = -ry * 2.2;
  const shadowShiftY = 26 + rx * 1.6 + floatY * 0.5;
  const outerRadius = Math.round(width * 0.088);

  const resolveSrc = (src: string) =>
    src.startsWith('http://') || src.startsWith('https://') || src.startsWith('/')
      ? src
      : staticFile(src);

  const screenContent = media ? (
    <div style={{ position: 'absolute', inset: 0, backgroundColor: '#000' }}>
      {media.type === 'video' ? (
        <OffthreadVideo
          src={resolveSrc(media.src)}
          muted
          startFrom={Math.round((media.startFromSec ?? 0) * fps)}
          style={{
            width: '100%',
            height: '100%',
            objectFit: media.objectFit ?? 'cover',
          }}
        />
      ) : (
        <Img
          src={resolveSrc(media.src)}
          style={{
            width: '100%',
            height: '100%',
            objectFit: media.objectFit ?? 'cover',
          }}
        />
      )}
    </div>
  ) : (
    children
  );

  return (
    <div
      style={{
        perspective: 1800,
        perspectiveOrigin: '50% 48%',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <div
        style={{
          position: 'relative',
          transformStyle: 'preserve-3d',
          transform: `translate3d(${translateX.toFixed(2)}px, ${(translateY + floatY).toFixed(2)}px, 0) scale(${scale.toFixed(4)}) rotateX(${rx.toFixed(3)}deg) rotateY(${ry.toFixed(3)}deg) rotateZ(${rotateZ.toFixed(3)}deg)`,
          willChange: 'transform',
        }}
      >
        {/* Dynamic soft drop shadow responding to 3D tilt */}
        <div
          style={{
            position: 'absolute',
            inset: 14,
            borderRadius: outerRadius,
            transform: `translate3d(${shadowShiftX.toFixed(1)}px, ${shadowShiftY.toFixed(1)}px, -20px) scale(0.96)`,
            background:
              theme === 'gallery'
                ? 'radial-gradient(ellipse at 50% 50%, rgba(20,24,30,0.28) 0%, rgba(20,24,30,0.08) 58%, rgba(20,24,30,0) 80%)'
                : 'radial-gradient(ellipse at 50% 50%, rgba(0,0,0,0.72) 0%, rgba(0,0,0,0.32) 55%, rgba(0,0,0,0) 82%)',
            pointerEvents: 'none',
          }}
        />

        <PhoneFrame
          width={width}
          height={height}
          theme={theme}
          statusTime={statusTime}
          showShimmer={showShimmer}
          hideStatusBar={Boolean(media && hideStatusBarForMedia)}
        >
          {screenContent}
        </PhoneFrame>

        {/* Angle-reactive specular glass highlight overlay */}
        <div
          style={{
            position: 'absolute',
            inset: 0,
            borderRadius: outerRadius,
            overflow: 'hidden',
            pointerEvents: 'none',
          }}
        >
          <div
            style={{
              position: 'absolute',
              top: '-30%',
              bottom: '-30%',
              left: `${reflectionPos - 18}%`,
              width: '36%',
              transform: 'rotate(18deg)',
              background:
                'linear-gradient(90deg, rgba(255,255,255,0) 0%, rgba(247,231,180,0.55) 48%, rgba(255,255,255,0) 100%)',
              opacity: reflectionOpacity * (0.55 + Math.min(1, Math.abs(ry) / 8) * 0.8),
            }}
          />
        </div>
      </div>
    </div>
  );
};
