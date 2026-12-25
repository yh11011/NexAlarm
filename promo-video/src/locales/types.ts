export type SupportedLocale = 'zh-TW' | 'en';

export interface SceneCopy {
  eyebrow: string;
  headline: string;
  subline: string;
}

export interface PromoLocale {
  code: SupportedLocale;
  displayName: string;
  fontFamily: string;
  monoFontFamily: string;
  hook: {
    alarmLabels: string[];
    painQuestion: string;
    solutionPivot: string;
  };
  folders: SceneCopy & {
    badge: string;
    toggleHint: string;
    stateBefore: string;
    stateAfter: string;
    groupChips: string[];
  };
  reliability: SceneCopy & {
    checks: string[];
  };
  focusLive: SceneCopy & {
    pillMeeting: string;
    pillLive: string;
  };
  aiMcp: SceneCopy & {
    userPrompt: string;
    aiReply: string;
    mcpTag: string;
  };
  themesWidget: SceneCopy & {
    themeLabels: [string, string, string];
    widgetChip: string;
  };
  outro: {
    tagline: string;
    meta: string;
    ctaButton: string;
    url: string;
  };
}
