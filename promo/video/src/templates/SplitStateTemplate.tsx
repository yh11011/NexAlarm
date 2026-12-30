import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { Backdrop } from '../components/Backdrop';
import { Headline } from '../components/Headline';
import { useSceneLayout } from '../layout';
import {
  CameraRig,
  EASE,
  PhoneStage3D,
  SceneTransitionLayer,
  progress,
  useCameraState,
  useSceneTime,
} from '../motion';
import type { CameraKeyframe, TransitionKind } from '../motion';

export interface SplitStateTemplateProps {
  headline: string;
  sub: string;
  phoneTheme?: 'night' | 'gallery' | 'song';
  statusTime: string;
  /** Musical second when the state switch occurs (triggers macro focus + 3D tilt nod) */
  switchSec: number;
  enter?: TransitionKind;
  exit?: TransitionKind;
  cameraKeyframes?: readonly CameraKeyframe[];
  children: React.ReactNode;
}

const SplitHud: React.FC<{ headline: string; sub: string }> = ({ headline, sub }) => {
  const { durationSec } = useSceneTime();
  const layout = useSceneLayout();
  const camera = useCameraState();
  const macroFactor = interpolate(camera.zoom, [1.18, 1.65], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  if (layout.isLandscape) {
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
        <div style={{ width: layout.phoneWidth, flexShrink: 0 }} />
        <div
          style={{
            flex: 1,
            maxWidth: 820,
            opacity: interpolate(macroFactor, [0, 0.72], [1, 0], {
              extrapolateLeft: 'clamp',
              extrapolateRight: 'clamp',
            }),
            transform: `translate3d(${(macroFactor * 72).toFixed(1)}px, 0, 0)`,
          }}
        >
          <Headline
            title={headline}
            sub={sub}
            align="left"
            variant="dark"
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
            delaySec={-0.02}
            exitStartSec={durationSec - 0.34}
          />
        </div>
      </AbsoluteFill>
    );
  }

  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      {macroFactor > 0.01 && (
        <div
          style={{
            position: 'absolute',
            top: 0,
            left: 0,
            right: 0,
            height: 440,
            background:
              'linear-gradient(180deg, rgba(9,11,15,0.95) 0%, rgba(9,11,15,0.72) 55%, rgba(9,11,15,0) 100%)',
            opacity: macroFactor * 0.88,
          }}
        />
      )}
      <div
        style={{
          padding: `${layout.padY}px ${layout.padX}px 0`,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          transform: `translate3d(0, ${(-macroFactor * 16).toFixed(1)}px, 0) scale(${interpolate(macroFactor, [0, 1], [1, 0.9]).toFixed(4)})`,
          transformOrigin: '50% 0%',
        }}
      >
        <Headline
          title={headline}
          sub={sub}
          align="center"
          variant="dark"
          titleSize={layout.headlineSize - 4}
          subSize={layout.subSize}
          delaySec={-0.02}
          exitStartSec={durationSec - 0.34}
        />
      </div>
    </AbsoluteFill>
  );
};

/**
 * Archetype C: Before -> After / Auto-Switch template with dramatic macro push-in
 * onto the switch point (1.82x), decoupled HUD headline, and seamless pull-back reveal.
 */
export const SplitStateTemplate: React.FC<SplitStateTemplateProps> = ({
  headline,
  sub,
  phoneTheme = 'night',
  statusTime,
  switchSec,
  enter = 'phoneMatchCut',
  exit = 'depthPullToComposer',
  cameraKeyframes,
  children,
}) => {
  const { timeSec, durationSec } = useSceneTime();
  const layout = useSceneLayout();

  // Tactile 3D wrist-turn nod right across the midnight switch moment
  const switchPhase = progress(timeSec, switchSec - 0.15, switchSec + 0.65, EASE.appleInOut);
  const switchYaw = interpolate(switchPhase, [0, 0.38, 1], [-3.5, 5.5, -1.5]);
  const switchPitch = interpolate(switchPhase, [0, 0.38, 1], [1.0, 3.2, 0]);

  // Dramatic Wide (1.0x) -> Macro Close-Up on midnight pill & counter-toggles (1.82x) -> Wide Pull-Back (1.0x)
  const defaultKeyframes: readonly CameraKeyframe[] = layout.isLandscape
    ? [
        { atSec: 0, zoom: 1.0, panX: 0, panY: 0, tiltY: -2 },
        { atSec: switchSec - 0.35, zoom: 1.78, panX: 660, panY: 165, tiltY: 3.5, tiltX: 2.5, easing: EASE.appleInOut },
        { atSec: switchSec + 0.72, zoom: 1.82, panX: 675, panY: 145, tiltY: 4.5, tiltX: 2.0, easing: EASE.cinematic },
        { atSec: durationSec - 0.45, zoom: 1.02, panX: 0, panY: 0, tiltY: -2.0, tiltX: 0, easing: EASE.appleInOut },
      ]
    : [
        { atSec: 0, zoom: 1.0, panX: 0, panY: 0, tiltY: -2 },
        { atSec: switchSec - 0.35, zoom: 1.74, panX: 0, panY: -120, tiltY: 3.0, tiltX: 2.5, easing: EASE.appleInOut },
        { atSec: switchSec + 0.72, zoom: 1.78, panX: 0, panY: -145, tiltY: 4.0, tiltX: 2.0, easing: EASE.cinematic },
        { atSec: durationSec - 0.45, zoom: 1.02, panX: 0, panY: 0, tiltY: -2.0, tiltX: 0, easing: EASE.appleInOut },
      ];

  const phoneStage = (
    <PhoneStage3D
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme={phoneTheme}
      statusTime={statusTime}
      rotateY={switchYaw}
      rotateX={switchPitch}
    >
      {children}
    </PhoneStage3D>
  );

  return (
    <SceneTransitionLayer enter={enter} exit={exit} enterSettleSec={0.44} exitLeadSec={0.34}>
      <CameraRig
        keyframes={cameraKeyframes ?? defaultKeyframes}
        drift={{ zoomDelta: 0.014, panAmpX: 3, panAmpY: 2.5, periodSec: 6.5 }}
        hud={<SplitHud headline={headline} sub={sub} />}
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
