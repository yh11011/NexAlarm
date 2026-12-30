import React from 'react';
import { AbsoluteFill, Img, interpolate, staticFile } from 'remotion';
import { Backdrop } from '../components/Backdrop';
import { MetallicShimmer } from '../components/GoldSweep';
import { useSceneLayout } from '../layout';
import {
  CameraRig,
  EASE,
  SPRING,
  SceneTransitionLayer,
  TapBurstFx,
  oscillate,
  progress,
  springSec,
  useSceneTime,
} from '../motion';
import type { TransitionKind } from '../motion';
import { TOKENS } from '../theme/tokens';

export interface BrandOutroTemplateProps {
  brand: string;
  slogan: string;
  logoAsset?: string;
  planLine?: string;
  showPlanLine?: boolean;
  enter?: TransitionKind;
}

/**
 * Archetype F: Heroic closing brand lockup.
 * Slow settle-out camera (`1.05 -> 1.00`), breathing golden aura, metallic shimmer sweep,
 * masked brand wordmark & serif slogan reveal.
 */
export const BrandOutroTemplate: React.FC<BrandOutroTemplateProps> = ({
  brand,
  slogan,
  logoAsset = 'assets/logo-full.png',
  planLine,
  showPlanLine = false,
  enter = 'heroResolve',
}) => {
  const { timeSec, durationSec, fps } = useSceneTime();
  const layout = useSceneLayout();

  const logoSpring = springSec(timeSec, 0.04, fps, SPRING.gentleSettle);
  const logoBurstP = progress(timeSec, 0.08, 0.92, EASE.appleOut);
  const wordmarkP = progress(timeSec, 0.36, 1.05, EASE.appleOut);
  const dividerP = progress(timeSec, 0.48, 1.18, EASE.appleOut);
  const sloganP = progress(timeSec, 0.72, 1.42, EASE.appleOut);

  const auraBreath = 1 + oscillate(timeSec, 3.6, 0) * 0.06;
  const iconSize = layout.isLandscape ? 214 : 234;

  const logoBadge = (
    <div
      style={{
        position: 'relative',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        transform: `scale(${interpolate(logoSpring, [0, 1], [0.82, 1]).toFixed(4)})`,
        opacity: logoSpring,
      }}
    >
      {/* Breathing warm golden radial aura */}
      <div
        style={{
          position: 'absolute',
          width: iconSize * 2.25,
          height: iconSize * 2.25,
          borderRadius: '50%',
          transform: `scale(${auraBreath.toFixed(4)})`,
          background:
            'radial-gradient(circle, rgba(212,175,55,0.36) 0%, rgba(140,98,31,0.13) 45%, rgba(9,11,15,0) 72%)',
          pointerEvents: 'none',
        }}
      />

      {/* Metallic shockwave halo on heroic logo arrival */}
      {logoBurstP > 0.01 && logoBurstP < 0.99 && (
        <div
          style={{
            position: 'absolute',
            left: '50%',
            top: '50%',
            transform: 'translate(-50%, -50%)',
            pointerEvents: 'none',
          }}
        >
          <TapBurstFx progress={logoBurstP} size={iconSize * 1.65} sparkCount={12} />
        </div>
      )}

      {/* Metallic gold bordered App Icon */}
      <div
        style={{
          position: 'relative',
          width: iconSize,
          height: iconSize,
          borderRadius: Math.round(iconSize * 0.24),
          padding: 4,
          background: TOKENS.dark.goldGradient,
          boxShadow: '0 24px 64px rgba(0,0,0,0.72), 0 0 42px rgba(212,175,55,0.32)',
          overflow: 'hidden',
        }}
      >
        <Img
          src={staticFile(logoAsset)}
          style={{
            width: '100%',
            height: '100%',
            borderRadius: Math.round(iconSize * 0.22),
            display: 'block',
          }}
        />
        <MetallicShimmer periodSec={2.4} offsetSec={0.55} intensity={0.58} />
      </div>
    </div>
  );

  const brandBlock = (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: layout.isLandscape ? 'flex-start' : 'center',
        textAlign: layout.isLandscape ? 'left' : 'center',
        gap: 20,
      }}
    >
      <div style={{ overflow: 'hidden', paddingBottom: 4 }}>
        <div
          style={{
            fontFamily: TOKENS.fonts.digits,
            fontSize: layout.isLandscape ? 104 : 92,
            fontWeight: 600,
            letterSpacing: `${interpolate(wordmarkP, [0, 1], [0.09, 0.04]).toFixed(3)}em`,
            lineHeight: 1.05,
            background: TOKENS.dark.goldTextGradient,
            WebkitBackgroundClip: 'text',
            WebkitTextFillColor: 'transparent',
            opacity: wordmarkP,
            transform: `translate3d(0, ${interpolate(wordmarkP, [0, 1], [28, 0]).toFixed(2)}px, 0)`,
          }}
        >
          {brand}
        </div>
      </div>

      {/* Gold hairline divider */}
      <div
        style={{
          width: interpolate(dividerP, [0, 1], [0, layout.isLandscape ? 128 : 104]),
          height: 2.5,
          borderRadius: 2,
          background: TOKENS.dark.goldHorizontal,
          opacity: dividerP,
        }}
      />

      <div style={{ overflow: 'hidden', paddingBottom: 4 }}>
        <div
          style={{
            fontFamily: TOKENS.fonts.serif,
            fontSize: layout.isLandscape ? 46 : 44,
            fontWeight: 600,
            letterSpacing: '0.06em',
            color: TOKENS.dark.textPrimary,
            opacity: sloganP,
            transform: `translate3d(0, ${interpolate(sloganP, [0, 1], [22, 0]).toFixed(2)}px, 0)`,
          }}
        >
          {slogan}
        </div>
      </div>

      {showPlanLine && planLine && (
        <div
          style={{
            marginTop: 8,
            padding: '10px 22px',
            borderRadius: 999,
            backgroundColor: 'rgba(212, 175, 55, 0.12)',
            border: `1px solid ${TOKENS.dark.cardBorder}`,
            fontFamily: TOKENS.fonts.sans,
            fontSize: 22,
            fontWeight: 500,
            color: TOKENS.dark.goldLight,
            opacity: sloganP,
          }}
        >
          {planLine}
        </div>
      )}
    </div>
  );

  return (
    <SceneTransitionLayer enter={enter} exit="none" enterSettleSec={0.6}>
      <CameraRig
        keyframes={[
          { atSec: 0, zoom: 1.32, panY: 22 },
          { atSec: 1.45, zoom: 1.015, panY: 0, easing: EASE.appleOut },
          { atSec: durationSec, zoom: 0.985, panY: -4, easing: EASE.cinematic },
        ]}
        drift={{ zoomDelta: 0, panAmpX: 2.5, panAmpY: 2, periodSec: 7 }}
      >
        <AbsoluteFill
          style={{
            display: 'flex',
            flexDirection: layout.isLandscape ? 'row' : 'column',
            alignItems: 'center',
            justifyContent: 'center',
            gap: layout.isLandscape ? 88 : 54,
            padding: `${layout.padY}px ${layout.padX}px`,
          }}
        >
          {logoBadge}
          {brandBlock}
        </AbsoluteFill>
      </CameraRig>
    </SceneTransitionLayer>
  );
};
