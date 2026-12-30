import React, { useEffect, useState } from 'react';
import { AbsoluteFill, continueRender, delayRender, Sequence } from 'remotion';
import { Backdrop } from './components/Backdrop';
import { getCopy, type PromoLang } from './copy';
import type { PromoCopy } from './copy/zh-TW';
import { MAIN_STORYBOARD } from './director/storyboard';
import { SceneTimingProvider } from './motion';
import { AiSectionScene } from './scenes/AiSectionScene';
import { EndCardScene } from './scenes/EndCardScene';
import { FocusModeScene } from './scenes/FocusModeScene';
import { GroupsAutoSwitchScene } from './scenes/GroupsAutoSwitchScene';
import { GroupsIntroScene } from './scenes/GroupsIntroScene';
import { HookScene } from './scenes/HookScene';
import { InkThemesScene } from './scenes/InkThemesScene';
import { ensurePromoFontsLoaded } from './theme/fonts';
import { getSceneTiming, MAIN_SCENES, MAIN_TOTAL_SECONDS, type SceneId } from './timeline';

export type MainPromoProps = {
  lang?: PromoLang;
};

const SCENE_COMPONENTS: Record<SceneId, React.FC<{ copy: PromoCopy }>> = {
  hook: HookScene,
  groupsIntro: GroupsIntroScene,
  groupsAutoSwitch: GroupsAutoSwitchScene,
  aiSection: AiSectionScene,
  focusMode: FocusModeScene,
  inkThemes: InkThemesScene,
  endCard: EndCardScene,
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

  return (
    <AbsoluteFill style={{ backgroundColor: '#090B0F' }}>
      {/* Shared persistent dark ink-wash world backdrop across all 32s so 3D spins & whip-pans never show seams */}
      <SceneTimingProvider
        value={{
          startSec: 0,
          durationSec: MAIN_TOTAL_SECONDS,
          enterOverlapSec: 0,
          exitOverlapSec: 0,
        }}
      >
        <Backdrop variant="dark" showFrame vignetteStrength={0.8} />
      </SceneTimingProvider>

      {MAIN_SCENES.map((slot, idx) => {
        const board = MAIN_STORYBOARD[slot.id];
        const timing = getSceneTiming(slot.id, {
          enterOverlapSec: board.enterOverlapSec,
          exitOverlapSec: board.exitOverlapSec,
        });
        const SceneComponent = SCENE_COMPONENTS[slot.id];
        const sequenceName = `${String(idx + 1).padStart(2, '0')}-${slot.id}`;

        return (
          <Sequence
            key={slot.id}
            from={timing.from}
            durationInFrames={timing.durationInFrames}
            name={sequenceName}
          >
            <SceneTimingProvider
              value={{
                startSec: timing.startSec,
                durationSec: timing.durationSec,
                enterOverlapSec: timing.enterOverlapSec,
                exitOverlapSec: timing.exitOverlapSec,
              }}
            >
              <SceneComponent copy={copy} />
            </SceneTimingProvider>
          </Sequence>
        );
      })}
    </AbsoluteFill>
  );
};
