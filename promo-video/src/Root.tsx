import React from 'react';
import { Composition } from 'remotion';
import { NexAlarmPromo, promoSchema } from './NexAlarmPromo';
import { NexAlarmReels22s, REELS_TIMING } from './reels/NexAlarmReels22s';
import { TIMING } from './theme';

export const RemotionRoot: React.FC = () => {
  return (
    <>
      <Composition
        id="NexAlarmReels-Portrait"
        component={NexAlarmReels22s}
        durationInFrames={REELS_TIMING.totalFrames}
        fps={REELS_TIMING.fps}
        width={1080}
        height={1920}
      />
      <Composition
        id="NexAlarmPromo-Landscape"
        component={NexAlarmPromo}
        durationInFrames={TIMING.totalFrames}
        fps={TIMING.fps}
        width={1920}
        height={1080}
        schema={promoSchema}
        defaultProps={{
          locale: 'zh-TW',
          withSfx: true,
          withBgm: false,
          bgmFile: 'audio/candidates/bgm-tech-pulse.wav',
          bgmVolume: 0.32,
        }}
      />
      <Composition
        id="NexAlarmPromo-Portrait"
        component={NexAlarmPromo}
        durationInFrames={TIMING.totalFrames}
        fps={TIMING.fps}
        width={1080}
        height={1920}
        schema={promoSchema}
        defaultProps={{
          locale: 'zh-TW',
          withSfx: true,
          withBgm: false,
          bgmFile: 'audio/candidates/bgm-tech-pulse.wav',
          bgmVolume: 0.32,
        }}
      />
    </>
  );
};
