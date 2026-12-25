import React from 'react';
import { BRAND } from '../theme';

interface NexAlarmLogoProps {
  size?: number;
  showWordmark?: boolean;
  fontFamily?: string;
}

/**
 * 純 SVG 去背黑金版 NexAlarm Logo：
 * 徹底解決原本白底 PNG 突兀問題，採用深色圓角微光 App Icon 底框＋細緻淡金／純白幾何時鐘線條，
 * 100% 透明底、無限解析度銳利。
 */
export const NexAlarmLogo: React.FC<NexAlarmLogoProps> = ({
  size = 136,
  showWordmark = false,
  fontFamily = '"Plus Jakarta Sans", "Noto Sans TC", sans-serif',
}) => {
  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        gap: Math.round(size * 0.22),
      }}
    >
      <div
        style={{
          width: size,
          height: size,
          borderRadius: Math.round(size * 0.26),
          background:
            'linear-gradient(145deg, #23262d 0%, #111317 52%, #0a0b0d 100%)',
          border: `1.5px solid ${BRAND.gold}77`,
          boxShadow: [
            `0 24px 60px rgba(0,0,0,0.85)`,
            `0 0 48px ${BRAND.gold}2b`,
            `inset 0 1px 1.5px rgba(255, 250, 235, 0.32)`,
          ].join(', '),
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
        }}
      >
        <svg
          width={Math.round(size * 0.64)}
          height={Math.round(size * 0.64)}
          viewBox="0 0 64 64"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
        >
          {/* 外圈微光刻度環 */}
          <circle
            cx="32"
            cy="34"
            r="22"
            stroke="url(#nexGoldRing)"
            strokeWidth="2.8"
          />
          {/* 頂部雙鬧鐘耳（極簡幾何弧線） */}
          <path
            d="M14 15.5C16.8 12.2 20.5 10.2 24.2 9.5"
            stroke="#f5f5f7"
            strokeWidth="2.8"
            strokeLinecap="round"
          />
          <path
            d="M50 15.5C47.2 12.2 43.5 10.2 39.8 9.5"
            stroke="#f5f5f7"
            strokeWidth="2.8"
            strokeLinecap="round"
          />
          {/* 12 / 3 / 6 / 9 精密建築刻度 */}
          <line x1="32" y1="16" x2="32" y2="19.5" stroke="#e5b869" strokeWidth="2.2" strokeLinecap="round" />
          <line x1="50" y1="34" x2="46.5" y2="34" stroke="#e5b869" strokeWidth="2.2" strokeLinecap="round" />
          <line x1="32" y1="52" x2="32" y2="48.5" stroke="#e5b869" strokeWidth="2.2" strokeLinecap="round" />
          <line x1="14" y1="34" x2="17.5" y2="34" stroke="#e5b869" strokeWidth="2.2" strokeLinecap="round" />
          {/* 時針與分針 */}
          <path
            d="M32 34L32 23.5"
            stroke="#f5f5f7"
            strokeWidth="3.2"
            strokeLinecap="round"
          />
          <path
            d="M32 34L41.5 38.5"
            stroke="#f3d292"
            strokeWidth="3.2"
            strokeLinecap="round"
          />
          {/* 中心黃銅軸心 */}
          <circle cx="32" cy="34" r="3" fill="#f3d292" />
          <defs>
            <linearGradient id="nexGoldRing" x1="10" y1="12" x2="54" y2="56" gradientUnits="userSpaceOnUse">
              <stop offset="0%" stopColor="#f5f5f7" />
              <stop offset="52%" stopColor="#e5b869" />
              <stop offset="100%" stopColor="#9c7a3c" />
            </linearGradient>
          </defs>
        </svg>
      </div>

      {showWordmark && (
        <div
          style={{
            fontFamily,
            fontSize: Math.round(size * 0.44),
            fontWeight: 800,
            letterSpacing: '-0.025em',
            background:
              'linear-gradient(180deg, #ffffff 0%, #f4f1ea 62%, #d8c39b 100%)',
            WebkitBackgroundClip: 'text',
            WebkitTextFillColor: 'transparent',
          }}
        >
          NexAlarm
        </div>
      )}
    </div>
  );
};
