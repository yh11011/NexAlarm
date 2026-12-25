import React from 'react';
import { AbsoluteFill, Easing, interpolate, useCurrentFrame } from 'remotion';
import type { PromoCopy } from '../copy/zh-TW';
import { useSceneLayout } from '../layout';
import { TOKENS } from '../theme/tokens';
import { Backdrop } from '../components/Backdrop';
import { GoldToggle } from '../components/AppComponents';
import { Headline } from '../components/Headline';

const ALARM_TIMES = ['06:30', '06:40', '06:50', '07:00', '07:30', '12:00', '18:30', '22:30'];

export const HookScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const frame = useCurrentFrame();
  const layout = useSceneLayout();

  const cols = layout.isLandscape ? 4 : 2;

  // Fade out slightly in the final 6 frames for crisp handoff
  const exitOpacity = interpolate(frame, [52, 60], [1, 0.2], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <AbsoluteFill style={{ opacity: exitOpacity }}>
      <Backdrop variant="dark" vignetteStrength={0.84} />

      {/* Full-bleed wall of chaotic alarm toggles */}
      <AbsoluteFill
        style={{
          padding: layout.isLandscape ? '92px 120px 280px' : '150px 76px 520px',
          display: 'grid',
          gridTemplateColumns: `repeat(${cols}, 1fr)`,
          gridAutoRows: layout.isLandscape ? '210px' : '220px',
          gap: layout.isLandscape ? 22 : 20,
          alignContent: 'center',
        }}
      >
        {ALARM_TIMES.map((time, idx) => {
          const appear = interpolate(frame, [idx * 2, idx * 2 + 8], [0, 1], {
            extrapolateLeft: 'clamp',
            extrapolateRight: 'clamp',
            easing: Easing.out(Easing.cubic),
          });
          // Rapid manual toggling back and forth
          const toggleStep = Math.floor((frame + idx * 5) / 9) % 2;
          const toggleFrac = ((frame + idx * 5) % 9) / 9;
          const toggleProg =
            toggleStep === 0
              ? interpolate(toggleFrac, [0, 0.45], [0, 1], { extrapolateRight: 'clamp' })
              : interpolate(toggleFrac, [0, 0.45], [1, 0], { extrapolateRight: 'clamp' });

          return (
            <div
              key={time}
              style={{
                borderRadius: 18,
                padding: layout.isLandscape ? '24px 26px' : '24px 26px',
                backgroundColor:
                  toggleProg > 0.5 ? 'rgba(24, 29, 39, 0.90)' : 'rgba(16, 19, 26, 0.72)',
                border:
                  toggleProg > 0.5
                    ? '1.5px solid rgba(212, 175, 55, 0.46)'
                    : '1.5px solid rgba(255, 255, 255, 0.12)',
                display: 'flex',
                flexDirection: 'column',
                justifyContent: 'space-between',
                opacity: appear * 0.94,
                transform: `translateY(${interpolate(appear, [0, 1], [16, 0])}px)`,
              }}
            >
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
                <span
                  style={{
                    fontFamily: TOKENS.fonts.digits,
                    fontSize: layout.isLandscape ? 48 : 50,
                    fontWeight: 600,
                    fontVariantNumeric: 'lining-nums tabular-nums',
                    color: toggleProg > 0.5 ? TOKENS.dark.textPrimary : TOKENS.dark.textMuted,
                  }}
                >
                  {time}
                </span>
                <GoldToggle progress={toggleProg} theme="night" scale={layout.isLandscape ? 0.8 : 0.84} />
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
                <div
                  style={{
                    fontFamily: TOKENS.fonts.sans,
                    fontSize: 21,
                    color: toggleProg > 0.5 ? TOKENS.dark.textSecondary : TOKENS.dark.textMuted,
                  }}
                >
                  {copy.hook.alarmLabels[idx] ?? ''}
                </div>
                <div style={{ display: 'flex', gap: 6 }}>
                  {[0, 1, 2, 3, 4, 5, 6].map((d) => (
                    <div
                      key={d}
                      style={{
                        width: 18,
                        height: 4,
                        borderRadius: 2,
                        backgroundColor:
                          toggleProg > 0.5 && d < 5
                            ? TOKENS.dark.goldMid
                            : 'rgba(255,255,255,0.12)',
                      }}
                    />
                  ))}
                </div>
              </div>
            </div>
          );
        })}
      </AbsoluteFill>

      {/* Bottom dark gradient scrim for unmistakable hook typography */}
      <AbsoluteFill
        style={{
          background: layout.isLandscape
            ? 'linear-gradient(180deg, rgba(9,11,15,0) 56%, rgba(9,11,15,0.92) 76%, rgba(9,11,15,0.98) 100%)'
            : 'linear-gradient(180deg, rgba(9,11,15,0) 64%, rgba(9,11,15,0.92) 78%, rgba(9,11,15,0.98) 100%)',
          display: 'flex',
          flexDirection: 'column',
          justifyContent: 'flex-end',
          alignItems: 'center',
          paddingBottom: layout.isLandscape ? 78 : 180,
          paddingLeft: layout.padX,
          paddingRight: layout.padX,
        }}
      >
        <Headline
          title={copy.hook.headline}
          sub={copy.hook.sub}
          align="center"
          variant="dark"
          titleSize={layout.isLandscape ? 72 : 66}
          subSize={layout.isLandscape ? 30 : 30}
        />
      </AbsoluteFill>
    </AbsoluteFill>
  );
};
