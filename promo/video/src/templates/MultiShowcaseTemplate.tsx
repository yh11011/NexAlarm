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
  useSceneTime,
} from '../motion';
import type { MediaScreenSource, TransitionKind } from '../motion';
import { TOKENS } from '../theme/tokens';

export interface ShowcaseItem {
  id: string;
  name: string;
  theme: 'song' | 'night' | 'gallery';
  statusTime?: string;
  media?: MediaScreenSource;
  renderScreen?: (width: number, height: number) => React.ReactNode;
}

export interface MultiShowcaseTemplateProps {
  headline: string;
  sub: string;
  items: readonly ShowcaseItem[];
  enter?: TransitionKind;
  exit?: TransitionKind;
}

/**
 * Archetype E: Multi-theme / multi-feature 3D showcase.
 * - Portrait 9:16: Silky continuous 3D Coverflow carousel gliding through each item
 *   with spatial depth, opposing rotateY side angles, and active pill indicator.
 * - Landscape 16:9: Symmetrical 3D fan-out from center + travelling golden spotlight sweep.
 */
export const MultiShowcaseTemplate: React.FC<MultiShowcaseTemplateProps> = ({
  headline,
  sub,
  items,
  enter = 'galleryFanReveal',
  exit = 'heroResolve',
}) => {
  const { timeSec, durationSec } = useSceneTime();
  const layout = useSceneLayout();
  const count = items.length;

  // Smooth stepped-glide index 0 -> 1 -> 2 across durationSec (dwells cleanly on each item)
  const step1 = progress(timeSec, durationSec * 0.25, durationSec * 0.44, EASE.appleInOut);
  const step2 = progress(timeSec, durationSec * 0.58, durationSec * 0.77, EASE.appleInOut);
  const carouselPos = count <= 1 ? 0 : step1 + (count >= 3 ? step2 : 0);
  const activeIdx = Math.min(count - 1, Math.round(carouselPos));

  if (layout.isLandscape) {
    const fanP = progress(timeSec, -0.05, 0.78, EASE.appleOut);
    const phoneW = 318;
    const phoneH = 656;

    return (
      <SceneTransitionLayer enter={enter} exit={exit} enterSettleSec={0.46} exitLeadSec={0.36}>
        <CameraRig
          keyframes={[
            { atSec: 0, zoom: 1.24, panY: 36 },
            { atSec: 0.78, zoom: 1.0, panY: 0, easing: EASE.appleOut },
            { atSec: durationSec, zoom: 1.09, panY: -12, easing: EASE.cinematic },
          ]}
          drift={{ zoomDelta: 0.014, panAmpX: 4, panAmpY: 2.5, periodSec: 6 }}
          hud={
            <AbsoluteFill style={{ pointerEvents: 'none', padding: `58px ${layout.padX}px 0`, alignItems: 'center' }}>
              <Headline
                title={headline}
                sub={sub}
                align="center"
                variant="dark"
                titleSize={58}
                subSize={25}
                delaySec={0.04}
                exitStartSec={durationSec - 0.34}
              />
            </AbsoluteFill>
          }
        >
          <AbsoluteFill
            style={{
              padding: `220px ${layout.padX}px 46px`,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'flex-end',
            }}
          >

            <div
              style={{
                position: 'relative',
                width: '100%',
                height: phoneH + 78,
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              {items.map((item, idx) => {
                const offsetFromCenter = idx - (count - 1) / 2; // -1, 0, +1
                const targetX = offsetFromCenter * 420;
                const x = interpolate(fanP, [0, 1], [offsetFromCenter * 85, targetX]);
                const baseYaw = -offsetFromCenter * 8.5 * fanP;

                // Travelling spotlight elevation across items
                const distFromFocus = Math.abs(idx - carouselPos);
                const focusWeight = Math.max(0, 1 - distFromFocus);
                const elevateY = -focusWeight * 16;
                const scale = (0.94 + focusWeight * 0.08) * interpolate(fanP, [0, 1], [0.9, 1]);
                const opacity = interpolate(fanP, [0, 0.5, 1], [0, 0.85, 0.78 + focusWeight * 0.22]);

                return (
                  <div
                    key={item.id}
                    style={{
                      position: 'absolute',
                      display: 'flex',
                      flexDirection: 'column',
                      alignItems: 'center',
                      gap: 16,
                      zIndex: Math.round(10 + focusWeight * 10),
                      opacity,
                      transform: `translate3d(${x.toFixed(2)}px, ${elevateY.toFixed(2)}px, 0)`,
                    }}
                  >
                    <PhoneStage3D
                      width={phoneW}
                      height={phoneH}
                      theme={item.theme}
                      statusTime={item.statusTime ?? '07:00'}
                      showShimmer={focusWeight > 0.5}
                      rotateY={baseYaw}
                      scale={scale}
                      ambientFloatPx={2.5}
                      media={item.media}
                    >
                      {item.renderScreen?.(phoneW, phoneH)}
                    </PhoneStage3D>

                    <div
                      style={{
                        fontFamily: TOKENS.fonts.serif,
                        fontSize: 25,
                        fontWeight: 600,
                        letterSpacing: '0.05em',
                        color: focusWeight > 0.45 ? TOKENS.dark.goldLight : TOKENS.dark.textSecondary,
                      }}
                    >
                      {item.name}
                    </div>
                  </div>
                );
              })}
            </div>
          </AbsoluteFill>
        </CameraRig>
      </SceneTransitionLayer>
    );
  }

  // Portrait 9:16: 3D Coverflow Horizontal Carousel
  const phoneW = layout.phoneWidth - 36;
  const phoneH = layout.phoneHeight - 62;

  return (
    <SceneTransitionLayer enter={enter} exit={exit} enterSettleSec={0.46} exitLeadSec={0.36}>
      <CameraRig
        keyframes={[
          { atSec: 0, zoom: 1.22, panY: 28 },
          { atSec: 0.68, zoom: 1.0, panY: 0, easing: EASE.appleOut },
          { atSec: durationSec, zoom: 1.08, panY: -10, easing: EASE.cinematic },
        ]}
        drift={{ zoomDelta: 0.012, panAmpX: 3, panAmpY: 2.5, periodSec: 6 }}
        hud={
          <AbsoluteFill
            style={{
              padding: `${layout.padY}px ${layout.padX}px 0`,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              pointerEvents: 'none',
            }}
          >
            <Headline
              title={headline}
              sub={sub}
              align="center"
              variant="dark"
              titleSize={layout.headlineSize - 2}
              subSize={layout.subSize}
              delaySec={0.04}
              exitStartSec={durationSec - 0.34}
            />
          </AbsoluteFill>
        }
      >
        <AbsoluteFill
          style={{
            padding: `${layout.padY + 230}px ${layout.padX}px 82px`,
            display: 'flex',
            flexDirection: 'column',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >

          {/* 3D Coverflow Stage */}
          <div
            style={{
              position: 'relative',
              width: layout.width,
              height: phoneH + 84,
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            {items.map((item, idx) => {
              const delta = idx - carouselPos; // 0 = center hero, -1 = left wing, +1 = right wing
              const absDelta = Math.abs(delta);
              const tx = delta * 520;
              const ty = absDelta * 26;
              const scale = Math.max(0.74, 1 - absDelta * 0.21);
              const yaw = Math.max(-13, Math.min(13, -delta * 12));
              const opacity = Math.max(0, 1 - absDelta * 0.56);
              const isHero = absDelta < 0.45;

              return (
                <div
                  key={item.id}
                  style={{
                    position: 'absolute',
                    display: 'flex',
                    flexDirection: 'column',
                    alignItems: 'center',
                    gap: 20,
                    zIndex: Math.round(30 - absDelta * 10),
                    opacity,
                    transform: `translate3d(${tx.toFixed(2)}px, ${ty.toFixed(2)}px, 0)`,
                  }}
                >
                  <PhoneStage3D
                    width={phoneW}
                    height={phoneH}
                    theme={item.theme}
                    statusTime={item.statusTime ?? '07:00'}
                    showShimmer={isHero}
                    rotateY={yaw}
                    scale={scale}
                    ambientFloatPx={isHero ? 3.5 : 1.5}
                    media={item.media}
                  >
                    {item.renderScreen?.(phoneW, phoneH)}
                  </PhoneStage3D>

                  <div
                    style={{
                      fontFamily: TOKENS.fonts.serif,
                      fontSize: 30,
                      fontWeight: 600,
                      letterSpacing: '0.06em',
                      color: isHero ? TOKENS.dark.goldLight : TOKENS.dark.textSecondary,
                      opacity: Math.max(0, 1 - absDelta * 1.15),
                    }}
                  >
                    {item.name}
                  </div>
                </div>
              );
            })}
          </div>

          {/* Smooth interpolated 3-dot progress indicator */}
          <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
            {items.map((item, idx) => {
              const proximity = Math.max(0, 1 - Math.abs(idx - carouselPos));
              return (
                <div
                  key={item.id}
                  style={{
                    width: interpolate(proximity, [0, 1], [10, 40]),
                    height: 10,
                    borderRadius: 99,
                    background:
                      activeIdx === idx ? TOKENS.dark.goldGradient : 'rgba(255,255,255,0.24)',
                  }}
                />
              );
            })}
          </div>
        </AbsoluteFill>
      </CameraRig>
    </SceneTransitionLayer>
  );
};
