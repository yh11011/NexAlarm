import React, { useEffect, useState } from 'react';
import { AbsoluteFill, continueRender, delayRender, Sequence } from 'remotion';
import { getCopy, type PromoLang } from './copy';
import { ensurePromoFontsLoaded } from './theme/fonts';
import { getSceneTiming } from './timeline';
import { HookScene } from './scenes/HookScene';
import { GroupsIntroScene } from './scenes/GroupsIntroScene';
import { GroupsAutoSwitchScene } from './scenes/GroupsAutoSwitchScene';
import { AiSectionScene } from './scenes/AiSectionScene';
import { FocusModeScene } from './scenes/FocusModeScene';
import { InkThemesScene } from './scenes/InkThemesScene';
import { EndCardScene } from './scenes/EndCardScene';

export type MainPromoProps = {
  lang?: PromoLang;
};

export const MainPromo: React.FC<MainPromoProps> = ({ lang = 'zh-TW' }) => {
  const [fontHandle] = useState(() => delayRender('Load local CJK & Lora fonts'));

  useEffect(() => {
    ensurePromoFontsLoaded()
      .then(() => continueRender(fontHandle))
      .catch((err) => {
        console.error('Failed to load fonts:', err);
        continueRender(fontHandle);
      });
  }, [fontHandle]);

  const copy = getCopy(lang);
  const sHook = getSceneTiming('hook');
  const sGroupsIntro = getSceneTiming('groupsIntro');
  const sGroupsAuto = getSceneTiming('groupsAutoSwitch');
  const sAi = getSceneTiming('aiSection');
  const sFocus = getSceneTiming('focusMode');
  const sInk = getSceneTiming('inkThemes');
  const sEnd = getSceneTiming('endCard');

  return (
    <AbsoluteFill style={{ backgroundColor: '#090B0F' }}>
      <Sequence from={sHook.from} durationInFrames={sHook.durationInFrames} name="01-Hook">
        <HookScene copy={copy} />
      </Sequence>

      <Sequence from={sGroupsIntro.from} durationInFrames={sGroupsIntro.durationInFrames} name="02-SetsIntro">
        <GroupsIntroScene copy={copy} />
      </Sequence>

      <Sequence from={sGroupsAuto.from} durationInFrames={sGroupsAuto.durationInFrames} name="03-SetsAutoSwitch">
        <GroupsAutoSwitchScene copy={copy} />
      </Sequence>

      <Sequence from={sAi.from} durationInFrames={sAi.durationInFrames} name="04-AiSection">
        <AiSectionScene copy={copy} />
      </Sequence>

      <Sequence from={sFocus.from} durationInFrames={sFocus.durationInFrames} name="05-FocusMode">
        <FocusModeScene copy={copy} />
      </Sequence>

      <Sequence from={sInk.from} durationInFrames={sInk.durationInFrames} name="06-InkThemes">
        <InkThemesScene copy={copy} />
      </Sequence>

      <Sequence from={sEnd.from} durationInFrames={sEnd.durationInFrames} name="07-EndCard">
        <EndCardScene copy={copy} />
      </Sequence>
    </AbsoluteFill>
  );
};
