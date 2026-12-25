export interface PromoCopy {
  lang: 'zh-TW' | 'en';
  brand: string;
  slogan: string;
  planLine: string;
  statusTime: string;
  nav: {
    alarms: string;
    sets: string;
    stopwatch: string;
    timer: string;
  };
  hook: {
    headline: string;
    sub: string;
    alarmLabels: string[];
  };
  groupsIntro: {
    headline: string;
    sub: string;
    pageTitle: string;
    tapHint: string;
    weekdaySetName: string;
    weekdaySetMeta: string;
    sleepSetName: string;
    sleepSetMeta: string;
    weekendSetName: string;
    weekendSetMeta: string;
  };
  groupsAutoSwitch: {
    headline: string;
    sub: string;
    fridayLabel: string;
    saturdayLabel: string;
    autoBadgeWeekday: string;
    autoBadgeWeekend: string;
    autoDaysLabel: string;
    weekdayNames: [string, string, string, string, string, string, string];
    statusOn: string;
    statusOff: string;
  };
  aiSection: {
    headline: string;
    sub: string;
    assistantLabel: string;
    connectedBadge: string;
    mcpTag: string;
    promptText: string;
    resultHeader: string;
    resultCount: string;
    weekdayTitle: string;
    weekdayAlarms: Array<{ time: string; period: string; label: string }>;
    weekendTitle: string;
    weekendAlarms: Array<{ time: string; period: string; label: string }>;
    syncedToast: string;
  };
  focusMode: {
    headline: string;
    sub: string;
    pageTitle: string;
    cardTitle: string;
    cardDesc: string;
    activeNotice: string;
    scheduleHeading: string;
    scheduleTime: string;
    scheduleMeta: string;
    silentPill: string;
    visualBannerTitle: string;
    visualBannerSub: string;
  };
  inkThemes: {
    headline: string;
    sub: string;
    themes: Array<{
      id: 'song' | 'night' | 'gallery';
      name: string;
      tag: string;
      nextLabel: string;
      alarmTitle: string;
      remaining: string;
      activeAlarmsLabel: string;
      activeSetsLabel: string;
    }>;
  };
  endCard: {
    showPlanLine: boolean;
  };
}

export const COPY_ZH_TW: PromoCopy = {
  lang: 'zh-TW',
  brand: 'NexAlarm',
  slogan: '排好一次，日常更從容。',
  planLine: '基本功能免費，進階排班為 Pro',
  statusTime: '07:00',
  nav: {
    alarms: '鬧鐘',
    sets: '組合',
    stopwatch: '碼錶',
    timer: '計時',
  },
  hook: {
    headline: '鬧鐘，還在一個一個開關？',
    sub: '週一到週日，每次都要重調',
    alarmLabels: ['起床', '再賴五分鐘', '出門通勤', '專案晨會', '午休結束', '吃維他命', '健身提醒', '放下手機'],
  },
  groupsIntro: {
    headline: '把鬧鐘裝進組合',
    sub: '點一下，整組同步開關',
    pageTitle: '組合',
    tapHint: '一鍵整組切換',
    weekdaySetName: '平日作息',
    weekdaySetMeta: '3 個鬧鐘・自動：平日',
    sleepSetName: '睡眠儀式',
    sleepSetMeta: '2 個鬧鐘・自動：每天',
    weekendSetName: '週末慢活',
    weekendSetMeta: '2 個鬧鐘・自動：週末',
  },
  groupsAutoSwitch: {
    headline: '平日一組，週末一組，自動切換',
    sub: '午夜 00:00 依星期自動開關',
    fridayLabel: '週五 23:59',
    saturdayLabel: '週六 00:00',
    autoBadgeWeekday: '自動：平日',
    autoBadgeWeekend: '自動：週末',
    autoDaysLabel: '自動開啟日期',
    weekdayNames: ['一', '二', '三', '四', '五', '六', '日'],
    statusOn: '已開啟',
    statusOff: '已關閉',
  },
  aiSection: {
    headline: '一句話，組合就建好',
    sub: '透過外部 AI 助理直接排入鬧鐘',
    assistantLabel: 'AI 助理',
    connectedBadge: 'NexAlarm 已連線',
    mcpTag: '@NexAlarm',
    promptText: '建「平日」06:30、07:00 和「週末」09:00 兩個組合',
    resultHeader: '組合',
    resultCount: '2 個組合・3 個鬧鐘',
    weekdayTitle: '平日',
    weekdayAlarms: [
      { time: '06:30', period: '清晨', label: '平日起床' },
      { time: '07:00', period: '清晨', label: '準備出門' },
    ],
    weekendTitle: '週末',
    weekendAlarms: [
      { time: '09:00', period: '上午', label: '週末喚醒' },
    ],
    syncedToast: '已透過 MCP 同步至手機',
  },
  focusMode: {
    headline: '專注時段，鬧鐘靜音提醒',
    sub: '不響鈴、不震動，畫面照常提醒',
    pageTitle: '設定',
    cardTitle: '專注模式',
    cardDesc: '所有鬧鐘完全靜音（不響鈴、不震動），僅顯示提醒通知或畫面',
    activeNotice: '排程生效中・將於 16:00 自動關閉',
    scheduleHeading: '自動排程',
    scheduleTime: '08:00 – 16:00',
    scheduleMeta: '上課專注・平日',
    silentPill: '靜音不震動',
    visualBannerTitle: '10:30 吃藥提醒',
    visualBannerSub: '專注模式生效中・僅畫面提醒',
  },
  inkThemes: {
    headline: '三種水墨，告別無聊介面',
    sub: '宋畫宣紙・玄墨灑金・飛白留白',
    themes: [
      {
        id: 'song',
        name: '宋畫宣紙・山嵐',
        tag: '宣紙朱印',
        nextLabel: '下一個鬧鐘',
        alarmTitle: '清晨喚醒',
        remaining: '30 分鐘後',
        activeAlarmsLabel: '啟用中鬧鐘',
        activeSetsLabel: '啟用中組合',
      },
      {
        id: 'night',
        name: '玄墨灑金・夜嵐',
        tag: '漆金屏風',
        nextLabel: '下一個鬧鐘',
        alarmTitle: '清晨喚醒',
        remaining: '30 分鐘後',
        activeAlarmsLabel: '啟用中鬧鐘',
        activeSetsLabel: '啟用中組合',
      },
      {
        id: 'gallery',
        name: '飛白寫意・留白',
        tag: '藝廊墨竹',
        nextLabel: '下一個鬧鐘',
        alarmTitle: '清晨喚醒',
        remaining: '30 分鐘後',
        activeAlarmsLabel: '啟用中鬧鐘',
        activeSetsLabel: '啟用中組合',
      },
    ],
  },
  endCard: {
    showPlanLine: false,
  },
};
