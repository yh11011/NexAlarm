import React from 'react';
import { Easing, Img, interpolate, useCurrentFrame } from 'remotion';
import { BRAND } from '../theme';

export interface LiveCapsuleConfig {
  /** 0 = 收合為前鏡頭挖孔，1 = 完全展開為即時動態膠囊 */
  expandProgress: number;
  leftLabel: string;
  rightTime: string;
  subLabel?: string;
}

interface PhoneFrame3DProps {
  src: string;
  secondarySrc?: string;
  secondaryOpacity?: number;
  width: number;
  rotateY?: number;
  rotateX?: number;
  rotateZ?: number;
  scale?: number;
  zoom?: number;
  panY?: number;
  panX?: number;
  zoomOrigin?: string;
  glowColor?: string;
  /** 軟體 UI 動畫：從同一支手機的頂部狀態列／挖孔處平滑展開的即時動態膠囊 */
  liveCapsule?: LiveCapsuleConfig;
  children?: React.ReactNode;
}

export const APPLE_EASE = Easing.bezier(0.22, 1, 0.36, 1);

/**
 * 全片統一使用的現代 Android 窄邊框手機模型：
 * - 一致的外框比例、圓角與鈦金屬微光
 * - 內建頂部挖孔平滑展開為「即時動態／靈動島膠囊」軟體 UI 動畫
 * - 支援 1.4x–1.6x 局部特寫推拉（zoom + panX + panY）
 */
export const PhoneFrame3D: React.FC<PhoneFrame3DProps> = ({
  src,
  secondarySrc,
  secondaryOpacity = 0,
  width,
  rotateY = 0,
  rotateX = 0,
  rotateZ = 0,
  scale = 1,
  zoom = 1,
  panY = 0,
  panX = 0,
  zoomOrigin = '50% 40%',
  glowColor = BRAND.gold,
  liveCapsule,
  children,
}) => {
  const frame = useCurrentFrame();
  const height = Math.round(width * 2.15);
  const bezel = Math.max(7, Math.round(width * 0.024));
  const outerRadius = Math.round(width * 0.13);
  const innerRadius = Math.max(12, outerRadius - bezel);

  const sheenPos = interpolate(frame % 160, [0, 160], [-65, 165]);
  const rimAngle = 135 + rotateY * 1.2 + Math.sin(frame * 0.025) * 12;

  // 頂部前鏡頭挖孔 -> 靈動島／即時動態膠囊平滑展開計算
  const dotSize = Math.round(width * 0.038);
  const p = liveCapsule ? Math.max(0, Math.min(1, liveCapsule.expandProgress)) : 0;
  const capsuleWidth = interpolate(p, [0, 1], [dotSize, Math.round(width * 0.8)]);
  const capsuleHeight = interpolate(p, [0, 1], [dotSize, Math.round(width * 0.145)]);
  const capsuleRadius = Math.round(capsuleHeight / 2);
  const capsuleContentOpacity = interpolate(p, [0.45, 0.95], [0, 1], {
    extrapolateLeft: 'clamp',
    extrapolateRight: 'clamp',
  });

  return (
    <div
      style={{
        perspective: 2000,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
      }}
    >
      <div
        style={{
          position: 'relative',
          width,
          height,
          borderRadius: outerRadius,
          padding: bezel,
          background: `linear-gradient(${rimAngle}deg, #7c776b 0%, #2b2c30 22%, #111215 52%, #3a3730 78%, ${BRAND.goldLight}99 100%)`,
          boxShadow: [
            `0 55px 130px -22px rgba(0, 0, 0, 0.95)`,
            `0 0 90px -24px ${glowColor}42`,
            `inset 0 1.5px 2px rgba(255, 250, 238, 0.44)`,
            `inset 0 -1.5px 3px rgba(0, 0, 0, 0.85)`,
          ].join(', '),
          transform: `rotateY(${rotateY}deg) rotateX(${rotateX}deg) rotateZ(${rotateZ}deg) scale(${scale})`,
          transformStyle: 'preserve-3d',
        }}
      >
        {/* 側邊按鍵 */}
        <div
          style={{
            position: 'absolute',
            right: -3,
            top: '25%',
            width: 3,
            height: '8.5%',
            borderRadius: '0 2px 2px 0',
            background: 'linear-gradient(180deg, #8a8578, #3d3e42)',
          }}
        />
        <div
          style={{
            position: 'absolute',
            right: -3,
            top: '38%',
            width: 3,
            height: '13.5%',
            borderRadius: '0 2px 2px 0',
            background: 'linear-gradient(180deg, #8a8578, #3d3e42)',
          }}
        />

        {/* 螢幕顯示區 */}
        <div
          style={{
            position: 'relative',
            width: '100%',
            height: '100%',
            borderRadius: innerRadius,
            overflow: 'hidden',
            backgroundColor: '#000000',
          }}
        >
          <div
            style={{
              position: 'relative',
              width: '100%',
              height: '100%',
              transform: `scale(${zoom}) translate(${panX}px, ${panY}px)`,
              transformOrigin: zoomOrigin,
            }}
          >
            <Img
              src={src}
              style={{
                position: 'absolute',
                inset: 0,
                width: '100%',
                height: '100%',
                objectFit: 'cover',
                objectPosition: 'top center',
              }}
            />
            {secondarySrc && secondaryOpacity > 0.001 && (
              <Img
                src={secondarySrc}
                style={{
                  position: 'absolute',
                  inset: 0,
                  width: '100%',
                  height: '100%',
                  objectFit: 'cover',
                  objectPosition: 'top center',
                  opacity: secondaryOpacity,
                }}
              />
            )}
          </div>

          {/* 統一頂部挖孔 → 軟體即時動態／靈動島膠囊平滑展開 */}
          <div
            style={{
              position: 'absolute',
              top: Math.round(width * 0.026),
              left: '50%',
              transform: 'translateX(-50%)',
              width: capsuleWidth,
              height: capsuleHeight,
              borderRadius: capsuleRadius,
              backgroundColor: '#07080a',
              border: p > 0.15 ? `1.5px solid ${BRAND.gold}88` : 'none',
              boxShadow:
                p > 0.15
                  ? `0 14px 36px rgba(0,0,0,0.82), 0 0 24px ${BRAND.gold}33`
                  : 'none',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'space-between',
              padding: p > 0.2 ? `0 ${Math.round(width * 0.045)}px` : 0,
              overflow: 'hidden',
              zIndex: 12,
            }}
          >
            {liveCapsule && capsuleContentOpacity > 0.01 && (
              <div
                style={{
                  width: '100%',
                  display: 'flex',
                  alignItems: 'center',
                  justifyContent: 'space-between',
                  opacity: capsuleContentOpacity,
                  fontFamily: '"Noto Sans TC", "Plus Jakarta Sans", sans-serif',
                }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
                  <div
                    style={{
                      width: 10,
                      height: 10,
                      borderRadius: '50%',
                      backgroundColor: BRAND.goldLight,
                      boxShadow: `0 0 10px ${BRAND.goldLight}`,
                      flexShrink: 0,
                    }}
                  />
                  <div style={{ display: 'flex', flexDirection: 'column', lineHeight: 1.15 }}>
                    <span
                      style={{
                        color: '#ffffff',
                        fontSize: Math.round(width * 0.036),
                        fontWeight: 700,
                        whiteSpace: 'nowrap',
                      }}
                    >
                      {liveCapsule.leftLabel}
                    </span>
                    {liveCapsule.subLabel && (
                      <span
                        style={{
                          color: BRAND.muted,
                          fontSize: Math.round(width * 0.026),
                          fontWeight: 500,
                          whiteSpace: 'nowrap',
                        }}
                      >
                        {liveCapsule.subLabel}
                      </span>
                    )}
                  </div>
                </div>
                <span
                  style={{
                    color: BRAND.goldLight,
                    fontSize: Math.round(width * 0.042),
                    fontWeight: 800,
                    fontVariantNumeric: 'tabular-nums',
                    whiteSpace: 'nowrap',
                  }}
                >
                  {liveCapsule.rightTime}
                </span>
              </div>
            )}
          </div>

          {/* 動態斜向玻璃流光掃描 */}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              background: `linear-gradient(122deg, transparent ${sheenPos - 24}%, rgba(255,250,240,0.09) ${sheenPos}%, transparent ${sheenPos + 24}%)`,
              pointerEvents: 'none',
              zIndex: 5,
            }}
          />

          {/* 固定柔和邊緣高光 */}
          <div
            style={{
              position: 'absolute',
              inset: 0,
              background:
                'linear-gradient(135deg, rgba(255,255,255,0.08) 0%, transparent 26%, transparent 76%, rgba(229,184,105,0.05) 100%)',
              pointerEvents: 'none',
              zIndex: 6,
            }}
          />

          {children}
        </div>
      </div>
    </div>
  );
};
