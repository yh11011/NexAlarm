import React from 'react';
import { TOKENS } from '../theme/tokens';

/**
 * Pixel-faithful animated toggle matching NexAlarm ink_night (gold concentric circle)
 * and ink_gallery (black circle with cinnabar square seal).
 * `progress` is 0 (OFF) to 1 (ON).
 */
export const GoldToggle: React.FC<{
  progress: number;
  theme?: 'night' | 'gallery' | 'song';
  scale?: number;
}> = ({ progress, theme = 'night', scale = 1 }) => {
  const p = Math.max(0, Math.min(1, progress));
  const w = Math.round(78 * scale);
  const h = Math.round(42 * scale);
  const pad = Math.round(4 * scale);
  const knob = h - pad * 2;
  const travel = w - knob - pad * 2;
  const knobX = pad + travel * p;

  const isGallery = theme === 'gallery';
  const isSong = theme === 'song';

  const trackBg = isGallery
    ? p > 0.5
      ? 'rgba(24, 26, 27, 0.08)'
      : 'rgba(24, 26, 27, 0.04)'
    : isSong
      ? 'rgba(140, 35, 24, 0.12)'
      : p > 0.5
        ? 'rgba(212, 175, 55, 0.18)'
        : 'rgba(255, 255, 255, 0.06)';

  const borderColor = isGallery
    ? p > 0.5
      ? '#181A1B'
      : 'rgba(24, 26, 27, 0.35)'
    : isSong
      ? '#8C2318'
      : p > 0.5
        ? TOKENS.dark.goldMid
        : 'rgba(255, 255, 255, 0.25)';

  return (
    <div
      style={{
        position: 'relative',
        width: w,
        height: h,
        borderRadius: 999,
        backgroundColor: trackBg,
        border: `${Math.max(1.5, 2 * scale)}px solid ${borderColor}`,
        boxSizing: 'border-box',
        flexShrink: 0,
      }}
    >
      {/* Decorative ink dots inside track */}
      <div
        style={{
          position: 'absolute',
          left: Math.round(12 * scale),
          top: '50%',
          transform: 'translateY(-50%)',
          width: Math.round(12 * scale),
          height: Math.round(2 * scale),
          borderRadius: 2,
          backgroundColor: isGallery
            ? 'rgba(24,26,27,0.45)'
            : isSong
              ? 'rgba(140,35,24,0.6)'
              : 'rgba(247,231,180,0.6)',
          opacity: p,
        }}
      />

      {/* Knob */}
      <div
        style={{
          position: 'absolute',
          top: pad - Math.round(1.5 * scale),
          left: knobX - Math.round(1.5 * scale),
          width: knob,
          height: knob,
          borderRadius: '50%',
          background: isGallery
            ? p > 0.5
              ? '#181A1B'
              : '#FFFFFF'
            : isSong
              ? '#8C2318'
              : p > 0.5
                ? TOKENS.dark.goldGradient
                : 'rgba(130, 138, 152, 0.45)',
          border: isGallery && p <= 0.5 ? '2px solid rgba(24,26,27,0.45)' : 'none',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          boxShadow: !isGallery && !isSong && p > 0.5 ? '0 0 12px rgba(212, 175, 55, 0.5)' : 'none',
        }}
      >
        {/* Inner motif matching NexAlarm switch artwork */}
        <div
          style={{
            width: Math.round(knob * 0.34),
            height: Math.round(knob * 0.34),
            borderRadius: isGallery || isSong ? 2 : '50%',
            backgroundColor: isGallery
              ? p > 0.5
                ? TOKENS.gallery.sealRed
                : '#181A1B'
              : isSong
                ? '#F4EDE0'
                : p > 0.5
                  ? '#1A1610'
                  : 'rgba(255,255,255,0.4)',
          }}
        />
      </div>
    </div>
  );
};

/**
 * Corner gold filigree brackets matching pack_ink_night cards.
 */
export const CardOrnaments: React.FC<{
  theme?: 'night' | 'gallery' | 'song';
  active?: boolean;
  scale?: number;
}> = ({ theme = 'night', active = true, scale = 1 }) => {
  if (theme === 'gallery') {
    return (
      <div
        style={{
          position: 'absolute',
          right: Math.round(12 * scale),
          bottom: Math.round(10 * scale),
          display: 'flex',
          alignItems: 'flex-end',
          gap: Math.round(4 * scale),
          pointerEvents: 'none',
        }}
      >
        <div
          style={{
            width: Math.round(5 * scale),
            height: Math.round(5 * scale),
            backgroundColor: active ? 'rgba(166, 43, 36, 0.35)' : 'rgba(24,26,27,0.12)',
          }}
        />
        <div
          style={{
            width: Math.round(7 * scale),
            height: Math.round(7 * scale),
            backgroundColor: active ? TOKENS.gallery.sealRed : 'rgba(24,26,27,0.2)',
          }}
        />
      </div>
    );
  }

  const color =
    theme === 'song'
      ? active
        ? 'rgba(140, 35, 24, 0.55)'
        : 'rgba(140, 35, 24, 0.2)'
      : active
        ? TOKENS.dark.goldMid
        : 'rgba(255,255,255,0.18)';
  const size = Math.round(14 * scale);
  const inset = Math.round(6 * scale);

  return (
    <>
      {[
        { top: inset, left: inset, borderTop: `1.5px solid ${color}`, borderLeft: `1.5px solid ${color}` },
        { top: inset, right: inset, borderTop: `1.5px solid ${color}`, borderRight: `1.5px solid ${color}` },
        { bottom: inset, left: inset, borderBottom: `1.5px solid ${color}`, borderLeft: `1.5px solid ${color}` },
        { bottom: inset, right: inset, borderBottom: `1.5px solid ${color}`, borderRight: `1.5px solid ${color}` },
      ].map((s, i) => (
        <div
          key={i}
          style={{
            position: 'absolute',
            width: size,
            height: size,
            pointerEvents: 'none',
            ...s,
          }}
        />
      ))}
    </>
  );
};

export const SetCard: React.FC<{
  name: string;
  meta: string;
  icon: 'briefcase' | 'calendar' | 'moon';
  toggleProgress: number;
  theme?: 'night' | 'gallery';
  highlight?: boolean;
  scale?: number;
}> = ({ name, meta, icon, toggleProgress, theme = 'night', highlight = false, scale = 1 }) => {
  const active = toggleProgress > 0.5;
  const isGallery = theme === 'gallery';

  return (
    <div
      style={{
        position: 'relative',
        borderRadius: Math.round(16 * scale),
        padding: `${Math.round(22 * scale)}px ${Math.round(22 * scale)}px`,
        backgroundColor: isGallery
          ? active
            ? TOKENS.gallery.cardBg
            : 'rgba(255,255,255,0.68)'
          : active
            ? TOKENS.dark.cardBg
            : TOKENS.dark.cardBgMuted,
        border: isGallery
          ? `1.5px solid ${highlight ? TOKENS.gallery.bronzeAccent : TOKENS.gallery.cardBorder}`
          : `1.5px solid ${
              highlight
                ? TOKENS.dark.goldLight
                : active
                  ? TOKENS.dark.cardBorder
                  : TOKENS.dark.cardBorderMuted
            }`,
        boxShadow: highlight
          ? isGallery
            ? '0 8px 26px rgba(122, 83, 22, 0.16)'
            : '0 0 28px rgba(212, 175, 55, 0.28)'
          : 'none',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'space-between',
        gap: Math.round(16 * scale),
      }}
    >
      <CardOrnaments theme={theme} active={active} scale={scale} />

      <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(18 * scale), minWidth: 0 }}>
        {/* Icon badge */}
        <div
          style={{
            width: Math.round(54 * scale),
            height: Math.round(54 * scale),
            borderRadius: Math.round(14 * scale),
            backgroundColor: isGallery
              ? active
                ? 'rgba(24, 26, 27, 0.08)'
                : 'rgba(24, 26, 27, 0.04)'
              : active
                ? 'rgba(212, 175, 55, 0.16)'
                : 'rgba(255, 255, 255, 0.06)',
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'center',
            flexShrink: 0,
          }}
        >
          <SetIcon
            type={icon}
            color={
              isGallery
                ? active
                  ? '#181A1B'
                  : '#8B8F95'
                : active
                  ? TOKENS.dark.goldMid
                  : '#7A7E86'
            }
            size={Math.round(26 * scale)}
          />
        </div>

        <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(5 * scale) }}>
          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(24 * scale),
              fontWeight: 700,
              color: isGallery
                ? active
                  ? TOKENS.gallery.textPrimary
                  : TOKENS.gallery.textMuted
                : active
                  ? TOKENS.dark.textPrimary
                  : TOKENS.dark.textMuted,
            }}
          >
            {name}
          </div>
          <div
            style={{
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(17 * scale),
              fontWeight: 500,
              color: isGallery
                ? active
                  ? TOKENS.gallery.bronzeAccent
                  : TOKENS.gallery.textMuted
                : active
                  ? TOKENS.dark.goldLight
                  : TOKENS.dark.textMuted,
            }}
          >
            {meta}
          </div>
        </div>
      </div>

      <GoldToggle progress={toggleProgress} theme={theme} scale={scale} />
    </div>
  );
};

const SetIcon: React.FC<{ type: 'briefcase' | 'calendar' | 'moon'; color: string; size: number }> = ({
  type,
  color,
  size,
}) => {
  if (type === 'briefcase') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <rect x="3" y="7" width="18" height="13" rx="2.5" stroke={color} strokeWidth="2" />
        <path d="M8 7V5.5C8 4.67 8.67 4 9.5 4H14.5C15.33 4 16 4.67 16 5.5V7" stroke={color} strokeWidth="2" />
      </svg>
    );
  }
  if (type === 'moon') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <path
          d="M19.5 14.2A7.5 7.5 0 0 1 9.8 4.5a7.5 7.5 0 1 0 9.7 9.7Z"
          stroke={color}
          strokeWidth="2"
          strokeLinejoin="round"
        />
      </svg>
    );
  }
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
      <rect x="3.5" y="5" width="17" height="15" rx="2.5" stroke={color} strokeWidth="2" />
      <path d="M3.5 10H20.5M8 3V6.5M16 3V6.5" stroke={color} strokeWidth="2" strokeLinecap="round" />
    </svg>
  );
};

export const AlarmRowCard: React.FC<{
  time: string;
  period: string;
  label: string;
  activeDays: number[]; // 1..7
  theme?: 'night' | 'gallery';
  scale?: number;
}> = ({ time, period, label, activeDays, theme = 'night', scale = 1 }) => {
  const isGallery = theme === 'gallery';

  return (
    <div
      style={{
        position: 'relative',
        borderRadius: Math.round(16 * scale),
        padding: `${Math.round(18 * scale)}px ${Math.round(20 * scale)}px`,
        backgroundColor: isGallery ? TOKENS.gallery.cardBg : TOKENS.dark.cardBg,
        border: isGallery
          ? `1.5px solid ${TOKENS.gallery.cardBorder}`
          : `1.5px solid ${TOKENS.dark.cardBorder}`,
        display: 'flex',
        alignItems: 'center',
        gap: Math.round(16 * scale),
      }}
    >
      <CardOrnaments theme={theme} active scale={scale} />

      {/* Vertical accent bar */}
      <div
        style={{
          width: Math.round(5 * scale),
          height: Math.round(78 * scale),
          borderRadius: 4,
          background: isGallery ? '#181A1B' : TOKENS.dark.goldGradient,
          flexShrink: 0,
        }}
      />

      <div style={{ display: 'flex', flexDirection: 'column', gap: Math.round(6 * scale), flex: 1 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: Math.round(12 * scale) }}>
          <span
            style={{
              fontFamily: TOKENS.fonts.digits,
              fontSize: Math.round(44 * scale),
              fontWeight: 600,
              lineHeight: 1,
              fontVariantNumeric: 'lining-nums tabular-nums',
              color: isGallery ? TOKENS.gallery.textPrimary : TOKENS.dark.textPrimary,
            }}
          >
            {time}
          </span>
          <span
            style={{
              padding: `${Math.round(4 * scale)}px ${Math.round(10 * scale)}px`,
              borderRadius: Math.round(8 * scale),
              fontFamily: TOKENS.fonts.sans,
              fontSize: Math.round(15 * scale),
              fontWeight: 600,
              backgroundColor: isGallery ? 'rgba(24, 26, 27, 0.08)' : 'rgba(212, 175, 55, 0.16)',
              color: isGallery ? TOKENS.gallery.bronzeAccent : TOKENS.dark.goldLight,
            }}
          >
            {period}
          </span>
        </div>

        <div
          style={{
            fontFamily: TOKENS.fonts.sans,
            fontSize: Math.round(17 * scale),
            color: isGallery ? TOKENS.gallery.textSecondary : TOKENS.dark.textSecondary,
          }}
        >
          {label}
        </div>

        {/* 7 weekday indicator bars */}
        <div style={{ display: 'flex', gap: Math.round(6 * scale), marginTop: Math.round(2 * scale) }}>
          {[1, 2, 3, 4, 5, 6, 7].map((day) => {
            const on = activeDays.includes(day);
            return (
              <div
                key={day}
                style={{
                  width: Math.round(18 * scale),
                  height: Math.round(5 * scale),
                  borderRadius: 3,
                  backgroundColor: on
                    ? isGallery
                      ? '#181A1B'
                      : TOKENS.dark.goldMid
                    : isGallery
                      ? 'rgba(24,26,27,0.14)'
                      : 'rgba(255,255,255,0.14)',
                }}
              />
            );
          })}
        </div>
      </div>
    </div>
  );
};

export const AppBottomNav: React.FC<{
  activeTab: 'alarms' | 'sets' | 'stopwatch' | 'timer';
  labels: { alarms: string; sets: string; stopwatch: string; timer: string };
  theme?: 'night' | 'gallery' | 'song';
  scale?: number;
}> = ({ activeTab, labels, theme = 'night', scale = 1 }) => {
  const isLight = theme === 'gallery' || theme === 'song';
  const accent =
    theme === 'song'
      ? TOKENS.song.cinnabar
      : theme === 'gallery'
        ? '#181A1B'
        : TOKENS.dark.goldMid;
  const muted = isLight ? 'rgba(24,26,27,0.52)' : 'rgba(247,244,236,0.52)';
  const pillBg =
    theme === 'song'
      ? 'rgba(140,35,24,0.14)'
      : theme === 'gallery'
        ? 'rgba(24,26,27,0.10)'
        : 'rgba(212,175,55,0.18)';

  const items: Array<{ id: 'alarms' | 'sets' | 'stopwatch' | 'timer'; label: string }> = [
    { id: 'alarms', label: labels.alarms },
    { id: 'sets', label: labels.sets },
    { id: 'stopwatch', label: labels.stopwatch },
    { id: 'timer', label: labels.timer },
  ];

  return (
    <div
      style={{
        marginTop: 'auto',
        padding: `${Math.round(12 * scale)}px ${Math.round(14 * scale)}px ${Math.round(10 * scale)}px`,
        borderTop: isLight ? '1px solid rgba(24,26,27,0.1)' : '1px solid rgba(255,255,255,0.08)',
        backgroundColor:
          theme === 'song'
            ? 'rgba(244, 237, 224, 0.88)'
            : theme === 'gallery'
              ? 'rgba(239, 240, 237, 0.90)'
              : 'rgba(12, 15, 22, 0.92)',
        display: 'grid',
        gridTemplateColumns: 'repeat(4, 1fr)',
        gap: Math.round(6 * scale),
      }}
    >
      {items.map((item) => {
        const active = item.id === activeTab;
        return (
          <div
            key={item.id}
            style={{
              display: 'flex',
              flexDirection: 'column',
              alignItems: 'center',
              gap: Math.round(5 * scale),
            }}
          >
            <div
              style={{
                width: Math.round(58 * scale),
                height: Math.round(30 * scale),
                borderRadius: 999,
                backgroundColor: active ? pillBg : 'transparent',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
              }}
            >
              <NavIcon id={item.id} color={active ? accent : muted} size={Math.round(20 * scale)} />
            </div>
            <span
              style={{
                fontFamily: TOKENS.fonts.sans,
                fontSize: Math.round(15 * scale),
                fontWeight: active ? 700 : 500,
                color: active ? accent : muted,
              }}
            >
              {item.label}
            </span>
          </div>
        );
      })}
    </div>
  );
};

const NavIcon: React.FC<{ id: 'alarms' | 'sets' | 'stopwatch' | 'timer'; color: string; size: number }> = ({
  id,
  color,
  size,
}) => {
  if (id === 'alarms') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <circle cx="12" cy="13" r="7.5" stroke={color} strokeWidth="2" />
        <path d="M12 9V13L14.8 14.8M5 4L2.5 6.5M19 4L21.5 6.5" stroke={color} strokeWidth="2" strokeLinecap="round" />
      </svg>
    );
  }
  if (id === 'sets') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <path d="M3 7C3 5.9 3.9 5 5 5H9.5L11.5 7.5H19C20.1 7.5 21 8.4 21 9.5V17.5C21 18.6 20.1 19.5 19 19.5H5C3.9 19.5 3 18.6 3 17.5V7Z" stroke={color} strokeWidth="2" />
      </svg>
    );
  }
  if (id === 'stopwatch') {
    return (
      <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
        <circle cx="12" cy="13.5" r="7" stroke={color} strokeWidth="2" />
        <path d="M9.5 3H14.5M12 10V13.5" stroke={color} strokeWidth="2" strokeLinecap="round" />
      </svg>
    );
  }
  return (
    <svg width={size} height={size} viewBox="0 0 24 24" fill="none">
      <path d="M6.5 4H17.5M6.5 20H17.5M8 4V7.5L12 12L8 16.5V20M16 4V7.5L12 12L16 16.5V20" stroke={color} strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" />
    </svg>
  );
};
