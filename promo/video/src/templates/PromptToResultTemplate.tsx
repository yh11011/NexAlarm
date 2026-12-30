import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { Backdrop } from '../components/Backdrop';
import { Headline } from '../components/Headline';
import { useSceneLayout } from '../layout';
import {
  CameraRig,
  EASE,
  PaperAirplaneFx,
  PhoneStage3D,
  SPRING,
  SceneTransitionLayer,
  TapBurstFx,
  WaterRippleFx,
  progress,
  springSec,
  useCameraState,
  useSceneTime,
} from '../motion';
import type { CameraKeyframe, TransitionKind } from '../motion';

export interface PromptToResultTemplateProps {
  promptHeadline: string;
  promptSub: string;
  resultHeadline: string;
  resultSub: string;
  statusTime?: string;
  typingStartSec: number;
  typingEndSec: number;
  sendSec: number;
  /** Second when PromptBox implodes into the golden paper airplane */
  foldStartSec: number;
  /** Second when bright Gallery world expands behind the flying airplane */
  galleryRevealSec: number;
  /** Exact second when the paper airplane pierces the Gallery phone screen & triggers water ripples! */
  impactSec: number;
  enter?: TransitionKind;
  exit?: TransitionKind;
  renderPrompt: (timeSec: number, boxWidth: number) => React.ReactNode;
  /** Phase B result phone UI (receives elapsed seconds since impactSec so alarms bloom from the water ripple!) */
  renderResultScreen: (afterImpactSec: number, scale: number) => React.ReactNode;
}

const PromptHud: React.FC<{
  headline: string;
  sub: string;
  exitSec: number;
}> = ({ headline, sub, exitSec }) => {
  const layout = useSceneLayout();
  const camera = useCameraState();
  const macroFactor = interpolate(camera.zoom, [1.2, 1.75], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      <div
        style={{
          position: 'absolute',
          top: 0,
          left: 0,
          right: 0,
          height: layout.isLandscape ? 280 : 420,
          background:
            'linear-gradient(180deg, rgba(9,11,15,0.92) 0%, rgba(9,11,15,0.65) 55%, rgba(9,11,15,0) 100%)',
          opacity: macroFactor * 0.9,
        }}
      />
      <div
        style={{
          padding: `${layout.isLandscape ? 72 : 140}px ${layout.padX}px 0`,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
          opacity: interpolate(macroFactor, [0, 1], [1, 0.72]),
          transform: `translate3d(0, ${(-macroFactor * 26).toFixed(1)}px, 0) scale(${interpolate(macroFactor, [0, 1], [1, 0.86]).toFixed(4)})`,
          transformOrigin: '50% 0%',
        }}
      >
        <Headline
          title={headline}
          sub={sub}
          align="center"
          variant="dark"
          titleSize={layout.headlineSize}
          subSize={layout.subSize}
          delaySec={0.04}
          exitStartSec={exitSec}
        />
      </div>
    </AbsoluteFill>
  );
};

const GalleryResultHud: React.FC<{
  headline: string;
  sub: string;
  revealSec: number;
}> = ({ headline, sub, revealSec }) => {
  const { durationSec } = useSceneTime();
  const layout = useSceneLayout();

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
        <div style={{ flex: 1, maxWidth: 820 }}>
          <Headline
            title={headline}
            sub={sub}
            align="left"
            variant="gallery"
            titleSize={layout.headlineSize}
            subSize={layout.subSize}
            delaySec={revealSec + 0.14}
            exitStartSec={durationSec - 0.34}
          />
        </div>
      </AbsoluteFill>
    );
  }

  return (
    <AbsoluteFill style={{ pointerEvents: 'none' }}>
      <div
        style={{
          padding: `${layout.padY}px ${layout.padX}px 0`,
          display: 'flex',
          flexDirection: 'column',
          alignItems: 'center',
        }}
      >
        <Headline
          title={headline}
          sub={sub}
          align="center"
          variant="gallery"
          titleSize={layout.headlineSize}
          subSize={layout.subSize}
          delaySec={revealSec + 0.14}
          exitStartSec={durationSec - 0.34}
        />
      </div>
    </AbsoluteFill>
  );
};

/**
 * Archetype D (v3 Showstopper):
 * 1. 2.2x Macro horizontal right-tracking fast typing
 * 2. Visible tactile Send press with golden sparks
 * 3. PromptBox implodes & folds into a 3D Metallic-Gold Paper Airplane
 * 4. Paper Airplane flies a sweeping golden ribbon arc as the Light Gallery world blooms radially
 * 5. Airplane dives straight INTO the Gallery phone screen -> 3D impact recoil + 4 concentric water-ink ripples
 * 6. Alarms bloom elastically out of the expanding water ripple!
 */
export const PromptToResultTemplate: React.FC<PromptToResultTemplateProps> = ({
  promptHeadline,
  promptSub,
  resultHeadline,
  resultSub,
  statusTime = '07:00',
  typingStartSec,
  typingEndSec,
  sendSec,
  foldStartSec,
  galleryRevealSec,
  impactSec,
  enter = 'depthPullToComposer',
  exit = 'inkCurtainMorph',
  renderPrompt,
  renderResultScreen,
}) => {
  const { timeSec, durationSec, fps } = useSceneTime();
  const layout = useSceneLayout();
  const scale = layout.phoneWidth / 590;
  const boxWidth = layout.isLandscape ? 1180 : 940;

  // Radial light-gallery expansion synchronized with paper airplane mid-flight
  const galleryExpandP = progress(timeSec, galleryRevealSec, galleryRevealSec + 0.56, EASE.appleInOut);
  const circleRadiusPct = interpolate(galleryExpandP, [0, 1], [0, 150]);

  // Paper airplane timeline: blooms right as PromptBox finishes imploding, flies, dives into phone at impactSec
  const planeLaunchSec = foldStartSec + 0.28;
  const planeAppear = progress(timeSec, planeLaunchSec - 0.08, planeLaunchSec + 0.18, EASE.appleOut);
  const planeFlightP = progress(timeSec, planeLaunchSec, impactSec, EASE.appleInOut);
  const foldBurstP = progress(timeSec, planeLaunchSec - 0.04, planeLaunchSec + 0.45, EASE.appleOut);

  // Water ripple & 3D phone impact recoil right at impactSec!
  const afterImpactSec = timeSec - impactSec;
  const rippleP = progress(timeSec, impactSec, impactSec + 1.25, EASE.appleOut);
  const impactRecoil = interpolate(
    timeSec,
    [impactSec - 0.01, impactSec + 0.07, impactSec + 0.22, impactSec + 0.44],
    [0, 1, -0.35, 0],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );

  const leftTrackPanX = layout.isLandscape ? 820 : 610;
  const rightTrackPanX = layout.isLandscape ? -760 : -590;
  const trackPanY = layout.isLandscape ? -135 : -115;

  const promptCamera: readonly CameraKeyframe[] = [
    { atSec: 0, zoom: 0.96, panX: 0, panY: 22, roll: 0 },
    { atSec: 0.68, zoom: 1.02, panX: 0, panY: 0, roll: 0, easing: EASE.appleOut },
    {
      atSec: typingStartSec,
      zoom: 2.2,
      panX: leftTrackPanX,
      panY: trackPanY,
      roll: -1.3,
      easing: EASE.appleInOut,
    },
    {
      atSec: (typingStartSec + typingEndSec) * 0.5,
      zoom: 2.22,
      panX: 0,
      panY: trackPanY - 4,
      roll: 0.5,
      easing: EASE.silk,
    },
    {
      atSec: typingEndSec,
      zoom: 2.15,
      panX: rightTrackPanX,
      panY: trackPanY,
      roll: 1.3,
      easing: EASE.silk,
    },
    // Pull back cleanly to show full prompt & Send click!
    {
      atSec: sendSec - 0.14,
      zoom: 1.03,
      panX: 0,
      panY: -18,
      roll: 0,
      easing: EASE.appleOut,
    },
    // Punch in slightly during Send press & origami fold!
    {
      atSec: foldStartSec + 0.2,
      zoom: 1.15,
      panX: 0,
      panY: -22,
      roll: 0,
      easing: EASE.tactile,
    },
    {
      atSec: foldStartSec + 0.65,
      zoom: 1.0,
      panX: 0,
      panY: 0,
      roll: 0,
      easing: EASE.appleOut,
    },
  ];

  // Gallery phone arrives before plane impact, absorbs impact jolt, then settles cleanly
  const resultCamera: readonly CameraKeyframe[] = [
    { atSec: galleryRevealSec, zoom: 1.26, panY: layout.isLandscape ? 24 : -14, tiltY: -8, tiltX: 5 },
    { atSec: impactSec, zoom: 1.14, panY: 0, tiltY: 2, tiltX: 1, easing: EASE.appleOut },
    { atSec: impactSec + 0.14, zoom: 1.22, panY: 12, tiltY: -2, tiltX: 4, easing: EASE.tactile },
    { atSec: impactSec + 0.85, zoom: 1.02, panY: 0, tiltY: 1.5, tiltX: 0, easing: EASE.appleOut },
    { atSec: durationSec, zoom: 1.0, panY: -4, tiltY: -1.5, tiltX: 0, easing: EASE.cinematic },
  ];

  const phoneRise = springSec(timeSec, galleryRevealSec + 0.04, fps, SPRING.heroPhone);

  // Sweeping S-curve flight coordinates tailored to 9:16 vs 16:9 targeting exact phone center!
  const planePath = layout.isLandscape
    ? {
        p0: { x: 960, y: 615 },
        p1: { x: 1580, y: 210 },
        p2: { x: 760, y: 120 },
        p3: { x: 465, y: 540 },
      }
    : {
        p0: { x: 540, y: 1050 },
        p1: { x: 1020, y: 580 },
        p2: { x: 140, y: 420 },
        p3: { x: 540, y: 1120 },
      };

  const galleryPhone = (
    <PhoneStage3D
      width={layout.phoneWidth}
      height={layout.phoneHeight}
      theme="gallery"
      statusTime={statusTime}
      translateY={interpolate(phoneRise, [0, 1], [82, 0]) + impactRecoil * 16}
      scale={interpolate(phoneRise, [0, 1], [0.88, 1]) - impactRecoil * 0.065}
      rotateX={interpolate(phoneRise, [0, 1], [12, 0]) + impactRecoil * 9}
    >
      <div style={{ position: 'relative', flex: 1, display: 'flex', flexDirection: 'column', overflow: 'hidden' }}>
        {renderResultScreen(afterImpactSec, scale)}
        {/* Multi-ring water-ink & gold ripple expanding from the exact paper-plane pierce point! */}
        <WaterRippleFx progress={rippleP} originX={50} originY={42} theme="gallery" />
      </div>
    </PhoneStage3D>
  );

  const showPromptLayer = timeSec < galleryRevealSec + 0.62;
  const showResultLayer = timeSec >= galleryRevealSec;

  return (
    <SceneTransitionLayer
      enter={enter}
      exit={exit}
      variant={timeSec >= galleryRevealSec + 0.25 ? 'gallery' : 'dark'}
      enterSettleSec={0.44}
      exitLeadSec={0.34}
    >
      <AbsoluteFill>
        {/* Phase A: Dark Macro-Tracking Prompt + Origami Implosion */}
        {showPromptLayer && (
          <AbsoluteFill>
            <CameraRig
              keyframes={promptCamera}
              drift={{ zoomDelta: 0.008, panAmpX: 2, panAmpY: 2, periodSec: 6 }}
              hud={<PromptHud headline={promptHeadline} sub={promptSub} exitSec={foldStartSec} />}
            >
              <AbsoluteFill
                style={{
                  padding: `${layout.padY}px ${layout.padX}px`,
                  paddingTop: layout.isLandscape ? 200 : 220,
                  display: 'flex',
                  flexDirection: 'column',
                  alignItems: 'center',
                  justifyContent: 'center',
                }}
              >
                {renderPrompt(timeSec, boxWidth)}
              </AbsoluteFill>
            </CameraRig>
          </AbsoluteFill>
        )}

        {/* Golden implosion burst right as PromptBox morphs into Paper Airplane */}
        {foldBurstP > 0.01 && foldBurstP < 0.99 && (
          <div
            style={{
              position: 'absolute',
              left: planePath.p0.x,
              top: planePath.p0.y,
              transform: 'translate(-50%, -50%)',
              zIndex: 35,
              pointerEvents: 'none',
            }}
          >
            <TapBurstFx progress={foldBurstP} size={220} sparkCount={12} />
          </div>
        )}

        {/* Phase B: Radial-Expanding Light Gallery World catching the diving Paper Airplane */}
        {showResultLayer && (
          <AbsoluteFill
            style={{
              clipPath: `circle(${circleRadiusPct.toFixed(2)}% at ${planePath.p3.x}px ${planePath.p3.y}px)`,
            }}
          >
            <CameraRig
              keyframes={resultCamera}
              drift={{ zoomDelta: 0.012, panAmpX: 3, panAmpY: 2, periodSec: 7 }}
              backdrop={<Backdrop variant="gallery" />}
              hud={
                <GalleryResultHud
                  headline={resultHeadline}
                  sub={resultSub}
                  revealSec={galleryRevealSec}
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
                  {galleryPhone}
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
                  {galleryPhone}
                </AbsoluteFill>
              )}
            </CameraRig>
          </AbsoluteFill>
        )}

        {/* 3D Metallic-Gold Paper Airplane flying ABOVE both layers & diving straight into the phone! */}
        <PaperAirplaneFx
          flightProgress={planeFlightP}
          appearScale={planeAppear}
          width={layout.width}
          height={layout.height}
          p0={planePath.p0}
          p1={planePath.p1}
          p2={planePath.p2}
          p3={planePath.p3}
        />
      </AbsoluteFill>
    </SceneTransitionLayer>
  );
};
