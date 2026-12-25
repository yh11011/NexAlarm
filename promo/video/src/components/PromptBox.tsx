import React from 'react';
import { Easing, Img, interpolate, staticFile } from 'remotion';
import { TOKENS } from '../theme/tokens';
import { MetallicShimmer } from './GoldSweep';

export interface PromptBoxProps {
  assistantLabel: string;
  connectedBadge: string;
  mcpTag: string;
  promptText: string;
  /** Local frame inside the AI scene (0..240) */
  localFrame: number;
  typingStartFrame: number;
  typingEndFrame: number;
  sendFrame: number;
  width: number;
}

/**
 * Computes visible character count with natural micro-pauses on punctuation
 * so 30 characters finish smoothly in 3.0s (~10 chars/s, comfortable reading speed).
 */
export const computeTypedText = (
  fullText: string,
  frame: number,
  startFrame: number,
  endFrame: number,
): string => {
  if (frame <= startFrame) return '';
  if (frame >= endFrame) return fullText;

  const chars = Array.from(fullText);
  const weights = chars.map((ch) =>
    /[、，。：「」,.]/.test(ch) ? 1.55 : 1.0,
  );
  const totalWeight = weights.reduce((acc, w) => acc + w, 0);
  const progress = (frame - startFrame) / Math.max(1, endFrame - startFrame);
  const target = progress * totalWeight;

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
  localFrame,
  typingStartFrame,
  typingEndFrame,
  sendFrame,
  width,
}) => {
  const enter = interpolate(localFrame, [0, 18], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.cubic),
  });

  // @NexAlarm chip pops in between frames 24..38
  const chipPop = interpolate(localFrame, [24, 38], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
    easing: Easing.out(Easing.back(1.6)),
  });

  const typed = computeTypedText(promptText, localFrame, typingStartFrame, typingEndFrame);
  const isTyping = localFrame >= typingStartFrame && localFrame < sendFrame;
  const cursorVisible = localFrame < sendFrame && (isTyping || Math.floor(localFrame / 10) % 2 === 0);

  // Send button press & golden bounce between sendFrame..sendFrame+15
  const sendPress = interpolate(
    localFrame,
    [sendFrame, sendFrame + 4, sendFrame + 10],
    [1, 0.84, 1.08],
    { extrapolateLeft: 'clamp', extrapolateRight: 'clamp' },
  );
  const sendActive = localFrame >= typingEndFrame - 4;
  const isSent = localFrame >= sendFrame;

  const isWide = width >= 960;

  return (
    <div
      style={{
        width,
        opacity: enter,
        transform: `translateY(${interpolate(enter, [0, 1], [32, 0])}px) scale(${interpolate(enter, [0, 1], [0.96, 1])})`,
        display: 'flex',
        flexDirection: 'column',
        gap: 18,
      }}
    >
      {/* External AI Assistant header bar: brand-neutral + explicit NexAlarm connected status */}
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '0 8px',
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
            {/* Generic four-point sparkle icon (brand neutral) */}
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

        {/* Connected MCP status pill */}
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
          borderRadius: 28,
          padding: isWide ? '34px 36px 28px' : '30px 28px 24px',
          background: 'linear-gradient(165deg, rgba(26, 30, 40, 0.96) 0%, rgba(15, 18, 25, 0.98) 100%)',
          border: `1.5px solid ${isSent ? TOKENS.dark.goldLight : 'rgba(212, 175, 55, 0.45)'}`,
          boxShadow: isSent
            ? '0 24px 64px rgba(0,0,0,0.65), 0 0 36px rgba(212, 175, 55, 0.32)'
            : '0 24px 64px rgba(0,0,0,0.65)',
          overflow: 'hidden',
        }}
      >
        <MetallicShimmer periodFrames={80} intensity={0.35} />

        {/* Text area with inline @NexAlarm MCP chip (true inline flow prevents mid-typing wrap jumps) */}
        <div
          style={{
            minHeight: isWide ? 118 : 154,
            fontFamily: TOKENS.fonts.sans,
            fontSize: isWide ? 34 : 31,
            fontWeight: 500,
            lineHeight: 1.65,
            color: TOKENS.dark.textPrimary,
            display: 'block',
          }}
        >
          {/* @NexAlarm MCP tag chip with real App Icon */}
          <span
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: 10,
              padding: '5px 15px 5px 8px',
              marginRight: 12,
              marginBottom: 4,
              borderRadius: 999,
              background: 'rgba(212, 175, 55, 0.16)',
              border: `1.5px solid ${TOKENS.dark.goldMid}`,
              transform: `scale(${chipPop})`,
              opacity: Math.min(1, chipPop),
              verticalAlign: 'middle',
              lineHeight: 1.2,
            }}
          >
            <Img
              src={staticFile('assets/logo-full.png')}
              style={{
                width: 28,
                height: 28,
                borderRadius: 7,
              }}
            />
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: isWide ? 25 : 23,
                fontWeight: 700,
                color: TOKENS.dark.goldLight,
                letterSpacing: '0.01em',
              }}
            >
              {mcpTag}
            </span>
          </span>

          {/* Typed prompt text + gold caret */}
          <span style={{ verticalAlign: 'middle', wordBreak: 'break-word' }}>
            {typed}
            {cursorVisible && (
              <span
                style={{
                  display: 'inline-block',
                  width: 3,
                  height: isWide ? 34 : 32,
                  marginLeft: 4,
                  verticalAlign: 'text-bottom',
                  borderRadius: 2,
                  background: TOKENS.dark.goldGradient,
                }}
              />
            )}
          </span>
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
            <span>setup_alarm_group</span>
          </div>

          {/* Send button */}
          <div
            style={{
              width: 54,
              height: 54,
              borderRadius: '50%',
              background: sendActive ? TOKENS.dark.goldGradient : 'rgba(255, 255, 255, 0.12)',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              transform: `scale(${sendPress})`,
              boxShadow: isSent ? '0 0 28px rgba(247, 231, 180, 0.75)' : 'none',
            }}
          >
            <svg width="24" height="24" viewBox="0 0 24 24" fill="none">
              <path
                d="M12 19V5M12 5L6 11M12 5L18 11"
                stroke={sendActive ? '#12100B' : '#9AA0AA'}
                strokeWidth="2.5"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
          </div>
        </div>
      </div>
    </div>
  );
};
