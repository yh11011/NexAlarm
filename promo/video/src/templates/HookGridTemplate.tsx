import React from 'react';
import { AbsoluteFill, interpolate } from 'remotion';
import { GoldToggle } from '../components/AppComponents';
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
import type { CameraKeyframe, TransitionKind } from '../motion';
import { TOKENS } from '../theme/tokens';

export interface HookScrollAlarmItem {
  time: string;
  label: string;
  enabled: boolean;
  days: number[];
}

export interface HookGridTemplateProps {
  headline: string;
  sub: string;
  appTitle?: string;
  items: readonly HookScrollAlarmItem[];
  enter?: TransitionKind;
  exit?: TransitionKind;
  cameraKeyframes?: readonly CameraKeyframe[];
}

/**
 * Archetype A (Upgraded): Chaotic Alarm App Rapid-Scroll Hook.
 * Renders an angled 3D phone running a cluttered alarm app with 20+ random-time alarms
 * flick-scrolling rapidly from top to bottom with realistic inertial touch bursts,
 * while the virtual camera plunges closer (`1.12x -> 1.56x`) into the chaos.
 */
export const HookGridTemplate: React.FC<HookGridTemplateProps> = ({
  headline,
  sub,
  appTitle = '鬧鐘',
  items,
  enter = 'fadeIn',
  exit = 'cameraPushThrough',
  cameraKeyframes,
}) => {
  const { timeSec, durationSec } = useSceneTime();
  const layout = useSceneLayout();
  const phoneW = layout.isLandscape ? 460 : 640;
  const phoneH = layout.isLandscape ? 940 : 1320;
  const scale = phoneW / 590;

  // Two snappy real-thumb inertial flick bursts scrolling fast downward through the list
  const flick1 = progress(timeSec, 0.06, 0.92, EASE.appleOut);
  const flick2 = progress(timeSec, 0.88, 1.92, EASE.appleOut);
  const totalScrollPx = Math.round((flick1 * 840 + flick2 * 960) * scale);

  // Subtle touch-swipe indicator dot flicking upward during each burst
  const swipe1Y = interpolate(flick1, [0, 1], [0.74, 0.36]);
  const swipe1Alpha = interpolate(flick1, [0, 0.12, 0.65, 1], [0, 0.72, 0.35, 0]);
  const swipe2Y = interpolate(flick2, [0, 1], [0.76, 0.32]);
  const swipe2Alpha = interpolate(flick2, [0, 0.12, 0.65, 1], [0, 0.72, 0.35, 0]);

  const defaultCamera: readonly CameraKeyframe[] = layout.isLandscape
    ? [
        { atSec: 0, zoom: 1.08, panX: -18, panY: 36, tiltX: 11, tiltY: -10, roll: -1.2 },
        { atSec: 1.0, zoom: 1.28, panX: 35, panY: -12, tiltX: 7, tiltY: -4, roll: 0.4, easing: EASE.appleInOut },
        { atSec: 1.85, zoom: 1.48, panX: 85, panY: -42, tiltX: 4, tiltY: 3, roll: 0.8, easing: EASE.cinematic },
        { atSec: 2.24, zoom: 1.72, panX: 115, panY: -65, tiltX: 1, tiltY: 6, roll: 0, easing: EASE.appleIn },
      ]
    : [
        { atSec: 0, zoom: 1.08, panX: 0, panY: 75, tiltX: 12, tiltY: -9, roll: -1.0 },
        { atSec: 1.0, zoom: 1.28, panX: 0, panY: 18, tiltX: 7, tiltY: -3, roll: 0.4, easing: EASE.appleInOut },
        { atSec: 1.85, zoom: 1.48, panX: 0, panY: -35, tiltX: 3, tiltY: 4, roll: 0.6, easing: EASE.cinematic },
        { atSec: 2.24, zoom: 1.72, panX: 0, panY: -75, tiltX: 0, tiltY: 7, roll: 0, easing: EASE.appleIn },
      ];

  const phoneStage = (
    <PhoneStage3D
      width={phoneW}
      height={phoneH}
      theme="night"
      statusTime="23:47"
      showShimmer={false}
      ambientFloatPx={0}
    >
      {/* Generic cluttered Alarm App Header */}
      <div
        style={{
          padding: `${Math.round(16 * scale)}px ${Math.round(24 * scale)}px ${Math.round(14 * scale)}px`,
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          borderBottom: '1px solid rgba(255,255,255,0.08)',
          backgroundColor: 'rgba(12, 15, 22, 0.92)',
          zIndex: 4,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'baseline', gap: Math.round(10 * scale) }}>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(28 * scale),
              fontWeight: 700,
              color: TOKENS.dark.textPrimary,
            }}
          >
            {appTitle}
          </span>
          <span
            style={{
              fontFamily: TOKENS.fonts.digits,
              fontSize: Math.round(16 * scale),
              color: TOKENS.dark.textMuted,
            }}
          >
            {items.length}
          </span>
        </div>

        <div
          style={{
            width: Math.round(34 * scale),
            height: Math.round(34 * scale),
            borderRadius: '50%',
            backgroundColor: 'rgba(255,255,255,0.08)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            color: TOKENS.dark.textSecondary,
            fontSize: Math.round(22 * scale),
            fontWeight: 600,
          }}
        >
          +
        </div>
      </div>

      {/* Rapidly scrolling chaotic alarm list */}
      <div style={{ position: 'relative', flex: 1, overflow: 'hidden' }}>
        <div
          style={{
            padding: `${Math.round(14 * scale)}px ${Math.round(18 * scale)}px`,
            display: 'flex',
            flexDirection: 'column',
            gap: Math.round(12 * scale),
            transform: `translate3d(0, ${-totalScrollPx}px, 0)`,
            willChange: 'transform',
          }}
        >
          {items.map((item, idx) => {
            // Subtle nervous manual toggle flicker on selected rows as list races by
            const flicker =
              idx % 4 === 1
                ? progress((timeSec + idx * 0.21) % 0.65, 0.1, 0.32, EASE.tactile)
                : item.enabled
                  ? 1
                  : 0;
            const isOn = flicker > 0.5;

            return (
              <div
                key={`${item.time}-${idx}`}
                style={{
                  borderRadius: Math.round(15 * scale),
                  padding: `${Math.round(16 * scale)}px ${Math.round(18 * scale)}px`,
                  backgroundColor: isOn ? 'rgba(25, 30, 41, 0.92)' : 'rgba(15, 18, 25, 0.78)',
                  border: isOn
                    ? '1.5px solid rgba(212, 175, 55, 0.42)'
                    : '1px solid rgba(255, 255, 255, 0.1)',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                }}
              >
                <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(5 * scale) }}>
                  <span
                    style={{
                      fontFamily: TOKENS.fonts.digits,
                      fontSize: Math.round(42 * scale),
                      fontWeight: 600,
                      lineHeight: 1.02,
                      fontVariantNumeric: 'lining-nums tabular-nums',
                      color: isOn ? TOKENS.dark.textPrimary : TOKENS.dark.textMuted,
                    }}
                  >
                    {item.time}
                  </span>
                  <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(10 * scale) }}>
                    <span
                      style={{
                        fontFamily: TOKENS.fonts.sans,
                        fontSize: Math.round(15 * scale),
                        color: isOn ? TOKENS.dark.textSecondary : TOKENS.dark.textMuted,
                      }}
                    >
                      {item.label}
                    </span>
                    <div style={{ display: 'flex', gap: Math.round(4 * scale) }}>
                      {[1, 2, 3, 4, 5, 6, 7].map((d) => (
                        <div
                          key={d}
                          style={{
                            width: Math.round(10 * scale),
                            height: Math.round(3.5 * scale),
                            borderRadius: 2,
                            backgroundColor:
                              isOn && item.days.includes(d)
                                ? TOKENS.dark.goldMid
                                : 'rgba(255,255,255,0.12)',
                          }}
                        />
                      ))}
                    </div>
                  </div>
                </div>

                <GoldToggle progress={flicker} theme="night" scale={scale * 0.78} />
              </div>
            );
          })}
        </div>

        {/* Subtle translucent finger-swipe impulse rings */}
        {swipe1Alpha > 0.02 && (
          <div
            style={{
              position: 'absolute',
              left: '50%',
              top: `${swipe1Y * 100}%`,
              width: Math.round(52 * scale),
              height: Math.round(52 * scale),
              marginLeft: -Math.round(26 * scale),
              borderRadius: '50%',
              background: 'radial-gradient(circle, rgba(247,231,180,0.45) 0%, rgba(247,231,180,0) 70%)',
              border: '1.5px solid rgba(247,231,180,0.55)',
              opacity: swipe1Alpha,
              pointerEvents: 'none',
            }}
          />
        )}
        {swipe2Alpha > 0.02 && (
          <div
            style={{
              position: 'absolute',
              left: '50%',
              top: `${swipe2Y * 100}%`,
              width: Math.round(52 * scale),
              height: Math.round(52 * scale),
              marginLeft: -Math.round(26 * scale),
              borderRadius: '50%',
              background: 'radial-gradient(circle, rgba(247,231,180,0.45) 0%, rgba(247,231,180,0) 70%)',
              border: '1.5px solid rgba(247,231,180,0.55)',
              opacity: swipe2Alpha,
              pointerEvents: 'none',
            }}
          />
        )}
      </div>
    </PhoneStage3D>
  );

  const hud = layout.isLandscape ? (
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
      <div style={{ width: phoneW, flexShrink: 0 }} />
      <div style={{ flex: 1, maxWidth: 820 }}>
        <Headline
          title={headline}
          sub={sub}
          align="left"
          variant="dark"
          titleSize={70}
          subSize={30}
          delaySec={0.08}
          exitStartSec={durationSec - 0.3}
        />
      </div>
    </AbsoluteFill>
  ) : (
    <AbsoluteFill
      style={{
        background:
          'linear-gradient(180deg, rgba(9,11,15,0) 58%, rgba(9,11,15,0.92) 77%, rgba(9,11,15,0.99) 100%)',
        display: 'flex',
        flexDirection: 'column',
        justifyContent: 'flex-end',
        alignItems: 'center',
        paddingBottom: 156,
        paddingLeft: layout.padX,
        paddingRight: layout.padX,
        pointerEvents: 'none',
      }}
    >
      <Headline
        title={headline}
        sub={sub}
        align="center"
        variant="dark"
        titleSize={66}
        subSize={30}
        delaySec={0.08}
        exitStartSec={durationSec - 0.3}
      />
    </AbsoluteFill>
  );

  return (
    <SceneTransitionLayer enter={enter} exit={exit} enterSettleSec={0.28} exitLeadSec={0.34}>
      <CameraRig
        keyframes={cameraKeyframes ?? defaultCamera}
        drift={{ zoomDelta: 0.02, panAmpX: 2, panAmpY: 2, periodSec: 3.5 }}
        hud={hud}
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
              paddingTop: 118,
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              justifyContent: 'flex-start',
            }}
          >
            {phoneStage}
          </AbsoluteFill>
        )}
      </CameraRig>
    </SceneTransitionLayer>
  );
};
