import React from 'react';
import { Easing, Img, interpolate, staticFile } from 'remotion';
import { EASE } from '../motion/easing';
import { TapBurstFx } from '../motion/Effects';
import { progress } from '../motion/time';
import { TOKENS } from '../theme/tokens';
import { MetallicShimmer } from './GoldSweep';

export interface PromptBoxProps {
  assistantLabel: string;
  connectedBadge: string;
  mcpTag: string;
  promptText: string;
  /** Time in seconds relative to scene musical start */
  timeSec: number;
  typingStartSec: number;
  typingEndSec: number;
  sendSec: number;
  /** Second when the box begins imploding/folding into the golden paper airplane */
  foldStartSec?: number;
  width: number;
  toolCaption?: string;
  singleLineTracking?: boolean;
}

/**
 * Computes visible character count with snappy kinetic pacing.
 */
export const computeTypedText = (
  fullText: string,
  timeSec: number,
  startSec: number,
  endSec: number,
): string => {
  if (timeSec <= startSec) return '';
  if (timeSec >= endSec) return fullText;

  const chars = Array.from(fullText);
  const weights = chars.map((ch) => (/[、，。：「」,.]/.test(ch) ? 1.3 : 1.0));
  const totalWeight = weights.reduce((acc, w) => acc + w, 0);
  const ratio = (timeSec - startSec) / Math.max(0.01, endSec - startSec);
  const target = ratio * totalWeight;

  let acc = 0;
  let count = 0;
  for (let i = 0; i < weights.length; i++) {
    acc += weights[i];
    if (acc <= target + 0.35) {
      count = i + 1;
    } else {
      break;
    }
  }
  return chars.slice(0, count).join('');
};

export const PromptBox: React.FC<PromptBoxProps> = ({
  assistantLabel,
  connectedBadge,
  mcpTag,
  promptText,
  timeSec,
  typingStartSec,
  typingEndSec,
  sendSec,
  foldStartSec = sendSec + 0.24,
  width,
  toolCaption = 'MCP Direct Sync',
  singleLineTracking = true,
}) => {
  const enter = progress(timeSec, 0, 0.44, EASE.appleOut);
  const chipPop = progress(timeSec, 0.42, 0.84, Easing.out(Easing.back(1.7)));

  const typed = computeTypedText(promptText, timeSec, typingStartSec, typingEndSec);
  const isTyping = timeSec >= typingStartSec && timeSec < sendSec;
  const cursorVisible = timeSec < sendSec && (isTyping || Math.floor(timeSec * 3.5) % 2 === 0);

  // Tactile visible press cursor & dramatic button squash-and-spark at sendSec!
  const tapCursorIn = progress(timeSec, sendSec - 0.32, sendSec, EASE.appleOut);
  const tapCursorOut = progress(timeSec, sendSec + 0.14, sendSec + 0.38, EASE.appleIn);
  const tapCursorAlpha = tapCursorIn * (1 - tapCursorOut);
  const sendPress = interpolate(
    timeSec,
    [sendSec - 0.02, sendSec + 0.07, sendSec + 0.2],
    [1, 0.72, 1.18],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );
  const sendBurstP = progress(timeSec, sendSec, sendSec + 0.56, EASE.appleOut);
  const sendActive = timeSec >= typingEndSec - 0.12;
  const isSent = timeSec >= sendSec;

  // Dramatic Origami Implosion: box compresses inward into a glowing diamond core right before plane launches!
  const foldP = progress(timeSec, foldStartSec, foldStartSec + 0.46, EASE.appleInOut);
  const foldScaleX = interpolate(foldP, [0, 0.45, 1], [1, 0.52, 0.06]);
  const foldScaleY = interpolate(foldP, [0, 0.45, 1], [1, 0.62, 0.1]);
  const foldRotate = interpolate(foldP, [0, 1], [0, -16]);
  const foldSkew = interpolate(foldP, [0, 0.6, 1], [0, 14, 24]);
  const foldOpacity = interpolate(foldP, [0, 0.72, 1], [1, 0.85, 0]);
  const headerFade = 1 - progress(foldP, 0, 0.45, EASE.appleIn);

  if (foldOpacity <= 0.01) return null;

  const isWide = width >= 1020;

  return (
    <div
      style={{
        width,
        opacity: enter * foldOpacity,
        transform: `translate3d(0, ${interpolate(enter, [0, 1], [36, 0]).toFixed(2)}px, 0) scaleX(${(interpolate(enter, [0, 1], [0.95, 1]) * foldScaleX).toFixed(4)}) scaleY(${(interpolate(enter, [0, 1], [0.95, 1]) * foldScaleY).toFixed(4)}) rotate(${foldRotate.toFixed(2)}deg) skewX(${foldSkew.toFixed(2)}deg)`,
        display: 'flex',
        flexDirection: 'column',
        gap: 18,
        position: 'relative',
      }}
    >
      {/* External AI Assistant header bar */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '0 8px',
          opacity: headerFade,
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div
            style={{
              width: 34,
              height: 34,
              borderRadius: 10,
              background: 'rgba(255, 255, 255, 0.08)',
              border: '1px solid rgba(255, 255, 255, 0.16)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none">
              <path
                d="M12 2L14.5 9.5L22 12L14.5 14.5L12 22L9.5 14.5L2 12L9.5 9.5L12 2Z"
                fill={TOKENS.dark.goldLight}
              />
            </svg>
          </div>
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: isWide ? 26 : 24,
              fontWeight: 600,
              color: TOKENS.dark.textPrimary,
              letterSpacing: '0.03em',
            }}
          >
            {assistantLabel}
          </span>
        </div>

        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            gap: 10,
            padding: '8px 18px',
            borderRadius: 999,
            backgroundColor: TOKENS.dark.emeraldBg,
            border: `1px solid ${TOKENS.dark.emeraldBorder}`,
          }}
        >
          <div
            style={{
              width: 10,
              height: 10,
              borderRadius: '50%',
              backgroundColor: TOKENS.dark.emerald,
              boxShadow: '0 0 10px rgba(79, 209, 139, 0.85)',
            }}
          />
          <span
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: isWide ? 21 : 19,
              fontWeight: 600,
              color: '#BFF5D5',
              letterSpacing: '0.02em',
            }}
          >
            {connectedBadge}
          </span>
        </div>
      </div>

      {/* Main chat composer card */}
      <div
        style={{
          position: 'relative',
          borderRadius: Math.round(interpolate(foldP, [0, 1], [28, 70])),
          padding: isWide ? '34px 36px 26px' : '30px 28px 24px',
          background:
            foldP > 0.25
              ? 'linear-gradient(135deg, rgba(247,231,180,0.45) 0%, rgba(212,175,55,0.65) 50%, rgba(26,30,40,0.95) 100%)'
              : 'linear-gradient(165deg, rgba(26, 30, 40, 0.97) 0%, rgba(15, 18, 25, 0.99) 100%)',
          border: `1.5px solid ${isSent ? TOKENS.dark.goldLight : 'rgba(212, 175, 55, 0.48)'}`,
          boxShadow: isSent
            ? '0 24px 64px rgba(0,0,0,0.65), 0 0 56px rgba(247, 231, 180, 0.55)'
            : '0 24px 64px rgba(0,0,0,0.65)',
          overflow: 'visible',
        }}
      >
        <div style={{ position: 'absolute', inset: 0, borderRadius: 'inherit', overflow: 'hidden', pointerEvents: 'none' }}>
          <MetallicShimmer periodSec={2.4} intensity={0.38} />
        </div>

        {/* Single-line kinetic horizontal typing rail */}
        <div
          style={{
            overflow: 'hidden',
            minHeight: isWide ? 82 : 84,
            display: 'flex',
            alignItems: 'center',
          }}
        >
          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: isWide ? 31 : 25.5,
              fontWeight: 500,
              lineHeight: 1.4,
              color: TOKENS.dark.textPrimary,
              whiteSpace: singleLineTracking ? 'nowrap' : 'normal',
              display: 'inline-flex',
              alignItems: 'center',
            }}
          >
            <span
              style={{
                display: 'inline-flex',
                alignItems: 'center',
                gap: 8,
                padding: isWide ? '5px 14px 5px 8px' : '4px 12px 4px 7px',
                marginRight: isWide ? 14 : 10,
                borderRadius: 999,
                background: 'rgba(212, 175, 55, 0.18)',
                border: `1.5px solid ${TOKENS.dark.goldMid}`,
                boxShadow: '0 0 22px rgba(212, 175, 55, 0.28)',
                transform: `scale(${chipPop.toFixed(3)})`,
                opacity: Math.min(1, chipPop),
                flexShrink: 0,
              }}
            >
              <Img
                src={staticFile('assets/logo-full.png')}
                style={{
                  width: isWide ? 28 : 24,
                  height: isWide ? 28 : 24,
                  borderRadius: 7,
                }}
              />
              <span
                style={{
                  fontFamily: TOKENS.fonts.sans,
                  fontSize: isWide ? 24 : 20,
                  fontWeight: 700,
                  color: TOKENS.dark.goldLight,
                  letterSpacing: '0.01em',
                }}
              >
                {mcpTag}
              </span>
            </span>

            <span>{typed}</span>
            {cursorVisible && (
              <span
                style={{
                  display: 'inline-block',
                  width: 3.5,
                  height: isWide ? 34 : 30,
                  marginLeft: 4,
                  borderRadius: 2,
                  background: TOKENS.dark.goldGradient,
                  boxShadow: '0 0 16px rgba(247, 231, 180, 0.9)',
                  flexShrink: 0,
                }}
              />
            )}
          </div>
        </div>

        {/* Bottom action row */}
        <div
          style={{
            marginTop: 22,
            paddingTop: 18,
            borderTop: '1px solid rgba(255, 255, 255, 0.08)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
          }}
        >
          <div
            style={{
              display: 'flex',
              alignItems: 'center',
              gap: 10,
              fontFamily: TOKENS.fonts.sans,
              fontSize: 19,
              color: TOKENS.dark.textSecondary,
            }}
          >
            <span
              style={{
                padding: '4px 12px',
                borderRadius: 8,
                backgroundColor: 'rgba(255, 255, 255, 0.06)',
                border: '1px solid rgba(255, 255, 255, 0.1)',
                fontWeight: 600,
                color: TOKENS.dark.goldLight,
              }}
            >
              MCP
            </span>
            <span>{toolCaption}</span>
          </div>

          {/* Interactive Send button with visible press cursor + golden spark burst */}
          <div style={{ position: 'relative' }}>
            <div
              style={{
                width: 60,
                height: 60,
                borderRadius: '50%',
                background: sendActive ? TOKENS.dark.goldGradient : 'rgba(255, 255, 255, 0.12)',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                transform: `scale(${sendPress.toFixed(3)})`,
                boxShadow: isSent
                  ? '0 0 42px rgba(247, 231, 180, 0.98)'
                  : sendActive
                    ? '0 0 22px rgba(212, 175, 55, 0.5)'
                    : 'none',
              }}
            >
              {/* Paper-plane send icon foreshadowing the origami launch! */}
              <svg width="26" height="26" viewBox="0 0 24 24" fill="none">
                <path
                  d="M21 3L10 14M21 3L14 21L10 14M21 3L3 10L10 14"
                  stroke={sendActive ? '#12100B' : '#9AA0AA'}
                  strokeWidth="2.3"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </div>

            {/* Visible touch/click press indicator swooping onto Send button */}
            {tapCursorAlpha > 0.02 && (
              <div
                style={{
                  position: 'absolute',
                  left: '50%',
                  top: '50%',
                  width: 44,
                  height: 44,
                  marginLeft: -22,
                  marginTop: -22,
                  borderRadius: '50%',
                  border: '2.5px solid #FFF7DA',
                  background: 'radial-gradient(circle, rgba(255,247,218,0.55) 0%, rgba(212,175,55,0) 70%)',
                  transform: `translate3d(${interpolate(tapCursorIn, [0, 1], [46, 0]).toFixed(1)}px, ${interpolate(tapCursorIn, [0, 1], [38, 0]).toFixed(1)}px, 0) scale(${(sendPress * 0.92).toFixed(3)})`,
                  opacity: tapCursorAlpha,
                  pointerEvents: 'none',
                }}
              />
            )}

            {/* Golden radial spark burst right when Send is pressed */}
            {sendBurstP > 0.01 && sendBurstP < 0.99 && (
              <div
                style={{
                  position: 'absolute',
                  left: '50%',
                  top: '50%',
                  transform: 'translate(-50%, -50%)',
                  pointerEvents: 'none',
                }}
              >
                <TapBurstFx progress={sendBurstP} size={150} sparkCount={10} />
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
