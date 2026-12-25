import React from 'react';
import { Composition } from 'remotion';
import { MainPromo } from './MainPromo';
import { FPS, MAIN_TOTAL_FRAMES } from './timeline';

export const RemotionRoot: React.FC = () => {
  return (
    <>
      <Composition
        id="Main-9x16"
        component={MainPromo}
        durationInFrames={MAIN_TOTAL_FRAMES}
        fps={FPS}
        width={1080}
        height={1920}
        defaultProps={{ lang: 'zh-TW' as const }}
      />
      <Composition
        id="Main-16x9"
        component={MainPromo}
        durationInFrames={MAIN_TOTAL_FRAMES}
        fps={FPS}
        width={1920}
        height={1080}
        defaultProps={{ lang: 'zh-TW' as const }}
      />
    </>
  );
};
