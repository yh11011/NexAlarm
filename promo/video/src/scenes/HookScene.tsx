import React from 'react';
import type { PromoCopy } from '../copy/zh-TW';
import { MAIN_STORYBOARD } from '../director/storyboard';
import { HookGridTemplate, type HookScrollAlarmItem } from '../templates';

/**
 * 22 realistic, disorganized random-time alarms inside a cluttered alarm app
 * to convey the pain of scrolling through an endless wall of switches.
 */
const RANDOM_ALARMS_ZH: readonly HookScrollAlarmItem[] = [
  { time: '06:13', label: '早起第一響', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:24', label: '再賴五分鐘', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:31', label: '真的要起床', enabled: false, days: [1, 3, 5] },
  { time: '06:38', label: '出門倒數', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:45', label: '趕公車', enabled: true, days: [1, 2, 4] },
  { time: '06:53', label: '備用鬧鐘', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '07:04', label: '專案晨會', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '07:19', label: '週二早課', enabled: false, days: [2, 4] },
  { time: '07:28', label: '最後警告', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '08:07', label: '吃維他命', enabled: false, days: [1, 2, 3, 4, 5, 6, 7] },
  { time: '09:15', label: '週末喚醒', enabled: true, days: [6, 7] },
  { time: '10:42', label: '喝水提醒', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '11:55', label: '準備午休', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '12:30', label: '午休結束', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '13:47', label: '下午會議', enabled: true, days: [1, 3, 4] },
  { time: '15:18', label: '站起來走走', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '16:50', label: '收尾交接', enabled: true, days: [5] },
  { time: '18:22', label: '健身提醒', enabled: true, days: [2, 4, 6] },
  { time: '19:40', label: '領包裹', enabled: false, days: [3] },
  { time: '21:14', label: '看書時間', enabled: true, days: [1, 2, 3, 4, 5, 6, 7] },
  { time: '22:08', label: '準備洗漱', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '22:48', label: '放下手機', enabled: true, days: [1, 2, 3, 4, 5, 7] },
];

const RANDOM_ALARMS_EN: readonly HookScrollAlarmItem[] = [
  { time: '06:13', label: 'Wake up #1', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:24', label: '5 more min', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:31', label: 'Really get up', enabled: false, days: [1, 3, 5] },
  { time: '06:38', label: 'Commute prep', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '06:45', label: 'Catch bus', enabled: true, days: [1, 2, 4] },
  { time: '06:53', label: 'Backup alarm', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '07:04', label: 'Stand-up', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '07:19', label: 'Tue class', enabled: false, days: [2, 4] },
  { time: '07:28', label: 'Final call', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '08:07', label: 'Vitamins', enabled: false, days: [1, 2, 3, 4, 5, 6, 7] },
  { time: '09:15', label: 'Weekend wake', enabled: true, days: [6, 7] },
  { time: '10:42', label: 'Hydrate', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '11:55', label: 'Lunch break', enabled: true, days: [1, 2, 3, 4, 5] },
  { time: '12:30', label: 'Back to desk', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '13:47', label: 'Sync call', enabled: true, days: [1, 3, 4] },
  { time: '15:18', label: 'Stretch', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '16:50', label: 'Wrap up', enabled: true, days: [5] },
  { time: '18:22', label: 'Workout', enabled: true, days: [2, 4, 6] },
  { time: '19:40', label: 'Pick up mail', enabled: false, days: [3] },
  { time: '21:14', label: 'Read', enabled: true, days: [1, 2, 3, 4, 5, 6, 7] },
  { time: '22:08', label: 'Wind down', enabled: false, days: [1, 2, 3, 4, 5] },
  { time: '22:48', label: 'Phone away', enabled: true, days: [1, 2, 3, 4, 5, 7] },
];

export const HookScene: React.FC<{ copy: PromoCopy }> = ({ copy }) => {
  const board = MAIN_STORYBOARD.hook;
  const items = copy.lang === 'en' ? RANDOM_ALARMS_EN : RANDOM_ALARMS_ZH;

  return (
    <HookGridTemplate
      headline={copy.hook.headline}
      sub={copy.hook.sub}
      appTitle={copy.nav.alarms}
      items={items}
      enter={board.enter}
      exit={board.exit}
    />
  );
};
