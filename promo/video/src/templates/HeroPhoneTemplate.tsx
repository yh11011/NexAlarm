import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { Backdrop } from '../components/Backdrop';
import { Headline } from '../components/Headline';
import { useSceneLayout } from '../layout';
import {
  CameraRig,
  EASE,
  PhoneStage3D,
  SPRING,
  SceneTransitionLayer,
  springSec,
  useCameraState,
  useSceneTime,
} from '../motion';
import type { CameraKeyframe, MediaScreenSource, TransitionKind } from '../motion';

export interface HeroPhoneTemplateProps {
  headline: string;
  sub: string;
  proBadge?: string;
  phoneTheme?: 'night' | 'gallery' | 'song';
  backdropVariant?: 'dark' | 'gallery';
  statusTime?: string;
  enter?: TransitionKind;
  exit?: TransitionKind;
  /** Declarative macro zoom / pan / 3D tilt camera keyframes for the Phone World Stage */
  cameraKeyframes?: readonly CameraKeyframe[];
  /** Disable phone entrance spring (used when entering via phoneMatchCut) */
  skipPhoneEntrance?: boolean;
  /** Optional extra badge/chip rendered below the headline in landscape mode */
  landscapeExtra?: React.ReactNode;
  /** Dual-track slot A: drop in a real screenshot or screen recording */
  media?: MediaScreenSource;
  /** Dual-track slot B: interactive React UI inside the phone */
  children?: React.ReactNode;
}

const DEFAULT_HERO_CAMERA: readonly CameraKeyframe[] = [
  { atSec: 0, zoom: 1.0, panX: 0, panY: 0, tiltX: 4, tiltY: -5 },
  { atSec: 1.0, zoom: 1.02, panX: 0, panY: 0, tiltX: 0, tiltY: -1.5, easing: EASE.appleOut },
  { atSec: 4.5, zoom: 1.04, panX: 0, panY: -4, tiltX: 0, tiltY: 1.5, easing: EASE.cinematic },
];

/**
 * Independent HUD headline that gracefully softens & floats above a subtle scrim
 * whenever the World Camera plunges into a >1.25x macro close-up, preventing any clipping
 * or clash with zoomed UI details.
 */
const AdaptiveHeroHud: React.FC<{
  headline: string;
  sub: string;
  proBadge?: string;
  backdropVariant: 'dark' | 'gallery';
  landscapeExtra?: React.ReactNode;
}> = ({ headline, sub, proBadge, backdropVariant, landscapeExtra }) => {
  const { durationSec } = useSceneTime();
  const layout = useSceneLayout();
  const camera = useCameraState();

  // When camera plunges deep into macro (zoom > 1.25), add soft readability scrim & slight duck
  const macroFactor = interpolate(camera.zoom, [1.18, 1.65], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });
  const isDark = backdropVariant === 'dark';

  if (layout.isLandscape) {
    // In 16:9, smoothly glide & fade headline completely out during deep macro so zoomed phone owns center stage
    const hudOpacity = interpolate(macroFactor, [0, 0.72], [1, 0], {
      extrapolateLeft: 'clamp',
      extrapolateRight: 'clamp',
    });
    const hudShiftX = macroFactor * 72;

    return (
      <AbsoluteFill
        style={{
          padding: `${layout.padY}px ${layout.padX}px`,
          display: 'flex',
          flexDirection: 'row',
          alignItems: 'center',
          justifyContent: 'center',
          gap: 96,
          pointerEvents: 'none',
        }}
      >
        {/* Invisible spacer matching phone width so headline aligns identically to stage */}
        <div style={{ width: layout.phoneWidth, flexShrink: 0 }} />
        <div
          style={{
            flex: 1,
            maxWidth: 820,
            opacity: hudOpacity,
            transform: `translate3d(${hudShiftX.toFixed(1)}px, 0, 0)`,
          }}
        >
          <Headline
            title={headline}
            sub={sub}
            proBadge={proBadge}
            align="left"
            variant={backdropVariant}
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
            delaySec={0.04}
            exitStartSec={durationSec - 0.32}
          />
          {landscapeExtra}
        </div>
      </AbsoluteFill>
    );
  }

  // Portrait 9:16: Top HUD zone stays safely pinned with adaptive top gradient scrim during macro zooms
  const hudScale = interpolate(macroFactor, [0, 1], [1, 0.9]);
  const hudY = interpolate(macroFactor, [0, 1], [0, -18]);
  const scrimAlpha = interpolate(macroFactor, [0, 1], [0, 0.88]);

  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      {scrimAlpha > 0.01 && (
        <div
          style={{
            position: 'absolute',
            top: 0,
            left: 0,
            right: 0,
            height: 440,
            background: isDark
              ? 'linear-gradient(180deg, rgba(9,11,15,0.95) 0%, rgba(9,11,15,0.72) 55%, rgba(9,11,15,0) 100%)'
              : 'linear-gradient(180deg, rgba(239,240,237,0.95) 0%, rgba(239,240,237,0.72) 55%, rgba(239,240,237,0) 100%)',
            opacity: scrimAlpha,
          }}
        />
      )}
      <div
        style={{
          padding: `${layout.padY}px ${layout.padX}px 0`,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          transform: `translate3d(0, ${hudY.toFixed(1)}px, 0) scale(${hudScale.toFixed(4)})`,
          transformOrigin: '50% 0%',
        }}
      >
        <Headline
          title={headline}
          sub={sub}
          proBadge={proBadge}
          align="center"
          variant={backdropVariant}
          titleSize={layout.headlineSize}
          subSize={layout.subSize}
          delaySec={0.04}
          exitStartSec={durationSec - 0.32}
        />
      </div>
    </AbsoluteFill>
  );
};

/**
 * Archetype B: Single hero phone with TRUE macro-capable CameraRig (up to 2.2x close-ups),
 * decoupled HUD headline that never clips, 3D hardware stage, and dual-track UI/media slots.
 */
export const HeroPhoneTemplate: React.FC<HeroPhoneTemplateProps> = ({
  headline,
  sub,
  proBadge,
  phoneTheme = 'night',
  backdropVariant = 'dark',
  statusTime = '07:00',
  enter = 'cameraPushThrough',
  exit = 'phoneMatchCut',
  cameraKeyframes = DEFAULT_HERO_CAMERA,
  skipPhoneEntrance = false,
  landscapeExtra,
  media,
  children,
}) => {
  const { timeSec, fps } = useSceneTime();
  const layout = useSceneLayout();

  const phoneSpring = skipPhoneEntrance ? 1 : springSec(timeSec, -0.06, fps, SPRING.heroPhone);
  const entryY = interpolate(phoneSpring, [0, 1], [72, 0]);
  const entryScale = interpolate(phoneSpring, [0, 1], [0.9, 1]);
  const entryPitch = interpolate(phoneSpring, [0, 1], [10, 0]);

  const phoneStage = (
    <PhoneStage3D
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme={phoneTheme}
      statusTime={statusTime}
      translateY={entryY}
      scale={entryScale}
      rotateX={entryPitch}
      media={media}
    >
      {children}
    </PhoneStage3D>
  );

  return (
    <SceneTransitionLayer
      enter={enter}
      exit={exit}
      variant={backdropVariant}
      enterSettleSec={0.46}
      exitLeadSec={0.34}
    >
      <CameraRig
        keyframes={cameraKeyframes}
        drift={{ zoomDelta: 0.016, panAmpX: 3.5, panAmpY: 2.5, periodSec: 7 }}
        backdrop={backdropVariant === 'gallery' ? <Backdrop variant="gallery" /> : undefined}
        hud={
          <AdaptiveHeroHud
            headline={headline}
            sub={sub}
            proBadge={proBadge}
            backdropVariant={backdropVariant}
            landscapeExtra={landscapeExtra}
          />
        }
      >
        {layout.isLandscape ? (
          <AbsoluteFill
            style={{
              padding: `${layout.padY}px ${layout.padX}px`,
              display: 'flex',
              flexDirection: 'row',
              alignItems: 'center',
              justifyContent: 'center',
              gap: 96,
            }}
          >
            {phoneStage}
            <div style={{ flex: 1, maxWidth: 820 }} />
          </AbsoluteFill>
        ) : (
          <AbsoluteFill
            style={{
              padding: `${layout.padY}px ${layout.padX}px 88px`,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'flex-end',
            }}
          >
            {phoneStage}
          </AbsoluteFill>
        )}
      </CameraRig>
    </SceneTransitionLayer>
  );
};
